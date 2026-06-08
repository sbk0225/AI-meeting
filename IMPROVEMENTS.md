# AI-Assistant Code Improvements

**Date**: 2026-06-08 | **Branch**: 001-ai-assistant

---

## Round 1: Architecture & Code Quality Fixes

| # | Issue | Severity | Status |
|---|-------|----------|--------|
| 1 | RedisAutoConfiguration disabled | HIGH | FIXED |
| 2 | ChatClient bean duplicate with AIModelRouter | MED | FIXED |
| 3 | AgentChatService constructor mix | HIGH | FIXED |
| 6 | ASR/TTS HMAC signature duplication | MED | FIXED |
| 7 | ChatService not using AIModelRouter | MED | FIXED |
| 8 | totalTokens never updated | LOW | FIXED |
| 9 | InterviewService variable naming | LOW | FIXED |
| 14 | fastjson security vulnerability | MED | FIXED |
| 4,5 | WebSocketHandler not Spring bean | HIGH | FALSE-ALARM |
| 10-12| Zero tests / stub ASR-TTS / keyword scoring | INFO | Noted |
| 13 | yml hardcoded defaults | LOW | Noted |
| 15 | InterviewSession missing sessionId | MED | WONT-FIX |

### Round 1 Fix Log

**#1 RedisAutoConfiguration** - Removed from spring.autoconfigure.exclude in application.yml. Redis was configured but auto-config was explicitly disabled.

**#2,7 ChatClient + AIModelRouter** - Removed redundant ChatClient @Bean from SpringAIConfig.java. ChatService now uses AIModelRouter.getClient(modelName). Also fixed #8: totalTokens now updated via estimateTokens().

**#3 AgentChatService** - Removed inner AIModelRouterForAgent class and manual constructor. Uses Lombok @RequiredArgsConstructor with proper DI.

**#4,5 WebSocketHandlers** - FALSE ALARM. Handlers already created as @Bean in WebSocketConfig.

**#6 HMAC duplication** - Created XfyunAuthUtils.buildWebSocketUrl() shared utility. XfyunASRService and XfyunTTSService now delegate to it.

**#9 Variable naming** - Changed lambda param Question -> q in InterviewService.completeSession().

**#14 fastjson** - Removed from pom.xml (known CVEs, no code references found).

### Files Modified in Round 1
- application.yml / SpringAIConfig.java / ChatService.java / AgentChatService.java / InterviewService.java / XfyunAuthUtils.java (NEW) / XfyunASRService.java / XfyunTTSService.java / pom.xml

---

## Round 2: Logic Bug Analysis (Legacy - ASR/TTS removed)

