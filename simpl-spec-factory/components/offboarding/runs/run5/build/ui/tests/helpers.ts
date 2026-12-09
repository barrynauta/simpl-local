import { vi } from 'vitest'
import axe from 'axe-core'
import { setSession } from '../src/lib/auth'
import { setConfig } from '../src/lib/config'

export type Handler = (method: string, url: string, body: unknown) => Response | Promise<Response> | null | undefined

export const calls: { method: string; url: string; body: unknown }[] = []

export function json(body: unknown, status = 200, type = 'application/json'): Response {
  return new Response(body === null ? '' : JSON.stringify(body), { status, headers: { 'Content-Type': type } })
}

export function problem(type: string, status: number, instance = 'urn:uuid:6f7a8b9c-0d1e-4f2a-8b3c-4d5e6f7a8b9c'): Response {
  return json({ type, title: 'x', status, detail: 'detail text never shown', instance }, status, 'application/problem+json')
}

export function mockFetch(handler: Handler) {
  calls.length = 0
  const fn = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const url = String(input)
    const method = init?.method ?? 'GET'
    const body = init?.body ? JSON.parse(String(init.body)) : undefined
    calls.push({ method, url, body })
    const answer = await handler(method, url, body)
    if (answer) return answer
    if (init?.signal) {
      // never answers: rejects only when aborted
      return new Promise<Response>((_, reject) => init.signal!.addEventListener('abort', () => reject(new DOMException('aborted', 'AbortError'))))
    }
    return json({}, 500)
  })
  vi.stubGlobal('fetch', fn)
  return fn
}

export function login(roles: string[] = ['IATTR_M'], userId = 'operator-1', userName = 'operator1') {
  const loginSpy = vi.fn()
  setConfig({ apiBase: '/v1', idpBase: '/tier1/v2' })
  setSession({ token: async () => 'token-abc', roles, userId, userName, login: loginSpy })
  return loginSpy
}

export async function axeViolations(element: Element) {
  const result = await axe.run(element, {
    rules: { 'color-contrast': { enabled: false }, region: { enabled: false } },
  })
  return result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(', ')}`)
}

export const PID = '26fa5d4f-ff89-490d-ba3e-fac0a33cb26f'
export const REASON = 'Participant asked to leave the data space, case GA-2026-114.'

export function participant(overrides: Record<string, unknown> = {}) {
  return {
    id: PID,
    organization: 'ACME Corp',
    tierOnePublicKey: 'k',
    applicantEmail: 'legal@acme.example',
    isAuthority: false,
    creationTimestamp: '2025-01-20T10:00:00Z',
    updateTimestamp: '2025-01-20T10:00:00Z',
    status: 'ACTIVE',
    statusChangeTimestamp: '2026-01-15T08:00:00Z',
    participantRoles: ['CONSUMER'],
    agents: [],
    credential: { credentialId: 'cred-1', status: 'VALID' },
    ...overrides,
  }
}

export function offboarding(overrides: Record<string, unknown> = {}) {
  return {
    id: '0193a6f8-1c2d-7e3f-9a4b-5c6d7e8f9a0b',
    participant: { id: PID, status: 'OFFBOARDED' },
    requestedBy: 'operator-1',
    requestedAt: '2026-12-04T12:00:00Z',
    finishedAt: '2026-12-04T12:00:05Z',
    result: 'COMPLETED',
    reason: REASON,
    checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'PASSED' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
    ],
    revokedCredentials: 2,
    failedRevocations: 0,
    disabledAccounts: 1,
    disabledUserIds: [],
    failedAccounts: 0,
    notification: 'QUEUED',
    ...overrides,
  }
}
