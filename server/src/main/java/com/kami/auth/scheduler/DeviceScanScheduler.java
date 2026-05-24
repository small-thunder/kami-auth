package com.kami.auth.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.service.CardKeyService;
import com.kami.auth.modules.device.entity.Device;
import com.kami.auth.modules.device.service.DeviceService;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时扫描：
 * - 离线判定：last_heartbeat_at + product.offline_timeout 已过 → online_status=0
 * - 自动解绑：product.auto_unbind_timeout > 0 且超过未心跳 → status=UNBOUND
 * - 卡密过期：时长卡 expire_at 已过且仍 ACTIVE → status=EXPIRED
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeviceScanScheduler {

    private final DeviceService deviceService;
    private final ProductMapper productMapper;
    private final CardKeyService cardService;

    /** 每分钟扫一次（错峰 7s） */
    @Scheduled(cron = "7 * * * * *")
    public void scan() {
        long t0 = System.currentTimeMillis();
        Map<Long, Product> products = new HashMap<>();
        for (Product p : productMapper.selectList(null)) products.put(p.getId(), p);

        // 在线设备扫描离线
        List<Device> online = deviceService.mapper().selectList(
                new LambdaQueryWrapper<Device>()
                        .eq(Device::getStatus, Device.STATUS_NORMAL)
                        .eq(Device::getOnlineStatus, (byte) 1));
        int offlineN = 0, unbindN = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Device d : online) {
            Product p = products.get(d.getProductId());
            if (p == null) continue;
            LocalDateTime last = d.getLastHeartbeatAt();
            if (last == null) continue;
            long secondsSince = java.time.Duration.between(last, now).getSeconds();
            if (secondsSince > p.getOfflineTimeout()) {
                d.setOnlineStatus((byte) 0);
                deviceService.mapper().updateById(d);
                offlineN++;
            }
        }
        // 自动解绑
        List<Device> stale = deviceService.mapper().selectList(
                new LambdaQueryWrapper<Device>()
                        .eq(Device::getStatus, Device.STATUS_NORMAL));
        for (Device d : stale) {
            Product p = products.get(d.getProductId());
            if (p == null || p.getAutoUnbindTimeout() == null || p.getAutoUnbindTimeout() <= 0) continue;
            LocalDateTime last = d.getLastHeartbeatAt();
            if (last == null) continue;
            long secondsSince = java.time.Duration.between(last, now).getSeconds();
            if (secondsSince > p.getAutoUnbindTimeout()) {
                d.setStatus(Device.STATUS_UNBOUND);
                d.setOnlineStatus((byte) 0);
                d.setUnbindAt(now);
                d.setUnbindReason("auto-unbind-timeout");
                d.setSessionKeyEnc(null);
                d.setSessionTokenHash(null);
                deviceService.mapper().updateById(d);
                unbindN++;
            }
        }

        // 卡密过期
        List<CardKey> activeDuration = cardService.mapper().selectList(
                new LambdaQueryWrapper<CardKey>()
                        .eq(CardKey::getStatus, CardKey.STATUS_ACTIVE)
                        .eq(CardKey::getCardType, CardKey.TYPE_DURATION)
                        .lt(CardKey::getExpireAt, now));
        for (CardKey c : activeDuration) {
            c.setStatus(CardKey.STATUS_EXPIRED);
            cardService.mapper().updateById(c);
        }

        if (offlineN > 0 || unbindN > 0 || !activeDuration.isEmpty()) {
            log.info("[scan] offline={} autoUnbind={} expired={} cost={}ms",
                    offlineN, unbindN, activeDuration.size(), System.currentTimeMillis() - t0);
        }
    }
}
