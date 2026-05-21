<template>
  <div class="session-list">
    <h2>12 Sessions</h2>
    <p class="intro">每节课增加一个 harness 机制，渐进式构建完整 agent</p>
    <div class="grid">
      <router-link
        v-for="session in sessions"
        :key="session.id"
        :to="`/sessions/${session.id}`"
        class="session-card"
      >
        <span class="session-id">{{ session.id.toUpperCase() }}</span>
        <h3>{{ session.title }}</h3>
        <p>{{ session.description }}</p>
        <span class="insight">{{ session.insight }}</span>
      </router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchSessions } from '../api'

const sessions = ref<any[]>([])

onMounted(async () => {
  try {
    sessions.value = await fetchSessions()
  } catch (e) {
    console.error('Failed to fetch sessions', e)
  }
})
</script>

<style scoped>
.session-list h2 { color: #4fc3f7; margin-bottom: 0.5rem; }
.intro { color: #888; margin-bottom: 2rem; }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 1.2rem; }
.session-card { display: block; background: #16213e; border: 1px solid #0f3460; border-radius: 12px; padding: 1.5rem; text-decoration: none; transition: border-color 0.2s, transform 0.2s; }
.session-card:hover { border-color: #4fc3f7; transform: translateY(-2px); }
.session-id { font-size: 0.75rem; color: #4fc3f7; background: #0f3460; padding: 2px 8px; border-radius: 4px; }
.session-card h3 { color: #eee; margin: 0.8rem 0 0.4rem; }
.session-card p { color: #aaa; font-size: 0.9rem; margin-bottom: 0.8rem; }
.insight { font-size: 0.8rem; color: #666; font-style: italic; }
</style>
