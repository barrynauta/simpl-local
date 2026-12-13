import { afterEach, describe, expect, it } from 'vitest'
import SchemaDetailView from '@/views/SchemaDetailView.vue'
import { useNotificationStore } from '@/stores/notifications'
import { flushPromises, jsonResponse, mountView, problem, stubFetch } from './helpers'
import { fakeAuth } from './setup'

const versions = (total = 2) => ({
  page: 1,
  totalPages: 1,
  total,
  pageSize: 20,
  next: null,
  metadata: [
    {
      name: 'Alpha',
      graphName: null,
      version: '1',
      changelog: 'first',
      created: '2026-01-01T10:00:00Z',
      schemaType: 'RESOURCE',
    },
    {
      name: 'Alpha',
      graphName: null,
      version: '2',
      changelog: 'second',
      created: null,
      schemaType: 'RESOURCE',
    },
  ],
})

afterEach(() => {
  document.body.innerHTML = ''
})

describe('schema detail', () => {
  it('shows schema type and resource type columns, the resource type looked up for a direct link (SIMPL-32787)', async () => {
    const schemas = {
      page: 1,
      totalPages: 1,
      total: 1,
      pageSize: 1000,
      next: null,
      metadata: [
        {
          name: 'Alpha',
          title: 'Alpha title',
          description: 'd',
          resourceType: 'Application',
          schemaType: 'RESOURCE',
          version: '2',
          status: 'PUBLISHED',
        },
      ],
    }
    stubFetch((url) =>
      jsonResponse({ status: 200, body: String(url).includes('/versions') ? versions() : schemas }),
    )
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha?schemaType=RESOURCE', {
      name: 'Alpha',
    })
    await flushPromises()
    const headers = wrapper.findAll('th').map((th) => th.text())
    for (const header of ['Version', 'Schema type', 'Resource type', 'Creation date', 'Latest change']) {
      expect(headers).toContain(header)
    }
    expect(wrapper.find('[data-testid="version-table"]').text()).toContain('Application')
    expect(wrapper.find('[data-testid="schema-summary"]').text()).toContain('Alpha title')
  })

  it('lists the versions with the schema type of the route', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: versions() }))
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha?schemaType=SEARCH', {
      name: 'Alpha',
    })
    expect(fetchMock.mock.calls[0][0]).toBe('/v1/schemas/Alpha/versions?schemaType=SEARCH&page=1&pageSize=20')
    expect(wrapper.find('[data-testid="schema-name"]').text()).toBe('Alpha')
    expect(wrapper.find('[data-testid="schema-type"]').text()).toBe('Federated search schema')
    expect(wrapper.text()).toContain('second')
  })

  it('downloads a version as {name}-{version}.ttl with the decided text (D35)', async () => {
    const names: string[] = []
    const original = HTMLAnchorElement.prototype.click
    HTMLAnchorElement.prototype.click = function () {
      names.push(this.download)
    }
    const fetchMock = stubFetch((url) =>
      url.includes('/versions')
        ? jsonResponse({ status: 200, body: versions() })
        : new Response('ttl', { status: 200, headers: { 'Content-Type': 'text/turtle' } }),
    )
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha', { name: 'Alpha' })
    await wrapper.find('[data-testid="download-version-2"]').trigger('click')
    await flushPromises()
    HTMLAnchorElement.prototype.click = original
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe('/v1/schemas/Alpha/2?schemaType=RESOURCE')
    expect(names).toEqual(['Alpha-2.ttl'])
    expect(useNotificationStore().items[0].message).toBe('Schema "Alpha" version "2" downloaded successfully')
  })

  it('shows the versions load error with the detail', async () => {
    stubFetch(() =>
      jsonResponse({
        status: 404,
        body: problem(
          'urn:problem-type:simpl:notFound',
          404,
          'Resource Not Found',
          "Schema with name 'Alpha' was not found",
        ),
      }),
    )
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha', { name: 'Alpha' })
    expect(wrapper.find('[data-testid="versions-error"]').text()).toContain(
      'Could not load schema versions. Please try again later.',
    )
    expect(wrapper.find('[data-testid="versions-error"]').text()).toContain(
      "Schema with name 'Alpha' was not found",
    )
  })

  it('pages the versions', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: versions(60) }))
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha', { name: 'Alpha' })
    const vm = wrapper.vm as unknown as { onPage: (n: number) => void; onPageSize: (n: string) => void }
    vm.onPage(2)
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe(
      '/v1/schemas/Alpha/versions?schemaType=RESOURCE&page=2&pageSize=20',
    )
    vm.onPageSize('10')
    await flushPromises()
    expect(fetchMock.mock.calls.at(-1)?.[0]).toBe(
      '/v1/schemas/Alpha/versions?schemaType=RESOURCE&page=1&pageSize=10',
    )
  })

  it('shows the success message after a new version and opens the form for admins only', async () => {
    stubFetch(() => jsonResponse({ status: 200, body: versions() }))
    const { wrapper, router } = await mountView(
      SchemaDetailView,
      '/schemas/Alpha?schemaType=RESOURCE&versionCreated=3',
      {
        name: 'Alpha',
      },
    )
    expect(useNotificationStore().items[0].message).toBe('Version "3" of schema "Alpha" created')
    await wrapper.find('[data-testid="new-version"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/schemas/Alpha/versions/new?schemaType=RESOURCE')
  })

  it('disables the new version button for viewers', async () => {
    fakeAuth.roleList = ['GA_SCHEMA_VIEWER']
    stubFetch(() => jsonResponse({ status: 200, body: versions() }))
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha', { name: 'Alpha' })
    expect(wrapper.find('[data-testid="new-version"]').attributes('disabled')).toBeDefined()
  })

  it('does not show a download error for an expired session', async () => {
    stubFetch((url) =>
      url.includes('/versions')
        ? jsonResponse({ status: 200, body: versions() })
        : jsonResponse({
            status: 401,
            body: problem('urn:problem-type:simpl:unauthorized', 401, 'Invalid or expired token'),
          }),
    )
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Alpha', { name: 'Alpha' })
    await wrapper.find('[data-testid="download-latest"]').trigger('click')
    await flushPromises()
    expect(fakeAuth.login).toHaveBeenCalled()
    expect(useNotificationStore().items).toHaveLength(0)
  })
})
