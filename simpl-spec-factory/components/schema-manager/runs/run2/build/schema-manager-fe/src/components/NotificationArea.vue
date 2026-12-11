<script setup lang="ts">
import Message from 'primevue/message';
import { useI18n } from 'vue-i18n';
import { useNotifications } from '../stores/notifications';

const notifications = useNotifications();
const { t } = useI18n();
</script>

<template>
  <div class="flex flex-col gap-2" aria-live="polite" data-testid="notifications">
    <Message
      v-for="item in notifications.items"
      :key="item.id"
      :severity="item.severity"
      :data-testid="`notification-${item.severity}`"
    >
      <div class="flex items-start justify-between gap-4">
        <div>
          <strong class="notification-summary">{{ item.summary }}</strong>
          <div class="notification-detail">{{ item.detail }}</div>
        </div>
        <button
          type="button"
          class="text-sm underline"
          :aria-label="t('app.dismiss')"
          @click="notifications.dismiss(item.id)"
        >
          {{ t('app.dismiss') }}
        </button>
      </div>
    </Message>
  </div>
</template>
