package com.kami.auth.modules.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kami.auth.common.Result;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.mapper.CardKeyMapper;
import com.kami.auth.modules.device.entity.Device;
import com.kami.auth.modules.device.mapper.DeviceMapper;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import com.kami.auth.modules.log.mapper.HeartbeatLogMapper;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.mapper.ProductMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Tag(name = "后台-仪表盘")
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final ProductMapper productMapper;
    private final CardKeyMapper cardMapper;
    private final DeviceMapper deviceMapper;
    private final HeartbeatLogMapper heartbeatMapper;

    @Operation(summary = "汇总统计")
    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        Map<String, Object> m = new HashMap<>();
        m.put("productTotal",
                productMapper.selectCount(null));
        m.put("productActive",
                productMapper.selectCount(new LambdaQueryWrapper<Product>().eq(Product::getStatus, 1)));

        m.put("cardTotal",
                cardMapper.selectCount(null));
        m.put("cardInactive",
                cardMapper.selectCount(new LambdaQueryWrapper<CardKey>().eq(CardKey::getStatus, CardKey.STATUS_INACTIVE)));
        m.put("cardActive",
                cardMapper.selectCount(new LambdaQueryWrapper<CardKey>().eq(CardKey::getStatus, CardKey.STATUS_ACTIVE)));
        m.put("cardDisabled",
                cardMapper.selectCount(new LambdaQueryWrapper<CardKey>().eq(CardKey::getStatus, CardKey.STATUS_DISABLED)));
        m.put("cardExpired",
                cardMapper.selectCount(new LambdaQueryWrapper<CardKey>().eq(CardKey::getStatus, CardKey.STATUS_EXPIRED)));

        m.put("deviceTotal",
                deviceMapper.selectCount(null));
        m.put("deviceOnline",
                deviceMapper.selectCount(new LambdaQueryWrapper<Device>()
                        .eq(Device::getOnlineStatus, 1)
                        .eq(Device::getStatus, Device.STATUS_NORMAL)));
        m.put("deviceBanned",
                deviceMapper.selectCount(new LambdaQueryWrapper<Device>().eq(Device::getStatus, Device.STATUS_BANNED)));

        LocalDateTime since = LocalDateTime.now().minusHours(24);
        m.put("heartbeat24h",
                heartbeatMapper.selectCount(new LambdaQueryWrapper<HeartbeatLog>()
                        .ge(HeartbeatLog::getCreatedAt, since)));
        m.put("activate24h",
                heartbeatMapper.selectCount(new LambdaQueryWrapper<HeartbeatLog>()
                        .eq(HeartbeatLog::getAction, "activate")
                        .eq(HeartbeatLog::getResult, (byte) 1)
                        .ge(HeartbeatLog::getCreatedAt, since)));
        return Result.ok(m);
    }
}
