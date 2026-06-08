package com.aiassistant.common.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class NotificationService {

    private final Map<Long, SseEmitter> emitters = new ConcurrentHashMap<>();

    public SseEmitter createEmitter(Long userId) {
        SseEmitter emitter = new SseEmitter(0L); // never timeout
        emitters.put(userId, emitter);

        emitter.onCompletion(() -> {
            emitters.remove(userId);
            log.debug("SSE 连接完成: userId={}", userId);
        });

        emitter.onTimeout(() -> {
            emitters.remove(userId);
            log.debug("SSE 连接超时: userId={}", userId);
        });

        emitter.onError(e -> {
            emitters.remove(userId);
            log.debug("SSE 连接错误: userId={}", userId);
        });

        log.info("SSE 连接创建: userId={}", userId);
        return emitter;
    }

    public void sendNotification(Long userId, String eventName, Object data) {
        SseEmitter emitter = emitters.get(userId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(data));
                log.debug("SSE 推送: userId={}, event={}", userId, eventName);
            } catch (IOException e) {
                emitters.remove(userId);
                log.warn("SSE 推送失败, 移除连接: userId={}", userId);
            }
        }
    }

    public void sendHeartbeat(Long userId) {
        sendNotification(userId, "heartbeat",
                Map.of("time", System.currentTimeMillis()));
    }

    public void removeEmitter(Long userId) {
        SseEmitter emitter = emitters.remove(userId);
        if (emitter != null) {
            try {
                emitter.complete();
            } catch (Exception e) {
                // ignore
            }
        }
    }
}