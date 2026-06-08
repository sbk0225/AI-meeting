package com.aiassistant.common.sse;

import cn.dev33.satoken.stp.StpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Tag(name = "实时通知", description = "SSE服务端推送通知")
@Slf4j
@RestController
@RequiredArgsConstructor
public class SseController {

    private final NotificationService notificationService;
    private final ScheduledExecutorService heartbeatExecutor;

    @Operation(summary = "建立SSE连接")
    @GetMapping("/sse/notifications")
    public SseEmitter connect() {
        long userId = StpUtil.getLoginIdAsLong();
        SseEmitter emitter = notificationService.createEmitter(userId);

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("user_id", userId, "message", "Connection success")));
        } catch (Exception e) {
            log.warn("SSE initial event failed: userId={}", userId);
        }

        heartbeatExecutor.scheduleAtFixedRate(() -> {
            try {
                notificationService.sendHeartbeat(userId);
            } catch (Exception e) {
                log.warn("SSE heartbeat failed for userId={}", userId);
            }
        }, 30, 30, TimeUnit.SECONDS);

        return emitter;
    }
}
