import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/', component: () => import('../views/HomeView.vue') },
  { path: '/sessions', component: () => import('../views/SessionListView.vue') },
  { path: '/sessions/:id', component: () => import('../views/SessionDetailView.vue') },
  { path: '/playground', component: () => import('../views/PlaygroundView.vue') },
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})
