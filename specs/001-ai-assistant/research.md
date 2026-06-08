# 技术调研报告：面试辅助助手后端系统

## Spring AI 与 DeepSeek / GLM 模型集成

### 决策
采用 Spring AI 的 `ChatClient` 抽象层，通过自定义 `ChatModel` 实现对接 DeepSeek 和 GLM 模型。Spring AI 的 `OpenAiChatModel` 可兼容 OpenAI API 格式的模型（如 DeepSeek），GLM 需通过 Spring AI 的模型适配机制或自定义实现。

### 理由
- Spring AI 提供了统一的 `ChatClient` 接口，便于多模型切换和 fallback
- DeepSeek 兼容 OpenAI API 格式，可直接复用 `OpenAiChatModel`
- Spring AI 的流式支持 (`StreamingChatClient`) 天然适用于 SSE 和 WebSocket 输出

### 备选方案
- 直接调用 HTTP API（缺乏统一抽象，代码耦合度高）
- LangChain4j（功能类似但社区生态不如 Spring AI 与 Spring Boot 的整合深度）

### 集成策略
1. **deepseek-v4-pro**：通过 `OpenAiChatModel` 配置（兼容 OpenAI API），用于核心推理和 Agent 决策
2. **glm-5.1**：使用 Spring AI 模型适配器或自定义 `AbstractChatModel` 实现，用于角色扮演和情感识别
3. **deepseek-v4-flash**：同 deepseek-v4-pro 配置，用于低延迟交互场景
4. **glm-5**：Spring AI 的 `ChatClient` fallback 机制，配置为默认回退模型

---

## SSE / WebSocket 流式输出方案

### 决策
- **SSE**：使用 Spring WebFlux 的 `Flux<ServerSentEvent>` 实现单向实时推送
- **WebSocket**：使用 Spring WebSocket + `WebSocketHandler` 实现双向实时通信
- **文本对话**：SSE 流式输出（`text/event-stream`），符合 Spring AI 的 `StreamingChatClient` 返回模式
- **语音/面试**：WebSocket 实现全双工通信

### 理由
- SSE 实现简单，浏览器原生支持 `EventSource` API
- WebSocket 适合双向流（如语音转写需要客户端持续上传音频流）
- Spring WebFlux 的 `Flux` 与 Spring AI 的流式响应天然契合

### 备选方案
- 纯 WebSocket（增加客户端实现复杂度，SSE 场景不需要双向通信）
- 长轮询（延迟高，资源浪费）

---

## Sa-Token 认证集成方案

### 决策
采用 Sa-Token 的 JWT 模式（Sa-Token 1.39+ 支持），通过 `StpUtil` 统一管理会话和权限。

### 理由
- Sa-Token 轻量级，API 简洁，与 Spring Boot 3 无缝集成
- 内置 JWT 支持，无需额外配置
- 支持 Redis 会话存储，适合集群部署
- 提供注解式鉴权（`@SaCheckLogin`、`@SaCheckRole`）

### WebSocket 认证方案
- 在 WebSocket 连接建立时，通过查询参数传递 token
- 实现 `HandshakeInterceptor` 在握手阶段校验 token
- SSE 连接使用标准 HTTP Header 鉴权

### 备选方案
- Spring Security + JWT（配置复杂，重量级）
- Apache Shiro（社区活跃度低于 Sa-Token）

---

## 讯飞语音 API 集成

### 决策
使用讯飞 WebAPI 3.0 协议，分别对接：
- **ASR（实时语音转写）**：通过 WebSocket 连接讯飞语音识别接口，接收识别结果
- **TTS（语音合成）**：通过 HTTP/WebSocket 将文本发送至讯飞语音合成接口，返回音频流

### 理由
- 项目要求保留原有讯飞语音集成
- 讯飞语音 API 文档完善，Java SDK 支持良好
- WebSocket 方案延迟低，适合实时场景

### 备选方案
- GLM 语音 API（需额外适配，增加开发成本）
- 阿里云/腾讯云语音服务（替换成本高，需重新适配）

### 长文本 TTS 分片策略
- 按语义断句（句号、问号、感叹号）分片
- 每片长度控制在 500 字符以内
- 分片间保持上下文连贯性
- 使用线程池并行处理分片，流式返回

---

## 数据存储方案

### MongoDB 对话数据建模
- 使用 分桶模式（Bucket Pattern），每个对话按时间窗口聚合消息
- 索引设计：`user_id + created_at` 复合索引，`session_id` 索引
- 使用 TTL 索引自动清理过期对话数据

### Redis 会话管理
- Sa-Token 默认支持 Redis 会话存储
- 缓存数据使用 `@Cacheable` 注解 + Redis Cache Manager
- 实时数据（如 WebSocket 连接状态）使用 Redis Pub/Sub 或 Redisson

### MySQL 表结构
- 使用 Flyway 进行数据库版本管理
- 表名使用复数下划线命名法（如 `users`、`system_configurations`）

---

## Docker Compose 多服务编排

### 决策
使用 Docker Compose 编排以下服务：
- `ai-server`：Spring Boot 应用容器
- `mysql`：MySQL 8.0（挂载持久化卷和初始化脚本）
- `mongodb`：MongoDB 6.0（挂载持久化卷）
- `redis`：Redis 7.0（挂载持久化卷）

### 理由
- 开发环境一致性，避免"在我机器上能跑"的问题
- CI/CD 流水线可直接复用本地 Docker Compose 配置
- 各服务独立配置资源限制和健康检查

---

## CI/CD 方案

### 决策
使用 GitHub Actions 实现 CI/CD 流水线，包含以下阶段：
1. **代码检查**：Maven 编译 + Checkstyle 静态检查
2. **单元测试**：`mvn test`，覆盖率 > 80%
3. **集成测试**：使用 Testcontainers 启动 MySQL/MongoDB/Redis 容器
4. **镜像构建**：Docker 镜像构建并推送至容器仓库
5. **部署**：支持 Docker Compose 和 Kubernetes 部署

### 备选方案
- Jenkins（维护成本高，配置复杂）
- GitLab CI（项目需要迁移代码仓库）

---

## 总结

| 技术领域 | 决策 | 优先级 |
|---------|------|--------|
| AI 模型集成 | Spring AI ChatClient + 自定义适配 | 高 |
| 流式输出 | SSE (单向) + WebSocket (双向) | 高 |
| 认证授权 | Sa-Token JWT 模式 | 高 |
| 语音服务 | 讯飞 WebAPI 3.0（保留现有集成） | 中 |
| 数据存储 | MySQL + MongoDB + Redis | 高 |
| 容器化 | Docker Compose | 中 |
| CI/CD | GitHub Actions | 中 |