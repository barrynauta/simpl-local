<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'
import { session } from './auth'
import { onBeforeUnload } from './guard'
import { t } from './texts'

onMounted(() => window.addEventListener('beforeunload', onBeforeUnload))
onBeforeUnmount(() => window.removeEventListener('beforeunload', onBeforeUnload))
</script>

<template>
  <header class="flex items-center justify-between border-b border-slate-300 bg-white px-6 py-3">
    <span class="text-lg font-semibold" data-testid="app-title">{{ t('app.title') }}</span>
    <span data-testid="app-user">{{ t('app.user', { userName: session.name, role: session.roleLabel }) }}</span>
  </header>
  <main class="mx-auto max-w-6xl p-6">
    <router-view />
  </main>
</template>
