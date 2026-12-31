package com.canting.common.web;

import com.canting.common.exception.ErrorCode;
import lombok.Data;

import java.time.OffsetDateTime;

/**
 * 统一响应信封：{ code, message, data, timestamp }，成功 code=0。
 */
@Data
public class Result<T> {

    private int code;
    private String message;
    private T data;
    private OffsetDateTime timestamp;

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.setCode(ErrorCode.SUCCESS.getCode());
        r.setMessage(ErrorCode.SUCCESS.getDefaultMessage());
        r.setData(data);
        r.setTimestamp(OffsetDateTime.now());
        return r;
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMessage(message);
        r.setTimestamp(OffsetDateTime.now());
        return r;
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String message) {
        return fail(errorCode.getCode(), message == null || message.isBlank() ? errorCode.getDefaultMessage() : message);
    }

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return fail(errorCode.getCode(), errorCode.getDefaultMessage());
    }
}
