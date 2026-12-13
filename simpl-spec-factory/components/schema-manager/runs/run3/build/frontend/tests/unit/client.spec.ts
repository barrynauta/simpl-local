import { describe, expect, it } from 'vitest'
import { ApiError, apiFetch, apiJson } from '@/api/client'
import { jsonResponse, stubFetch } from './helpers'
import { fakeAuth } from './setup'

describe('apiFetch', () => {
  it('sends the token and the /v1 base path', async () => {
    const fetchMock = stubFetch(() => jsonResponse({ status: 200, body: { ok: true } }))
    expect(await apiJson('/schemas')).toEqual({ ok: true })
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/v1/schemas')
    const headers = new Headers((init as RequestInit).headers)
    expect(headers.get('Authorization')).toBe('Bearer token-1')
    expect(headers.get('Accept')).toBe('application/json')
  })

  it('sends the user to login when there is no session', async () => {
    fakeAuth.tokenValue = null
    const fetchMock = stubFetch(() => jsonResponse({ status: 200 }))
    await expect(apiFetch('/schemas')).rejects.toMatchObject({ status: 401 })
    expect(fakeAuth.login).toHaveBeenCalled()
    expect(fetchMock).not.toHaveBeenCalled()
  })

  it('sends the user to login on a 401', async () => {
    stubFetch(() => jsonResponse({ status: 401, body: { type: 'urn:problem-type:simpl:unauthorized' } }))
    await expect(apiFetch('/schemas')).rejects.toBeInstanceOf(ApiError)
    expect(fakeAuth.login).toHaveBeenCalled()
  })

  it('turns a problem answer into an ApiError', async () => {
    stubFetch(() =>
      jsonResponse({ status: 409, body: { type: 'urn:problem-type:simpl:conflict', detail: 'd' } }),
    )
    const error = (await apiFetch('/schemas').catch((e) => e)) as ApiError
    expect(error.status).toBe(409)
    expect(error.problem.detail).toBe('d')
    expect(error.message).toBe('d')
  })

  it('copes with an answer that is not JSON', async () => {
    stubFetch(
      () =>
        new Response('<html>bad gateway</html>', { status: 502, headers: { 'Content-Type': 'text/html' } }),
    )
    const error = (await apiFetch('/schemas').catch((e) => e)) as ApiError
    expect(error.status).toBe(502)
    expect(error.problem).toEqual({ status: 502 })
    expect(error.message).toBe('HTTP 502')
  })

  it('copes with broken JSON', async () => {
    stubFetch(
      () => new Response('{', { status: 500, headers: { 'Content-Type': 'application/problem+json' } }),
    )
    const error = (await apiFetch('/schemas').catch((e) => e)) as ApiError
    expect(error.problem).toEqual({ status: 500 })
  })

  it('reports a network failure with status 0', async () => {
    stubFetch(() => {
      throw new TypeError('Failed to fetch')
    })
    const error = (await apiFetch('/schemas').catch((e) => e)) as ApiError
    expect(error.status).toBe(0)
    expect(error.problem.detail).toBe('Failed to fetch')
  })
})
