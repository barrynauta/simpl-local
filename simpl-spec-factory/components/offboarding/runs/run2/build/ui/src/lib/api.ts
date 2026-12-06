import { session, token } from './auth'
import { parseProblem, type Problem } from './problems'

export interface Answer<T> {
  status: number | null
  body: T | null
  problem: Problem | null
}

export interface Agent { tier2Fqdn: string }
export interface Participant {
  id: string
  organization: string
  status: 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED'
  statusChangeTimestamp?: string
  creationTimestamp?: string
  applicantEmail?: string
  isAuthority?: boolean
}
export interface Page<T> { items: T[]; total?: number; page?: number; pageSize?: number }
export interface Check { check: string; outcome: string; activeCount?: number }
export interface ForcedRequest {
  id: string
  participantId: string
  state: string
  requestedBy: string
  requestedAt: string
  reason: string
  expiresAt: string
  confirmedBy?: string
  cancelledBy?: string
}
export interface Attempt {
  id: string
  participant: { id: string; status: string }
  result: 'COMPLETED' | 'STOPPED' | 'INTERRUPTED' | 'FORCED'
  checks: Check[]
  revokedCredentials?: number
  failedRevocations?: number
  disabledAccounts?: number
  failedAccounts?: number
  notification?: string
  forcedRequest?: ForcedRequest
}

async function call<T>(method: string, url: string, body?: unknown, timeoutMs?: number): Promise<Answer<T>> {
  const headers: Record<string, string> = { Accept: 'application/json, application/problem+json' }
  const bearer = await token()
  if (bearer) headers.Authorization = `Bearer ${bearer}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs ?? session.config?.requestTimeoutMs ?? 75000)
  try {
    const res = await fetch(url, {
      method, headers, signal: controller.signal, body: body === undefined ? undefined : JSON.stringify(body),
    })
    let parsed: unknown = null
    const text = await res.text()
    if (text) {
      try { parsed = JSON.parse(text) } catch { parsed = null }
    }
    if (res.ok) return { status: res.status, body: parsed as T, problem: null }
    return { status: res.status, body: null, problem: parseProblem(parsed) }
  } catch {
    return { status: null, body: null, problem: null }
  } finally {
    clearTimeout(timer)
  }
}

const api = () => session.config?.apiBase ?? '/v1'
const idp = () => session.config?.idpBase ?? '/tier1/v2'

export function listParticipants(statuses: string[], page: number): Promise<Answer<Page<Participant>>> {
  const q = new URLSearchParams({ page: String(page), pageSize: '10' })
  statuses.forEach((s) => q.append('statuses', s))
  return call('GET', `${idp()}/participants?${q}`, undefined, 30000)
}

export function getParticipant(id: string): Promise<Answer<Participant>> {
  return call('GET', `${idp()}/participants/${encodeURIComponent(id)}`, undefined, 30000)
}

export function offboard(id: string, reason: string): Promise<Answer<Attempt>> {
  return call('POST', `${api()}/participants/${encodeURIComponent(id)}/offboardings`, { reason })
}

export function listPendingForced(id: string): Promise<Answer<Page<ForcedRequest>>> {
  return call('GET', `${api()}/participants/${encodeURIComponent(id)}/forcedOffboardingRequests?states=PENDING`,
    undefined, 30000)
}

export function requestForced(id: string, reason: string): Promise<Answer<ForcedRequest>> {
  return call('POST', `${api()}/participants/${encodeURIComponent(id)}/forcedOffboardingRequests`, { reason })
}

export function confirmForced(id: string, requestId: string): Promise<Answer<Attempt>> {
  return call('POST', `${api()}/participants/${encodeURIComponent(id)}/forcedOffboardingRequests/${requestId}/confirmation`)
}

export function cancelForced(id: string, requestId: string): Promise<Answer<ForcedRequest>> {
  return call('POST', `${api()}/participants/${encodeURIComponent(id)}/forcedOffboardingRequests/${requestId}/cancellation`)
}

/** The reason rule: 20 to 2000 characters (code points), not only white space. */
export function validReason(reason: string): boolean {
  const n = [...reason].length
  return n >= 20 && n <= 2000 && reason.trim().length > 0
}

export function formatDateTime(value?: string): string {
  if (!value) return ''
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? value : d.toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' })
}

export const STATUSES = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'] as const
