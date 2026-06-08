# 面试辅助助手后端系统

基于 Spring Boot 3 + Java 17 的企业级 AI 后端服务，集成 DeepSeek / GLM 大模型和讯飞语音能力。

## 技术栈

| 类别 | 技术 |
|------|------|
| 语言 | Java 17 |
| 框架 | Spring Boot 3.4.4, Spring AI |
| 认证 | Sa-Token (JWT) |
| 数据库 | MySQL 8.0, MongoDB 6.0, Redis 7.0 |
| 构建 | Maven |
| 部署 | Docker Compose, Kubernetes |
| 文档 | SpringDoc OpenAPI (Swagger) |

## 核心功能

- **AI 对话** — SSE 流式对话，多轮上下文管理，多模型路由
- **智能体** — 角色扮演，个性化回应，情感识别
- **模拟面试** — WebSocket 实时面试，自动评分，报告生成
- **语音转写** — 实时音频流转写（讯飞 ASR）
- **语音合成** — 长文本 TTS 分片合成（讯飞 TTS）

## 快速开始

### 前置条件

- Docker & Docker Compose
- Java 17+（本地开发）
- Maven 3.9+（本地构建）

### 启动

```bash
# 1. 启动基础设施
docker compose -f ai-assistant/docker-compose.yml up -d mysql mongodb redis

# 2. 启动应用
cd ai-assistant
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### 环境变量

| 变量 | 说明 | 必填 |
|------|------|------|
| `AI_API_KEY` | DeepSeek 默认 API Key | 是 |
| `DEEPSEEK_PRO_KEY` | DeepSeek Pro API Key | 否 |
| `GLM_51_KEY` | GLM-5.1 API Key | 否 |
| `XF_ASR_APP_ID` | 讯飞语音识别 AppID | 否 |
| `XF_TTS_APP_ID` | 讯飞语音合成 AppID | 否 |

### 验证

```bash
# 健康检查
curl http://localhost:8080/actuator/health

# 注册
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"test","email":"test@test.com","password":"Test123456"}'

# 登录
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"account":"test","password":"Test123456"}'
```

## API 文档

启动应用后访问：`http://localhost:8080/swagger-ui.html`

## 项目结构

```
ai-assistant/
├── src/main/java/com/aiassistant/
│   ├── common/           # 公共模块（异常、工具类、切面）
│   ├── config/           # 配置类（认证、Redis、WebSocket 等）
│   ├── auth/             # 用户认证模块
│   ├── chat/             # AI 对话模块
│   ├── agent/            # 智能体模块
│   ├── interview/        # 面试服务模块
│   └── media/            # 媒体服务模块
├── src/main/resources/
│   ├── application.yml   # 主配置
│   ├── application-dev.yml
│   └── application-prod.yml
├── pom.xml
├── Dockerfile
└── docker-compose.yml
```

## 部署

### Docker Compose

```bash
docker compose -f ai-assistant/docker-compose.yml up -d --build
```

### Kubernetes

```bash
kubectl apply -f k8s/
```

## 许可证

Apache License 2.0