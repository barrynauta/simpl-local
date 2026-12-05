<script setup lang="ts">
import { computed } from 'vue'
import { session, shownRole, userName } from './auth'
import { t } from './texts'

const who = computed(() => (session.user ? t('app.user', { userName: userName(), role: shownRole() }) : ''))
</script>

<template>
  <header class="flex items-center justify-between bg-slate-800 px-6 py-3 text-white">
    <span class="text-lg font-semibold">{{ t('app.title') }}</span>
    <span v-if="who" data-testid="current-user" class="text-sm">{{ who }}</span>
  </header>
  <main class="mx-auto max-w-6xl p-6">
    <router-view />
  </main>
</template>
