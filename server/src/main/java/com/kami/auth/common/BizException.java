package com.kami.auth.common;

import lombok.Getter;

/**
 * 业务异常，被全局异常处理器捕获后转换为 Result.fail
 */
@Getter
public class BizException extends RuntimeException {
    private final int code;

    public BizException(ErrorCode ec) {
        super(ec.getMessage());
        this.code = ec.getCode();
    }

    public BizException(ErrorCode ec, String message) {
        super(message);
        this.code = ec.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }
}
