import { afterEach, describe, expect, it } from 'vitest'
import CreateSchemaView from '@/views/CreateSchemaView.vue'
import NewVersionView from '@/views/NewVersionView.vue'
import SchemaDetailView from '@/views/SchemaDetailView.vue'
import { chooseFile, flushPromises, jsonResponse, mountView, problem, stubFetch, turtleFile } from './helpers'
import { fakeAuth } from './setup'
import { useNotificationStore } from '@/stores/notifications'

/** One UI test per problem type: the form shows the decided text (D22, D32, D35, D47). */
async function submitCreateWith(body: unknown, status: number) {
  stubFetch(() => jsonResponse({ status, body }))
  const { wrapper } = await mountView(CreateSchemaView, '/schemas/new')
  await wrapper.find('[data-testid="field-name"]').setValue('MySchema')
  await wrapper.find('[data-testid="field-title"]').setValue('Title')
  await wrapper.find('[data-testid="field-description"]').setValue('Description')
  await wrapper.find('[data-testid="field-resource-type"]').setValue('Data')
  await chooseFile(wrapper.find('[data-testid="field-file"]').element as HTMLInputElement, turtleFile())
  await wrapper.find('form').trigger('submit')
  await flushPromises()
  return wrapper
}

afterEach(() => {
  document.body.innerHTML = ''
})

describe('decided UI text per problem type', () => {
  it('urn:problem-type:simpl:badRequest shows the title and one line per issue', async () => {
    const wrapper = await submitCreateWith(
      problem('urn:problem-type:simpl:badRequest', 400, 'Bad Request', 'Semantic Validation Error: 1 error', [
        { code: 'localReferenceUnavailable', description: 'Unknown term.', location: 'prefix ex' },
      ]),
      400,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Bad Request')
    const lines = wrapper.findAll('[data-testid="problem-line"]').map((l) => l.text())
    expect(lines).toEqual(['Semantic Validation Error: 1 error', 'Unknown term. (prefix ex)'])
  })

  it('urn:problem-type:simpl:conflict on a name shows the decided name text', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:conflict',
        409,
        'Conflict',
        "Schema with name 'MySchema' already exists",
      ),
      409,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'A schema with that name already exists.',
    )
  })

  it('urn:problem-type:simpl:conflict for SEARCH shows the decided search text', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:conflict',
        409,
        'Conflict',
        'There exists already another published search schema.',
      ),
      409,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'There exists already a published federated search schema definition',
    )
  })

  it('urn:problem-type:simpl:forbidden shows the permission text', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:forbidden',
        403,
        'Forbidden',
        'Access to the requested resource is forbidden.',
      ),
      403,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'You do not have permission to perform this action.',
    )
  })

  it('urn:problem-type:simpl:unauthorized sends the user to login', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:unauthorized',
        401,
        'Invalid or expired token',
        'Invalid or expired token',
      ),
      401,
    )
    expect(fakeAuth.login).toHaveBeenCalled()
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe(
      'Your session has expired. Please log in again.',
    )
  })

  it('urn:problem-type:simpl:payloadTooLarge shows the size text', async () => {
    const wrapper = await submitCreateWith(
      problem('urn:problem-type:simpl:payloadTooLarge', 413, 'Payload Too Large'),
      413,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('The file is too large.')
  })

  it('urn:problem-type:simpl:unsupportedMediaType shows its title', async () => {
    const wrapper = await submitCreateWith(
      problem('urn:problem-type:simpl:unsupportedMediaType', 415, 'Unsupported Media Type', 'Not multipart'),
      415,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Unsupported Media Type')
    expect(wrapper.find('[data-testid="problem-line"]').text()).toBe('Not multipart')
  })

  it('urn:problem-type:simpl:notAcceptable shows its title', async () => {
    const wrapper = await submitCreateWith(
      problem('urn:problem-type:simpl:notAcceptable', 406, 'Not Acceptable', 'n'),
      406,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Not Acceptable')
  })

  it('urn:problem-type:simpl:methodNotAllowed shows its title', async () => {
    const wrapper = await submitCreateWith(
      problem('urn:problem-type:simpl:methodNotAllowed', 405, 'Method Not Allowed', 'm'),
      405,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Method Not Allowed')
  })

  it('urn:problem-type:simpl:internalServerError shows its title', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:internalServerError',
        500,
        'Internal Server Error',
        'Internal Server Error',
      ),
      500,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Internal Server Error')
  })

  it('urn:problem-type:simpl:serviceUnavailable shows its title and detail', async () => {
    const wrapper = await submitCreateWith(
      problem(
        'urn:problem-type:simpl:serviceUnavailable',
        503,
        'Service Unavailable',
        'The schema store is not available. Please try again later.',
      ),
      503,
    )
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Service Unavailable')
    expect(wrapper.find('[data-testid="problem-line"]').text()).toBe(
      'The schema store is not available. Please try again later.',
    )
  })

  it('urn:problem-type:simpl:notFound on a new version shows Resource Not Found', async () => {
    stubFetch(() =>
      jsonResponse({
        status: 404,
        body: problem(
          'urn:problem-type:simpl:notFound',
          404,
          'Resource Not Found',
          "Schema with name 'Gone' was not found",
        ),
      }),
    )
    const { wrapper } = await mountView(NewVersionView, '/schemas/Gone/versions/new', { name: 'Gone' })
    await wrapper.find('[data-testid="field-changelog"]').setValue('c')
    await chooseFile(wrapper.find('[data-testid="field-file"]').element as HTMLInputElement, turtleFile())
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[data-testid="problem-title"]').text()).toBe('Resource Not Found')
    expect(wrapper.find('[data-testid="problem-line"]').text()).toBe("Schema with name 'Gone' was not found")
  })

  it('urn:problem-type:iana:notFound on a download shows Download Error with the detail', async () => {
    stubFetch((url) =>
      url.includes('/versions')
        ? jsonResponse({
            status: 200,
            body: { page: 1, totalPages: 1, total: 0, pageSize: 20, next: null, metadata: [] },
          })
        : jsonResponse({
            status: 404,
            body: problem(
              'urn:problem-type:iana:notFound',
              404,
              'Not Found',
              "Schema with name 'Gone' was not found",
            ),
          }),
    )
    const { wrapper } = await mountView(SchemaDetailView, '/schemas/Gone?schemaType=RESOURCE', {
      name: 'Gone',
    })
    await wrapper.find('[data-testid="download-latest"]').trigger('click')
    await flushPromises()
    expect(useNotificationStore().items).toEqual([
      expect.objectContaining({
        variant: 'danger',
        title: 'Download Error',
        message: "Schema with name 'Gone' was not found",
      }),
    ])
  })
})
