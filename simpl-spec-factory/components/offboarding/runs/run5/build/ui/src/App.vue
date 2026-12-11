<script setup lang="ts">
import { computed } from 'vue'
import { t } from './lib/texts'
import { displayRole, session } from './lib/auth'

const user = computed(() => {
  const s = session()
  const role = displayRole(s)
  return role ? t('app.user', { userName: s.userName, role }) : s.userName
})
</script>

<template>
  <div class="min-h-screen bg-gray-50 text-gray-900">
    <header class="flex flex-wrap items-center justify-between gap-2 border-b border-gray-400 bg-white px-6 py-3">
      <span class="text-lg font-bold">{{ t('app.title') }}</span>
      <span class="text-sm" data-user-line>{{ user }}</span>
    </header>
    <nav class="border-b border-gray-300 bg-white px-6 py-2" :aria-label="t('app.title')">
      <RouterLink to="/identity-provider/participants" class="text-blue-800 underline">{{ t('participants.list.title') }}</RouterLink>
    </nav>
    <main class="mx-auto max-w-6xl px-6 py-6">
      <RouterView />
    </main>
  </div>
</template>
