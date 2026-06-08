# 数据模型设计：面试辅助助手后端系统

## 概述

本系统采用 **MySQL + MongoDB + Redis** 混合存储架构：
- **MySQL**：结构化业务数据（用户、配置、权限）
- **MongoDB**：文档型数据（对话记录、面试数据、媒体元数据）
- **Redis**：缓存、会话、实时数据

---

## MySQL 表结构

### 1. users（用户表）

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 用户ID |
| username | VARCHAR(50) | UNIQUE, NOT NULL | 用户名 |
| email | VARCHAR(100) | UNIQUE, NOT NULL | 邮箱 |
| password_hash | VARCHAR(255) | NOT NULL | 密码哈希（bcrypt） |
| nickname | VARCHAR(50) | | 昵称 |
| avatar_url | VARCHAR(255) | | 头像URL |
| phone | VARCHAR(20) | | 手机号 |
| status | TINYINT | DEFAULT 1 | 状态：0-禁用，1-启用 |
| last_login_at | DATETIME | | 最后登录时间 |
| created_at | DATETIME | NOT NULL | 创建时间 |
| updated_at | DATETIME | NOT NULL | 更新时间 |

**索引**：`idx_email` (email), `idx_username` (username), `idx_status` (status)

---

### 2. roles（角色表）
| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 角色ID |
| name | VARCHAR(50) | UNIQUE, NOT NULL | 角色名称 |
| description | VARCHAR(255) | | 角色描述 |
| created_at | DATETIME | NOT NULL | 创建时间 |
| updated_at | DATETIME | NOT NULL | 更新时间 |

---

### 3. user_roles（用户角色关联表）
| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | ID |
| user_id | BIGINT | FK → users.id | 用户ID |
| role_id | BIGINT | FK → roles.id | 角色ID |

**索引**：`idx_user_id` (user_id), `idx_role_id` (role_id), `UNIQUE idx_user_role` (user_id, role_id)

---

### 4. permissions（权限表）
| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 权限ID |
| code | VARCHAR(100) | UNIQUE, NOT NULL | 权限编码（如 `chat:read`） |
| name | VARCHAR(100) | NOT NULL | 权限名称 |
| description | VARCHAR(255) | | 权限描述 |
| created_at | DATETIME | NOT NULL | 创建时间 |

---

### 5. role_permissions（角色权限关联表）
| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | ID |
| role_id | BIGINT | FK → roles.id | 角色ID |
| permission_id | BIGINT | FK → permissions.id | 权限ID |

**索引**：`UNIQUE idx_role_perm` (role_id, permission_id)

---

### 6. system_configurations（系统配置表）
| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | ID |
| config_key | VARCHAR(100) | UNIQUE, NOT NULL | 配置键 |
| config_value | TEXT | NOT NULL | 配置值（JSON格式） |
| description | VARCHAR(255) | | 配置说明 |
| updated_by | BIGINT | FK → users.id | 更新人 |
| created_at | DATETIME | NOT NULL | 创建时间 |
| updated_at | DATETIME | NOT NULL | 更新时间 |

---

## MongoDB 集合设计

### 1. conversations（对话记录集合）

```json
{
  "_id": ObjectId,
  "session_id": String,          // 会话ID（UUID）
  "user_id": NumberLong,         // 用户ID
  "title": String,               // 会话标题
  "type": String,                // 对话类型：chat | agent | interview
  "agent_id": String,            // 智能体ID（type=agent时可选）
  "messages": [
    {
      "role": String,            // user | assistant | system
      "content": String,         // 消息内容
      "model": String,           // 使用的模型（如 deepseek-v4-pro）
      "tokens": Number,          // Token 消耗
      "metadata": {},            // 元数据（如情感分数、意图标签）
      "timestamp": ISODate       // 消息时间
    }
  ],
  "summary": String,             // 会话摘要（用于长会话压缩）
  "status": String,              // active | archived | deleted
  "total_tokens": Number,        // 总Token消耗
  "created_at": ISODate,
  "updated_at": ISODate
}
```

**索引**：
- `{ user_id: 1, created_at: -1 }` — 用户会话列表查询
- `{ session_id: 1 }` — 会话查询（唯一）
- `{ "messages.timestamp": 1 }` — 消息时间范围查询
- `{ status: 1, updated_at: 1 }` — 清理过期会话
- `{ type: 1, agent_id: 1 }` — 按类型和智能体查询

