<template>
  <div class="session-detail" v-if="session">
    <div class="header">
      <router-link to="/sessions" class="back">&larr; Back</router-link>
      <h2>{{ session.id?.toUpperCase() }}: {{ session.title }}</h2>
      <p class="insight">"{{ session.insight }}"</p>
    </div>
    <div class="content-grid">
      <div class="doc-panel" ref="docPanel">
        <h3>Documentation</h3>
        <div class="markdown" v-html="docHtml"></div>
      </div>
      <div class="code-panel">
        <h3>Java Source</h3>
        <pre class="code-block"><code class="language-java" v-html="highlightedSource"></code></pre>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch, computed, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import { fetchSession, fetchSessionSource, fetchDoc } from '../api'
import { marked } from 'marked'
import Prism from 'prismjs'
import 'prismjs/components/prism-java'
import 'prismjs/components/prism-bash'
import 'prismjs/components/prism-json'
import 'prismjs/components/prism-python'
import 'prismjs/components/prism-yaml'

const route = useRoute()
const session = ref<any>(null)
const source = ref('')
const docHtml = ref('')
const docPanel = ref<HTMLElement | null>(null)

const highlightedSource = computed(() => {
  if (!source.value) return ''
  try {
    return Prism.highlight(source.value, Prism.languages.java, 'java')
  } catch {
    return source.value.replace(/</g, '&lt;').replace(/>/g, '&gt;')
  }
})

async function loadData(id: string) {
  try {
    session.value = await fetchSession(id)
    const srcData = await fetchSessionSource(id)
    source.value = srcData.source || ''
    const docData = await fetchDoc(id)
    docHtml.value = marked(docData.content || '') as string
    // Highlight code blocks in documentation after DOM update
    await nextTick()
    if (docPanel.value) {
      docPanel.value.querySelectorAll('pre code').forEach((block) => {
        // Try to detect language from class
        const cls = block.className || ''
        const langMatch = cls.match(/language-(\w+)/)
        const lang = langMatch ? langMatch[1] : 'java'
        if (Prism.languages[lang]) {
          block.innerHTML = Prism.highlight(block.textContent || '', Prism.languages[lang], lang)
        }
      })
    }
  } catch (e) {
    console.error('Failed to load session', e)
  }
}

onMounted(() => loadData(route.params.id as string))
watch(() => route.params.id, (id) => { if (id) loadData(id as string) })
</script>

<style scoped>
.header { margin-bottom: 2rem; }
.back { color: #4fc3f7; text-decoration: none; font-size: 0.9rem; }
.header h2 { color: #4fc3f7; margin: 0.5rem 0; }
.insight { color: #888; font-style: italic; }
.content-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; }
@media (max-width: 900px) { .content-grid { grid-template-columns: 1fr; } }
.doc-panel, .code-panel { background: #16213e; border: 1px solid #0f3460; border-radius: 12px; padding: 1.5rem; overflow: auto; max-height: 70vh; }
.doc-panel h3, .code-panel h3 { color: #4fc3f7; margin-bottom: 1rem; font-size: 1rem; }
.markdown { color: #ccc; line-height: 1.7; }
.markdown :deep(h1), .markdown :deep(h2), .markdown :deep(h3) { color: #4fc3f7; }
.markdown :deep(code) { background: #0f3460; padding: 2px 6px; border-radius: 4px; font-size: 0.85rem; }
.markdown :deep(pre) { background: #0d1b2a; padding: 1rem; border-radius: 8px; overflow-x: auto; }
.code-block { background: #0d1b2a; padding: 1rem; border-radius: 8px; overflow-x: auto; font-size: 0.8rem; color: #ccc; white-space: pre; line-height: 1.5; }
</style>
