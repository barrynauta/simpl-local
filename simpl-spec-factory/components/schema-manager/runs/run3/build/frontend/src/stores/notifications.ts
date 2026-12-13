import { defineStore } from 'pinia'
import { ref } from 'vue'

export type NotificationVariant = 'success' | 'danger' | 'info'

export interface Notification {
  id: number
  variant: NotificationVariant
  title: string
  message: string
}

/** Toast notifications for list actions and downloads (D32, D33, D35). */
export const useNotificationStore = defineStore('notifications', () => {
  const items = ref<Notification[]>([])
  let next = 1

  function push(variant: NotificationVariant, title: string, message: string, timeoutMs = 8000): number {
    const id = next++
    items.value.push({ id, variant, title, message })
    if (timeoutMs > 0) {
      setTimeout(() => dismiss(id), timeoutMs)
    }
    return id
  }

  function dismiss(id: number): void {
    items.value = items.value.filter((item) => item.id !== id)
  }

  return {
    items,
    push,
    dismiss,
    success: (title: string, message: string) => push('success', title, message),
    error: (title: string, message: string) => push('danger', title, message),
  }
})
