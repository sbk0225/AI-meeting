# Docker 本地环境验证指南

## 前置条件

- Docker Desktop 已安装并运行
- 端口 3306、27017、6379、8080 未被占用

---

## 1. 启动基础设施

```bash
# 进入项目目录
cd ai-assistant

# 启动 MySQL + MongoDB + Redis
docker compose up -d mysql mongodb redis
```

**验证服务状态**：

```bash
docker compose ps
```

预期输出（三个服务均为 `healthy`）：

```
NAME                STATUS
ai-mysql            Up (healthy)
ai-mongodb          Up (healthy)
ai-redis            Up (healthy)
```

---

## 2. 构建并启动应用

```bash
# 构建应用镜像并启动所有服务
docker compose up -d --build ai-server
```

**查看启动日志**：

```bash
docker compose logs -f ai-server
```

等待看到类似输出：

```
Started AiAssistantApplication in X seconds
```

---

## 3. 验证场景

### 3.1 健康检查

```bash
curl http://localhost:8080/actuator/health
```

**预期**：
```json
{"status":"UP"}
```

---

### 3.2 用户注册

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "email": "test@example.com",
    "password": "Test123456",
    "nickname": "测试用户"
  }'
```

**预期**：
```json
{"code":200,"data":{"user_id":1,"username":"testuser","email":"test@example.com"}}
```

---

### 3.3 用户登录

```bash
# 保存返回的 token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"account":"testuser","password":"Test123456"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")

echo "Token: $TOKEN"
```

**预期**：返回 token 字符串，非空

---

### 3.4 创建对话会话

```bash
curl -X POST http://localhost:8080/api/v1/chat/sessions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title": "测试对话"}'
```

**预期**：
```json
{"code":200,"data":{"session_id":"uuid...","title":"测试对话","type":"chat"}}
```

保存 session_id：

```bash
SESSION_ID=$(curl -s -X POST http://localhost:8080/api/v1/chat/sessions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"测试对话"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['session_id'])")

echo "Session ID: $SESSION_ID"
```

---

### 3.5 AI 对话（SSE 流式）

```bash
curl -X POST "http://localhost:8080/api/v1/chat/sessions/$SESSION_ID/messages" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Accept: text/event-stream" \
  -H "Content-Type: application/json" \
  -d '{"content": "你好，请用一句话介绍自己"}'
```

**预期**：逐行返回 SSE 事件流

```
data:{"chunk":"你","index":0}
data:{"chunk":"好","index":1}
data:{"chunk":"！","index":2}
...
data:{"chunk":"。","index":N}
data:{"full_response":"完整回答...","tokens_used":100}
```

---

### 3.6 获取会话列表

```bash
curl http://localhost:8080/api/v1/chat/sessions \
  -H "Authorization: Bearer $TOKEN"
```

**预期**：返回包含刚创建会话的列表

---

### 3.7 获取智能体列表

```bash
curl http://localhost:8080/api/v1/agents \
  -H "Authorization: Bearer $TOKEN"
```

**预期**：返回默认智能体列表（面试官小助手、聊天助手）

---

### 3.8 创建面试会话

```bash
curl -X POST http://localhost:8080/api/v1/interview/sessions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "position": "Java后端开发",
    "difficulty": "junior",
    "type": "tech"
  }'
```

**预期**：
```json
{"code":200,"data":{"session_id":"...","position":"Java后端开发","status":"pending","total_questions":5}}
```

---

### 3.9 获取面试报告（需要面试完成）

```bash
# 替换为实际的 session_id
curl http://localhost:8080/api/v1/interview/reports/{sessionId} \
  -H "Authorization: Bearer $TOKEN"
```

---

### 3.10 TTS 语音合成

```bash
curl -X POST http://localhost:8080/api/v1/media/tts \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"text": "你好，欢迎使用面试辅助助手系统"}'
```

**预期**：
```json
{"code":200,"data":{"task_id":"...","status":"processing","estimated_duration":...}}
```

---

### 3.11 权限验证（未认证请求应被拒绝）

```bash
curl http://localhost:8080/api/v1/chat/sessions
```

**预期**：
```json
{"code":401,"message":"未认证"}
```

---

## 4. 停止服务

```bash
# 停止所有服务
docker compose down

# 停止并删除数据卷（谨慎操作，会清除所有数据）
docker compose down -v
```

---

## 5. 查看日志

```bash
# 查看所有服务日志
docker compose logs

# 实时查看应用日志
docker compose logs -f ai-server

# 查看数据库日志
docker compose logs mysql
```

---

## 快速验证脚本

将以下内容保存为 `verify.sh` 一键运行：

```bash
#!/bin/bash
set -e

BASE_URL="http://localhost:8080"

echo "=== 1. 健康检查 ==="
curl -s $BASE_URL/actuator/health | python3 -c "import sys,json; d=json.load(sys.stdin); print('UP' if d.get('status')=='UP' else 'DOWN')"

echo "=== 2. 注册 ==="
curl -s -X POST $BASE_URL/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"vuser","email":"v@test.com","password":"Test123456"}' | python3 -c "import sys,json; d=json.load(sys.stdin); print('OK' if d['code']==200 else 'FAIL')"

echo "=== 3. 登录 ==="
TOKEN=$(curl -s -X POST $BASE_URL/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"account":"vuser","password":"Test123456"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['token'])")
echo "Token: ${TOKEN:0:20}..."

echo "=== 4. 创建会话 ==="
SESSION_ID=$(curl -s -X POST $BASE_URL/api/v1/chat/sessions \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"验证"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['data']['session_id'])")
echo "Session: $SESSION_ID"

echo "=== 5. 发送消息 ==="
curl -s -X POST "$BASE_URL/api/v1/chat/sessions/$SESSION_ID/messages" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Accept: text/event-stream" \
  -H "Content-Type: application/json" \
  -d '{"content":"你好"}' | head -5

echo ""
echo "=== 6. 未认证测试 ==="
curl -s $BASE_URL/api/v1/chat/sessions | python3 -c "import sys,json; d=json.load(sys.stdin); print('PASS' if d['code']==401 else 'FAIL')"

echo ""
echo "=== 验证完成 ==="
```

运行方式：

```bash
chmod +x verify.sh
./verify.sh
```