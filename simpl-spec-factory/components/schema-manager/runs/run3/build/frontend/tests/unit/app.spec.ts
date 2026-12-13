import { describe, expect, it } from 'vitest'
import App from '@/App.vue'
import { flushPromises, jsonResponse, mountView, stubFetch } from './helpers'
import { fakeAuth } from './setup'

describe('App shell', () => {
  it('shows the user, the list and logs out', async () => {
    stubFetch(() =>
      jsonResponse({
        status: 200,
        body: { page: 1, totalPages: 0, total: 0, pageSize: 20, next: null, metadata: [] },
      }),
    )
    const { wrapper } = await mountView(App, '/')
    await flushPromises()
    expect(wrapper.find('[data-testid="username"]').text()).toBe('ga-admin')
    expect(wrapper.text()).toContain('Schemas')
    await wrapper.find('[data-testid="logout"]').trigger('click')
    expect(fakeAuth.logout).toHaveBeenCalled()
    document.body.innerHTML = ''
  })
})
