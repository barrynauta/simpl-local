import { describe, expect, it } from 'vitest'
import {
  createSchema,
  createVersion,
  downloadFileName,
  fetchContent,
  listQuery,
  listVersions,
  revokeSchema,
} from '@/api/schemas'
import { jsonResponse, stubFetch, turtleFile } from './helpers'

describe('schema API calls', () => {
  it('builds the list query and never sends resourceType with SEARCH (D34)', () => {
    expect(
      listQuery({ status: 'PUBLISHED', schemaType: 'RESOURCE', resourceType: 'Data', page: 2, pageSize: 10 }),
    ).toBe('status=PUBLISHED&schemaType=RESOURCE&resourceType=Data&page=2&pageSize=10')
    expect(listQuery({ status: '', schemaType: 'SEARCH', resourceType: 'Data', page: 1, pageSize: 20 })).toBe(
      'schemaType=SEARCH&page=1&pageSize=20',
    )
  })

  it('names downloads as decided (D35)', () => {
    expect(downloadFileName('MySchema')).toBe('MySchema.ttl')
    expect(downloadFileName('MySchema', '3')).toBe('MySchema-3.ttl')
  })

  it('sends the create form fields of D5', async () => {
    const fetchMock = stubFetch(() =>
      jsonResponse({ status: 201, body: { schemaName: 'A', schemaVersion: '1' } }),
    )
    await createSchema({
      name: 'MySchema',
      title: 'T',
      description: 'D',
      schemaType: 'RESOURCE',
      resourceType: 'Data',
      file: turtleFile(),
    })
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect([...body.keys()]).toEqual([
      'name',
      'title',
      'description',
      'schemaType',
      'resourceType',
      'schemaFile',
    ])
    expect(fetchMock.mock.calls[0][1]).toMatchObject({ method: 'POST' })
  })

  it('leaves out resourceType for SEARCH', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 201, body: {} }))
    await createSchema({
      name: 'S1x',
      title: 'T',
      description: 'D',
      schemaType: 'SEARCH',
      resourceType: 'Data',
      file: turtleFile(),
    })
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect(body.has('resourceType')).toBe(false)
  })

  it('sends a new version with the schema type', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 201, body: { version: '2' } }))
    await createVersion('MySchema', 'SEARCH', 'log', turtleFile())
    expect(fetchMock.mock.calls[0][0]).toBe('/v1/schemas/MySchema/versions')
    const body = (fetchMock.mock.calls[0][1] as RequestInit).body as FormData
    expect(body.get('schemaType')).toBe('SEARCH')
    expect(body.get('changelog')).toBe('log')
  })

  it('revokes with PATCH {"status":"REVOKED"}', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: {} }))
    await revokeSchema('MySchema', 'RESOURCE')
    expect(fetchMock.mock.calls[0][0]).toBe('/v1/schemas/MySchema?schemaType=RESOURCE')
    expect(fetchMock.mock.calls[0][1]).toMatchObject({ method: 'PATCH', body: '{"status":"REVOKED"}' })
  })

  it('reads versions and content', async () => {
    const fetchMock = stubFetch((url) =>
      url.includes('versions')
        ? jsonResponse({ status: 200, body: { metadata: [] } })
        : new Response('ttl', { status: 200, headers: { 'Content-Type': 'text/turtle' } }),
    )
    await listVersions('MySchema', 'RESOURCE', 1, 20)
    expect(fetchMock.mock.calls[0][0]).toBe(
      '/v1/schemas/MySchema/versions?schemaType=RESOURCE&page=1&pageSize=20',
    )
    expect((await fetchContent('MySchema', 'RESOURCE')).size).toBe(3)
    expect(fetchMock.mock.calls[1][0]).toBe('/v1/schemas/MySchema?schemaType=RESOURCE')
    await fetchContent('MySchema', 'SEARCH', '2')
    expect(fetchMock.mock.calls[2][0]).toBe('/v1/schemas/MySchema/2?schemaType=SEARCH')
  })
})
