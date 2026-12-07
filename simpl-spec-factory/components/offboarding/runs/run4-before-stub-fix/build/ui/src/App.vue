<script setup lang="ts">
import { computed } from 'vue'
import { t } from './texts'
import { app } from './state'
import { displayRole } from './auth'

const userText = computed(() =>
  app.auth ? t('app.user', { userName: app.auth.user.userName, role: displayRole(app.auth.user.roles) }) : '',
)
</script>

<template>
  <header class="flex items-center justify-between border-b border-gray-300 bg-gray-50 px-4 py-3">
    <span class="text-lg font-bold" data-testid="app-title">{{ t('app.title') }}</span>
    <span data-testid="app-user" class="text-sm">{{ userText }}</span>
  </header>
  <main class="mx-auto max-w-6xl p-4">
    <router-view />
  </main>
</template>
