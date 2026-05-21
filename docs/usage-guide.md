# learn-claude-code-java 使用指南

## 环境准备

### 前置条件

- **JDK 21**（你的系统路径如下，其他机器请替换为实际路径）
- **Maven 3.9+**
- **Node.js 18+**（前端）

### 项目目录

```
E:\Project\learn-claude-code\learn-claude-code-java\
```

---

## 快速启动（推荐：使用脚本）

项目根目录提供了 3 个 `.bat` 脚本，内置 JDK 21 路径，双击即可运行，无需手动配置环境变量。

| 脚本 | 用途 | 使用方式 |
|------|------|----------|
| `build.bat` | 编译整个项目 | 双击运行，首次使用或修改代码后执行 |
| `run.bat` | 交互式运行 Agent Session | 双击运行，输入数字选择 Session |
| `start-web.bat` | 一键启动 Web 前后端 + 打开浏览器 | 双击运行，自动启动后端和前端 |

### 使用步骤

1. **首次编译**：双击 `build.bat`，等待 `Build complete!` 提示
2. **运行 Agent**：双击 `run.bat`，看到菜单后输入数字（1-13）选择 Session
3. **启动 Web 平台**：双击 `start-web.bat`，自动打开浏览器访问学习平台

---

## 手动启动（配置 JDK 21 环境变量）

如果你更习惯手动操作，或需要在 IDE 终端中运行：

### 设置 JDK 21 环境变量

每次打开新终端时需要执行（或加入系统环境变量）：

```powershell
$env:JAVA_HOME = "C:\Users\zhangxinxin4\.vscode\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

验证：

```powershell
java -version
# 应输出: openjdk version "21.0.10"
```

---

## 一、编译项目

**方式 A（脚本）**：双击 `build.bat`

**方式 B（手动）**：

```powershell
cd E:\Project\learn-claude-code\learn-claude-code-java
mvn clean install -DskipTests
```

---

## 二、启动 Web 学习平台

**方式 A（脚本）**：双击 `start-web.bat`，自动启动前后端并打开浏览器。

**方式 B（手动）**：

### 1. 启动后端 API（Spring Boot，端口 8080）

```powershell
cd E:\Project\learn-claude-code\learn-claude-code-java
mvn spring-boot:run -pl web-api
```

启动成功后会看到：
```
Started WebApiApplication in x.xx seconds
```

保持此终端运行，不要关闭。

### 2. 启动前端（Vue 3 + Vite，端口 5173）

打开**另一个终端**：

```powershell
cd E:\Project\learn-claude-code\learn-claude-code-java\web-ui
npm install    # 仅首次需要
npx vite --port 5173
```

启动成功后会看到：
```
VITE v5.x.x ready in xxx ms
➜  Local:   http://localhost:5173/
```

### 3. 访问页面

浏览器打开 **http://localhost:5173**

页面功能：
- **首页**：项目介绍 + 特性卡片
- **Sessions**：12 个 session 卡片列表，点击进入详情
- **Session 详情**：左侧 Markdown 文档 + 右侧 Java 源码（带语法高亮）
- **Playground**：通过 WebSocket 与 Agent 实时交互

### 4. 停止服务

- 后端：在运行 `mvn spring-boot:run` 的终端按 `Ctrl+C`
- 前端：在运行 `npx vite` 的终端按 `Ctrl+C`

---

## 三、命令行交互式运行 Agent Sessions

这是核心学习方式——直接在终端与 AI Agent 对话。

**方式 A（脚本）**：双击 `run.bat`，看到菜单后输入数字选择 Session：

```
============================================
  learn-claude-code-java Launcher
============================================

  [1] S01 Agent Loop
  [2] S02 Tool Use
  [3] S03 TodoWrite
  ...
  [13] Full Agent (all combined)
  [14] Web Backend (port 8080)

