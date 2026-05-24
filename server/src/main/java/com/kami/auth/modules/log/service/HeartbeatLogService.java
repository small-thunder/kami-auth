package com.kami.auth.modules.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import com.kami.auth.modules.log.mapper.HeartbeatLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class HeartbeatLogService {

    private final HeartbeatLogMapper mapper;

    @Async
    public void saveAsync(HeartbeatLog row) {
        try {
            row.setCreatedAt(LocalDateTime.now());
            mapper.insert(row);
        } catch (Exception e) {
            log.warn("heartbeat_log insert fail: {}", e.getMessage());
        }
    }

    public IPage<HeartbeatLog> page(long page, long size, Long productId, Long cardId,
                                    Long deviceId, String action, Byte result) {
        LambdaQueryWrapper<HeartbeatLog> q = new LambdaQueryWrapper<>();
        if (productId != null) q.eq(HeartbeatLog::getProductId, productId);
        if (cardId != null) q.eq(HeartbeatLog::getCardId, cardId);
        if (deviceId != null) q.eq(HeartbeatLog::getDeviceId, deviceId);
        if (action != null && !action.isBlank()) q.eq(HeartbeatLog::getAction, action);
        if (result != null) q.eq(HeartbeatLog::getResult, result);
        q.orderByDesc(HeartbeatLog::getId);
        return mapper.selectPage(new Page<>(page, size), q);
    }
}
