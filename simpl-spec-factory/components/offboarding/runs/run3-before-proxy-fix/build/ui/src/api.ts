import { problemTypeOf } from './problem'

export interface ApiResult<T = any> {
  status: number
  body: T | null
  problem: { type: string | null; instance?: string } | null
}

/** No answer: the connection failed or the time limit passed. */
export class NoAnswerError extends Error {}

export const OFFBOARD_TIMEOUT_MS = 75_000

let tokenProvider: () => Promise<string | null> = async () => null
let bases = { apiBase: '/v1', idpBase: '/tier1/v2' }

export function setTokenProvider(fn: () => Promise<string | null>): void {
  tokenProvider = fn
}
export function setApiBases(b: { apiBase?: string; idpBase?: string }): void {
  bases = { ...bases, ...b }
}

interface Opts {
  body?: unknown
  query?: Record<string, string | number | string[] | undefined>
  timeoutMs?: number
}

async function request<T = any>(
  base: 'api' | 'idp',
  method: string,
  path: string,
  opts: Opts = {},
): Promise<ApiResult<T>> {
  const token = await tokenProvider()
  const params = new URLSearchParams()
  for (const [k, v] of Object.entries(opts.query ?? {})) {
    if (v === undefined) continue
    if (Array.isArray(v)) v.forEach((x) => params.append(k, x))
    else params.append(k, String(v))
  }
  const qs = params.toString()
  const url = (base === 'api' ? bases.apiBase : bases.idpBase) + path + (qs ? `?${qs}` : '')
  const headers: Record<string, string> = {
    Accept: 'application/json, application/problem+json',
    'X-Correlation-Id': crypto.randomUUID(),
  }
  if (token) headers.Authorization = `Bearer ${token}`
  if (opts.body !== undefined) headers['Content-Type'] = 'application/json'
  const ctrl = new AbortController()
  const timer = opts.timeoutMs ? setTimeout(() => ctrl.abort(), opts.timeoutMs) : undefined
  try {
    const res = await fetch(url, {
      method,
      headers,
      body: opts.body !== undefined ? JSON.stringify(opts.body) : undefined,
      signal: ctrl.signal,
    })
    const text = await res.text()
    let body: any = null
    if (text) {
      try {
        body = JSON.parse(text)
      } catch {
        body = null
      }
    }
    let problem: ApiResult['problem'] = null
    if (res.status >= 400 && body && typeof body === 'object' && typeof body.type === 'string') {
      problem = { type: problemTypeOf(body.type) ? body.type : null, instance: body.instance }
    }
    return { status: res.status, body, problem }
  } catch {
    throw new NoAnswerError('no answer')
  } finally {
    if (timer) clearTimeout(timer)
  }
}

const enc = encodeURIComponent

export const listParticipants = (page: number, pageSize: number, statuses: string[]) =>
  request('idp', 'GET', '/participants', { query: { page, pageSize, statuses: statuses.length ? statuses : undefined } })
export const getParticipant = (id: string) => request('idp', 'GET', `/participants/${enc(id)}`)
export const updateCredential = (credentialId: string, status: string, reason: string) =>
  request('idp', 'PATCH', `/credentials/${enc(credentialId)}`, { body: { status, reason } })
export const createCredential = (id: string, reason: string) =>
  request('idp', 'POST', `/participants/${enc(id)}/credentials`, { body: { reason } })

export const offboardParticipant = (id: string, reason: string, timeoutMs = OFFBOARD_TIMEOUT_MS) =>
  request('api', 'POST', `/participants/${enc(id)}/offboardings`, { body: { reason }, timeoutMs })
export const getOffboarding = (id: string, offboardingId: string) =>
  request('api', 'GET', `/participants/${enc(id)}/offboardings/${enc(offboardingId)}`)
export const createForcedOffboardingRequest = (id: string, reason: string) =>
  request('api', 'POST', `/participants/${enc(id)}/forcedOffboardingRequests`, { body: { reason } })
export const listForcedOffboardingRequests = (id: string, states: string[]) =>
  request('api', 'GET', `/participants/${enc(id)}/forcedOffboardingRequests`, { query: { states } })
export const confirmForcedOffboardingRequest = (id: string, requestId: string, timeoutMs = OFFBOARD_TIMEOUT_MS) =>
  request('api', 'POST', `/participants/${enc(id)}/forcedOffboardingRequests/${enc(requestId)}/confirmation`, { timeoutMs })
export const cancelForcedOffboardingRequest = (id: string, requestId: string) =>
  request('api', 'POST', `/participants/${enc(id)}/forcedOffboardingRequests/${enc(requestId)}/cancellation`)
