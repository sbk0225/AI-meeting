package com.aiassistant.chat.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Document(collection = "conversations")
@CompoundIndex(name = "idx_user_created", def = "{'userId': 1, 'createdAt': -1}")
public class Conversation {

    @Id
    private String id;

    @Indexed
    private String sessionId;

    private Long userId;

    private String title;

    @Indexed
    private String type; // chat | agent | interview

    private String agentId;

    private List<Message> messages = new ArrayList<>();

    private String summary;

    @Indexed
    private String status = "active"; // active | archived | deleted

    private int totalTokens;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private Long version;

    @Data
    public static class Message {
        private String role;      // user | assistant | system
        private String content;
        private String model;
        private Integer tokens;
        private Object metadata;
        private LocalDateTime timestamp = LocalDateTime.now();
    }
}