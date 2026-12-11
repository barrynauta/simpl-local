<script setup lang="ts">
import Button from 'primevue/button';
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { session } from './auth';
import NotificationArea from './components/NotificationArea.vue';

const { t } = useI18n();
const username = computed(() => session().username());
</script>

<template>
  <div class="min-h-screen bg-gray-50 text-gray-900">
    <header class="flex items-center justify-between bg-blue-900 px-6 py-3 text-white">
      <RouterLink to="/" class="text-lg font-semibold">{{ t('app.title') }}</RouterLink>
      <div class="flex items-center gap-3">
        <span data-testid="username">{{ username }}</span>
        <Button size="small" severity="secondary" :label="t('app.logout')" @click="session().logout()" />
      </div>
    </header>
    <main class="mx-auto max-w-7xl p-6">
      <NotificationArea class="mb-4" />
      <RouterView />
    </main>
  </div>
</template>
