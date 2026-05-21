<template>
  <div class="code-viewer">
    <div class="toolbar">
      <span class="filename">{{ filename }}</span>
      <button @click="copy" class="copy-btn">Copy</button>
    </div>
    <pre class="code"><code>{{ code }}</code></pre>
  </div>
</template>

<script setup lang="ts">
defineProps<{ code: string; filename?: string }>()

function copy() {
  // handled by parent if needed
}
</script>

<style scoped>
.code-viewer { background: #0d1b2a; border-radius: 8px; overflow: hidden; }
.toolbar { display: flex; justify-content: space-between; align-items: center; padding: 0.5rem 1rem; background: #16213e; border-bottom: 1px solid #0f3460; }
.filename { font-size: 0.8rem; color: #4fc3f7; }
.copy-btn { font-size: 0.75rem; padding: 2px 8px; background: #0f3460; color: #aaa; border: none; border-radius: 4px; cursor: pointer; }
.code { padding: 1rem; overflow-x: auto; font-size: 0.8rem; color: #ccc; line-height: 1.5; margin: 0; }
</style>
