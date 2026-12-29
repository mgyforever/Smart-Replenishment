package com.chainfresh.replenish.common;

import java.time.Instant;

/**
 * 统一响应体。业务成功 code 为 0，失败时 code 与 HTTP 状态码保持一致。
 */
public record ApiResponse<T>(int code, String message, T data, Instant timestamp) {

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(0, "success", data, Instant.now());
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(0, "success", null, Instant.now());
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, null, Instant.now());
    }
}
