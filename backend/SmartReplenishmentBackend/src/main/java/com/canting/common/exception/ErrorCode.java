package com.canting.common.exception;

/**
 * 全组统一错误码（编码规范 §9.2，不得自创）。
 */
public enum ErrorCode {

    SUCCESS(0, 200, "success"),
    BAD_REQUEST(40000, 400, "参数校验失败"),
    UNAUTHORIZED(40100, 401, "未登录或令牌无效"),
    FORBIDDEN(40300, 403, "无权限访问"),
    NOT_FOUND(40400, 404, "资源不存在"),
    CONFLICT(40900, 409, "状态冲突"),
    BIZ_RULE(42200, 422, "业务规则不满足"),
    SYSTEM_ERROR(50000, 500, "系统内部错误"),
    SERVICE_UNAVAILABLE(50300, 503, "依赖服务不可用");

    private final int code;
    private final int httpStatus;
    private final String defaultMessage;

    ErrorCode(int code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
