# 接口契约：面试辅助助手后端系统

> 本文档定义了系统对外暴露的接口规范。所有接口遵循 RESTful 设计原则。

---

## 通用约定

### 基础路径
```
/api/v1
```

### 请求格式
- `Content-Type: application/json`（标准请求）
- `Content-Type: multipart/form-data`（文件上传）

### 响应格式
```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1680000000000,
  "request_id": "uuid"
}
```

### 错误响应
```json
{
  "code": 4001,
  "message": "参数错误",
  "detail": "邮箱格式不正确",
  "timestamp": 1680000000000,
  "request_id": "uuid"
}
```

### 认证方式
- Header: `Authorization: Bearer {token}`
- WebSocket: 连接参数 `?token={token}`

### 通用状态码
| 状态码 | 含义 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 401 | 未认证 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 429 | 请求过频 |
| 500 | 服务器内部错误 |

---

## 1. 认证模块接口

### 1.1 用户注册
```
POST /api/v1/auth/register
Content-Type: application/json

Request:
{
  "username": "string (3-50)",
  "email": "string (email格式)",
  "password": "string (8-128, 含字母和数字)",
  "nickname": "string (可选)"
}

Response 200:
{
  "code": 200,
  "data": {
    "user_id": 1,
    "username": "testuser",
    "email": "test@example.com"
  }
}
```

### 1.2 用户登录
```
POST /api/v1/auth/login

Request:
{
  "account": "string (用户名或邮箱)",
  "password": "string"
}

Response 200:
{
  "code": 200,
  "data": {
    "token": "string",
    "expires_in": 604800,
    "user": {
      "id": 1,
      "username": "testuser",
      "nickname": "测试用户",
      "avatar_url": null
    }
  }
}
```

### 1.3 刷新 Token
```
POST /api/v1/auth/refresh

Headers:
  Authorization: Bearer {current_token}

Response 200:
{
  "code": 200,
  "data": {
    "token": "new_token",
    "expires_in": 604800
  }
}
```

### 1.4 退出登录
```
POST /api/v1/auth/logout
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "message": "已退出登录"
}
```

---

## 2. AI 对话接口

### 2.1 创建会话
```
POST /api/v1/chat/sessions
Authorization: Bearer {token}

Request:
{
  "title": "string (可选)",
  "type": "string (chat | agent)",
  "agent_id": "string (type=agent时必填)"
}

Response 200:
{
  "code": 200,
  "data": {
    "session_id": "uuid",
    "title": "新会话",
    "type": "chat"
  }
}
```

### 2.2 发送消息（SSE 流式）
```
POST /api/v1/chat/sessions/{sessionId}/messages
Authorization: Bearer {token}
Accept: text/event-stream

Request:
{
  "content": "string (消息内容)",
  "model": "string (可选，默认 deepseek-v4-flash)"
}

Response: SSE Stream
event: message
data: {"chunk": "部", "index": 0}

event: message
data: {"chunk": "分", "index": 1}

event: done
data: {"full_response": "完整回答", "tokens_used": 150}

event: error
data: {"code": 5001, "message": "模型调用失败"}
```

### 2.3 获取会话列表
```
GET /api/v1/chat/sessions?page=1&size=20
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "data": {
    "total": 100,
    "page": 1,
    "size": 20,
    "items": [
      {
        "session_id": "uuid",
        "title": "会话标题",
        "type": "chat",
        "message_count": 10,
        "last_message": "最近消息摘要",
        "updated_at": "2026-06-05T10:00:00Z"
      }
    ]
  }
}
```

### 2.4 获取会话详情
```
GET /api/v1/chat/sessions/{sessionId}
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "data": {
    "session_id": "uuid",
    "title": "会话标题",
    "type": "chat",
    "messages": [
      {
        "role": "user",
        "content": "你好",
        "timestamp": "2026-06-05T10:00:00Z"
      },
      {
        "role": "assistant",
        "content": "你好！有什么可以帮助你的？",
        "model": "deepseek-v4-flash",
        "tokens": 50,
        "timestamp": "2026-06-05T10:00:05Z"
      }
    ]
  }
}
```

### 2.5 删除会话
```
DELETE /api/v1/chat/sessions/{sessionId}
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "message": "会话已删除"
}
```

---

## 3. 智能体接口

