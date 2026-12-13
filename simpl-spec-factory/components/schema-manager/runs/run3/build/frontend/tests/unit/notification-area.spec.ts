import { describe, expect, it, vi } from 'vitest'
import NotificationArea from '@/components/NotificationArea.vue'
import { useNotificationStore } from '@/stores/notifications'
import { flushPromises, mountView } from './helpers'

describe('notifications', () => {
  it('shows each notification as a toast', async () => {
    await mountView(NotificationArea, '/')
    const store = useNotificationStore()
    store.success('Success', 'Schema status changed')
    store.error('Download Error', 'detail')
    await flushPromises()
    expect(document.body.textContent).toContain('Schema status changed')
    expect(document.body.textContent).toContain('Download Error')
    document.body.innerHTML = ''
  })

  it('removes a notification after its timeout or when dismissed', async () => {
    vi.useFakeTimers()
    await mountView(NotificationArea, '/')
    const store = useNotificationStore()
    store.success('Success', 'x')
    expect(store.items).toHaveLength(1)
    vi.advanceTimersByTime(9000)
    expect(store.items).toHaveLength(0)
    const id = store.push('info', 'Info', 'kept', 0)
    store.dismiss(id)
    expect(store.items).toHaveLength(0)
    vi.useRealTimers()
    document.body.innerHTML = ''
  })
})
