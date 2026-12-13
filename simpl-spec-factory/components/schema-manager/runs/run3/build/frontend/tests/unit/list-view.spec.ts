import { afterEach, describe, expect, it } from 'vitest'
import SchemaListView from '@/views/SchemaListView.vue'
import { useNotificationStore } from '@/stores/notifications'
import { useSchemaListStore } from '@/stores/schemas'
import { flushPromises, jsonResponse, mountView, problem, stubFetch } from './helpers'
import { fakeAuth } from './setup'

const page = (metadata: unknown[], total = metadata.length) => ({
  page: 1,
  totalPages: 1,
  total,
  pageSize: 20,
  next: null,
  metadata,
})
const item = (name: string, status = 'PUBLISHED', schemaType = 'RESOURCE') => ({
  name,
  title: `${name} title`,
  description: 'd',
  resourceType: schemaType === 'RESOURCE' ? 'Data' : undefined,
  schemaType,
  version: '1',
  changelog: 'c',
  status,
})

afterEach(() => {
  document.body.innerHTML = ''
})

describe('schema list', () => {
  it('shows the schemas of the page without Creator columns', async () => {
    const fetchMock = stubFetch(() =>
      jsonResponse({ status: 200, body: page([item('Alpha'), item('Beta', 'REVOKED')]) }),
    )
    const { wrapper } = await mountView(SchemaListView, '/')
    expect(fetchMock.mock.calls[0][0]).toBe('/v1/schemas?schemaType=RESOURCE&page=1&pageSize=20')
    expect(wrapper.text()).toContain('Alpha title')
    expect(wrapper.text()).not.toContain('Creator')
    expect(wrapper.find('[data-testid="revoke-Alpha"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="revoke-Beta"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Publish')
  })

  it('shows the empty text with the headers and hides the paging controls (SIMPL-32790)', async () => {
    stubFetch(() => jsonResponse({ status: 200, body: page([]) }))
    const { wrapper } = await mountView(SchemaListView, '/')
    expect(wrapper.find('[data-testid="list-empty"]').text()).toBe('No schemas found.')
    expect(wrapper.text()).toContain('Latest version')
    expect(wrapper.find('[data-testid="schema-paginator-nav"]').exists()).toBe(false)
  })

  it('shows the key columns, a link on the name and named paging buttons (SIMPL-32790, WCAG 4.1.2)', async () => {
    stubFetch(() =>
      jsonResponse({ status: 200, body: page([{ ...item('Alpha'), created: '2026-01-01T10:00:00Z' }], 30) }),
    )
    const { wrapper, router } = await mountView(SchemaListView, '/')
    await flushPromises()
    const headers = wrapper.findAll('th').map((th) => th.text())
    for (const header of [
      'Schema name',
      'Title',
      'Description',
      'Resource type',
      'Schema type',
      'Latest version',
      'Status',
      'Creation date',
    ]) {
      expect(headers).toContain(header)
    }
    const nav = wrapper.find('[data-testid="schema-paginator-nav"]')
    expect(nav.exists()).toBe(true)
    for (const [id, label] of [
      ['first-page', 'First page'],
      ['prev-page', 'Previous page'],
      ['next-page', 'Next page'],
      ['last-page', 'Last page'],
    ]) {
      expect(nav.find(`#schema-paginator-${id}`).attributes('aria-label')).toBe(label)
    }
    const link = wrapper.find('[data-testid="name-Alpha"]')
    expect(link.element.tagName).toBe('A')
    await link.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/schemas/Alpha?schemaType=RESOURCE')
  })

  it('shows the load error text and no table (D32)', async () => {
    stubFetch(() =>
      jsonResponse({
        status: 503,
        body: problem('urn:problem-type:simpl:serviceUnavailable', 503, 'Service Unavailable'),
      }),
    )
    const { wrapper } = await mountView(SchemaListView, '/')
    expect(wrapper.find('[data-testid="list-error"]').text()).toBe(
      'Could not load schemas. Please try again later.',
    )
    expect(wrapper.find('[data-testid="schema-table"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="filters"]').exists()).toBe(false)
  })

  it('disables and clears the resource type for SEARCH (D34)', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: page([]) }))
    const { wrapper } = await mountView(SchemaListView, '/')
    await wrapper.find('[data-testid="filter-resource-type"]').setValue('Data')
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toContain('resourceType=Data')
    await wrapper.find('[data-testid="filter-schema-type"]').setValue('SEARCH')
    await flushPromises()
    const select = wrapper.find('[data-testid="filter-resource-type"]').element as HTMLSelectElement
    expect(select.disabled).toBe(true)
    expect(select.value).toBe('')
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe('/v1/schemas?schemaType=SEARCH&page=1&pageSize=20')
    await wrapper.find('[data-testid="filter-status"]').setValue('REVOKED')
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe(
      '/v1/schemas?status=REVOKED&schemaType=SEARCH&page=1&pageSize=20',
    )
  })

  it('pages through the list', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: page([item('Alpha')], 45) }))
    const { wrapper } = await mountView(SchemaListView, '/')
    const vm = wrapper.vm as unknown as { onPage: (n: number) => void; onPageSize: (n: string) => void }
    vm.onPage(3)
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe('/v1/schemas?schemaType=RESOURCE&page=3&pageSize=20')
    vm.onPageSize('50')
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe('/v1/schemas?schemaType=RESOURCE&page=1&pageSize=50')
  })

  it('revokes after confirmation and shows the decided success text (D33)', async () => {
    const fetchMock = stubFetch((url, init) =>
      init?.method === 'PATCH'
        ? jsonResponse({ status: 200, body: { status: 'REVOKED' } })
        : jsonResponse({ status: 200, body: page([item('Alpha')]) }),
    )
    const { wrapper } = await mountView(SchemaListView, '/')
    await wrapper.find('[data-testid="revoke-Alpha"]').trigger('click')
    await flushPromises()
    expect(document.body.querySelector('[data-testid="revoke-question"]')?.textContent).toBe(
      'Do you want to revoke "Alpha"?',
    )
    ;(document.body.querySelector('[data-testid="revoke-confirm"]') as HTMLElement).click()
    await flushPromises()
    expect(
      fetchMock.mock.calls.some(
        ([url, init]) => url === '/v1/schemas/Alpha?schemaType=RESOURCE' && init?.method === 'PATCH',
      ),
    ).toBe(true)
    expect(useNotificationStore().items[0]).toMatchObject({
      title: 'Success',
      message: 'Schema status changed',
    })
  })

  it('does nothing on Cancel', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: page([item('Alpha')]) }))
    const { wrapper } = await mountView(SchemaListView, '/')
    await wrapper.find('[data-testid="revoke-Alpha"]').trigger('click')
    await flushPromises()
    ;(document.body.querySelector('[data-testid="revoke-cancel"]') as HTMLElement).click()
    await flushPromises()
    expect(fetchMock.mock.calls.every(([, init]) => init?.method !== 'PATCH')).toBe(true)
  })

  it('shows a revoke error as an error notification', async () => {
    stubFetch((url, init) =>
      init?.method === 'PATCH'
        ? jsonResponse({
            status: 409,
            body: problem(
              'urn:problem-type:simpl:conflict',
              409,
              'Conflict',
              'Schema is already in status REVOKED',
            ),
          })
        : jsonResponse({ status: 200, body: page([item('Alpha')]) }),
    )
    const { wrapper } = await mountView(SchemaListView, '/')
    const vm = wrapper.vm as unknown as {
      askRevoke: (i: unknown) => void
      confirmRevoke: () => Promise<void>
    }
    vm.askRevoke(item('Alpha'))
    await vm.confirmRevoke()
    expect(useNotificationStore().items[0]).toMatchObject({
      variant: 'danger',
      title: 'Conflict',
      message: 'Schema is already in status REVOKED',
    })
  })

  it('disables the write actions without GA_SCHEMA_ADMIN (D26)', async () => {
    fakeAuth.roleList = ['GA_SCHEMA_VIEWER']
    stubFetch(() => jsonResponse({ status: 200, body: page([item('Alpha')]) }))
    const { wrapper } = await mountView(SchemaListView, '/')
    expect(wrapper.find('[data-testid="create-schema"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="revoke-Alpha"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="no-write-role"]').exists()).toBe(true)
  })

  it('downloads the latest content as {name}.ttl (D35)', async () => {
    const clicked: string[] = []
    const original = HTMLAnchorElement.prototype.click
    HTMLAnchorElement.prototype.click = function () {
      clicked.push(this.download)
    }
    stubFetch((url) =>
      url.startsWith('/v1/schemas?')
        ? jsonResponse({ status: 200, body: page([item('Alpha')]) })
        : new Response('ttl', { status: 200, headers: { 'Content-Type': 'text/turtle' } }),
    )
    const { wrapper } = await mountView(SchemaListView, '/')
    await wrapper.find('[data-testid="download-Alpha"]').trigger('click')
    await flushPromises()
    HTMLAnchorElement.prototype.click = original
    expect(clicked).toEqual(['Alpha.ttl'])
    expect(useNotificationStore().items[0].message).toBe('Schema "Alpha" has been downloaded successfully')
  })

  it('opens the versions of a schema', async () => {
    stubFetch(() => jsonResponse({ status: 200, body: page([item('Alpha', 'PUBLISHED', 'SEARCH')]) }))
    const { wrapper, router } = await mountView(SchemaListView, '/')
    await wrapper.find('[data-testid="view-Alpha"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/schemas/Alpha?schemaType=SEARCH')
    expect(useSchemaListStore().find('Alpha', 'SEARCH')?.title).toBe('Alpha title')
  })

  it('shows the create success message after a create (D32)', async () => {
    stubFetch(() => jsonResponse({ status: 200, body: page([]) }))
    await mountView(SchemaListView, '/?created=NewOne')
    expect(useNotificationStore().items[0]).toMatchObject({
      title: 'Success',
      message: 'Schema "NewOne" created',
    })
  })

  it('treats an unexpected error as a load error', async () => {
    stubFetch(() => {
      throw new Error('boom')
    })
    const { wrapper } = await mountView(SchemaListView, '/')
    expect(wrapper.find('[data-testid="list-error"]').exists()).toBe(true)
  })
})