### 3.1 获取智能体列表
```
GET /api/v1/agents?category=string(可选)
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "data": {
    "items": [
      {
        "agent_id": "uuid",
        "name": "面试官小助手",
        "description": "模拟技术面试场景",
        "avatar_url": "https://...",
        "category": "interview",
        "personality": "专业严谨",
        "capabilities": ["interview", "evaluation"],
        "model": "glm-5.1"
      }
    ]
  }
}
```

---

## 4. 面试服务接口

### 4.1 创建面试
```
POST /api/v1/interview/sessions
Authorization: Bearer {token}

Request:
{
  "position": "string (面试职位)",
  "difficulty": "string (junior|mid|senior)",
  "type": "string (tech|behavior|system_design)"
}

Response 200:
{
  "code": 200,
  "data": {
    "session_id": "uuid",
    "position": "Java后端开发",
    "status": "pending",
    "total_questions": 5
  }
}
```

### 4.2 开始面试（WebSocket）
```
WebSocket: /ws/interview/{sessionId}?token={token}

双向通信格式（JSON）:

Client → Server:
{
  "type": "answer",
  "question_id": "q1",
  "content": "用户回答内容",
  "duration_seconds": 120
}

Server → Client:
{
  "type": "question",
  "question_id": "q1",
  "content": "面试问题",
  "category": "Java基础"
}

Server → Client:
{
  "type": "evaluation",
  "question_id": "q1",
  "score": 85,
  "evaluation": "回答较好，建议补充...",
  "next_question": {
    "question_id": "q2",
    "content": "下一题..."
  }
}

Server → Client:
{
  "type": "completed",
  "summary": "面试完成",
  "report_id": "uuid"
}
```

### 4.3 获取面试报告
```
GET /api/v1/interview/reports/{sessionId}
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "data": {
    "session_id": "uuid",
    "position": "Java后端开发",
    "total_score": 82,
    "questions": [...],
    "report": {
      "summary": "面试总结",
      "strengths": ["优势1", "优势2"],
      "weaknesses": ["不足1"],
      "suggestions": ["建议1", "建议2"]
    }
  }
}
```

---

## 5. 媒体服务接口

### 5.1 上传音频（实时转写 - WebSocket）
```
WebSocket: /ws/asr?token={token}

Client → Server (二进制音频帧):
{
  "type": "audio_chunk",
  "data": "<base64_encoded_audio>",
  "format": "mp3",
  "sample_rate": 16000
}

Server → Client:
{
  "type": "transcription",
  "text": "识别文本",
  "is_final": false,
  "segments": [{"start_time": 0.5, "end_time": 1.2, "text": "识别文本"}]
}

Server → Client (最终结果):
{
  "type": "transcription_complete",
  "full_text": "完整识别文本",
  "segments": [...]
}
```

### 5.2 文本转语音（TTS）
```
POST /api/v1/media/tts
Authorization: Bearer {token}

Request:
{
  "text": "string (要合成的文本)",
  "voice": "string (可选，默认标准音色)",
  "speed": "float (可选，0.5-2.0)"
}

Response 200:
{
  "code": 200,
  "data": {
    "task_id": "uuid",
    "status": "processing",
    "estimated_duration": 5
  }
}
```

### 5.3 获取媒体文件
```
GET /api/v1/media/{mediaId}
Authorization: Bearer {token}

Response 200:
{
  "code": 200,
  "data": {
    "media_id": "uuid",
    "type": "audio",
    "url": "https://cdn.example.com/audio/xxx.mp3",
    "duration_seconds": 120,
    "status": "completed",
    "created_at": "2026-06-05T10:00:00Z"
  }
}
```

---

## 6. SSE 通知接口

### 6.1 连接通知流
```
GET /sse/notifications
Authorization: Bearer {token}
Accept: text/event-stream

Response: SSE Stream

event: notification
data: {"type": "tts_complete", "task_id": "uuid", "message": "语音合成完成"}

event: notification
data: {"type": "interview_score", "session_id": "uuid", "score": 85}

event: heartbeat
data: {"time": "2026-06-05T10:00:00Z"}
```

---

## WebSocket 端点汇总

| 端点 | 协议 | 用途 |
|------|------|------|
| `/ws/chat/{sessionId}` | WebSocket | 实时对话（已预留，当前使用SSE） |
| `/ws/interview/{sessionId}` | WebSocket | 面试实时通信 |
| `/ws/asr` | WebSocket | 实时语音转写 |

## SSE 端点汇总

| 端点 | 用途 |
|------|------|
| `/sse/notifications` | 实时通知推送 |
| `/api/v1/chat/sessions/{sessionId}/messages` | AI对话流式输出 |