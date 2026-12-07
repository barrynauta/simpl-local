<script setup lang="ts">
import { t } from './lib/texts'
import { session } from './lib/auth'
</script>

<template>
  <header class="flex items-center justify-between bg-blue-900 px-6 py-3 text-white">
    <span class="text-lg font-semibold">{{ t('app.title') }}</span>
    <span data-testid="user">{{ t('app.user', { userName: session.userName, role: session.roles.filter((r) => ['IATTR_M', 'NOTARY', 'T1UAR_M', 'SD_PUBLISHER'].includes(r)).join(', ') }) }}</span>
  </header>
  <main class="mx-auto max-w-6xl p-6"><RouterView /></main>
</template>
