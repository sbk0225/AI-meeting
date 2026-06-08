---

description: "面试辅助助手后端系统任务列表"

---

# Tasks: 面试辅助助手后端系统

**输入**: 设计文档来自 `/specs/001-ai-assistant/`

**前置条件**: plan.md, spec.md, research.md, data-model.md, contracts/api-contracts.md

**组织方式**: 任务按用户故事分组，支持独立实现和测试。

## 格式: `[ID] [P?] [Story] 描述`

- **[P]**: 可并行执行（不同文件，无依赖）
- **[Story]**: 所属用户故事（US1、US2、US3 等）
- 描述中包含完整的文件路径

---

## Phase 1: 搭建（共享基础设施）

**目的**: 项目初始化和基础结构搭建

- [X] T001 创建 Spring Boot 项目结构，生成 `ai-assistant/pom.xml`（添加 Spring Boot 3.4.4、Spring Web、Spring AI、Sa-Token、MySQL/MongoDB/Redis 驱动依赖）
- [X] T002 创建多环境配置文件 `ai-assistant/src/main/resources/application.yml`、`application-dev.yml`、`application-prod.yml`
- [X] T003 [P] 创建 Docker Compose 配置文件 `ai-assistant/docker-compose.yml`（mysql、mongodb、redis 服务）
- [X] T004 创建 `ai-assistant/Dockerfile` 多阶段构建配置

---

## Phase 2: 基础架构（阻塞性前置条件）

**目的**: 核心基础设施，所有用户故事的前置条件

**⚠️ 关键**: Phase 2 未完成前，任何用户故事都不能开始

- [X] T005 [P] 实现 Sa-Token 认证框架配置 `ai-assistant/src/main/java/com/aiassistant/config/SaTokenConfig.java`（JWT 模式、Redis 会话存储）
- [X] T006 [P] 实现全局异常处理和统一响应格式 `ai-assistant/src/main/java/com/aiassistant/common/`（GlobalExceptionHandler、ApiResponse、ApiCode）
- [X] T007 [P] 实现 Spring AI 配置 `ai-assistant/src/main/java/com/aiassistant/config/SpringAIConfig.java`（DeepSeek / GLM 多模型注入，ChatClient 配置）
- [X] T008 [P] 创建数据库实体基类和初始化脚本 `ai-assistant/src/main/java/com/aiassistant/common/BaseEntity.java`，`ai-assistant/src/main/resources/db/migration/`（Flyway 初始化）
- [X] T009 [P] 实现 Redis 配置和缓存管理 `ai-assistant/src/main/java/com/aiassistant/config/RedisConfig.java`
- [X] T010 实现 WebSocket 基础配置 `ai-assistant/src/main/java/com/aiassistant/config/WebSocketConfig.java`（WebSocketHandler、认证拦截器）
- [X] T011 实现跨域配置 `ai-assistant/src/main/java/com/aiassistant/config/CorsConfig.java`

**检查点**: 基础架构就绪，可以开始用户故事实现

---

## Phase 3: 用户故事 1 - AI 对话服务（优先级: P1）🎯 MVP

**目标**: 实现文本对话交互、多轮对话管理、上下文记忆功能

**独立验证**: 注册用户 → 创建会话 → 发送消息 → 收到 SSE 流式回复 → 发送第二条消息验证上下文记忆

### 实现任务

- [X] T012 [P] [US1] 创建 User 实体 `ai-assistant/src/main/java/com/aiassistant/auth/model/User.java`
- [X] T013 [P] [US1] 创建 UserRepository `ai-assistant/src/main/java/com/aiassistant/auth/repository/UserRepository.java`
- [X] T014 [P] [US1] 创建用户注册/登录服务 `ai-assistant/src/main/java/com/aiassistant/auth/service/AuthService.java`
- [X] T015 [P] [US1] 创建认证控制器 `ai-assistant/src/main/java/com/aiassistant/auth/controller/AuthController.java`
- [X] T016 [P] [US1] 实现对话 MongoDB 实体 `ai-assistant/src/main/java/com/aiassistant/chat/model/Conversation.java`
- [X] T017 [US1] 实现 AI 对话服务 `ai-assistant/src/main/java/com/aiassistant/chat/service/ChatService.java`
- [X] T018 [US1] 实现 SSE 流式控制器 `ai-assistant/src/main/java/com/aiassistant/chat/controller/ChatController.java`
- [X] T019 [US1] 实现 AI 模型路由和 fallback 策略 `ai-assistant/src/main/java/com/aiassistant/chat/service/AIModelRouter.java`
- [X] T020 [US1] 添加对话 Token 统计和日志记录

**检查点**: AI 对话功能完整可用，可独立验证

---

## Phase 4: 用户故事 2 - 智能体会话（优先级: P1）

**目标**: 实现角色扮演对话、个性化回应、情感识别功能

**独立验证**: 获取智能体列表 → 选择智能体创建会话 → 对话验证角色一致性 → 检查情感识别回传