---

### 2. interviews（面试数据集合）

```json
{
  "_id": ObjectId,
  "user_id": NumberLong,         // 用户ID
  "position": String,            // 面试职位
  "difficulty": String,          // 难度：junior | mid | senior
  "type": String,                // 面试类型：tech | behavior | system_design
  "status": String,              // pending | in_progress | completed | evaluated
  "questions": [
    {
      "question_id": String,
      "content": String,         // 问题内容
      "category": String,        // 问题分类
      "user_answer": String,     // 用户回答
      "score": Number,           // 评分（0-100）
      "evaluation": String,      // 评价意见
      "duration_seconds": Number // 回答用时
    }
  ],
  "total_score": Number,         // 总分
  "report": {
    "summary": String,           // 面试总结
    "strengths": [String],       // 优点
    "weaknesses": [String],      // 不足
    "suggestions": [String],     // 改进建议
    "overall_score": Number      // 综合评分
  },
  "started_at": ISODate,
  "completed_at": ISODate,
  "created_at": ISODate
}
```

**索引**：
- `{ user_id: 1, created_at: -1 }`
- `{ status: 1 }`

---

### 3. media_files（媒体文件元数据集合）

```json
{
  "_id": ObjectId,
  "user_id": NumberLong,
  "type": String,                // audio | video | image | text
  "format": String,              // mp3 | wav | mp4 | png | txt
  "size_bytes": Number,
  "duration_seconds": Number,    // 音频/视频时长
  "url": String,                 // 文件存储路径/URL
  "status": String,              // processing | completed | failed
  "transcription": {
    "text": String,              // 转写文本
    "segments": [                // 转写分段
      {
        "start_time": Number,
        "end_time": Number,
        "text": String,
        "confidence": Number
      }
    ],
    "model": String              // 转写模型
  },
  "tts_output": {
    "text": String,              // 合成文本
    "audio_url": String,         // 合成音频URL
    "voice": String              // 音色
  },
  "metadata": {},
  "created_at": ISODate,
  "updated_at": ISODate
}
```

**索引**：
- `{ user_id: 1, type: 1 }`
- `{ status: 1 }`

---

## Redis 数据结构

### 1. 用户会话
```
Key: user_sessions:{user_id}
Value: { token, expire_at, refresh_token, ip, device_info }
TTL: 7天（可刷新）
```

### 2. Sa-Token 会话
```
Key: satoken:login:{token}
Value: { loginId, device, session }
TTL: 跟随 token 有效期
```

### 3. WebSocket 连接状态
```
Key: ws:connections:{user_id}
Value: { session_id, connected_at, endpoint }
TTL: 连接断开时删除
```

### 4. API 限流
```
Key: rate_limit:{ip}:{endpoint}
Value: { count, reset_at }
TTL: 1分钟滑动窗口
```

### 5. AI 模型调用缓存
```
Key: cache:ai:response:{model}:{prompt_hash}
Value: { response, cached_at }
TTL: 按配置（默认1小时）
```

### 6. 实时消息队列
```
Key: stream:events:{session_id}
Type: List（用作消息缓冲队列）
Consumer: WebSocket/SSE 推送服务
```

---

## 实体关系图

```
users ────< user_roles >──── roles ────< role_permissions >──── permissions
  │
  ├──< conversations (MongoDB)
  ├──< interviews (MongoDB)
  └──< media_files (MongoDB)
```

---

## 状态转换

### 对话状态
```
active ──→ archived
  │           │
  └──→ deleted
```

### 面试状态
```
pending ──→ in_progress ──→ completed ──→ evaluated
```

### 媒体文件状态
```
processing ──→ completed
     │
     └──→ failed
```

---

## 验证规则

| 字段 | 规则 |
|------|------|
| username | 3-50字符，字母开头，字母数字下划线 |
| email | 标准邮箱格式 |
| password | 8-128字符，至少包含字母和数字 |
| 对话内容 | 最大 10000 字符/条 |
| 面试评分 | 0-100 整数 |
| 文件大小 | 音频 < 50MB，其他 < 10MB |