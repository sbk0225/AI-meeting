# 项目优化修改清单

> 生成时间: 2026-06-09
> 状态标记: ✅ 已完成 | 🔧 进行中 | ❌ 未开始

---

## P0 - 必须立即修复

### 1. ✅ 创建根目录 `.gitignore` 保护 `.env`
- **问题**: 项目根目录无 `.gitignore`，`.env` 含真实百度千帆 API Key，`git add -A` 会意外提交
- **已做**: 创建 `D:\SSM\repository\AI-meeting\.gitignore`，添加 `.env`、IDE、OS 等忽略规则

### 2. ✅ 清理 Spring AI 死代码
- **问题**: 项目有两套 AI 调用路径，Spring AI（`SpringAIConfig` + `AIModelRouter`）完全未被使用，所有业务走 `QianfanCodingService`
- **已做**:
  - 删除 `SpringAIConfig.java`、`AIModelRouter.java`
  - 从 `pom.xml` 移除 `spring-ai-anthropic-spring-boot-starter`、`spring-ai-bom`、`spring-milestones` 仓库
  - 从 `application.yml` 移除 `spring.ai.openai` 配置块和 `OpenAiAutoConfiguration` 排除项

### 3. ✅ 添加 `QianfanCodingService` API Key 启动校验
- **问题**: `@Value("${AI_API_KEY:}")` 默认为空，环境变量未设置时所有 AI 调用静默 401，无启动期报错
- **已做**: 在 `QianfanCodingService.java` 添加 `@PostConstruct validateApiKey()`，缺失时抛 `IllegalStateException` 阻止启动

### 4. ✅ 修复前端 `v-html` XSS 风险
- **问题**: `InterviewView.vue` 用正则替换 `#` 标记后直接 `v-html` 渲染，无 HTML 消毒
- **已做**:
  - 安装 `marked` + `dompurify`
  - `renderedPlan` 改用 `marked()` + `DOMPurify.sanitize()`

---

## P1 - 高优先级

### 5. ✅ JWT 存储安全 — 改为 httpOnly Cookie
- **问题**: JWT 存 localStorage，XSS 可窃取
- **已做**:
  - 删除 `SaTokenConfigure.java`（`StpLogicJwtForStateless`）
  - 从 `pom.xml` 移除 `sa-token-jwt` 依赖
  - `application.yml` Sa-Token 配置改为 Cookie 模式（`is-read-cookie: true`, `cookie-http-only: true`, `cookie-same-site: lax`）
  - `AuthService.login()` 不再返回 token 值
  - 新增 `/api/v1/auth/me` 端点
  - 前端 `auth.js` 移除 localStorage，改用 `sessionStorage` + `checkAuth()`
  - `api.js` 移除 Authorization header 拦截器，改为 `withCredentials: true`
  - `chat.js` SSE fetch 改为 `credentials: 'include'`
  - 路由守卫改用 `authStore.checkAuth()` 替代 `localStorage.getItem('token')`

### 6. ✅ 凭据外部化 + 创建 `.env.example`
- **问题**: `application.yml` 和 `docker-compose.yml` 硬编码 MySQL 密码 `root/root`
- **已做**:
  - `application.yml` 改为 `${MYSQL_USERNAME:root}` / `${MYSQL_PASSWORD:root}`
  - `docker-compose.yml` MySQL 密码改为 `${MYSQL_ROOT_PASSWORD:-root}`
  - `ai-server` 环境变量添加 `MYSQL_USERNAME`、`MYSQL_PASSWORD`，profile 改为 `docker`
  - 创建 `.env.example` 模板

### 7. ✅ 修复 `ddl-auto: update` 与 Flyway 冲突
- **问题**: `application-dev.yml` 设 `ddl-auto: update`，与 Flyway 迁移管理冲突
- **已做**: 改为 `ddl-auto: validate`

### 8. ✅ 修复 `ChatService` 线程安全问题
- **问题**: `Conversation` 缺 `@Version`，并发写入覆盖；用户消息在 AI 调用前加入内存列表，失败后 `remove()` 有竞态
- **已做**:
  - `Conversation.java` 添加 `@Version` 字段
  - `sendMessage()` 先持久化用户消息，AI 成功后重新查询再添加 assistant 消息
  - 移除 `remove(userMsg)` 的竞态清理逻辑

### 9. ✅ 添加前端 SSE 流取消与清理机制
- **问题**: `chat.js` SSE 流无 `AbortController`，组件卸载不清理
- **已做**:
  - `chat.js` store 添加 `activeAbortController`，`sendMessageStream` 支持 `signal` 参数
  - 暴露 `cancelStream()` 方法
  - `ChatView.vue` 添加 `onUnmounted(() => store.cancelStream())`

---

## P2 - 中优先级

### 10. ✅ 拆分 `InterviewView` 上帝组件
- **问题**: 单文件 ~1280 行，承担 5 个步骤 + ECharts + 所有逻辑
- **已做**:
  - 创建 `steps/ResumeUploadStep.vue`
  - 创建 `steps/ResumeConfirmStep.vue`
  - 创建 `steps/PositionSelectStep.vue`
  - 创建 `steps/InterviewChatStep.vue`
  - 创建 `steps/InterviewReportStep.vue`（含 marked + DOMPurify + ECharts）
  - `InterviewView.vue` 重写为 ~200 行的协调组件

