package com.kami.auth.modules.admin.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminInfoVO {
    private Long id;
    private String username;
    private String nickname;
    private String role;
    private LocalDateTime lastLoginAt;
}
