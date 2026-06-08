根据我刚才重新访问 https://github.github.com/spec-kit/ 获取的最新首页内容，我为你整理了一份全新的、基于官方文档的使用指南。

---

\# GitHub Spec Kit 使用指南（全新版）

\## 一、Spec Kit 是什么？

\*\*Spec Kit\*\* 是一个\*\*规范驱动开发（Spec-Driven Development, SDD）\*\*工具包，核心理念是：

> \*\*Define what to build before building it — with any AI coding agent.\*\*

> （在构建之前先定义要构建什么——可与任何 AI 编码代理配合使用。）

它不是让 AI 直接写代码，而是通过结构化的流程（\*\*Spec → Plan → Tasks → Implement\*\*），先产出高质量的规范文档，再让 AI 基于这些规范去实现，从而减少 AI 的“幻觉”和跑偏。

---

\## 二、核心流程：Spec → Plan → Tasks → Implement

| 阶段 | 作用 | 产出物 |

|------|------|--------|

| \*\*Spec（规范）\*\* | 描述“要做什么”，定义功能、范围、约束 | Markdown 规范文档 |

| \*\*Plan（计划）\*\* | 基于 Spec 制定实现方案、架构决策 | Markdown 计划文档 |

| \*\*Tasks（任务）\*\* | 将 Plan 拆解为具体可执行的开发任务 | Markdown 任务列表 |

| \*\*Implement（实现）\*\* | AI 代理基于 Tasks 编写代码 | 代码实现 |

每个阶段的产出物都是下一个阶段的输入，为 AI 提供结构化上下文，而非零散的提示词。

---

\## 三、快速开始

\### 1. 安装与初始化

使用 `uvx`（推荐）或 `pipx` 运行初始化命令：

```bash

\# 使用 uvx（推荐）

uvx --from git+https://github.com/github/spec-kit.git specify init my-project --integration copilot

\# 或使用 pipx

pipx run --from git+https://github.com/github/spec-kit.git specify init my-project --integration copilot

```

\*\*参数说明：\*\*

\- `my-project`：你的项目名称

\- `--integration copilot`：指定你要使用的 AI 编码代理（如 `copilot`、`claude`、`gemini`、`codex`、`windsurf` 等，共 30+ 集成）

\- 如果你的代理不在列表中，使用 `--integration generic` 作为通用回退

\### 2. 初始化后自动生成的内容

\- \*\*目录结构\*\*：规范、计划、任务的存放目录

\- \*\*命令文件\*\*：让 AI 代理知道如何与 Spec Kit 协作

\- \*\*上下文规则\*\*：告诉 AI 遵循 SDD 流程

\- \*\*质量检查清单\*\*：确保每个阶段的产出物符合标准

---

\## 四、详细工作流程

\### 第 1 步：编写 Spec（规范）

在生成的目录中找到 Spec 模板，按照模板填写：

```markdown

\# Spec: 用户认证功能

\## 目标

实现安全的用户注册和登录系统

\## 功能范围

\- 邮箱注册

\- 密码登录

\- OAuth 第三方登录

\- 密码重置

\## 约束条件

\- 必须兼容 GDPR

\- 密码必须 bcrypt 加密存储

\- 支持多语言

\## 验收标准

\- 注册流程可在 3 步内完成

\- 登录响应时间 < 500ms

\- 通过 OWASP 安全审计

```

Spec Kit 提供了\*\*丰富的模板和质量检查清单\*\*，确保规范写得完整、可执行。

\### 第 2 步：生成 Plan（计划）

基于 Spec 生成实现计划：

```bash

specify plan

```

Spec Kit 会自动：

\- 分析 Spec 内容

\- 生成技术选型建议

\- 划分模块和组件

\- 识别风险点和依赖关系

\- 输出 Markdown 计划文档

\### 第 3 步：拆解 Tasks（任务）

基于 Plan 拆解具体任务：

```bash

specify tasks

```

Spec Kit 会自动：

\- 将计划拆解为可执行的开发任务

\- 每个任务包含：输入、输出、验收标准

\- 生成任务列表，可按优先级排序

\### 第 4 步：AI 实现（Implement）

将任务交给 AI 代理实现：

```bash

\# 实现指定任务

specify implement --task 1

\# 或者在 IDE 中，让 AI 代理根据任务描述直接写代码

```

\*\*关键优势：\*\* AI 不是凭空写代码，而是基于你写好的 Spec → Plan → Tasks 逐步实现，每一步都有明确的上下文和约束。

---

\## 五、AI 代理集成（30+ 集成）

Spec Kit 支持 30+ 主流 AI 编码代理，初始化时通过 `--integration` 参数指定：

| AI 代理 | `--integration` 值 | 说明 |

|---------|-------------------|------|

