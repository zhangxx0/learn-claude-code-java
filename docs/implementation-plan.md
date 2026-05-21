# learn-claude-code-java 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用 Java 21 重写 learn-claude-code 教学项目，包含 12 个渐进式 agent session + Spring Boot REST API + Vue 3 前端学习平台。

**Architecture:** Maven 多模块项目。agents-core 模块封装 OkHttp 客户端和 12 个 session 实现；web-api 模块提供 Spring Boot REST API；web-ui 是独立的 Vue 3 + Vite 前端项目。

**Tech Stack:** Java 21, Maven, OkHttp 4.x, Jackson, Spring Boot 3.3, Vue 3, Vite, TypeScript

---

## 技术栈

| 组件 | 技术 |
|------|------|
| 语言 | Java 21 |
| 构建 | Maven 3.9+，多模块 |
| LLM 客户端 | OkHttp 4.x + Jackson |
| Web 后端 | Spring Boot 3.3 |
| Web 前端 | Vue 3 + Vite + TypeScript |
| 测试 | JUnit 5 + Mockito |
| 代码高亮 | Prism.js (前端) |
| 流程图 | Mermaid (前端) |

---

## 文件结构

```
learn-claude-code-java/
├── pom.xml                                          # 父 POM
├── .env.example                                     # 环境变量模板
├── agents-core/
│   ├── pom.xml
│   └── src/main/java/com/learn/agent/
│       ├── client/
│       │   ├── AnthropicClient.java
│       │   ├── AnthropicConfig.java
│       │   └── model/
│       │       ├── MessageRequest.java
│       │       ├── MessageResponse.java
│       │       ├── ContentBlock.java
│       │       ├── ToolDefinition.java
│       │       └── ToolResult.java
│       ├── tool/
│       │   ├── Tool.java
│       │   ├── ToolRegistry.java
│       │   ├── BashTool.java
│       │   ├── ReadFileTool.java
│       │   ├── WriteFileTool.java
│       │   └── EditFileTool.java
│       ├── session/
│       │   ├── S01AgentLoop.java
│       │   ├── S02ToolUse.java
│       │   ├── S03TodoWrite.java
│       │   ├── S04Subagent.java
│       │   ├── S05SkillLoading.java
│       │   ├── S06ContextCompact.java
│       │   ├── S07TaskSystem.java
│       │   ├── S08BackgroundTasks.java
│       │   ├── S09AgentTeams.java
│       │   ├── S10TeamProtocols.java
│       │   ├── S11AutonomousAgents.java
│       │   └── S12WorktreeTaskIsolation.java
│       ├── support/
│       │   ├── TodoManager.java
│       │   ├── SkillLoader.java
│       │   ├── ContextCompactor.java
│       │   ├── TaskManager.java
│       │   ├── BackgroundManager.java
│       │   ├── MessageBus.java
│       │   ├── TeammateManager.java
│       │   └── WorktreeManager.java
│       └── SFullAgent.java
├── web-api/
│   ├── pom.xml
│   └── src/main/java/com/learn/web/
│       ├── WebApiApplication.java
│       ├── config/
│       │   ├── WebConfig.java
│       │   └── WebSocketConfig.java
│       ├── controller/
│       │   ├── SessionController.java
│       │   ├── DocController.java
│       │   └── AgentWebSocketHandler.java
│       └── service/
│           ├── SessionService.java
│           └── DocService.java
├── web-ui/
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── index.html
│   └── src/
│       ├── main.ts
│       ├── App.vue
│       ├── router/index.ts
│       ├── api/index.ts
│       ├── views/
│       │   ├── HomeView.vue
│       │   ├── SessionListView.vue
│       │   ├── SessionDetailView.vue
│       │   └── PlaygroundView.vue
│       └── components/
│           ├── CodeViewer.vue
│           ├── MermaidDiagram.vue
│           └── ChatPanel.vue
└── docs/
    └── zh/
```

---

## Task 1: 项目骨架 + 父 POM

**Files:**
- Create: `pom.xml`
- Create: `.env.example`
- Create: `agents-core/pom.xml`
- Create: `web-api/pom.xml`

- [ ] Step 1: 创建项目根目录和父 POM
- [ ] Step 2: 创建 agents-core/pom.xml
- [ ] Step 3: 创建 web-api/pom.xml
- [ ] Step 4: 创建 .env.example
- [ ] Step 5: 验证 Maven 构建 `mvn validate`
- [ ] Step 6: Commit

---

