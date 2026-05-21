<template>
  <div class="home">
    <section class="hero">
      <h1>Learn Claude Code</h1>
      <p class="subtitle">Java Edition — 12 个渐进式课程，拆解 AI Coding Agent 的架构原理</p>
      <p class="desc">
        从最简单的 agent loop 开始，每节课只增加一个 harness 机制，
        直到构建出完整的 AI 编程助手。
      </p>
      <router-link to="/sessions" class="cta-btn">开始学习</router-link>
    </section>

    <section class="features">
      <div class="feature-card">
        <h3>🔄 Agent Loop</h3>
        <p>理解 while(tool_use) 核心循环</p>
      </div>
      <div class="feature-card">
        <h3>🛠️ Tool System</h3>
        <p>工具注册、分发与安全执行</p>
      </div>
      <div class="feature-card">
        <h3>🧠 Context Management</h3>
        <p>上下文压缩与无限会话</p>
      </div>
      <div class="feature-card">
        <h3>👥 Multi-Agent</h3>
        <p>团队协作与自主决策</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.hero { text-align: center; padding: 4rem 0 3rem; }
.hero h1 { font-size: 3rem; color: #4fc3f7; margin-bottom: 0.5rem; }
.subtitle { font-size: 1.2rem; color: #aaa; margin-bottom: 1rem; }
.desc { max-width: 600px; margin: 0 auto 2rem; color: #888; line-height: 1.6; }
.cta-btn { display: inline-block; padding: 0.8rem 2rem; background: #4fc3f7; color: #1a1a2e; border-radius: 8px; text-decoration: none; font-weight: bold; transition: background 0.2s; }
.cta-btn:hover { background: #81d4fa; }
.features { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 1.5rem; margin-top: 2rem; }
.feature-card { background: #16213e; border: 1px solid #0f3460; border-radius: 12px; padding: 1.5rem; }
.feature-card h3 { margin-bottom: 0.5rem; color: #4fc3f7; }
.feature-card p { color: #aaa; font-size: 0.9rem; }
</style>
