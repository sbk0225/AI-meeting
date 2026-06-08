package com.aiassistant.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse<T> {

    private int code;
    private String message;
    private T data;
    private long timestamp;
    private String requestId;

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ApiCode.SUCCESS.getCode(),
                ApiCode.SUCCESS.getMessage(), data,
                System.currentTimeMillis(), null);
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(ApiCode.SUCCESS.getCode(),
                message, data, System.currentTimeMillis(), null);
    }

    public static <T> ApiResponse<T> error(ApiCode apiCode) {
        return new ApiResponse<>(apiCode.getCode(),
                apiCode.getMessage(), null,
                System.currentTimeMillis(), null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null,
                System.currentTimeMillis(), null);
    }

    public static <T> ApiResponse<T> error(int code, String message, String detail) {
        return new ApiResponse<>(code, message + ": " + detail, null,
                System.currentTimeMillis(), null);
    }
}