### 11. ✅ 提取前后端重复代码
- **问题**: 输入框 CSS（~60行）、发送图标 SVG、消息气泡 CSS 在 ChatView 和 InterviewView 重复
- **已做**:
  - 创建 `components/ChatInput.vue` 共享组件
  - `ChatView.vue` 和 `InterviewView.vue` 均改用 `<ChatInput>`

### 12. ✅ 修复前端双 HTTP 客户端策略
- **问题**: `chat.js` SSE 用原生 `fetch` 绕过 Axios 拦截器，401 等错误不一致
- **已做**:
  - `api.js` 移除 Authorization header 拦截器，改用 `withCredentials: true`（配合 httpOnly Cookie）
  - `chat.js` fetch 改为 `credentials: 'include'`
  - 401 处理统一在 `api.js` 响应拦截器中

### 13. ✅ 简化 `InterviewService.createSession` 职责
- **问题**: `createSession` 混入了简历解析、题库查询、AI 选题、会话构建、持久化
- **已做**: 简历未解析时直接抛异常（`"简历尚未解析，请先解析简历"`），不再内部调用 `resumeService.parseWithAI()`，移除 `ResumeService` 依赖

### 14. 🔧 修复 `ChatService` Flux 返回类型
- **问题**: `sendMessage()` 返回 `Flux<String>` 暗示流式，但实际阻塞返回一次
- **已做（部分）**:
  - `ChatService` 改为 `Mono<String>` + `Mono.fromCallable()`
  - `ChatController` 改为 `Mono<String>`
- **待验证**: 编译是否通过，前端 SSE 解析是否兼容 Mono 响应

---

## P3 - 低优先级 / 改进

### 15. ❌ 删除死代码和配置
- **问题**: `WebSocketConfig.java` 空类、`HomeView.vue` 无路由引用、`spring-boot-starter-websocket` 未使用
- **待做**:
  - 删除 `WebSocketConfig.java`
  - 从 `pom.xml` 移除 `spring-boot-starter-websocket`
  - 删除 `HomeView.vue`
  - 清理 `application.yml` 中 `sa-token` 残留的 `jwt-secret-key`（已在 Cookie 模式下去掉）

### 16. ❌ Docker 配置优化
- **待做**:
  - 添加 `.dockerignore`（后端和前端均缺失）
  - 优化前端 Dockerfile 层级（`COPY . .` 应在 `npm ci` 之后）
  - 添加 `restart: unless-stopped`
  - 添加后端/前端 health check
  - 添加资源限制

### 17. ❌ 前端 UX 改进
- **待做**:
  - 消息时间戳显示
  - "回到底部"按钮
  - 简历上传文件名/大小反馈
  - ECharts resize 监听
  - 响应式/移动端适配
  - 无障碍属性（`aria-label`、`role`）

### 18. ❌ 修复其他后端小问题
- **待做**:
  - `AgentService.initDefaultAgents()` 异常处理误导 → 改为先查 `count()` 或匹配特定异常
  - `SentimentAnalyzer` 标记为原型 → 添加 `// TODO: 替换为 GLM 模型` 注释或 `@Deprecated`
  - `estimateTokens()` 对中文不准确 → 改为 `text.length() / 2` 或引入 tiktoken
  - `InterviewService.saveWithOptimisticLock()` 映射 409 而非 400

---

## 变更文件汇总

| 文件 | 操作 |
|------|------|
| `.gitignore` (根) | 新建 |
| `.env.example` | 新建 |
| `ai-assistant/pom.xml` | 移除 Spring AI、sa-token-jwt、spring-boot-starter-websocket |
| `application.yml` | 移除 Spring AI/OpenAI 配置，Sa-Token 改 Cookie 模式，凭据外部化 |
| `application-dev.yml` | `ddl-auto: validate` |
| `docker-compose.yml` | MySQL 密码外部化，ai-server 环境变量修正 |
| `SpringAIConfig.java` | 删除 |
| `AIModelRouter.java` | 删除 |
| `SaTokenConfigure.java` | 删除 |
| `QianfanCodingService.java` | 添加 `@PostConstruct` API Key 校验 |
| `ChatService.java` | `Flux→Mono`，消息先持久化，重新查询再追加 |
| `ChatController.java` | `Flux→Mono` |
| `Conversation.java` | 添加 `@Version` 字段 |
| `AuthService.java` | login/refresh 不返回 token，新增 `getCurrentUser()` |
| `AuthController.java` | 新增 `/me` 端点 |
| `InterviewService.java` | 移除 ResumeService 依赖，简历未解析直接抛异常 |
| `frontend/src/components/ChatInput.vue` | 新建，共享输入框组件 |
| `frontend/src/views/interview/steps/*.vue` | 新建 5 个步骤子组件 |
| `frontend/src/views/interview/InterviewView.vue` | 重写为协调组件 |
| `frontend/src/views/chat/ChatView.vue` | 使用 ChatInput，移除重复 CSS |
| `frontend/src/stores/auth.js` | 移除 localStorage token，改 sessionStorage + checkAuth |
| `frontend/src/stores/chat.js` | 添加 AbortController + cancelStream |
| `frontend/src/services/api.js` | withCredentials 替代 Authorization header |
| `frontend/src/services/chat.js` | credentials: 'include'，支持 signal 参数 |
| `frontend/src/router/index.js` | 路由守卫改用 authStore.checkAuth() |
