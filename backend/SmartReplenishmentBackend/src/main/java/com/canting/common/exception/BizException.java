package com.canting.common.exception;

import lombok.Getter;

/**
 * 统一业务异常：Service 抛这个，GlobalExceptionHandler 转成 HTTP 状态 + Result。
 */
@Getter
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
}
