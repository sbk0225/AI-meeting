# Spec: 面试辅助助手后端系统

## 基本信息
- **项目名称**: 面试辅助助手后端
- **技术栈**: Spring Boot 3 + Java 17 + Spring AI + MySQL + MongoDB + Redis
- **架构风格**: 模块化单体架构
- **通信协议**: HTTP/SSE/WebSocket
- **目标**: 实现基础 AI 功能，确保工程规范性和开箱即用性

## 项目目标
构建一个可扩展的面试辅助助手后端系统，支持多种 AI 交互场景，提供高性能、高可用的服务，满足企业级应用需求。

## 功能范围

### 核心功能模块
1. **AI 对话服务**
   - 文本对话交互
   - 多轮对话管理
   - 上下文记忆
2. **智能体会话**
   - 角色扮演对话
   - 个性化回应
   - 情感识别
3. **模拟面试服务**
   - 结构化面试流程
   - 自动评分系统
   - 面试报告生成
4. **实时语音转写**
   - WebSocket 实时音频流处理
   - 语音识别集成
   - 实时文本输出
5. **长文本语音合成**
   - 大文本分片处理
   - 流式语音合成
   - 音频文件管理

## 技术栈详细说明

### 后端框架
- Java 17 + Spring Boot 3.4.4：负责搭建后端应用框架
- Spring Web / WebFlux / WebSocket：负责普通接口、流式输出和实时通信
- Spring AI + OpenAI / DeepSeek + 讯飞星辰工作流：负责真正的AI生成与工作流编排能力
- Sa-Token：负责认证与权限控制

### 数据存储
- MySQL 8.0：用户数据、配置信息
- MongoDB 6.0：对话记录、面试数据
- Redis 7.0：缓存、会话管理、实时数据

### AI 服务集成
- **核心LLM模型**：deepseek-v4-pro（逻辑推理、复杂对话、Agent决策）
- **多模态模型**：glm-5.1（角色扮演、情感识别、多模态交互）
- **轻量级模型**：deepseek-v4-flash（实时交互、低延迟场景）
- **基础对话模型**：glm-5（简单对话、fallback保障）
- **语音服务**：讯飞语音（ASR/TTS，保留原有集成，若需替换需额外适配glm语音API）
- **Agent编排**：自研 Agent Flow（基于deepseek-v4-pro作为核心决策引擎）

### 基础设施
- Docker Compose：本地开发环境
- GitHub Actions：CI/CD
- Maven：构建工具

## 架构设计

### 整体架构
```
[接入层] → [后端服务层] → [AI 能力编排] → [运行时治理] → [数据层]
```

### 模块划分
1. **用户认证模块**
   - JWT 令牌管理
   - 权限控制
   - 用户管理
2. **AI 对话模块**
   - 对话管理服务
   - 上下文处理
   - 响应生成
3. **智能体模块**
   - Agent 编排引擎
   - 业务逻辑处理
   - 响应解析
4. **面试服务模块**
   - 面试流程控制
   - 评分算法
   - 报告生成
5. **媒体服务模块**
   - 语音转写处理
   - 语音合成
   - 文件存储

### 通信协议
- HTTP REST API：标准接口
- SSE：实时数据推送
- WebSocket：双向实时通信

## 数据库设计

### MySQL 表结构
- `users`：用户信息
- `configurations`：系统配置
- `permissions`：权限配置

### MongoDB 集合
- `conversations`：对话记录
- `interviews`：面试数据
- `media_files`：媒体文件元数据

### Redis 使用
- `user_sessions`：用户会话
- `cache_data`：缓存数据
- `realtime_data`：实时数据

## 接口设计

### REST API 端点
```
POST /api/v1/chat          - 文本对话
POST /api/v1/interview     - 开始面试
GET  /api/v1/media/{id}    - 获取媒体文件
```

### WebSocket 端点
```
/ws/chat          - 实时对话
/ws/interview     - 面试实时通信
```

### SSE 端点
```
/sse/notifications   - 实时通知
```

## 验收标准

1. **功能完整性**
   - 所有核心功能模块可用
   - 错误处理机制完善
   - 日志记录完整

2. **性能要求**
   - 对话响应时间 < 2秒
   - 并发用户支持 > 1000
   - 99.9% 可用性

3. **安全性**
   - JWT 认证安全
   - 敏感数据加密
   - 防止常见 Web 攻击

4. **可维护性**
   - 代码规范符合 Spring Boot 标准
   - 配置管理清晰
   - 单元测试覆盖率 > 80%

## 约束条件

1. **技术约束**
   - 必须使用 Java 17
   - Spring Boot 3.x
   - Spring AI 最新稳定版

2. **部署约束**
   - 支持容器化部署
   - 可通过 Docker Compose 本地运行
   - 支持 Kubernetes 部署

3. **扩展性约束**
   - 模块化设计，便于功能扩展
   - 支持多种 AI 服务提供商
   - 可插拔的媒体处理服务

4. **合规性约束**
   - 符合 GDPR 数据保护要求
   - 敏感数据加密存储
   - 操作日志可审计

## 交付物
1. 完整的 Spring Boot 项目代码
2. 数据库初始化脚本
3. Docker Compose 配置文件
4. API 文档（Swagger/OpenAPI）
5. 部署指南
6. 测试用例

