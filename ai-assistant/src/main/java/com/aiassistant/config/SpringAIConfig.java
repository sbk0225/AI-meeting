package com.aiassistant.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Slf4j
@Configuration
public class SpringAIConfig {

    @Value("${AI_API_KEY:}")
    private String defaultApiKey;

    @Value("${AI_BASE_URL:https://qianfan.baidubce.com/anthropic/coding}")
    private String defaultBaseUrl;

    @Value("${DEEPSEEK_PRO_KEY:}")
    private String deepseekProKey;

    @Value("${DEEPSEEK_PRO_URL:https://qianfan.baidubce.com/anthropic/coding}")
    private String deepseekProUrl;

    @Value("${GLM_51_KEY:}")
    private String glm51Key;

    @Value("${GLM_51_URL:https://qianfan.baidubce.com/anthropic/coding}")
    private String glm51Url;

    @Value("${GLM_5_KEY:}")
    private String glm5Key;

    @Value("${GLM_5_URL:https://qianfan.baidubce.com/anthropic/coding}")
    private String glm5Url;

    @Primary
    @Bean("deepseekFlashModel")
    public ChatModel deepseekFlashModel() {
        log.info("初始化 deepseek-v4-flash 模型: baseUrl={}", defaultBaseUrl);
        AnthropicApi api = new AnthropicApi(defaultBaseUrl, defaultApiKey);
        return AnthropicChatModel.builder()
                .anthropicApi(api)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("deepseek-v4-flash")
                        .temperature(0.7)
                        .maxTokens(4096)
                        .build())
                .build();
    }

    @Bean("deepseekProModel")
    public ChatModel deepseekProModel() {
        log.info("初始化 deepseek-v4-pro 模型");
        AnthropicApi api = new AnthropicApi(deepseekProUrl, deepseekProKey);
        return AnthropicChatModel.builder()
                .anthropicApi(api)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("deepseek-v4-pro")
                        .temperature(0.3)
                        .maxTokens(4096)
                        .build())
                .build();
    }

    @Bean("glm51Model")
    public ChatModel glm51Model() {
        log.info("初始化 glm-5.1 模型");
        AnthropicApi api = new AnthropicApi(glm51Url, glm51Key);
        return AnthropicChatModel.builder()
                .anthropicApi(api)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("glm-5.1")
                        .temperature(0.8)
                        .maxTokens(4096)
                        .build())
                .build();
    }

    @Bean("glm5Model")
    public ChatModel glm5Model() {
        log.info("初始化 glm-5 模型");
        AnthropicApi api = new AnthropicApi(glm5Url, glm5Key);
        return AnthropicChatModel.builder()
                .anthropicApi(api)
                .defaultOptions(AnthropicChatOptions.builder()
                        .model("glm-5")
                        .temperature(0.7)
                        .maxTokens(4096)
                        .build())
                .build();
    }
}