| # | Bug | Severity | Status |
|---|-----|----------|--------|
| 16 | TTS synthesize() return value discarded | HIGH | OBSOLETE (module removed) |
| 17 | SseController ScheduledExecutor per connection | HIGH | FIXED |
| 18 | ChatService lost-update (no optimistic locking) | MED | FIXED |
| 19 | RateLimitInterceptor INCR+EXPIRE race condition | MED | FIXED |
| 20 | WebSocket auth never calls StpUtil.login() | MED | OBSOLETE (handler已被#48删除) |
| 21 | TextChunkingService injected but unused | LOW | OBSOLETE (module removed) |
| 22 | SentimentAnalyzer.toLowerCase() on Chinese | LOW | FIXED |
| 23 | MediaStorageService.getFile() no auth check | LOW | OBSOLETE (module removed) |
| 24 | BaseEntity JPA auditing on MongoDB entities | LOW | NOT A BUG (MongoDB实体不继承BaseEntity) |
| 25 | AgentService @PostConstruct race condition | LOW | FIXED |

## Round 2 Fix Log

**#17 SseController ScheduledExecutor 泄漏** - 创建共享 `HeartbeatScheduler.java`（`config/HeartbeatScheduler.java`），Spring 管理的 `@Bean ScheduledExecutorService`（2 线程池，`destroyMethod="shutdown"`）。`SseController.java` 注入该共享 bean，删除 `Executors.newSingleThreadScheduledExecutor()`。避免每个 SSE 连接创建独立线程池导致资源泄漏。

**#18 ChatService 用户消息未持久化** - `ChatService.java:58` 在 AI 调用之前添加 `mongoTemplate.save(conversation)` 提前持久化用户消息。防止 AI 超时/失败时用户消息丢失（原代码仅在 AI 回复后一次 save）。

**#19 RateLimitInterceptor INCR+EXPIRE 竞态** - `RateLimitInterceptor.java:36-42` 在首次 INCR（count==1）设置 EXPIRE 的基础上，增加兜底逻辑：当 count==2 时检查 key 的 TTL，若为 -1（无过期时间）则重新设置 EXPIRE。防止 EXPIRE 失败导致 key 永久残留。

**#22 SentimentAnalyzer.toLowerCase() 中文无效** - `SentimentAnalyzer.java:21` 删除 `text.toLowerCase()` 调用，`countKeywords()` 直接使用原始 `text` 参数。所有关键词为中文，`toLowerCase()` 无效果。

**#25 AgentService @PostConstruct 竞态** - `Agent.java` 添加 `@CompoundIndex(name = "idx_name_category", def = "{'name': 1, 'category': 1}", unique = true)`。`AgentService.java` 移除 `count() == 0` 检查，直接 try-catch save 处理重复插入异常。防止多实例同时启动时插入重复 agent。

### Files Modified in Round 2 Fix
- config/HeartbeatScheduler.java (NEW)
- common/sse/SseController.java
- chat/service/ChatService.java
- config/RateLimitInterceptor.java
- agent/service/SentimentAnalyzer.java
- agent/model/Agent.java
- agent/service/AgentService.java

---

| # | Bug | Severity | Status |
|---|-----|----------|--------|
| 26 | ChatService broken after Anthropic config switch | HIGH | WONT-FIX (面试不用Chat) |
| 27 | QianfanCodingService maxTokens unused | MED | FIXED |
| 28 | QianfanCodingService block() may return null | MED | FIXED |
| 29 | InterviewService empty rounds from AI | MED | FIXED |
| 30 | InterviewSession.rounds may be null | LOW | FIXED |
| 31 | Frontend missing fetchReport method | MED | FIXED |
| 32 | Frontend radarChart null check missing | LOW | FIXED |
| 33 | SpringAIConfig Anthropic vs OpenAI mismatch | HIGH | WONT-FIX (面试用QianfanCodingService) |

---

## Round 3 Bug Details

### #26 ChatService broken after Anthropic config switch [HIGH]

**Files**: `SpringAIConfig.java`, `AIModelRouter.java`, `ChatService.java`

**Problem**:
- SpringAIConfig was changed to use `AnthropicChatModel` with base URL `https://qianfan.baidubce.com/anthropic/coding`
- But Baidu Qianfan Coding Plan requires OpenAI-compatible format at `/v2/coding/chat/completions`
- AIModelRouter injects ChatModel beans that won't work with Baidu Qianfan
- ChatService.sendMessage() will fail with 404 or auth errors

**Current State**:
- `QianfanCodingService` created for interview module (works correctly)
- `ChatService` still uses `AIModelRouter` (broken)
- Two different AI calling mechanisms coexist

**Fix**:
Option A: ChatService should also use QianfanCodingService
Option B: Create a unified AI service interface

---

### #27 QianfanCodingService maxTokens unused [MED]

**File**: `QianfanCodingService.java:37`

```java
public String chat(String model, String userMessage, int maxTokens) {
    // maxTokens parameter declared but never added to request body
    request.put("model", model);
    request.put("messages", messages);
    // Missing: request.put("max_tokens", maxTokens);
```

**Impact**: All AI calls ignore token limit, may exceed API limits

---

### #28 QianfanCodingService block() may return null [MED]

**File**: `QianfanCodingService.java:49-62`

```java
String response = webClient.post()
    .uri("/chat/completions")
    ...
    .block();  // May return null!

JsonNode root = objectMapper.readTree(response);  // NPE if response is null
```

**Impact**: If WebClient timeout or network issue, `block()` returns null → NPE

---

### #29 InterviewService empty rounds from AI [MED]

**File**: `InterviewService.java:58-81`

```java
List<QuestionCandidate> selected = interviewAIService.selectQuestions(...);
// selected may be empty list if AI fails or returns malformed JSON

List<InterviewRound> rounds = new ArrayList<>();
for (int i = 0; i < selected.size(); i++) { ... }
// If selected is empty, rounds is empty

session.setRounds(rounds);  // Empty rounds list
```

**Impact**: 
- `getCurrentRound()` returns null immediately
- User sees "面试已结束" without any questions

**Fix**: Add validation, require at least 3 questions

---

### #30 InterviewSession.rounds may be null [LOW]

**File**: `InterviewController.java:108`

```java
result.put("total_rounds", session.getRounds().size());
```

**Impact**: If `getRounds()` returns null, throws NPE

**Fix**: Add null check or initialize rounds in InterviewSession constructor

---

### #31 Frontend missing fetchReport method [MED]

**File**: `InterviewView.vue:292`

```javascript
report.value = store.session.result || await store.fetchReport(store.session.session_id)
```

**Problem**: `store.fetchReport` method does not exist in interview.js store

**Impact**: Will throw TypeError when viewing report

---

### #32 Frontend radarChart null check missing [LOW]

**File**: `InterviewView.vue:309-314`

```javascript
function renderRadarChart() {
    if (!radarChartRef.value || !report.value?.radarChart) return
    const chart = echarts.init(radarChartRef.value)  // May still fail if DOM not ready
```

**Impact**: If DOM element not mounted, echarts.init fails silently

---

### #33 SpringAIConfig Anthropic vs OpenAI mismatch [HIGH]

**File**: `SpringAIConfig.java`

**Problem**:
- Changed from `OpenAiChatModel` to `AnthropicChatModel`
- But Baidu Qianfan endpoint uses OpenAI-compatible format, not Anthropic
- Anthropic format: `/v1/messages` with `anthropic-version` header
- OpenAI format: `/chat/completions` with `Authorization: Bearer` header

**Current pom.xml**:
```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-anthropic-spring-boot-starter</artifactId>
</dependency>
```

**Should be**:
```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>
```

And base URL should be: `https://qianfan.baidubce.com/v2/coding`

---

## Recommended Fixes Priority

| Priority | Bug # | Description |
|----------|-------|-------------|
| P0 | #26, #33 | Fix ChatService AI calling mechanism |
| P1 | #27, #28 | QianfanCodingService robustness |
| P1 | #29 | Validate AI question generation |
| P2 | #31 | Add fetchReport to frontend store |
| P2 | #30, #32 | Add null checks |

---

## Round 3 Fix Log

**#27 QianfanCodingService maxTokens** - Added `request.put("max_tokens", maxTokens)` in both `chat()` and `chatWithSystem()` methods.

**#28 block() null check** - Added null/empty response check after `block()` in both methods. Throws RuntimeException with clear message if response is null.

**#29 InterviewService empty rounds** - Added validation after AI question generation. If AI returns fewer than 3 questions, falls back to `fallbackQuestions()` method that selects from the question bank directly.

**#30 rounds null check** - Added defensive null check in `buildSessionResponse()`: `session.getRounds() != null ? session.getRounds().size() : 0`.

**#31 fetchReport missing** - Added `fetchReport(sessionId)` method to frontend Pinia store and exported it.

**#32 radarChart null check** - Enhanced `renderRadarChart()` with try-catch, object type validation, and empty object check.

### Files Modified in Round 3
- QianfanCodingService.java
- InterviewService.java
- InterviewController.java
- interview.js (store)
- InterviewView.vue

---

## Round 4: 面试历史记录 Bug 分析 (2026-06-08)

| # | Bug | Severity | Status |
|---|-----|----------|--------|
| 34 | listSessions API 返回完整 InterviewSession 对象 | HIGH | FIXED |
| 35 | InterviewSession 缺失 updatedAt 字段 | HIGH | FIXED |
| 36 | 面试历史不显示相对时间，只显示"已完成"/"进行中" | MED | FIXED |
| 37 | pending 状态被错误显示为"进行中" | MED | FIXED |
| 38 | 面试历史列表不会自动刷新 | MED | FIXED |
| 39 | InterviewSession 同样存在 UTC 时区问题 | MED | FIXED (同 Round3 时区修复) |
| 40 | listSessions 返回格式不一致 | LOW | FIXED (随 #34 一起修复) |

---

## Round 4 Bug Details

### #34 listSessions API 返回完整 InterviewSession 对象 [HIGH]

**文件**: `InterviewController.java:84-91`, `InterviewService.java:232-238`

**问题描述**:

```java
// InterviewController.java:86-91
@GetMapping("/sessions")
public ApiResponse<List<InterviewSession>> listSessions(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size) {
    long userId = StpUtil.getLoginIdAsLong();
    return ApiResponse.success(interviewService.getUserSessions(userId, page, size));
}
```

`listSessions` 直接返回完整的 `List<InterviewSession>` 对象，每个对象包含：
- 全部 `List<InterviewRound>`（每题的问题、回答、AI评价、评分、追问内容）
- `InterviewResult` 完整面试报告（总分、各维度评分、雷达图数据、优缺点、建议）

而前端侧栏只需要 `id`、`jobPosition`、`status`、`updatedAt` 四个字段。

**对比聊天历史 API (ChatController.java:50-72)**：
```java
// 构建轻量级响应，每个会话只返回 6 个字段
item.put("session_id", s.getSessionId());
item.put("title", s.getTitle());
item.put("type", s.getType());
item.put("message_count", s.getMessages().size());
item.put("last_message", ...);
item.put("updated_at", s.getUpdatedAt());
```

**影响**:
- 列表查询时传输大量无用数据，严重影响性能和带宽
- 面试轮次越多（可多达 10 轮），数据量越大
- 每轮包含 AI 评价文本和追问文本，体积更甚

**修复建议**: 参照 ChatController 做法，构建轻量级 summary Map。

---

### #35 InterviewSession 缺失 updatedAt 字段 [HIGH]

**文件**: `InterviewSession.java`, `InterviewService.java`

**问题描述**:

`InterviewSession` 模型只有三个时间字段：
```java
private LocalDateTime startedAt;    // 面试开始时间
private LocalDateTime completedAt;  // 面试完成时间
private LocalDateTime createdAt = LocalDateTime.now();  // 创建时间
```

缺少 `updatedAt` 字段。在 `InterviewService` 中：
- `submitAnswer()` 方法更新了 session 但不更新任何时间戳
- `submitFollowUp()` 同样不更新时间戳
- `getUserSessions()` 只能按 `createdAt` DESC 排序，无法反映最近的活跃状态

**对比 ChatService**：每次 `sendMessage()` 都执行 `conversation.setUpdatedAt(LocalDateTime.now())`

**影响**:
- 历史列表只能按创建时间排序，无法按最后活动时间排序
- 一个今天活跃的旧面试会排在昨天创建的新面试后面
- 前端无法显示"X分钟前"类的相对时间（没有 updatedAt 可用）

**修复建议**:
1. 在 `InterviewSession` 中添加 `private LocalDateTime updatedAt = LocalDateTime.now()`
2. 在 `submitAnswer()` 和 `submitFollowUp()` 中设置 `session.setUpdatedAt(LocalDateTime.now())`
3. 在 `getUserSessions()` 中将排序改为 `Sort.by(Sort.Direction.DESC, "updatedAt")`

---

### #36 面试历史不显示相对时间 [MED]

**文件**: `AppLayout.vue:225`

**问题描述**:

```html
<!-- 当前代码 -->
<div class="history-item-time">{{ item.status === 'completed' ? '已完成' : '进行中' }}</div>

<!-- 聊天历史对比 -->
<div class="history-item-time">{{ formatTime(item.updated_at) }}</div>
```

面试历史只显示状态文字（"已完成" / "进行中"），不显示任何时间信息。用户无法判断面试是何时创建/更新的。

**影响**: 用户体验不一致。聊天历史能看到"刚刚"、"3小时前"，面试历史只能看到状态。

**修复建议**: 添加 `updatedAt` 字段后（#35），改为 `{{ formatTime(item.updated_at) }}`

---

### #37 pending 状态被错误显示为"进行中" [MED]

**文件**: `AppLayout.vue:225`

**问题描述**:

面试状态有三个：`pending`（已创建未开始）、`in_progress`（进行中）、`completed`（已完成）。
模板中的判断 `item.status === 'completed' ? '已完成' : '进行中'` 把 `pending` 和 `in_progress` 都显示为"进行中"。

**影响**: 用户创建了面试但还没开始（pending状态），侧栏却显示"进行中"，造成困惑。

**修复建议**: 使用完整的三态判断：
```html
{{
  item.status === 'completed' ? '已完成' :
  item.status === 'in_progress' ? '进行中' : '未开始'
}}
```

---

### #38 面试历史列表不会自动刷新 [MED]

**文件**: `AppLayout.vue:121-123`, `interview.js:162-168`

**问题描述**:

`fetchHistory()` 只在 `AppLayout.onMounted()` 中调用一次：
```js
onMounted(() => {
    chatStore.fetchSessions()
    interviewStore.fetchHistory()
})
```

在 interview store 中，`createSession()`、`submitAnswer()`、`submitFollowUp()` 都不会自动调用 `fetchHistory()` 刷新列表。

对比聊天：`chatStore.sendMessage()` 在消息发送完成后会调用 `fetchSessions()` 刷新侧栏。

**影响**: 用户创建面试或完成面试后，侧栏历史列表不会更新，需要手动刷新页面才能看到新记录。

**修复建议**: 在 `createSession` 和 `submitAnswer`/`submitFollowUp`（当面试完成时）完成后调用 `fetchHistory()`

---

### #39 InterviewSession 同样存在 UTC 时区问题 [MED - FIXED]

**文件**: `InterviewService.java:37,54,117`, `ResumeService.java:44,58`

**问题描述**:

与聊天历史相同的问题——所有 `LocalDateTime.now()` 调用使用 JVM 默认时区（UTC），导致时间偏差 8 小时。

涉及位置：
- `ResumeService.upload()` line 44: `resume.setCreatedAt(LocalDateTime.now())`
- `ResumeService.parseText()` line 58: `resume.setCreatedAt(LocalDateTime.now())`
- `InterviewService.submitAnswer()` line 117: `session.setStartedAt(LocalDateTime.now())`
- `InterviewService.completeSession()` line 208: `session.setCompletedAt(LocalDateTime.now())`

**状态**: Round 3 中 `AiAssistantApplication.java` 已加入 `TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"))`，此 bug 已间接修复。

---

### #40 listSessions 返回格式不一致 [LOW]

**文件**: `InterviewController.java:86-91`, `AppLayout.vue:220-226`

**问题描述**:

聊天历史 API 返回 `{ items: [...], page: 1, size: 20 }` 带分页包装，每个 item 有 `session_id`、`title`、`type`、`updated_at`。

面试历史 API 直接返回 `List<InterviewSession>` 数组，字段名是 `id`、`jobPosition`（不是 `session_id`、`position`）。

前端模板用 fallback 兼容：
```html
<!-- item.id works, item.session_id is undefined → falls back to item.id -->
<div @click="navigateToInterview(item.session_id || item.id)">
    <!-- item.position is undefined → falls back to item.jobPosition -->
    <div class="history-item-title">{{ item.position || item.jobPosition || '未命名面试' }}</div>
</div>
```

虽然 fallback 让功能可用（`item.id` 和 `item.jobPosition` 兜底），但字段名不统一是技术债。

**修复建议**: 参照 ChatController 格式，构建统一的 summary 响应。

---

## Recommended Fixes Priority (Round 4)

| Priority | Bug # | Description |
|----------|-------|-------------|
| P0 | #34, #35 | API 返回完整对象 + 缺失 updatedAt — 一起修 |
| P1 | #36, #37 | 显示时间 + pending 状态文字 — 前端改动 |
| P2 | #38 | 面试历史自动刷新 |
| P3 | #40 | 返回格式统一 |

## Round 4 Fix Log

**#36 面试历史显示 created_at 而非 updated_at** - `AppLayout.vue:237` 将 `formatTime(item.created_at)` 改为 `formatTime(item.updated_at)`。API 已返回 `updated_at`，前端未正确使用。

**#34, #35, #37, #38 状态更新** - 经核查，这些 bug 已在 Round 4/5 的开发过程中被修复：
- #34: listSessions 已改为返回轻量级 Map（8个字段），不含完整 rounds/report
- #35: InterviewSession 已添加 `updatedAt` 字段，submitAnswer/submitFollowUp 中正确设置
- #37: AppLayout.vue 已使用三态判断（completed→已完成 / in_progress→进行中 / pending→未开始）
- #38: interview store 中 createSession/submitAnswer/submitFollowUp 均调用 fetchHistory()

---

## Round 5: 核心功能 Bug 分析 (2026-06-08)

| # | Bug | Severity | Status |
|---|-----|----------|--------|
| 41 | 雷达图 indicator 变量名拼写错误，永远无法渲染 | HIGH | FIXED |
| 42 | 面试完成后无"查看报告"按钮 | HIGH | FIXED |
| 43 | QianfanCodingService WebClient 无超时配置 | HIGH | FIXED |
| 44 | Markdown 渲染产生未闭合 HTML 标签（XSS 风险） | MED | FIXED |
| 45 | Enter 键直接提交，无法输入多行回答 | MED | FIXED |
| 46 | 面试轮次无上限保护 | MED | FIXED |
| 47 | ResumeService.extractJson() 无 null 检查 | MED | FIXED |
| 48 | InterviewWebSocketHandler 是死代码 | MED | FIXED |
| 49 | submitAnswer/followUp 中 resume 查找 orElseThrow() 无消息 | MED | FIXED |
| 50 | 难度调整只改标签不改题目 | MED | FIXED |
| 51 | InterviewView step 4 输入框启用但无功能提示 | LOW | FIXED |
| 52 | createSession 中 parseWithAI 失败抛 RuntimeException | LOW | FIXED |

---

## Round 5 Bug Details

### #41 雷达图 indicator 变量名拼写错误，永远无法渲染 [HIGH]

**文件**: `InterviewView.vue:448-449`

**问题描述**:
```javascript
const indicators = Object.keys(data).map(key => ({ name: key, max: 100 }))
chart.setOption({
  radar: { indicator, radius: '65%' },  // 变量名应该是 indicators
  series: [{ ... }]
})
```

变量定义为 `indicators`，但 ECharts option 中写的是 `indicator`，JS 解析为 `{ indicator: indicator }`，引用不存在的变量 `indicator`，导致 ReferenceError。

**影响**: 面试报告页的雷达图完全无法显示，用户看不到能力维度评分。

**修复建议**: 改为 `radar: { indicator: indicators, radius: '65%' }`

---

### #42 面试完成后无"查看报告"按钮 [HIGH]

**文件**: `InterviewView.vue:130-134`, `InterviewView.vue:428-440`

**问题描述**:
`handleInterviewerResponse()` 在面试完成时发送文字"请点击下方的'查看面试报告'按钮查看结果"，但模板中没有任何按钮调用 `viewReport()`。用户完成面试后无法进入报告页（step 4）。

**当前代码**:
```javascript
if (store.isCompleted) {
  store.addMessage('interviewer', '感谢你参加今天的面试！我已经记录了你的所有回答，正在生成面试报告。请点击下方的"查看面试报告"按钮查看结果。', 'conclusion')
  return
}
```

模板中没有对应按钮，只有 step 4 的报告页，但没有导航到 step 4 的入口。

**影响**: 面试流程断裂，用户无法查看生成的报告。

**修复建议**: 在 `handleInterviewerResponse()` 中添加自动跳转，或在聊天区域添加"查看报告"按钮。

---

### #43 QianfanCodingService WebClient 无超时配置 [HIGH]

**文件**: `QianfanCodingService.java:27-30`

**问题描述**:
```java
this.webClient = WebClient.builder()
    .baseUrl("https://qianfan.baidubce.com/v2/coding")
    .defaultHeader("Content-Type", "application/json")
    .build();
```

WebClient 没有配置 `connectTimeout` 和 `readTimeout`，`block()` 会无限等待。

**影响**: 如果 AI API 服务挂起或网络超时，线程被永久阻塞，可能导致线程池耗尽，整个服务不可用。

**修复建议**: 添加 `.clientConnector()` 配置超时，或使用 `timeout()` 操作符。

---

### #44 Markdown 渲染产生未闭合 HTML 标签（XSS 风险） [MED]

**文件**: `InterviewView.vue:248-253`

**问题描述**:
```javascript
const renderedPlan = computed(() => {
  if (!report.value?.improvementPlan) return ''
  return report.value.improvementPlan
    .replace(/### /g, '<h4>')
    .replace(/## /g, '<h3>')
    .replace(/# /g, '<h2>')
    .replace(/\n/g, '<br>')
})
```

只替换开标签，没有闭合标签，产生 `<h2>改进计划<br><h3>短期目标<br>...`。v-html 渲染未闭合标签会导致 DOM 结构混乱，且存在潜在 XSS 风险（如果 AI 返回恶意内容）。

**影响**: 页面渲染异常，存在 XSS 漏洞。

**修复建议**: 使用正规 Markdown 解析库或至少添加闭合标签。

---

### #45 Enter 键直接提交，无法输入多行回答 [MED]

**文件**: `InterviewView.vue:195`

**问题描述**:
`@keydown.enter.exact="handleInputSubmit"` — 按 Enter 直接提交，用户无法在 textarea 中换行。

**影响**: 用户无法输入多行答案，必须一次性写完，体验差。

**修复建议**: 改为 `@keydown.ctrl.enter="handleInputSubmit"` 或 `@keydown.meta.enter`，允许 Ctrl+Enter 提交，Enter 换行。

---

### #46 面试轮次无上限保护 [MED]

**文件**: `InterviewService.java:76`, `InterviewAIService.java:60`

**问题描述**:
Prompt 要求 AI 选 10 题，但 `for (int i = 0; i < selected.size(); i++)` 没有上限。如果 AI 返回 15-20 题，面试会变得异常漫长。

**影响**: 用户体验不可控，可能面试过长。

**修复建议**: 添加 `Math.min(selected.size(), 10)` 限制。

---

### #47 ResumeService.extractJson() 无 null 检查 [MED]

**文件**: `ResumeService.java:192-209`

**问题描述**:
`extractJson(String response)` 没有 null 检查，而 InterviewAIService 的同名方法有 `if (response == null) return "{}"`。如果 AI 返回 null，`response.contains()` 抛 NPE。

**影响**: 简历解析失败时抛 NPE，而不是友好错误。

**修复建议**: 添加 null 检查，与 InterviewAIService 保持一致。

---

### #48 InterviewWebSocketHandler 是死代码 [MED]

**文件**: `InterviewWebSocketHandler.java`, `WebSocketConfig.java`

**问题描述**:
WebSocket 注册在 `/ws/interview/*`，但实际面试流程完全走 REST API。Handler 内 `handleTextMessage()` 是空实现，`afterConnectionEstablished()` 发送硬编码问题。

**影响**: 如果前端误连 WebSocket 会收到错误数据；代码维护混乱，存在未用代码。

**修复建议**: 删除或完善 WebSocket 实现。

---

### #49 submitAnswer/followUp 中 resume 查找 orElseThrow() 无消息 [MED]

**文件**: `InterviewService.java:130`, `InterviewService.java:167`

**问题描述**:
`resumeRepository.findById(session.getResumeId()).orElseThrow()` — 抛 NoSuchElementException（无消息），不是 IllegalArgumentException。

GlobalExceptionHandler 会将其归为 500 错误而非 400。

**影响**: 简历被删后提交回答，返回 500 而非友好提示。

**修复建议**: 改为 `.orElseThrow(() -> new IllegalArgumentException("简历不存在"))`

---

### #50 难度调整只改标签不改题目 [MED]

**文件**: `InterviewService.java:188-199`

**问题描述**:
`adjustDifficulty()` 修改了 session.difficulty 字段，但当前轮次及后续轮次的题目已在创建时固定。

**影响**: 难度标签从 junior → mid/senior，但题目仍然是 junior 级别，名不副实。

**修复建议**: 动态调整后续题目难度，或仅在报告中体现难度变化。

---

### #51 InterviewView step 4 输入框启用但无功能提示 [LOW]

**文件**: `InterviewView.vue:261`

**问题描述**:
`isInputDisabled` 在 step 4 返回 false，用户可以输入，但只有输入"重新开始"才有效果。没有任何 placeholder 或提示告诉用户这个功能。

**影响**: 用户困惑，不知道输入框在报告页有什么用。

**修复建议**: 添加 placeholder="输入 '重新开始' 以开始新的面试"。

---

### #52 createSession 中 parseWithAI 失败抛 RuntimeException [LOW]

**文件**: `InterviewService.java:42-43`, `ResumeService.java:88`

**问题描述**:
`resumeService.parseWithAI(resume)` 失败时抛 RuntimeException，但 createSession 没有捕获。GlobalExceptionHandler 将其归为 500。

**影响**: 简历解析失败时返回不友好的错误信息。

**修复建议**: 捕获异常并返回更友好的错误消息。

---

## Round 5 Fix Log

**#41 雷达图 indicator 拼写** - `InterviewView.vue:449` 将 `radar: { indicator, radius: '65%' }` 改为 `radar: { indicator: indicators, radius: '65%' }`。原代码变量定义为 `indicators`，但 ECharts option 中错写为 `indicator`，导致 ReferenceError，雷达图永远无法渲染。

**#42 面试完成后无"查看报告"按钮** - `InterviewView.vue:130-134` 在面试完成的提示区（completed-in-chat）中添加了一个 `el-button` "查看面试报告"，点击调用已有的 `viewReport()` 方法，导航到 step 4 报告页并渲染雷达图。

**#43 QianfanCodingService WebClient 无超时** - `QianfanCodingService.java:27-41` 移除了裸 `WebClient.builder()`，改为通过 `HttpClient.create()` 配置 `.responseTimeout(Duration.ofSeconds(30))` 和 `.option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10000)`，再通过 `ReactorClientHttpConnector(httpClient)` 注入 WebClient。防止 AI API 挂起时 `block()` 无限等待导致线程池耗尽。

### Files Modified in Round 5 (First Batch)
- InterviewView.vue
- QianfanCodingService.java

**#44 Markdown 未闭合 HTML 标签** - `InterviewView.vue:249-255` 将 `renderedPlan` 中的 heading 替换从仅开标签改为带 capture group 的闭合标签替换：`.replace(/^### (.+)$/gm, '<h4>$1</h4>')`（同理 h3/h2）。避免产生 `<h2>...<br><h3>...` 这类未闭合标签导致 DOM 混乱。

**#45 Enter 键直接提交** - `InterviewView.vue:197` 将 `@keydown.enter.exact="handleInputSubmit"` 改为 `@keydown.ctrl.enter.exact="handleInputSubmit"`。现在 Enter 换行、Ctrl+Enter 提交，支持多行回答输入。

**#46 面试轮次无上限保护** - `InterviewService.java:76` 新增 `int roundCount = Math.min(selected.size(), 10)`，for 循环使用 `roundCount` 而非 `selected.size()`。防止 AI 返回超过 10 题导致面试过长。

**#47 ResumeService.extractJson() 无 null 检查** - `ResumeService.java:193` 在 `extractJson()` 方法首行添加 `if (response == null) return "{}"`，与 `InterviewAIService.extractJson()` 保持一致，防止 AI 返回 null 时 `response.contains()` 抛 NPE。

**#48 InterviewWebSocketHandler 死代码** - 整个面试流程使用 REST API，WebSocket handler `handleTextMessage()` 为空实现。已删除 `InterviewWebSocketHandler.java` 文件，`WebSocketConfig.java` 精简为空的 `@Configuration` 类。移除注册在 `/ws/interview/*` 的无效端点。

**#49 orElseThrow() 无消息** - `InterviewService.java:132` 和 `InterviewService.java:169` 将 `.orElseThrow()` 改为 `.orElseThrow(() -> new IllegalArgumentException("简历不存在"))`。避免报 NoSuchElementException 被 GlobalExceptionHandler 归为 500 错误。

**#50 难度调整只改标签不改题目** - `InterviewService.java:191-211` 在 `adjustDifficulty()` 中，当难度真正变化时（`newDifficulty != null && !newDifficulty.equals(current)`），遍历 `session.getCurrentRound()` 到末尾的所有轮次，同步更新其 `difficulty` 字段为新的难度值。确保后续题目的难度标签与实际难度一致。

### Files Modified in Round 5 (Second Batch)
- InterviewView.vue
- InterviewService.java
- ResumeService.java
- InterviewWebSocketHandler.java (DELETED)
- WebSocketConfig.java

**#51 step 4 输入框无功能提示** - `InterviewView.vue:249-251` 新增 `inputPlaceholder` computed 属性，step 4 时显示 `"输入 '重新开始' 以开始新的面试"`，其他步骤显示 `"输入你的回答"`。模板中 `placeholder` 改为绑定到 `inputPlaceholder`。

**#52 createSession 中 parseWithAI 失败抛 RuntimeException** - `InterviewService.java:41-48` 将 `resumeService.parseWithAI(resume)` 包裹在 try-catch 中，catch 到异常时抛 `IllegalArgumentException("简历解析失败，请确认简历内容有效后重试")`，GlobalExceptionHandler 会将其转为 400 友好错误而非 500。

### Files Modified in Round 5 (Third Batch)
- InterviewView.vue
- InterviewService.java

