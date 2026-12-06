import { vi } from 'vitest'
import { setAuth } from '../src/state'
import { setConfig } from '../src/config'

export interface Reply {
  status: number
  body?: unknown
}
export type Handler = (method: string, path: string, init: RequestInit) => Reply | Promise<Reply> | undefined

export const calls: { method: string; url: string; path: string; headers: Record<string, string>; body?: string }[] = []

export function mockFetch(handler: Handler) {
  calls.length = 0
  const fn = vi.fn(async (input: RequestInfo | URL, init: RequestInit = {}) => {
    const url = String(input)
    const method = (init.method ?? 'GET').toUpperCase()
    const path = url.split('?')[0]
    calls.push({ method, url, path, headers: (init.headers ?? {}) as Record<string, string>, body: init.body as string | undefined })
    const r = await handler(method, path, init)
    if (!r) return new Response('{}', { status: 404 })
    const text = r.body === undefined ? '' : typeof r.body === 'string' ? r.body : JSON.stringify(r.body)
    return new Response(text, { status: r.status, headers: { 'Content-Type': 'application/json' } })
  })
  vi.stubGlobal('fetch', fn)
  return fn
}

export function problem(type: string, status: number, instance = 'urn:uuid:11111111-1111-1111-1111-111111111111') {
  return { status, body: { type: `urn:problem-type:simpl:offboarding:${type}`, title: 'x', status, detail: 'x', instance } }
}

export function login(roles: string[] = ['IATTR_M'], ids: string[] = ['op-1', 'operator1']) {
  const loginFn = vi.fn()
  setConfig({})
  setAuth({ token: async () => 'tok', login: loginFn, user: { userName: ids[1] ?? 'u', roles, ids } })
  return loginFn
}

export const P = '00000000-0000-0000-0000-000000000001'
export const participant = { id: P, organization: 'Acme', status: 'ACTIVE', isAuthority: false, applicantEmail: 'a@acme.eu', creationTimestamp: '2026-01-01T00:00:00Z', statusChangeTimestamp: '2026-02-01T00:00:00Z' }