## Task 2: Anthropic 兼容客户端 (OkHttp + Jackson)

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/client/AnthropicConfig.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/AnthropicClient.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/model/MessageRequest.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/model/MessageResponse.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/model/ContentBlock.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/model/ToolDefinition.java`
- Create: `agents-core/src/main/java/com/learn/agent/client/model/ToolResult.java`

- [ ] Step 1: 创建 AnthropicConfig（dotenv 加载配置）
- [ ] Step 2: 创建 ContentBlock（text/tool_use 多态）
- [ ] Step 3: 创建 MessageRequest
- [ ] Step 4: 创建 MessageResponse
- [ ] Step 5: 创建 ToolDefinition 和 ToolResult
- [ ] Step 6: 创建 AnthropicClient（OkHttp POST /v1/messages）
- [ ] Step 7: 编译验证
- [ ] Step 8: Commit

---

## Task 3: 工具系统基础

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/tool/Tool.java`
- Create: `agents-core/src/main/java/com/learn/agent/tool/ToolRegistry.java`
- Create: `agents-core/src/main/java/com/learn/agent/tool/BashTool.java`
- Create: `agents-core/src/main/java/com/learn/agent/tool/ReadFileTool.java`
- Create: `agents-core/src/main/java/com/learn/agent/tool/WriteFileTool.java`
- Create: `agents-core/src/main/java/com/learn/agent/tool/EditFileTool.java`

- [ ] Step 1: 创建 Tool 接口
- [ ] Step 2: 创建 ToolRegistry（注册 + 分发）
- [ ] Step 3: 创建 BashTool（ProcessBuilder + 危险命令拦截）
- [ ] Step 4: 创建 ReadFileTool
- [ ] Step 5: 创建 WriteFileTool
- [ ] Step 6: 创建 EditFileTool
- [ ] Step 7: 编译验证
- [ ] Step 8: Commit

---

## Task 4: S01 Agent Loop

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/session/S01AgentLoop.java`

- [ ] Step 1: 实现核心 while(tool_use) 循环
- [ ] Step 2: 实现交互式 main 方法（Scanner 读取输入）
- [ ] Step 3: 编译运行验证
- [ ] Step 4: Commit

---

## Task 5: S02 Tool Use

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/session/S02ToolUse.java`

- [ ] Step 1: 注册 4 个工具（bash, read_file, write_file, edit_file）
- [ ] Step 2: 通用分发循环
- [ ] Step 3: 编译运行验证
- [ ] Step 4: Commit

---

## Task 6: S03 TodoWrite

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/TodoManager.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S03TodoWrite.java`

- [ ] Step 1: TodoManager（状态管理 + 渲染）
- [ ] Step 2: todo 工具注册
- [ ] Step 3: nag reminder 注入（每 3 轮未更新时提醒）
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 7: S04 Subagent

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/session/S04Subagent.java`

- [ ] Step 1: runSubagent 方法（独立 messages + 子工具集）
- [ ] Step 2: task 工具注册（parent 专属）
- [ ] Step 3: 编译运行验证
- [ ] Step 4: Commit

---

## Task 8: S05 Skill Loading

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/SkillLoader.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S05SkillLoading.java`

- [ ] Step 1: SkillLoader（扫描 SKILL.md + YAML frontmatter 解析）
- [ ] Step 2: Layer 1 system prompt 注入
- [ ] Step 3: load_skill 工具（Layer 2 按需加载）
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 9: S06 Context Compact

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/ContextCompactor.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S06ContextCompact.java`

- [ ] Step 1: microCompact（替换旧 tool_result）
- [ ] Step 2: autoCompact（保存 transcript + LLM 摘要）
- [ ] Step 3: compact 工具（手动触发）
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 10: S07 Task System

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/TaskManager.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S07TaskSystem.java`

- [ ] Step 1: TaskManager（JSON 文件持久化 + CRUD）
- [ ] Step 2: 依赖图（blockedBy + 自动清除）
- [ ] Step 3: task_create/update/list/get 工具
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 11: S08 Background Tasks

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/BackgroundManager.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S08BackgroundTasks.java`

- [ ] Step 1: BackgroundManager（CompletableFuture + 通知队列）
- [ ] Step 2: background_run / check_background 工具
- [ ] Step 3: drain notifications 注入机制
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 12: S09 Agent Teams

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/MessageBus.java`
- Create: `agents-core/src/main/java/com/learn/agent/support/TeammateManager.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S09AgentTeams.java`

- [ ] Step 1: MessageBus（JSONL inbox 读写）
- [ ] Step 2: TeammateManager（线程池 + config.json）
- [ ] Step 3: 9 个 lead 工具注册
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 13: S10 Team Protocols

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/session/S10TeamProtocols.java`

