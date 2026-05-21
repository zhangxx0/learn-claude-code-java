<template>
  <div class="chat-panel">
    <div class="messages" ref="messagesEl">
      <div v-for="(msg, i) in messages" :key="i" :class="['msg', msg.role]">
        <span class="role">{{ msg.role }}</span>
        <span class="text">{{ msg.content }}</span>
      </div>
    </div>
    <div class="input-row">
      <input v-model="input" @keyup.enter="$emit('send', input); input = ''" placeholder="Type a message..." />
      <button @click="$emit('send', input); input = ''">Send</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'

defineProps<{ messages: { role: string; content: string }[] }>()
defineEmits<{ send: [content: string] }>()

const input = ref('')
const messagesEl = ref<HTMLElement | null>(null)
</script>

<style scoped>
.chat-panel { display: flex; flex-direction: column; height: 100%; }
.messages { flex: 1; overflow-y: auto; padding: 1rem; }
.msg { margin-bottom: 0.5rem; }
.role { font-size: 0.7rem; color: #4fc3f7; text-transform: uppercase; }
.text { display: block; color: #ccc; font-size: 0.85rem; }
.input-row { display: flex; gap: 0.5rem; padding: 0.5rem; border-top: 1px solid #0f3460; }
.input-row input { flex: 1; padding: 0.5rem; background: #0d1b2a; border: 1px solid #0f3460; border-radius: 6px; color: #eee; }
.input-row button { padding: 0.5rem 1rem; background: #4fc3f7; color: #1a1a2e; border: none; border-radius: 6px; cursor: pointer; }
</style>
