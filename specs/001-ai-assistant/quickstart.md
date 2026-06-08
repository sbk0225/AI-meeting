# 快速入门验证指南：面试辅助助手后端系统

> 本文档提供端到端的验证场景，用于确认系统功能正常运行。

---

## 前置条件

- Docker Desktop 或 Docker Engine 24+
- Docker Compose V2
- Java 17+（仅本地开发运行需要）
- Maven 3.9+（仅本地构建需要）
- curl 或 Postman（接口测试）

---

## 环境启动

### 1. 启动基础设施

```bash
# 从项目根目录执行
docker compose up -d mysql mongodb redis
```

**验证**：
```bash
docker compose ps
# 应看到 mysql、mongodb、redis 均为 healthy 状态
```

### 2. 启动应用服务

```bash
# 本地开发模式
cd ai-assistant
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 或 Docker 模式（全部启动）
docker compose up -d ai-server
```

**验证**：应用启动后访问 `http://localhost:8080/actuator/health`

---

## 验证场景

### 场景1：用户注册与登录

**目的**：验证认证模块正常工作

```bash
# 注册新用户
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test123456",
    "nickname": "测试用户"
  }'

# 预期响应：code=200, data.user_id 不为空
```

```bash
# 登录获取 token
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "account": "testuser",
    "password": "Test123456"
  }'

# 预期响应：code=200, data.token 不为空
# 保存返回的 token 用于后续测试
```

---

### 场景2：AI 对话（SSE 流式）

**目的**：验证 AI 对话模块的流式输出

```bash
# 创建会话
curl -X POST http://localhost:8080/api/v1/chat/sessions \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{"title": "测试对话"}'

# 预期响应：code=200, data.session_id 不为空
# 保存 session_id
```

```bash
# 发送消息（流式输出）
curl -X POST "http://localhost:8080/api/v1/chat/sessions/{sessionId}/messages" \
  -H "Authorization: Bearer {token}" \
  -H "Accept: text/event-stream" \
  -H "Content-Type: application/json" \
  -d '{"content": "你好，请介绍一下自己"}'

# 预期响应：SSE 事件流，逐块返回 AI 回答
# 最终收到 event: done 表示完成
```

---

### 场景3：模拟面试（WebSocket）

**目的**：验证面试服务模块的双向通信

```bash
# 创建面试会话
curl -X POST http://localhost:8080/api/v1/interview/sessions \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "position": "Java后端开发",
    "difficulty": "junior",
    "type": "tech"
  }'
```

**WebSocket 测试**：
```bash
# 使用 wscat 连接 WebSocket
npm install -g wscat
wscat -c "ws://localhost:8080/ws/interview/{sessionId}?token={token}"

# 收到第一道面试题后，回复：
{"type": "answer", "question_id": "q1", "content": "Java的垃圾回收机制主要通过...", "duration_seconds": 45}

# 预期：收到评分反馈和下一题，最终收到 completed 事件
```

---

### 场景4：实时语音转写（WebSocket）

**目的**：验证语音转写功能

```bash
# 使用 wscat 连接
wscat -c "ws://localhost:8080/ws/asr?token={token}"

# 发送音频数据块（base64 编码）
{"type": "audio_chunk", "data": "<base64_audio>", "format": "mp3", "sample_rate": 16000}

# 预期：收到转写文本和最终完成通知
```

---

### 场景5：长文本语音合成（TTS）

**目的**：验证语音合成功能

```bash
curl -X POST http://localhost:8080/api/v1/media/tts \
  -H "Authorization: Bearer {token}" \
  -H "Content-Type: application/json" \
  -d '{
    "text": "这是一段需要合成语音的长文本，系统会自动分片处理并流式合成",
    "voice": "default"
  }'

# 预期响应：code=200, data.task_id 不为空
```

```bash
# 查询合成状态
curl http://localhost:8080/api/v1/media/{mediaId} \
  -H "Authorization: Bearer {token}"

# 预期：status 从 processing 变为 completed，url 字段可访问
```

---

## 验证清单

| # | 场景 | 关键验证点 | 预期结果 |
|---|------|-----------|---------|
| 1 | 注册 | 用户创建成功，密码加密存储 | `code: 200` |
| 2 | 登录 | JWT Token 签发 | `code: 200`，token 非空 |
| 3 | AI对话 | SSE 流式返回，完整回答 | 逐块收到 `event: message`，最终收到 `event: done` |
| 4 | 多轮对话 | 上下文记忆 | 后续回答能引用前文内容 |
| 5 | 模拟面试 | 题目-回答-评分循环 | 收到题目、提交回答、收到评分 |
| 6 | 面试报告 | 完整报告生成 | 包含评分、优缺点、建议 |
| 7 | 语音转写 | 实时文本输出 | 收到 `transcription` 事件 |
| 8 | 语音合成 | 音频文件生成 | `status: completed`，url 可访问 |
| 9 | 权限控制 | 未登录请求被拒 | `code: 401` |
| 10 | 错误处理 | 非法参数返回错误提示 | `code: 400`，含详细错误信息 |

---

## 注意事项

1. 所有接口均需携带 `Authorization` Header（除注册和登录）
2. SSE 流式接口需设置 `Accept: text/event-stream`
3. WebSocket 连接需在 URL 参数中传递 token
4. 首次启动需等待 Docker 服务就绪（约 30-60 秒）
5. 数据库表由 JPA/Flyway 自动创建，无需手动执行 DDL