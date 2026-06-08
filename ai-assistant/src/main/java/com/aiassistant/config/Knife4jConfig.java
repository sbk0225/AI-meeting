package com.aiassistant.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!prod")
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("面试辅助助手后端 API")
                        .version("1.0.0")
                        .description("面试辅助助手后端系统接口文档 — 支持 AI 对话、智能体、模拟面试、语音转写、语音合成")
                        .contact(new Contact().name("AI Assistant Team"))
                        .license(new License().name("Apache 2.0")));
    }
}