- [ ] Step 1: shutdown 协议（request_id 关联）
- [ ] Step 2: plan approval 协议
- [ ] Step 3: 12 个 lead 工具
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 14: S11 Autonomous Agents

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/session/S11AutonomousAgents.java`

- [ ] Step 1: idle 循环（轮询 inbox + 扫描 .tasks/）
- [ ] Step 2: auto-claim 机制
- [ ] Step 3: identity re-injection
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 15: S12 Worktree Task Isolation

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/support/WorktreeManager.java`
- Create: `agents-core/src/main/java/com/learn/agent/session/S12WorktreeTaskIsolation.java`

- [ ] Step 1: WorktreeManager（git worktree CRUD + index.json）
- [ ] Step 2: EventBus（append-only 事件日志）
- [ ] Step 3: task 绑定 + worktree 工具集
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 16: SFullAgent 综合版

**Files:**
- Create: `agents-core/src/main/java/com/learn/agent/SFullAgent.java`

- [ ] Step 1: 组合所有机制
- [ ] Step 2: 编译运行验证
- [ ] Step 3: Commit

---

## Task 17: Spring Boot Web API

**Files:**
- Create: `web-api/src/main/java/com/learn/web/WebApiApplication.java`
- Create: `web-api/src/main/java/com/learn/web/config/WebConfig.java`
- Create: `web-api/src/main/java/com/learn/web/controller/SessionController.java`
- Create: `web-api/src/main/java/com/learn/web/controller/DocController.java`
- Create: `web-api/src/main/java/com/learn/web/service/SessionService.java`
- Create: `web-api/src/main/java/com/learn/web/service/DocService.java`
- Create: `web-api/src/main/resources/application.yml`

API:
```
GET  /api/sessions
GET  /api/sessions/{id}
GET  /api/sessions/{id}/source
GET  /api/docs/{id}
```

- [ ] Step 1: Spring Boot 启动类 + CORS 配置
- [ ] Step 2: SessionService + SessionController
- [ ] Step 3: DocService + DocController
- [ ] Step 4: 编译运行验证
- [ ] Step 5: Commit

---

## Task 18: WebSocket 实时交互

**Files:**
- Create: `web-api/src/main/java/com/learn/web/config/WebSocketConfig.java`
- Create: `web-api/src/main/java/com/learn/web/controller/AgentWebSocketHandler.java`

- [ ] Step 1: WebSocket 配置
- [ ] Step 2: AgentWebSocketHandler（转发 agent 交互）
- [ ] Step 3: 编译运行验证
- [ ] Step 4: Commit

---

## Task 19: Vue 3 前端项目搭建

**Files:**
- Create: `web-ui/package.json`
- Create: `web-ui/vite.config.ts`
- Create: `web-ui/tsconfig.json`
- Create: `web-ui/index.html`
- Create: `web-ui/src/main.ts`
- Create: `web-ui/src/App.vue`
- Create: `web-ui/src/router/index.ts`
- Create: `web-ui/src/api/index.ts`

- [ ] Step 1: Vite + Vue 3 + TypeScript 初始化
- [ ] Step 2: 路由配置
- [ ] Step 3: API 封装
- [ ] Step 4: npm run dev 验证
- [ ] Step 5: Commit

---

## Task 20: 前端页面实现

**Files:**
- Create: `web-ui/src/views/HomeView.vue`
- Create: `web-ui/src/views/SessionListView.vue`
- Create: `web-ui/src/views/SessionDetailView.vue`
- Create: `web-ui/src/views/PlaygroundView.vue`
- Create: `web-ui/src/components/CodeViewer.vue`
- Create: `web-ui/src/components/MermaidDiagram.vue`
- Create: `web-ui/src/components/ChatPanel.vue`

- [ ] Step 1: HomeView（项目介绍 + session 卡片）
- [ ] Step 2: SessionDetailView（文档 + 代码查看器）
- [ ] Step 3: PlaygroundView（WebSocket 交互）
- [ ] Step 4: 组件实现（CodeViewer, MermaidDiagram, ChatPanel）
- [ ] Step 5: npm run build 验证
- [ ] Step 6: Commit

---

## Task 21: 文档迁移 + 最终验证

- [ ] Step 1: 复制原项目中文文档到 docs/zh/
- [ ] Step 2: 编写 Java 版 README.md
- [ ] Step 3: 全量编译验证 `mvn clean compile`
- [ ] Step 4: 启动 web-api 验证 API
- [ ] Step 5: 启动 web-ui 验证前端
- [ ] Step 6: 运行 S01AgentLoop 验证 DeepSeek 调用
- [ ] Step 7: Commit