### 实现任务

- [X] T021 [P] [US2] 创建智能体实体和相关数据库结构 `ai-assistant/src/main/java/com/aiassistant/agent/model/Agent.java`、`ai-assistant/src/main/java/com/aiassistant/agent/model/AgentCapability.java`
- [X] T022 [P] [US2] 创建 AgentRepository `ai-assistant/src/main/java/com/aiassistant/agent/repository/AgentRepository.java`
- [X] T023 [P] [US2] 实现智能体管理和查询服务 `ai-assistant/src/main/java/com/aiassistant/agent/service/AgentService.java`
- [X] T024 [US2] 实现智能体对话服务 `ai-assistant/src/main/java/com/aiassistant/agent/service/AgentChatService.java`
- [X] T025 [US2] 实现智能体控制器 `ai-assistant/src/main/java/com/aiassistant/agent/controller/AgentController.java`
- [X] T026 [US2] 集成情感分析回调到对话元数据 `ai-assistant/src/main/java/com/aiassistant/agent/service/SentimentAnalyzer.java`
- [X] T027 [US2] 添加智能体对话日志和性能监控

**检查点**: 智能体功能完整可用，可独立验证

---

## Phase 5: 用户故事 3 - 模拟面试服务（优先级: P1）

**目标**: 实现结构化面试流程、自动评分、报告生成功能

**独立验证**: 创建面试 → 连接 WebSocket → 接收题目 → 回答 → 收到评分反馈 → 面试完成 → 获取报告

### 实现任务

- [X] T028 [P] [US3] 创建面试 MongoDB 实体 `ai-assistant/src/main/java/com/aiassistant/interview/model/InterviewSession.java`、`InterviewQuestion.java`、`InterviewReport.java`
- [X] T029 [P] [US3] 实现面试服务 `ai-assistant/src/main/java/com/aiassistant/interview/service/InterviewService.java`
- [X] T030 [P] [US3] 实现 WebSocket 面试处理器 `ai-assistant/src/main/java/com/aiassistant/interview/websocket/InterviewWebSocketHandler.java`
- [X] T031 [US3] 实现面试控制器 `ai-assistant/src/main/java/com/aiassistant/interview/controller/InterviewController.java`
- [X] T032 [US3] 实现评分算法引擎 `ai-assistant/src/main/java/com/aiassistant/interview/service/ScoringEngine.java`
- [X] T033 [US3] 实现面试报告生成服务 `ai-assistant/src/main/java/com/aiassistant/interview/service/ReportGenerator.java`
- [X] T034 [US3] 添加面试过程日志和异常处理

**检查点**: 模拟面试功能完整可用，可独立验证

---

## Phase 6: 用户故事 4 - 实时语音转写（优先级: P2）

**目标**: 实现 WebSocket 实时音频流处理、语音识别集成、实时文本输出

**独立验证**: 连接 ASR WebSocket → 发送音频数据块 → 收到实时转写文本 → 收到最终识别结果

### 实现任务

- [X] T035 [P] [US4] 创建媒体文件 MongoDB 实体 `ai-assistant/src/main/java/com/aiassistant/media/model/MediaFile.java`
- [X] T036 [P] [US4] 实现讯飞 ASR 集成服务 `ai-assistant/src/main/java/com/aiassistant/media/service/XfyunASRService.java`
- [X] T037 [US4] 实现 ASR WebSocket 处理器 `ai-assistant/src/main/java/com/aiassistant/media/websocket/ASRWebSocketHandler.java`
- [X] T038 [US4] 实现音频文件存储服务 `ai-assistant/src/main/java/com/aiassistant/media/service/MediaStorageService.java`
- [X] T039 [US4] 添加语音转写日志和错误处理

**检查点**: 实时语音转写功能完整可用，可独立验证

---

## Phase 7: 用户故事 5 - 长文本语音合成（优先级: P2）

**目标**: 实现大文本分片处理、流式语音合成、音频文件管理

**独立验证**: 提交 TTS 任务 → 查询状态 → 获取合成音频文件 → 验证可播放

### 实现任务

- [X] T040 [P] [US5] 实现讯飞 TTS 集成服务 `ai-assistant/src/main/java/com/aiassistant/media/service/XfyunTTSService.java`
- [X] T041 [US5] 实现文本分片引擎 `ai-assistant/src/main/java/com/aiassistant/media/service/TextChunkingService.java`
- [X] T042 [US5] 实现 TTS 控制器 `ai-assistant/src/main/java/com/aiassistant/media/controller/MediaController.java`
- [X] T043 [US5] 实现 SSE 通知服务 `ai-assistant/src/main/java/com/aiassistant/common/sse/NotificationService.java`
- [X] T044 [US5] 添加语音合成日志和错误处理

**检查点**: 长文本语音合成功能完整可用，可独立验证

---

## Phase 8: 收尾与全局关注点

**目的**: 影响多个用户故事的改进

