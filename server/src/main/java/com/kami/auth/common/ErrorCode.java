package com.kami.auth.common;

import lombok.Getter;

/**
 * 业务错误码
 * 0       成功
 * 1xxx    参数 / 资源
 * 2xxx    认证 / 授权
 * 3xxx    业务（卡密/设备）
 * 4xxx    安全（限流/重放/签名）
 * 5xxx    系统
 */
@Getter
public enum ErrorCode {

    SUCCESS(0, "ok"),

    PARAM_INVALID(1001, "参数无效"),
    RESOURCE_NOT_FOUND(1002, "资源不存在"),
    RESOURCE_DUPLICATE(1003, "资源已存在"),

    UNAUTHORIZED(2001, "未登录或登录已过期"),
    FORBIDDEN(2002, "权限不足"),
    LOGIN_FAIL(2003, "用户名或密码错误"),
    LOGIN_LOCKED(2004, "登录失败次数过多，请稍后再试"),
    TOKEN_INVALID(2005, "令牌无效"),
    TOKEN_EXPIRED(2006, "令牌已过期"),

    PRODUCT_NOT_FOUND(3001, "产品不存在"),
    PRODUCT_DISABLED(3002, "产品已禁用"),
    CARD_NOT_FOUND(3101, "卡密不存在"),
    CARD_DISABLED(3102, "卡密已禁用"),
    CARD_EXPIRED(3103, "卡密已过期"),
    CARD_EXHAUSTED(3104, "卡密次数已用完"),
    CARD_PRODUCT_MISMATCH(3105, "卡密与产品不匹配"),
    CARD_DEVICE_LIMIT(3106, "已达最大设备绑定数"),
    DEVICE_NOT_FOUND(3201, "设备不存在"),
    DEVICE_BANNED(3202, "设备已被封禁"),
    DEVICE_NOT_BOUND(3203, "设备未绑定"),
    DEVICE_FINGERPRINT_MISMATCH(3204, "设备指纹不一致"),

    SIGN_INVALID(4001, "签名无效"),
    NONCE_REUSED(4002, "请求被重放"),
    TIMESTAMP_INVALID(4003, "请求时间戳异常"),
    DECRYPT_FAIL(4004, "请求解密失败"),
    RATE_LIMIT(4005, "请求过于频繁"),

    SYSTEM_ERROR(5000, "系统错误"),
    DB_ERROR(5001, "数据库错误"),
    CRYPTO_ERROR(5002, "加密模块错误");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
