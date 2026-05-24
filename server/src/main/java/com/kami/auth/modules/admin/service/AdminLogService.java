package com.kami.auth.modules.admin.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.kami.auth.modules.admin.entity.AdminLog;
import com.kami.auth.modules.admin.mapper.AdminLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminLogService {
    private final AdminLogMapper mapper;

    @Async
    public void saveAsync(AdminLog row) {
        try {
            row.setCreatedAt(LocalDateTime.now());
            mapper.insert(row);
        } catch (Exception e) {
            log.warn("admin_log insert fail: {}", e.getMessage());
        }
    }

    public IPage<AdminLog> page(long page, long size, Long adminId, String action) {
        LambdaQueryWrapper<AdminLog> q = new LambdaQueryWrapper<>();
        if (adminId != null) q.eq(AdminLog::getAdminId, adminId);
        if (action != null && !action.isBlank()) q.eq(AdminLog::getAction, action);
        q.orderByDesc(AdminLog::getId);
        return mapper.selectPage(new Page<>(page, size), q);
    }
}
