# 实现计划：面试辅助助手后端系统

**分支**: `001-ai-assistant` | **日期**: 2026-06-05 | **规范**: [spec.md](spec.md)

**输入**: 功能规范来自 `/specs/001-ai-assistant/spec.md`

## 摘要

构建一个基于 Spring Boot 3 + Java 17 的面试辅助助手后端系统，支持 AI 对话、智能体会话、模拟面试、实时语音转写和长文本语音合成五大核心功能模块。系统采用模块化单体架构，集成多种 AI 模型（DeepSeek、GLM、讯飞语音），使用 MySQL + MongoDB + Redis 作为数据存储。

## 技术上下文

**语言/版本**: Java 17（已确认）

**主要依赖**:
- Spring Boot 3.4.4（Web / WebFlux / WebSocket）
- Spring AI（最新稳定版）
- Sa-Token（认证授权）
- Maven（构建工具）

**存储**:
- MySQL 8.0：用户数据、配置信息、权限管理
- MongoDB 6.0：对话记录、面试数据、媒体文件元数据
- Redis 7.0：缓存、会话管理、实时数据

**测试**: Spring Boot Test + Mockito + Testcontainers（集成测试）

**目标平台**: Linux 服务器（Docker 容器化部署）

**项目类型**: Web 服务（REST API + SSE + WebSocket）

**性能目标**:
- 对话响应时间 < 2秒
- 并发用户支持 > 1000
- 99.9% 可用性

**约束**:
- 必须使用 Java 17，Spring Boot 3.x
- 支持 Docker Compose 和 Kubernetes 部署
- 符合 GDPR 数据保护要求
- 敏感数据加密存储
- 单元测试覆盖率 > 80%

**规模/范围**: 企业级 AI 后端服务，5 大核心模块，预计 50+ API 端点

## 宪法检查

*门控：必须在 Phase 0 研究前通过。Phase 1 设计后重新检查。*

宪法文件为模板占位符形式，未定义具体门控规则。跳过此门控。

## 项目结构

### 文档（此功能）

```text
specs/001-ai-assistant/
├── plan.md              # 本文档（/speckit-plan 命令输出）
├── research.md          # Phase 0 输出（/speckit-plan 命令）
├── data-model.md        # Phase 1 输出（/speckit-plan 命令）
├── quickstart.md        # Phase 1 输出（/speckit-plan 命令）
├── contracts/           # Phase 1 输出（/speckit-plan 命令）
└── tasks.md             # Phase 2 输出（/speckit-tasks 命令）
```

### 源代码（仓库根目录）

```text
# Spring Boot 后端项目结构
ai-assistant/
├── src/main/java/com/aiassistant/
│   ├── common/                 # 公共模块（异常、工具类、常量）
│   ├── config/                 # 配置类（Spring Security、WebSocket、Redis等）
│   ├── auth/                   # 用户认证模块
│   │   ├── controller/
│   │   ├── service/
│   │   ├── model/
│   │   └── repository/
│   ├── chat/                   # AI 对话模块
│   │   ├── controller/
│   │   ├── service/
│   │   ├── model/
│   │   └── repository/
│   ├── agent/                  # 智能体模块
│   │   ├── controller/
│   │   ├── service/
│   │   ├── model/
│   │   └── repository/
│   ├── interview/              # 面试服务模块
│   │   ├── controller/
│   │   ├── service/
│   │   ├── model/
│   │   └── repository/
│   └── media/                  # 媒体服务模块
│       ├── controller/
│       ├── service/
│       ├── model/
│       └── repository/
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   └── application-prod.yml
├── src/test/java/com/aiassistant/
├── pom.xml
├── Dockerfile
└── docker-compose.yml
```

**结构决策**: 采用标准 Spring Boot 分层架构（Controller → Service → Repository），按业务模块（auth/chat/agent/interview/media）垂直切分，模块间通过接口通信，保持低耦合。

## 复杂度追踪

> **仅当宪法检查有违规必须说明时填写**

无 — 宪法检查未定义违规规则。

## Phase 0：研究与调研

1. **Spring AI 集成调研**
   - Spring AI 与 DeepSeek / GLM 模型集成方式
   - SSE / WebSocket 流式输出方案
   - 多模型路由与 fallback 策略
2. **Sa-Token 认证集成**
   - JWT 令牌管理最佳实践
   - 权限控制模型
3. **讯飞语音 API 集成**
   - WebSocket 实时音频流处理方案
   - 长文本 TTS 分片策略
4. **数据存储方案**
   - MongoDB 对话数据建模
   - Redis 会话管理方案

## Phase 1：设计与契约

1. **数据模型设计** → `data-model.md`
2. **接口契约定义** → `/contracts/`
3. **快速入门验证指南** → `quickstart.md`
4. **更新代理上下文**

## Phase 2：任务生成

由 `/speckit-tasks` 命令生成 `tasks.md`