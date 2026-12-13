import { afterEach, describe, expect, it } from 'vitest'
import CreateSchemaView from '@/views/CreateSchemaView.vue'
import NewVersionView from '@/views/NewVersionView.vue'
import { chooseFile, flushPromises, jsonResponse, mountView, problem, stubFetch, turtleFile } from './helpers'

afterEach(() => {
  document.body.innerHTML = ''
})

async function fillCreate(
  wrapper: Awaited<ReturnType<typeof mountView>>['wrapper'],
  schemaType = 'RESOURCE',
) {
  await wrapper.find('[data-testid="field-name"]').setValue('MySchema')
  await wrapper.find('[data-testid="field-title"]').setValue('Title')
  await wrapper.find('[data-testid="field-description"]').setValue('Description')
  await wrapper.find('[data-testid="field-schema-type"]').setValue(schemaType)
  if (schemaType === 'RESOURCE')
    await wrapper.find('[data-testid="field-resource-type"]').setValue('Application')
  await chooseFile(wrapper.find('[data-testid="field-file"]').element as HTMLInputElement, turtleFile())
}

describe('create schema form', () => {
  it('sends nothing and shows inline messages next to each field while the form is invalid (D32)', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 201, body: {} }))
    const { wrapper } = await mountView(CreateSchemaView, '/schemas/new')
    expect(wrapper.find('[data-testid="submit"]').attributes('disabled')).toBeUndefined()
    await wrapper.find('[data-testid="field-name"]').setValue('bad name')
    await wrapper.find('[data-testid="field-name"]').trigger('blur')
    expect(wrapper.find('[data-testid="error-name"]').text()).toContain('PascalCase')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-title"]').text()).toBe('This field is required.')
    expect(wrapper.find('[data-testid="error-description"]').text()).toBe('This field is required.')
    expect(wrapper.find('[data-testid="error-resource-type"]').text()).toBe('This field is required.')
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('This field is required.')
  })

  it('rejects a file that is not .ttl and too long texts', async () => {
    stubFetch(() => jsonResponse({ status: 201, body: {} }))
    const { wrapper } = await mountView(CreateSchemaView, '/schemas/new')
    await chooseFile(
      wrapper.find('[data-testid="field-file"]').element as HTMLInputElement,
      turtleFile('schema.json'),
    )
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('Select a .ttl file.')
    await wrapper.find('[data-testid="field-title"]').setValue('x'.repeat(4001))
    await wrapper.find('[data-testid="field-description"]').setValue('x'.repeat(4001))
    await wrapper.find('form').trigger('submit')
    expect(wrapper.find('[data-testid="error-title"]').text()).toBe('At most 4000 characters.')
    expect(wrapper.find('[data-testid="error-description"]').text()).toBe('At most 4000 characters.')
  })

  it('creates a schema and returns to the list', async () => {
    const fetchMock = stubFetch(() =>
      jsonResponse({ status: 201, body: { schemaName: 'MySchema', schemaVersion: '1' } }),
    )
    const { wrapper, router } = await mountView(CreateSchemaView, '/schemas/new')
    await fillCreate(wrapper)
    expect(wrapper.find('[data-testid="submit"]').attributes('disabled')).toBeUndefined()
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect(body.get('resourceType')).toBe('Application')
    expect(router.currentRoute.value.fullPath).toBe('/?created=MySchema')
  })

  it('disables and clears the resource type for SEARCH (D34)', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 201, body: {} }))
    const { wrapper } = await mountView(CreateSchemaView, '/schemas/new')
    await wrapper.find('[data-testid="field-resource-type"]').setValue('Data')
    await fillCreate(wrapper, 'SEARCH')
    const select = wrapper.find('[data-testid="field-resource-type"]').element as HTMLSelectElement
    expect(select.disabled).toBe(true)
    expect(select.value).toBe('')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect(body.has('resourceType')).toBe(false)
    expect(body.get('schemaType')).toBe('SEARCH')
  })

  it('shows a network failure at the top of the form', async () => {
    stubFetch(() => {
      throw new TypeError('Failed to fetch')
    })
    const { wrapper } = await mountView(CreateSchemaView, '/schemas/new')
    await fillCreate(wrapper)
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'The Schema Manager cannot be reached. Please try again later.',
    )
  })

  it('goes back to the list on Cancel', async () => {
    const { wrapper, router } = await mountView(CreateSchemaView, '/schemas/new')
    await wrapper.find('[data-testid="cancel"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/')
  })
})

describe('new version form', () => {
  it('sends the changelog with the schema type of the schema and returns to the schema page', async () => {
    const fetchMock = stubFetch(() =>
      jsonResponse({ status: 201, body: { name: 'Alpha', version: '4', status: 'PUBLISHED' } }),
    )
    const { wrapper, router } = await mountView(
      NewVersionView,
      '/schemas/Alpha/versions/new?schemaType=SEARCH',
      {
        name: 'Alpha',
      },
    )
    expect(wrapper.find('select').exists()).toBe(false)
    await wrapper.find('[data-testid="field-changelog"]').setValue('more')
    await chooseFile(wrapper.find('[data-testid="field-file"]').element as HTMLInputElement, turtleFile())
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect(body.get('schemaType')).toBe('SEARCH')
    expect(router.currentRoute.value.fullPath).toBe('/schemas/Alpha?schemaType=SEARCH&versionCreated=4')
  })

  it('validates the fields inline', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 201, body: {} }))
    const { wrapper } = await mountView(NewVersionView, '/schemas/Alpha/versions/new', { name: 'Alpha' })
    await wrapper.find('form').trigger('submit')
    expect(fetchMock).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-changelog"]').text()).toBe('This field is required.')
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('This field is required.')
    await wrapper.find('[data-testid="field-changelog"]').setValue('x'.repeat(4001))
    await chooseFile(
      wrapper.find('[data-testid="field-file"]').element as HTMLInputElement,
      turtleFile('a.txt'),
    )
    expect(wrapper.find('[data-testid="error-changelog"]').text()).toBe('At most 4000 characters.')
    expect(wrapper.find('[data-testid="error-file"]').text()).toBe('Select a .ttl file.')
  })

  it('shows the SEARCH conflict text and a syntax error at the top of the form', async () => {
    let answer = problem(
      'urn:problem-type:simpl:conflict',
      409,
      'Conflict',
      'There exists already another published search schema.',
    )
    stubFetch(() => jsonResponse({ status: answer.status, body: answer }))
    const { wrapper } = await mountView(NewVersionView, '/schemas/Alpha/versions/new?schemaType=SEARCH', {
      name: 'Alpha',
    })
    await wrapper.find('[data-testid="field-changelog"]').setValue('more')
    await chooseFile(wrapper.find('[data-testid="field-file"]').element as HTMLInputElement, turtleFile())
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'There exists already a published federated search schema definition',
    )
    answer = problem('urn:problem-type:simpl:badRequest', 400, 'Bad Request', 'Syntax Error: bad token')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-testid="problem-line"]').text()).toBe('Syntax Error: bad token')
  })

  it('goes back to the schema on Cancel', async () => {
    const { wrapper, router } = await mountView(NewVersionView, '/schemas/Alpha/versions/new', {
      name: 'Alpha',
    })
    await wrapper.find('[data-testid="cancel"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/schemas/Alpha?schemaType=RESOURCE')
  })
})
