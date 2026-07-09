package com.aiassistant.chat.service;

import com.aiassistant.chat.model.Conversation;
import com.aiassistant.common.ai.QianfanCodingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final MongoTemplate mongoTemplate;
    private final QianfanCodingService aiService;

    public Conversation createSession(Long userId, String title, String type, String agentId) {
        Conversation conversation = new Conversation();
        conversation.setSessionId(UUID.randomUUID().toString());
        conversation.setUserId(userId);
        conversation.setTitle(title != null ? title : "新会话");
        conversation.setType(type != null ? type : "chat");
        conversation.setAgentId(agentId);
        conversation.setStatus("active");
        conversation.setCreatedAt(LocalDateTime.now());
        conversation.setUpdatedAt(LocalDateTime.now());

        mongoTemplate.save(conversation);
        log.info("创建对话会话: sessionId={}, userId={}, type={}",
                conversation.getSessionId(), userId, type);
        return conversation;
    }

    public Mono<String> sendMessage(String sessionId, Long userId, String content, String model) {
        Conversation conversation = mongoTemplate.findOne(
                Query.query(Criteria.where("sessionId").is(sessionId)
                        .and("userId").is(userId)),
                Conversation.class);

        if (conversation == null) {
            return Mono.error(new IllegalArgumentException("会话不存在"));
        }

        // 先持久化用户消息（确保不丢失），再构建 prompt
        Conversation.Message userMsg = new Conversation.Message();
        userMsg.setRole("user");
        userMsg.setContent(content);
        userMsg.setTimestamp(LocalDateTime.now());
        conversation.getMessages().add(userMsg);
        conversation.setUpdatedAt(LocalDateTime.now());
        if (conversation.getMessages().size() == 1) {
            conversation.setTitle(content.length() > 30
                    ? content.substring(0, 30) + "..."
                    : content);
        }
        mongoTemplate.save(conversation);

        // 构建 prompt（包含历史消息）
        StringBuilder promptBuilder = new StringBuilder();
        List<Conversation.Message> history = conversation.getMessages();
        int startIdx = Math.max(0, history.size() - 20);
        for (int i = startIdx; i < history.size(); i++) {
            Conversation.Message msg = history.get(i);
            promptBuilder.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }

        // 通过 AI 服务获取回复
        String modelName = model != null ? model : "deepseek-v4-flash";
        return Mono.fromCallable(() -> {
            String response = aiService.chat(modelName, promptBuilder.toString());

            Conversation latest = mongoTemplate.findOne(
                    Query.query(Criteria.where("sessionId").is(sessionId)
                            .and("userId").is(userId)),
                    Conversation.class);

            Conversation.Message assistantMsg = new Conversation.Message();
            assistantMsg.setRole("assistant");
            assistantMsg.setContent(response);
            assistantMsg.setModel(modelName);
            assistantMsg.setTimestamp(LocalDateTime.now());
            latest.getMessages().add(assistantMsg);
            latest.setUpdatedAt(LocalDateTime.now());
            latest.setTotalTokens(latest.getTotalTokens()
                    + estimateTokens(promptBuilder.toString())
                    + estimateTokens(response));
            mongoTemplate.save(latest);
            return response;
        });
    }

    public List<Conversation> getUserSessions(Long userId, int page, int size) {
        Query query = Query.query(Criteria.where("userId").is(userId)
                        .and("status").ne("deleted"))
                .with(org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "updatedAt"))
                .skip((long) (page - 1) * size)
                .limit(size)
                .fields().exclude("messages");

        return mongoTemplate.find(query, Conversation.class);
    }

    public long countUserSessions(Long userId) {
        return mongoTemplate.count(
                Query.query(Criteria.where("userId").is(userId)
                        .and("status").ne("deleted")),
                Conversation.class);
    }

    public Conversation getSession(String sessionId, Long userId) {
        Conversation conversation = mongoTemplate.findOne(
                Query.query(Criteria.where("sessionId").is(sessionId)
                        .and("userId").is(userId)),
                Conversation.class);
        if (conversation == null) {
            throw new IllegalArgumentException("会话不存在");
        }
        return conversation;
    }

    public void deleteSession(String sessionId, Long userId) {
        Query query = Query.query(Criteria.where("sessionId").is(sessionId)
                .and("userId").is(userId));
        Update update = new Update().set("status", "deleted")
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.updateFirst(query, update, Conversation.class);
        log.info("删除对话会话: sessionId={}, userId={}", sessionId, userId);
    }

    public void deleteAllSessions(Long userId) {
        Query query = Query.query(Criteria.where("userId").is(userId)
                .and("status").ne("deleted"));
        Update update = new Update().set("status", "deleted")
                .set("updatedAt", LocalDateTime.now());
        mongoTemplate.updateMulti(query, update, Conversation.class);
        log.info("清空所有对话会话: userId={}", userId);
    }

    private int estimateTokens(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return text.length() / 4;
    }
}
