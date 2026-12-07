import { accessToken, config } from './auth'

export interface Problem { type?: string; title?: string; status?: number; detail?: string; instance?: string }
export interface Credential { credentialId: string; status?: string }
export interface Participant {
  id: string
  organization: string
  status?: string
  isAuthority?: boolean
  applicantEmail?: string
  creationTimestamp?: string
  statusChangeTimestamp?: string
  credential?: Credential
  agents?: { credentialId?: string; credentialStatus?: string }[]
}
export interface CheckOutcome { check: string; outcome: string; activeCount?: number }
export interface Attempt {
  id: string
  participant: { id: string; status: string }
  result: string
  checks: CheckOutcome[]
  revokedCredentials: number
  failedRevocations: number
  disabledAccounts: number
  failedAccounts: number
  notification?: string
  forcedRequest?: { id: string; requestedBy: string; confirmedBy?: string; reason: string }
}
export interface ForcedRequest {
  id: string; participantId: string; state: string; reason: string; basedOnOffboardingId: string
  requestedBy: string; requestedAt: string; expiresAt: string
}

export class ApiError extends Error {
  constructor(public status: number, public problem: Problem | null, public noAnswer = false) { super('API ' + status) }
  /** The problem type slug: the last part of the type URI, or the type itself. */
  get kind(): string {
    const ty = this.problem?.type ?? ''
    return ty.split(/[/#]/).pop() ?? ''
  }
}

/** The UI waits at most 75 seconds for an off-boarding answer (U4, AD-10). */
export const OFFBOARDING_TIMEOUT_MS = 75_000

async function call<T>(url: string, method = 'GET', body?: unknown, timeoutMs = 30_000): Promise<T> {
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), timeoutMs)
  const headers: Record<string, string> = { Accept: 'application/json, application/problem+json' }
  const tok = accessToken()
  if (tok) headers.Authorization = 'Bearer ' + tok
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  let text: string
  let res: Response
  try {
    res = await fetch(url, { method, headers, body: body === undefined ? undefined : JSON.stringify(body), signal: ctrl.signal })
    text = await res.text()
  } catch {
    throw new ApiError(0, null, true)
  } finally {
    clearTimeout(timer)
  }
  let data: unknown = null
  if (text) { try { data = JSON.parse(text) } catch { data = null } }
  if (!res.ok) throw new ApiError(res.status, (data as Problem) ?? null)
  return data as T
}

const enc = encodeURIComponent

export const idp = {
  list(statuses: string[]): Promise<{ items: Participant[]; total?: number }> {
    const q = statuses.map((s) => 'statuses=' + enc(s)).join('&')
    return call(config.idpBase + '/participants' + (q ? '?' + q : ''))
  },
  get(id: string): Promise<Participant> { return call(config.idpBase + '/participants/' + enc(id)) },
  credentials(id: string): Promise<{ items: Credential[] }> {
    return call(config.idpBase + '/participants/' + enc(id) + '/credentials')
  },
  /** updateCredential: Revoke, Suspend, Re-activate (existing operation, unchanged). */
  setCredentialStatus(credentialId: string, status: string, reason: string): Promise<unknown> {
    return call(config.idpBase + '/credentials/' + enc(credentialId), 'PATCH', { status, reason })
  },
  /** createCredential: the manual renewal (M4). */
  renew(id: string): Promise<unknown> { return call(config.idpBase + '/participants/' + enc(id) + '/credentials', 'POST', {}) },
}

export const offb = {
  offboard(id: string, reason: string): Promise<Attempt> {
    return call(config.apiBase + '/participants/' + enc(id) + '/offboardings', 'POST', { reason }, OFFBOARDING_TIMEOUT_MS)
  },
  pending(id: string): Promise<{ items: ForcedRequest[] }> {
    return call(config.apiBase + '/participants/' + enc(id) + '/forcedOffboardingRequests?states=PENDING')
  },
  requestForced(id: string, reason: string): Promise<ForcedRequest> {
    return call(config.apiBase + '/participants/' + enc(id) + '/forcedOffboardingRequests', 'POST', { reason })
  },
  confirmForced(id: string, requestId: string): Promise<Attempt> {
    return call(config.apiBase + '/participants/' + enc(id) + '/forcedOffboardingRequests/' + enc(requestId) + '/confirmation',
      'POST', undefined, OFFBOARDING_TIMEOUT_MS)
  },
  cancelForced(id: string, requestId: string): Promise<ForcedRequest> {
    return call(config.apiBase + '/participants/' + enc(id) + '/forcedOffboardingRequests/' + enc(requestId) + '/cancellation', 'POST')
  },
}

/** Off-board is offered only for an ACTIVE participant whose isAuthority is present and false (AD-17, m10). */
export function canOffboard(p: Participant): boolean { return p.status === 'ACTIVE' && p.isAuthority === false }
export function canRepeat(p: Participant): boolean { return p.status === 'OFFBOARDING' }

/** The reason text key why a credential action is disabled, or '' when it is allowed (AD-06, U8). */
export function credentialBlock(status: string | undefined, action: 'revoke' | 'suspend' | 'reactivate' | 'renew'): string {
  if (status === 'OFFBOARDED') return 'participants.action.disabled.offboarded'
  if (status === 'OFFBOARDING' && action !== 'revoke') return 'participants.action.disabled.offboarding'
  return ''
}

export function listCredential(p: Participant): Credential | undefined {
  if (p.credential?.credentialId) return p.credential
  const a = p.agents?.find((x) => x.credentialId)
  return a ? { credentialId: a.credentialId!, status: a.credentialStatus } : undefined
}
