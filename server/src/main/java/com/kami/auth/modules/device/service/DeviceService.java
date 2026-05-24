package com.kami.auth.modules.device.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.mapper.CardKeyMapper;
import com.kami.auth.modules.device.dto.DeviceVO;
import com.kami.auth.modules.device.entity.Device;
import com.kami.auth.modules.device.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper mapper;
    private final CardKeyMapper cardKeyMapper;

    public IPage<DeviceVO> page(long page, long size, Long productId, Long cardId,
                                Byte status, Byte onlineStatus, String fingerprint) {
        LambdaQueryWrapper<Device> q = new LambdaQueryWrapper<>();
        if (productId != null) q.eq(Device::getProductId, productId);
        if (cardId != null) q.eq(Device::getCardId, cardId);
        if (status != null) q.eq(Device::getStatus, status);
        if (onlineStatus != null) q.eq(Device::getOnlineStatus, onlineStatus);
        if (fingerprint != null && !fingerprint.isBlank())
            q.eq(Device::getDeviceFingerprint, fingerprint);
        q.orderByDesc(Device::getLastHeartbeatAt).orderByDesc(Device::getId);
        IPage<Device> pp = mapper.selectPage(new Page<>(page, size), q);

        Map<Long, String> cardNoMap = new HashMap<>();
        for (Device d : pp.getRecords()) cardNoMap.putIfAbsent(d.getCardId(), null);
        if (!cardNoMap.isEmpty()) {
            cardKeyMapper.selectBatchIds(cardNoMap.keySet())
                    .forEach(c -> cardNoMap.put(c.getId(), c.getCardNo()));
        }
        return pp.convert(d -> toVO(d, cardNoMap.get(d.getCardId())));
    }

    public Device getOrThrow(Long id) {
        Device d = mapper.selectById(id);
        if (d == null) throw new BizException(ErrorCode.DEVICE_NOT_FOUND);
        return d;
    }

    @Transactional
    public void unbind(Long id, String reason) {
        Device d = getOrThrow(id);
        d.setStatus(Device.STATUS_UNBOUND);
        d.setOnlineStatus((byte) 0);
        d.setUnbindAt(LocalDateTime.now());
        d.setUnbindReason(reason);
        d.setSessionKeyEnc(null);
        d.setSessionTokenHash(null);
        mapper.updateById(d);
    }

    @Transactional
    public void ban(Long id, String reason) {
        Device d = getOrThrow(id);
        d.setStatus(Device.STATUS_BANNED);
        d.setOnlineStatus((byte) 0);
        d.setUnbindReason(reason);
        d.setSessionKeyEnc(null);
        d.setSessionTokenHash(null);
        mapper.updateById(d);
    }

    public int countBoundDevices(Long cardId) {
        return Math.toIntExact(mapper.selectCount(new LambdaQueryWrapper<Device>()
                .eq(Device::getCardId, cardId)
                .eq(Device::getStatus, Device.STATUS_NORMAL)));
    }

    public Device findActiveByCardAndFingerprint(Long cardId, String fp) {
        return mapper.selectOne(new LambdaQueryWrapper<Device>()
                .eq(Device::getCardId, cardId)
                .eq(Device::getDeviceFingerprint, fp));
    }

    public DeviceVO toVO(Device d, String cardNo) {
        return DeviceVO.builder()
                .id(d.getId()).productId(d.getProductId())
                .cardId(d.getCardId()).cardNo(cardNo)
                .deviceFingerprint(d.getDeviceFingerprint())
                .deviceName(d.getDeviceName()).deviceInfo(d.getDeviceInfo())
                .lastIp(d.getLastIp()).lastIpRegion(d.getLastIpRegion())
                .bindAt(d.getBindAt()).lastHeartbeatAt(d.getLastHeartbeatAt())
                .onlineStatus(d.getOnlineStatus()).status(d.getStatus())
                .build();
    }

    public DeviceMapper mapper() { return mapper; }
}
