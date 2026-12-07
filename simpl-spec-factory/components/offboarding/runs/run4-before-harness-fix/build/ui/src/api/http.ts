import { getConfig } from '../config'
import { app } from '../state'

export const OFFBOARD_TIMEOUT_MS = 75_000
export const DEFAULT_TIMEOUT_MS = 30_000

export class ApiError extends Error {
  status: number
  problemType: string | null
  instance?: string
  constructor(status: number, problemType: string | null, instance?: string) {
    super(`HTTP ${status} ${problemType ?? ''}`)
    this.status = status
    this.problemType = problemType
    this.instance = instance
  }
}

export class NoAnswerError extends Error {
  constructor() {
    super('no answer')
  }
}

/** The problem type is the part after the last colon of a URN, or after the last slash of a URL. */
export function parseProblemType(type: unknown): string | null {
  if (typeof type !== 'string') return null
  let s = type.trim()
  if (!s) return null
  s = s.replace(/[#?].*$/, '')
  if (/^[a-z][a-z0-9+.-]*:\/\//i.test(s)) {
    s = s.replace(/\/+$/, '')
    s = s.slice(s.lastIndexOf('/') + 1)
  } else if (s.includes(':')) {
    s = s.slice(s.lastIndexOf(':') + 1)
  } else if (s.includes('/')) {
    s = s.replace(/\/+$/, '')
    s = s.slice(s.lastIndexOf('/') + 1)
  }
  return s || null
}

export function uuid(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') return crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0
    return (c === 'x' ? r : (r & 0x3) | 0x8).toString(16)
  })
}

export interface CallOptions {
  method?: string
  body?: unknown
  query?: Record<string, string | number | string[] | undefined>
  timeoutMs?: number
}

function buildUrl(base: string, path: string, query?: CallOptions['query']): string {
  const params = new URLSearchParams()
  for (const [k, v] of Object.entries(query ?? {})) {
    if (v === undefined) continue
    if (Array.isArray(v)) v.forEach((x) => params.append(k, x))
    else params.append(k, String(v))
  }
  const qs = params.toString()
  return `${base}${path}${qs ? `?${qs}` : ''}`
}

export async function call<T = unknown>(base: 'api' | 'idp', path: string, opts: CallOptions = {}): Promise<{ status: number; data: T }> {
  const cfg = getConfig()
  const url = buildUrl(base === 'api' ? cfg.apiBase : cfg.idpBase, path, opts.query)
  const token = app.auth ? await app.auth.token() : ''
  const headers: Record<string, string> = {
    Authorization: `Bearer ${token}`,
    Accept: 'application/json',
    'X-Correlation-Id': uuid(),
  }
  const init: RequestInit = { method: opts.method ?? 'GET', headers }
  if (opts.body !== undefined) {
    headers['Content-Type'] = 'application/json'
    init.body = JSON.stringify(opts.body)
  }
  const ctrl = new AbortController()
  init.signal = ctrl.signal
  const timer = setTimeout(() => ctrl.abort(), opts.timeoutMs ?? DEFAULT_TIMEOUT_MS)
  let res: Response
  let text: string
  try {
    res = await fetch(url, init)
    text = await res.text()
  } catch {
    throw new NoAnswerError()
  } finally {
    clearTimeout(timer)
  }
  let data: unknown = undefined
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = undefined
    }
  }
  if (!res.ok) {
    const p = (data && typeof data === 'object' ? data : {}) as { type?: unknown; instance?: unknown }
    throw new ApiError(res.status, parseProblemType(p.type), typeof p.instance === 'string' ? p.instance : undefined)
  }
  return { status: res.status, data: data as T }
}
