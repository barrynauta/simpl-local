<script setup lang="ts">
import { watch } from 'vue'
import Toast from 'primevue/toast'
import { useToast } from 'primevue/usetoast'
import { useNotificationStore, type Notification } from '@/stores/notifications'

/**
 * Shows the notifications as PrimeVue toasts (the component SToastNotification of @simpl/vue-components wraps;
 * that wrapper cannot be used from an application, see documents/NOTES.md).
 */
const notifications = useNotificationStore()
const toast = useToast()
const severity: Record<Notification['variant'], 'success' | 'error' | 'info'> = {
  success: 'success',
  danger: 'error',
  info: 'info',
}
const shown = new Set<number>()

watch(
  () => notifications.items.map((item) => item.id),
  () => {
    for (const item of notifications.items) {
      if (!shown.has(item.id)) {
        shown.add(item.id)
        toast.add({ severity: severity[item.variant], summary: item.title, detail: item.message, life: 7000 })
      }
    }
  },
  { immediate: true },
)
</script>

<template>
  <div aria-live="polite" data-testid="notifications">
    <Toast position="top-right" />
  </div>
</template>
