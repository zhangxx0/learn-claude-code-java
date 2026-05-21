<template>
  <div class="playground">
    <h2>Agent Playground</h2>
    <p class="desc">通过 WebSocket 与 Java Agent 实时交互</p>
    <div class="chat-container">
      <div class="messages" ref="messagesEl">
        <div v-for="(msg, i) in messages" :key="i" :class="['message', msg.type]">
          <span class="label">{{ msg.type === 'user' ? 'You' : msg.type === 'tool' ? 'Tool' : 'Agent' }}</span>
          <pre class="content">{{ msg.content }}</pre>
        </div>
      </div>
      <div class="input-area">
        <input
          v-model="input"
          @keyup.enter="send"
          placeholder="输入指令..."
          :disabled="!connected"
        />
        <button @click="send" :disabled="!connected || !input.trim()">Send</button>
      </div>
      <div class="status" :class="{ online: connected }">
        {{ connected ? 'Connected' : 'Disconnected' }}
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick } from 'vue'

const messages = ref<{ type: string; content: string }[]>([])
const input = ref('')
const connected = ref(false)
const messagesEl = ref<HTMLElement | null>(null)
let ws: WebSocket | null = null

function connect() {
  const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
  ws = new WebSocket(`${protocol}//${location.host}/ws/agent`)
  ws.onopen = () => { connected.value = true }
  ws.onclose = () => { connected.value = false }
  ws.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      if (data.type === 'response') {
        messages.value.push({ type: 'agent', content: data.content })
      } else if (data.type === 'tool_call') {
        messages.value.push({ type: 'tool', content: `[${data.tool}] ${data.input}` })
      } else if (data.type === 'tool_result') {
        messages.value.push({ type: 'tool', content: `→ ${data.output}` })
      } else if (data.type === 'error') {
        messages.value.push({ type: 'agent', content: `Error: ${data.message}` })
      }
      scrollToBottom()
    } catch (e) { /* ignore */ }
  }
}

function send() {
  if (!ws || !input.value.trim()) return
  messages.value.push({ type: 'user', content: input.value })
  ws.send(JSON.stringify({ content: input.value }))
  input.value = ''
  scrollToBottom()
}

async function scrollToBottom() {
  await nextTick()
  if (messagesEl.value) messagesEl.value.scrollTop = messagesEl.value.scrollHeight
}

onMounted(connect)
onUnmounted(() => { if (ws) ws.close() })
</script>

<style scoped>
.playground h2 { color: #4fc3f7; }
.desc { color: #888; margin-bottom: 1.5rem; }
.chat-container { background: #16213e; border: 1px solid #0f3460; border-radius: 12px; padding: 1.5rem; }
.messages { height: 400px; overflow-y: auto; margin-bottom: 1rem; padding: 0.5rem; }
.message { margin-bottom: 0.8rem; padding: 0.6rem; border-radius: 8px; }
.message.user { background: #0f3460; }
.message.agent { background: #1a3a5c; }
.message.tool { background: #1a2a3e; border-left: 3px solid #4fc3f7; }
.label { font-size: 0.7rem; color: #4fc3f7; text-transform: uppercase; display: block; margin-bottom: 0.3rem; }
.content { color: #ccc; font-size: 0.85rem; white-space: pre-wrap; word-break: break-word; margin: 0; font-family: 'Fira Code', monospace; }
.input-area { display: flex; gap: 0.5rem; }
.input-area input { flex: 1; padding: 0.7rem 1rem; background: #0d1b2a; border: 1px solid #0f3460; border-radius: 8px; color: #eee; font-size: 0.9rem; outline: none; }
.input-area input:focus { border-color: #4fc3f7; }
.input-area button { padding: 0.7rem 1.5rem; background: #4fc3f7; color: #1a1a2e; border: none; border-radius: 8px; font-weight: bold; cursor: pointer; }
.input-area button:disabled { opacity: 0.5; cursor: not-allowed; }
.status { margin-top: 0.8rem; font-size: 0.75rem; color: #666; }
.status.online { color: #4caf50; }
</style>
