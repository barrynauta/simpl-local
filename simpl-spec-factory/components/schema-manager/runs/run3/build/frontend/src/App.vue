<script setup lang="ts">
import { useI18n } from 'vue-i18n'
import { SButton } from '@simpl/vue-components'
import { useSessionStore } from '@/stores/session'
import NotificationArea from '@/components/NotificationArea.vue'

const { t } = useI18n()
const session = useSessionStore()
</script>

<template>
  <div class="min-h-screen">
    <header class="flex items-center justify-between border-b px-6 py-3">
      <RouterLink to="/" class="text-lg font-semibold">{{ t('app.title') }}</RouterLink>
      <div class="flex items-center gap-3 text-sm">
        <span data-testid="username">{{ session.username }}</span>
        <SButton data-testid="logout" variant="flat" size="small" @click="session.logout()">{{
          t('app.logout')
        }}</SButton>
      </div>
    </header>
    <main class="p-6">
      <RouterView />
    </main>
    <NotificationArea />
  </div>
</template>
