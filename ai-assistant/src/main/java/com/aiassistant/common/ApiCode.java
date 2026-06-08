package com.aiassistant.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ApiCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未认证"),
    FORBIDDEN(403, "无权限"),
    NOT_FOUND(404, "资源不存在"),
    RATE_LIMIT(429, "请求过频"),
    INTERNAL_ERROR(500, "服务器内部错误"),

    // 业务状态码 1000+
    USER_EXISTS(1001, "用户已存在"),
    USER_NOT_FOUND(1002, "用户不存在"),
    INVALID_CREDENTIALS(1003, "用户名或密码错误"),
    TOKEN_EXPIRED(1004, "Token 已过期"),
    SESSION_NOT_FOUND(1005, "会话不存在"),

    // AI 服务状态码 2000+
    AI_SERVICE_ERROR(2001, "AI 服务调用失败"),
    MODEL_NOT_FOUND(2002, "模型不存在"),
    MODEL_RATE_LIMIT(2003, "模型调用频率限制"),

    // 媒体服务状态码 3000+
    FILE_TOO_LARGE(3001, "文件大小超过限制"),
    FILE_TYPE_UNSUPPORTED(3002, "文件类型不支持");

    private final int code;
    private final String message;
}