package com.kami.auth.modules.admin.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginResponse {
    private String token;
    private long expireAt;
    private AdminInfoVO user;
}
