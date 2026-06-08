package com.aiassistant.chat.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIModelRouter {

    private final Map<String, ChatClient> modelClients = new ConcurrentHashMap<>();

    @Qualifier("deepseekFlashModel")
    private final ChatModel deepseekFlashModel;

    @Qualifier("deepseekProModel")
    private final ChatModel deepseekProModel;

    @Qualifier("glm51Model")
    private final ChatModel glm51Model;

    @Qualifier("glm5Model")
    private final ChatModel glm5Model;

    @PostConstruct
    public void init() {
        modelClients.put("deepseek-v4-flash", ChatClient.builder(deepseekFlashModel).build());
        modelClients.put("deepseek-v4-pro", ChatClient.builder(deepseekProModel).build());
        modelClients.put("glm-5.1", ChatClient.builder(glm51Model).build());
        modelClients.put("glm-5", ChatClient.builder(glm5Model).build());
        log.info("AI 模型路由初始化完成，已注册模型: {}", modelClients.keySet());
    }

    public ChatClient getClient(String modelName) {
        ChatClient client = modelClients.get(modelName);
        if (client != null) {
            return client;
        }
        log.warn("模型 {} 未找到，回退到默认模型 deepseek-v4-flash", modelName);
        return modelClients.get("deepseek-v4-flash");
    }

    public ChatClient fallbackClient() {
        // 按优先级尝试可用模型
        for (String model : new String[]{"deepseek-v4-flash", "glm-5", "deepseek-v4-pro", "glm-5.1"}) {
            ChatClient client = modelClients.get(model);
            if (client != null) {
                log.info("使用 fallback 模型: {}", model);
                return client;
            }
        }
        throw new IllegalStateException("没有可用的 AI 模型");
    }
}