- [X] T045 [P] 创建 Swagger/OpenAPI 文档配置 `ai-assistant/src/main/java/com/aiassistant/config/SwaggerConfig.java`
- [X] T046 实现 API 限流中间件 `ai-assistant/src/main/java/com/aiassistant/config/RateLimitInterceptor.java`
- [X] T047 实现操作日志切面 `ai-assistant/src/main/java/com/aiassistant/common/aspect/OperationLogAspect.java`
- [X] T048 运行 quickstart.md 验证场景（需本地 Docker 环境）
- [X] T049 代码清理和全局安全检查
- [X] T050 编写项目 README.md 和部署指南

---

## 依赖关系与执行顺序

### Phase 依赖

- **Phase 1（搭建）**: 无依赖，可立即开始
- **Phase 2（基础架构）**: 依赖 Phase 1 完成 — **阻塞所有用户故事**
- **Phase 3~7（用户故事）**: 均依赖 Phase 2 完成
  - 用户故事可按优先级顺序逐一执行（P1 → P2）
  - 其中 US1、US2、US3 为 P1 优先级，US4、US5 为 P2 优先级
- **Phase 8（收尾）**: 依赖所有用户故事完成后执行

### 用户故事依赖关系

- **US1（AI对话）**: Phase 2 完成后可立即开始，无其他故事依赖
- **US2（智能体）**: 依赖 Phase 2，可与 US1 并行 — 需复用对话基础设施但对话内容解耦
- **US3（面试）**: 依赖 Phase 2，可与 US1/US2 并行 — 独立 WebSocket 端点和数据模型
- **US4（语音转写）**: 依赖 Phase 2 中的 WebSocket 基础配置，独立数据流
- **US5（语音合成）**: 依赖 Phase 2，独立于其他故事

### 各用户故事内部顺序

- 模型/实体 → 仓储层 → 服务层 → 控制器/端点 → 集成验证
- 故事完成后再进入下一优先级

### 并行机会

- Phase 1 中 T003、T004 可并行
- Phase 2 中 T005~T009 均可并行（不同配置类，无依赖）
- Phase 2 完成后，US1、US2、US3 可完全并行开发（不同模块，独立文件路径）
- 同一故事内标记 [P] 的任务可并行（如模型类创建）

---

## 并行示例：各用户故事

```bash
# US1: AI对话服务 — 并行任务
T012: "创建 User 实体在 auth/model/User.java"
T013: "创建 UserRepository 在 auth/repository/UserRepository.java"
T014: "创建 AuthService 在 auth/service/AuthService.java"
# (T016+T018 有顺序依赖，T017 依赖 T016)

# US2: 智能体 — 并行任务
T021: "创建 Agent 实体在 agent/model/Agent.java"
T022: "创建 AgentRepository 在 agent/repository/AgentRepository.java"

# US3: 面试 — 并行任务
T028: "创建 InterviewSession 实体在 interview/model/InterviewSession.java"
T029: "创建 InterviewService 在 interview/service/InterviewService.java"
T030: "实现 WebSocket 面试处理器在 interview/websocket/InterviewWebSocketHandler.java"
```

---

## 实施策略

### MVP 首批（US1 + US2 + US3，P1 优先级）

1. 完成 Phase 1: 项目搭建
2. 完成 Phase 2: 基础架构（**关键** — 阻塞所有故事）
3. 完成 Phase 3: AI 对话服务（US1）
4. **暂停并验证**: 独立测试 US1
5. 完成 Phase 4: 智能体会话（US2）
6. **暂停并验证**: 独立测试 US2
7. 完成 Phase 5: 模拟面试（US3）
8. **暂停并验证**: 独立测试 US3
9. MVP 完成，可部署演示

### 增量交付

1. 完成 Phase 1 + 2 → 基础架构就绪
2. 添加 Phase 3（US1: AI对话）→ 验证 → MVP 可演示
3. 添加 Phase 4（US2: 智能体）→ 验证 → 增量部署
4. 添加 Phase 5（US3: 面试）→ 验证 → 增量部署
5. 添加 Phase 6（US4: 语音转写）→ 验证 → 增量部署
6. 添加 Phase 7（US5: 语音合成）→ 验证 → 增量部署
7. Phase 8（收尾）→ 完整发布

### 并行团队策略

多开发人员协作：

1. 团队共同完成 Phase 1 + 2
2. Phase 2 完成后：
   - 开发者 A: US1（AI对话）
   - 开发者 B: US2（智能体）
   - 开发者 C: US3（面试）
3. US4 和 US5 可在 P1 完成后由任开发者承接
4. 各故事独立集成，互不阻塞

---

## 说明

- [P] 标记 = 不同文件，无依赖，可并行
- [Story] 标记将任务映射到特定用户故事，便于追踪
- 每个用户故事均可独立完成和验证
- 在每个检查点暂停验证故事独立性
- 避免：模糊任务描述、同文件冲突、跨故事依赖破坏独立性
- 建议在每个任务或逻辑组完成后提交代码