Select [1-14]:
```

**方式 B（手动）**：

### 通用启动命令

```powershell
cd E:\Project\learn-claude-code\learn-claude-code-java
mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.<类名>"
```

### 各 Session 启动命令

| Session | 命令 |
|---------|------|
| S01 Agent Loop | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S01AgentLoop"` |
| S02 Tool Use | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S02ToolUse"` |
| S03 TodoWrite | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S03TodoWrite"` |
| S04 Subagent | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S04Subagent"` |
| S05 Skill Loading | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S05SkillLoading"` |
| S06 Context Compact | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S06ContextCompact"` |
| S07 Task System | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S07TaskSystem"` |
| S08 Background Tasks | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S08BackgroundTasks"` |
| S09 Agent Teams | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S09AgentTeams"` |
| S10 Team Protocols | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S10TeamProtocols"` |
| S11 Autonomous Agents | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S11AutonomousAgents"` |
| S12 Worktree Isolation | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.session.S12WorktreeTaskIsolation"` |
| 综合版 | `mvn exec:java -pl agents-core "-Dexec.mainClass=com.learn.agent.SFullAgent"` |

### 交互方式

启动后会看到提示符（如 `s01 >>`），直接输入指令：

```
s01 >> Create a file called hello.py that prints "Hello, World!"
```

Agent 会调用工具执行命令，并返回结果。

**退出**：输入 `q` 或 `exit`，或按 `Ctrl+C`

### 推荐试玩 Prompt

**S01/S02（基础工具）：**
```
Create a file called hello.py that prints "Hello, World!"
List all files in this directory
What is the current git branch?
Create a directory called test_output and write 3 files in it
```

**S03（任务追踪）：**
```
Create a Java project with 3 classes: Main, Calculator, and CalculatorTest
```
观察 agent 如何用 todo 工具规划和追踪进度。

**S04（子代理）：**
```
Analyze the project structure and summarize what each module does
```
观察 agent 如何委派子任务给 subagent。

**S07（持久化任务）：**
```
Plan a refactoring of the tool system into 5 tasks with dependencies
```
观察 `.tasks/` 目录下生成的 JSON 文件。

**S09（多 Agent 团队）：**
```
Spawn a teammate called "coder" with role "backend" to create a REST API
```
输入 `/team` 查看团队状态，`/inbox` 查看收件箱。

---

## 四、API Key 配置

项目根目录的 `.env` 文件：

```properties
ANTHROPIC_API_KEY=your-key-here
ANTHROPIC_BASE_URL=https://api.deepseek.com/anthropic
MODEL_ID=deepseek-chat
```

如需切换模型，修改此文件：

| 提供商 | MODEL_ID | ANTHROPIC_BASE_URL |
|--------|----------|-------------------|
| DeepSeek | deepseek-chat | https://api.deepseek.com/anthropic |
| 智谱 GLM | glm-5 | https://open.bigmodel.cn/api/anthropic |
| MiniMax | MiniMax-M2.5 | https://api.minimaxi.com/anthropic |
| Kimi | kimi-k2.5 | https://api.moonshot.cn/anthropic |

---

## 五、学习路线建议

1. **先看 Web 平台**：浏览 12 个 session 的文档和源码，了解整体架构
2. **从 S01 开始运行**：体验最基础的 agent loop
3. **逐步推进到 S06**：理解工具、任务追踪、子代理、技能加载、上下文压缩
4. **S07-S12 进阶**：持久化任务、后台执行、多 agent 协作、自主决策
5. **运行综合版 SFullAgent**：体验所有机制组合在一起的效果
6. **阅读源码**：每个 session 的 Java 文件都很短，对照 Python 原版理解差异

---

## 六、常见问题

### Q: 编译报错 "无效的目标发行版: 21"
确保设置了 `$env:JAVA_HOME` 指向 JDK 21。

### Q: API 调用报错 401
检查 `.env` 中的 `ANTHROPIC_API_KEY` 是否正确。

### Q: 前端页面空白
确保后端 API 已启动（http://localhost:8080/api/sessions 能返回数据）。

### Q: mvn exec:java 报错 "Unknown lifecycle phase"
注意 `-Dexec.mainClass=...` 需要用双引号包裹（PowerShell 中 `-D` 参数需要引号）。

### Q: S09-S11 团队功能没反应
这些 session 会在 `.team/` 目录创建文件，确保有写入权限。输入 `/team` 查看状态。
