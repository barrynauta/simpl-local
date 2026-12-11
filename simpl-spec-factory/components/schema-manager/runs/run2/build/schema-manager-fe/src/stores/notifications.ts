import { defineStore } from 'pinia';
import { ref } from 'vue';

export type Severity = 'success' | 'info' | 'warn' | 'error';

export interface Notification {
  id: number;
  severity: Severity;
  summary: string;
  detail: string;
}

/** Notifications shown at the top of every page; they survive navigation (D32). */
export const useNotifications = defineStore('notifications', () => {
  const items = ref<Notification[]>([]);
  let nextId = 1;

  function push(severity: Severity, summary: string, detail: string, lifetimeMs = 8000): number {
    const id = nextId++;
    items.value.push({ id, severity, summary, detail });
    if (lifetimeMs > 0) {
      setTimeout(() => dismiss(id), lifetimeMs);
    }
    return id;
  }

  function dismiss(id: number): void {
    items.value = items.value.filter((item) => item.id !== id);
  }

  function clear(): void {
    items.value = [];
  }

  return { items, push, dismiss, clear };
});
