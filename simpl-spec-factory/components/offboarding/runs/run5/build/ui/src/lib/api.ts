import { config } from './config'
import { session } from './auth'
import { listParticipantsUrl } from './filter'
import { parseProblemType } from './problems'

/** The UI waits at most 75 seconds for the off-boarding (U4); the service answers within 60, the gateway 70. */
export const OFFBOARDING_TIME_LIMIT_MS = 75_000

export interface ApiAnswer<T = unknown> {
  ok: boolean
  status: number
  body: T | null
  problemType: string | null
  instance: string | null
}

/** No answer within the time limit, or the connection failed. */
export class NoAnswerError extends Error {
  constructor(message = 'no answer') {
    super(message)
    this.name = 'NoAnswerError'
  }
}

export interface CallOptions {
  timeoutMs?: number
}

export async function call<T = unknown>(method: string, url: string, body?: unknown, options: CallOptions = {}): Promise<ApiAnswer<T>> {
  const headers: Record<string, string> = { Accept: 'application/json, application/problem+json' }
  const token = await session().token()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const controller = new AbortController()
  let timer: ReturnType<typeof setTimeout> | undefined
  const timeout = new Promise<never>((_, reject) => {
    if (options.timeoutMs) {
      timer = setTimeout(() => {
        controller.abort()
        reject(new NoAnswerError('time limit passed'))
      }, options.timeoutMs)
    }
  })
  try {
    const request = (async () => {
      let answer: Response
      try {
        answer = await fetch(url, {
          method,
          headers,
          body: body === undefined ? undefined : JSON.stringify(body),
          signal: controller.signal,
        })
      } catch (error) {
        throw new NoAnswerError(error instanceof Error ? error.message : 'connection failed')
      }
      const text = await answer.text().catch(() => '')
      let parsed: unknown = null
      if (text) {
        try {
          parsed = JSON.parse(text)
        } catch {
          parsed = null
        }
      }
      const problem = !answer.ok && parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null
      return {
        ok: answer.ok,
        status: answer.status,
        body: parsed as T | null,
        problemType: problem ? parseProblemType(problem.type) : null,
        instance: problem && typeof problem.instance === 'string' ? problem.instance : null,
      }
    })()
    return await Promise.race([request, timeout])
  } finally {
    if (timer) clearTimeout(timer)
  }
}

export interface CredentialRef {
  credentialId?: string
  status?: string
}

export interface ParticipantAgent {
  credentialId: string
  credentialStatus: string
  tier2Fqdn?: string
}

export interface Participant {
  id: string
  organization: string
  applicantEmail?: string
  isAuthority?: boolean
  creationTimestamp?: string
  updateTimestamp?: string
  status: string
  statusChangeTimestamp?: string
  agents?: ParticipantAgent[]
  credential?: CredentialRef
}

export interface ParticipantPage {
  items: Participant[]
  total?: number
  page?: number
  pageSize?: number
}

export interface CheckOutcome {
  check: string
  outcome: string
  activeCount?: number
}

export interface Offboarding {
  id: string
  participant: { id: string; status: string }
  requestedBy: string
  requestedAt: string
  finishedAt: string
  result: 'COMPLETED' | 'FORCED' | 'STOPPED' | 'INTERRUPTED'
  reason: string
  checks: CheckOutcome[]
  revokedCredentials: number
  failedRevocations: number
  disabledAccounts: number
  failedAccounts: number
  notification: string
  forcedRequest?: { id: string; requestedBy: string; confirmedBy: string; reason: string }
}

export interface ForcedRequest {
  id: string
  participantId: string
  state: string
  reason: string
  basedOnOffboardingId: string
  requestedBy: string
  requestedAt: string
  expiresAt: string
  confirmedBy?: string
}

const enc = encodeURIComponent

export const api = {
  listParticipants: (statuses: readonly string[], page: number) =>
    call<ParticipantPage>('GET', listParticipantsUrl(config().idpBase, statuses, page)),
  getParticipant: (id: string) => call<Participant>('GET', `${config().idpBase}/participants/${enc(id)}`),
  updateCredential: (credentialId: string, status: string, reason: string) =>
    call('PATCH', `${config().idpBase}/credentials/${enc(credentialId)}`, { status, reason }),
  renewCredential: (participantId: string, reason: string) =>
    call('POST', `${config().idpBase}/participants/${enc(participantId)}/credentials`, { reason }),
  offboard: (id: string, reason: string) =>
    call<Offboarding>('POST', `${config().apiBase}/participants/${enc(id)}/offboardings`, { reason }, { timeoutMs: OFFBOARDING_TIME_LIMIT_MS }),
  getOffboarding: (id: string, offboardingId: string) =>
    call<Offboarding>('GET', `${config().apiBase}/participants/${enc(id)}/offboardings/${enc(offboardingId)}`),
  createForcedRequest: (id: string, reason: string) =>
    call<ForcedRequest>('POST', `${config().apiBase}/participants/${enc(id)}/forcedOffboardingRequests`, { reason }),
  listPendingForcedRequests: (id: string) =>
    call<{ items: ForcedRequest[] }>('GET', `${config().apiBase}/participants/${enc(id)}/forcedOffboardingRequests?states=PENDING`),
  confirmForcedRequest: (id: string, requestId: string) =>
    call<Offboarding>(
      'POST',
      `${config().apiBase}/participants/${enc(id)}/forcedOffboardingRequests/${enc(requestId)}/confirmation`,
      undefined,
      { timeoutMs: OFFBOARDING_TIME_LIMIT_MS },
    ),
  cancelForcedRequest: (id: string, requestId: string) =>
    call<ForcedRequest>('POST', `${config().apiBase}/participants/${enc(id)}/forcedOffboardingRequests/${enc(requestId)}/cancellation`),
}

/** D146: a PENDING request whose expiresAt has passed is EXPIRED. */
export function effectiveState(request: ForcedRequest, now: number = Date.now()): string {
  if (request.state === 'PENDING' && Date.parse(request.expiresAt) <= now) return 'EXPIRED'
  return request.state
}
