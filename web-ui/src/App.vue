<template>
  <div id="app">
    <nav class="navbar">
      <router-link to="/" class="brand">Learn Claude Code (Java)</router-link>
      <div class="nav-links">
        <router-link to="/sessions">Sessions</router-link>
        <router-link to="/playground">Playground</router-link>
      </div>
    </nav>
    <main class="container">
      <router-view />
    </main>
  </div>
</template>

<style>
* { margin: 0; padding: 0; box-sizing: border-box; }
body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; background: #1a1a2e; color: #eee; }
.navbar { display: flex; align-items: center; justify-content: space-between; padding: 1rem 2rem; background: #16213e; border-bottom: 1px solid #0f3460; }
.brand { color: #4fc3f7; text-decoration: none; font-size: 1.2rem; font-weight: bold; }
.nav-links a { color: #aaa; text-decoration: none; margin-left: 1.5rem; transition: color 0.2s; }
.nav-links a:hover, .nav-links a.router-link-active { color: #4fc3f7; }
.container { max-width: 1200px; margin: 0 auto; padding: 2rem; }
</style>
