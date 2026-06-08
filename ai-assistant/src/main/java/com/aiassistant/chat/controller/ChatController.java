package com.aiassistant.chat.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.aiassistant.chat.model.Conversation;
import com.aiassistant.chat.service.ChatService;
import com.aiassistant.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "AI对话", description = "多轮对话管理、SSE流式响应、会话管理")
@RestController
@RequestMapping("/api/v1/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "创建对话会话")
    @PostMapping("/sessions")
    public ApiResponse<Map<String, Object>> createSession(@RequestBody CreateSessionRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        Conversation session = chatService.createSession(
                userId, request.getTitle(), request.getType(), request.getAgentId());
        return ApiResponse.success(Map.of(
                "session_id", session.getSessionId(),
                "title", session.getTitle(),
                "type", session.getType()
        ));
    }

    @Operation(summary = "发送消息(SSE流式)")
    @PostMapping(value = "/sessions/{sessionId}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> sendMessage(@PathVariable String sessionId,
                                    @RequestBody SendMessageRequest request) {
        long userId = StpUtil.getLoginIdAsLong();
        return chatService.sendMessage(sessionId, userId, request.getContent(), request.getModel());
    }

    @Operation(summary = "获取会话列表")
    @GetMapping("/sessions")
    public ApiResponse<Map<String, Object>> getSessions(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        long userId = StpUtil.getLoginIdAsLong();
        List<Conversation> sessions = chatService.getUserSessions(userId, page, size);

        List<Map<String, Object>> items = sessions.stream().map(s -> {
            Map<String, Object> item = new HashMap<>();
            item.put("session_id", s.getSessionId());
            item.put("title", s.getTitle());
            item.put("type", s.getType());
            item.put("message_count", s.getMessages().size());
            item.put("last_message", s.getMessages().isEmpty() ? null
                    : s.getMessages().get(s.getMessages().size() - 1).getContent());
            item.put("updated_at", s.getUpdatedAt());
            return item;
        }).toList();

        return ApiResponse.success(Map.of(
                "items", items,
                "page", page,
                "size", size
        ));
    }

    @Operation(summary = "获取会话详情")
    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<Conversation> getSession(@PathVariable String sessionId) {
        long userId = StpUtil.getLoginIdAsLong();
        Conversation session = chatService.getSession(sessionId, userId);
        return ApiResponse.success(session);
    }

    @Operation(summary = "删除会话")
    @DeleteMapping("/sessions/{sessionId}")
    public ApiResponse<Void> deleteSession(@PathVariable String sessionId) {
        long userId = StpUtil.getLoginIdAsLong();
        chatService.deleteSession(sessionId, userId);
        return ApiResponse.success(null);
    }

    @Operation(summary = "清空所有会话")
    @DeleteMapping("/sessions/clear")
    public ApiResponse<Void> deleteAllSessions() {
        long userId = StpUtil.getLoginIdAsLong();
        chatService.deleteAllSessions(userId);
        return ApiResponse.success(null);
    }

    @Data
    public static class CreateSessionRequest {
        private String title;
        private String type;
        private String agentId;
    }

    @Data
    public static class SendMessageRequest {
        private String content;
        private String model;
    }
}