| GitHub Copilot | `copilot` | GitHub 官方 AI 编码助手 |

| Claude (Anthropic) | `claude` | Anthropic 的 AI 助手 |

| Gemini (Google) | `gemini` | Google 的 AI 模型 |

| Codex (OpenAI) | `codex` | OpenAI 的代码生成模型 |

| Windsurf | `windsurf` | AI 编码工具 |

| Forge | `forge` | AI 开发平台 |

| Kiro | `kiro` | AI 编码助手 |

| 其他/通用 | `generic` | 适用于任何工具的通用集成 |

\*\*切换代理只需一条命令\*\*，无需锁定在特定工具上。

---

\## 六、自定义与扩展

\### 1. 预设（Presets）— 22 种内置

预设可以调整核心 SDD 流程，满足不同开发场景：

| 预设名称 | 适用场景 | 特点 |

|---------|---------|------|

| \*\*AIDE\*\* | AI 驱动工程生命周期 | 7 步完整流程 |

| \*\*Canon\*\* | 基线驱动工作流 | 支持 spec-first、code-first、spec-drift 模式 |

| \*\*Product Forge\*\* | 产品经理导向 | 产品需求驱动的 SDD |

| \*\*FX→.NET\*\* | .NET 框架迁移 | 7 阶段端到端迁移 |

| \*\*MAQA\*\* | 多代理编排 | 带质量保证门禁的多代理协作 |

\### 2. 扩展（Extensions）— 105+ 社区扩展

扩展可以增强 Spec Kit 的功能，例如：

\- \*\*CI Guard\*\*：在 CI/CD 中加入规范检查门禁

\- \*\*Architecture Guard\*\*：架构合规性检查

\- \*\*其他扩展\*\*：代码风格检查、安全审计、性能基线等

你也可以创建并发布自己的扩展。

\### 3. 工作流（Workflows）

工作流允许你：

\- 编排多个步骤，形成完整的开发流水线

\- 替换默认的 SDD 流程

\- 完全自定义流程顺序和门禁条件

---

\## 七、企业/团队使用

Spec Kit 专门考虑了企业级需求：

| 特性 | 说明 |

|------|------|

| \*\*离线/防火墙内部署\*\* | 可在内网托管扩展和预设目录 |

| \*\*自定义目录\*\* | 团队统一规范模板和检查清单 |

| \*\*合规门禁\*\* | 通过扩展在 CI/CD 中强制规范检查 |

| \*\*跨平台支持\*\* | Windows、macOS、Linux 全支持 |

| \*\*组织级控制\*\* | 管理员控制可安装的扩展和预设 |

---

\## 八、完整命令速查表

```bash

\# 1. 初始化项目（指定 AI 代理）

uvx --from git+https://github.com/github/spec-kit.git specify init my-project --integration copilot

\# 2. 编写 Spec（在生成的模板中填写规范）

\# 编辑 specs/ 目录下的 .md 文件

\# 3. 生成实现计划

specify plan

\# 4. 拆解任务

specify tasks

\# 5. 让 AI 实现指定任务

specify implement --task 1

\# 6. 切换 AI 代理（如切换到 Claude）

specify init --integration claude

\# 7. 使用预设（如使用 AIDE 预设）

specify init --preset aide

\# 8. 安装扩展（如安装 CI Guard）

specify extension add ci-guard

\# 9. 检查规范合规性（如果有合规扩展）

specify check

```

---

\## 九、生态系统概览

Spec Kit 拥有一个活跃的社区生态：

| 指标 | 数量 |

|------|------|

| GitHub Stars | 106K+ |

| 贡献者 | 200+ |

| AI 代理集成 | 30 |

| 社区扩展 | 105 |

| 内置预设 | 22 |

| 友好项目 | 4 |

---

\## 十、总结：为什么使用 Spec Kit？

1\. \*\*规范先行，减少返工\*\*：先定义清楚“做什么”，再让 AI 实现，避免方向性错误

2\. \*\*结构化上下文\*\*：每个阶段的产出物都是下一个阶段的输入，给 AI 清晰的约束

3\. \*\*代理无关，自由切换\*\*：支持 30+ AI 代理，一条命令即可切换，不锁定工具

4\. \*\*高度可扩展\*\*：通过预设、扩展、工作流，适配不同团队和流程

5\. \*\*企业友好\*\*：离线部署、合规门禁、组织级管控

6\. \*\*社区驱动\*\*：200+ 贡献者、105+ 扩展、22 预设，生态活跃

---

\*\*下一步建议：\*\* 选择你常用的 AI 代理（如 Copilot 或 Claude），运行初始化命令，然后按照 Spec → Plan → Tasks → Implement 的流程试一个简单的功能（如用户登录），体验 SDD 的完整流程。



