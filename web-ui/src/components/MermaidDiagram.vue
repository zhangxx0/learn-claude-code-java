<template>
  <div class="mermaid-container" ref="container"></div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'

const props = defineProps<{ definition: string }>()
const container = ref<HTMLElement | null>(null)

async function render() {
  if (!container.value || !props.definition) return
  // Use mermaid CDN if available
  const w = window as any
  if (w.mermaid) {
    const { svg } = await w.mermaid.render('mermaid-' + Date.now(), props.definition)
    container.value.innerHTML = svg
  } else {
    container.value.innerHTML = '<pre>' + props.definition + '</pre>'
  }
}

onMounted(render)
watch(() => props.definition, render)
</script>

<style scoped>
.mermaid-container { background: #16213e; border-radius: 8px; padding: 1rem; overflow-x: auto; }
.mermaid-container :deep(svg) { max-width: 100%; }
</style>
