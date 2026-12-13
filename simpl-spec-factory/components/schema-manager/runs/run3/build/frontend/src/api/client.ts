import { authProvider } from '@/auth/auth'
import type { Problem } from './problems'

/** Base path of the API; nginx proxies it to the backend (MACH-04: the UI uses the public API). */
export const API_BASE = '/v1'

/** A failed API call: the HTTP status (0 when the server was not reached) and the problem details. */
export class ApiError extends Error {
  readonly status: number
  readonly problem: Problem

  constructor(status: number, problem: Problem) {
    super(problem.detail ?? problem.title ?? `HTTP ${status}`)
    this.name = 'ApiError'
    this.status = status
    this.problem = problem
  }
}

async function readProblem(response: Response): Promise<Problem> {
  const type = response.headers.get('Content-Type') ?? ''
  if (type.includes('json')) {
    try {
      return (await response.json()) as Problem
    } catch {
      return { status: response.status }
    }
  }
  return { status: response.status }
}

/**
 * Calls the API with the user's token. A 401 (expired or missing session) sends the user to login (D26, D32).
 * Any other non-2xx answer becomes an ApiError with the problem details.
 */
export async function apiFetch(path: string, init: RequestInit = {}): Promise<Response> {
  const auth = authProvider()
  const token = await auth.token()
  if (!token) {
    await auth.login()
    throw new ApiError(401, { status: 401, type: 'urn:problem-type:simpl:unauthorized' })
  }
  const headers = new Headers(init.headers)
  headers.set('Authorization', `Bearer ${token}`)
  let response: Response
  try {
    response = await fetch(API_BASE + path, { ...init, headers })
  } catch (error) {
    throw new ApiError(0, { detail: error instanceof Error ? error.message : String(error) })
  }
  if (response.status === 401) {
    await auth.login()
    throw new ApiError(401, await readProblem(response))
  }
  if (!response.ok) {
    throw new ApiError(response.status, await readProblem(response))
  }
  return response
}

export async function apiJson<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Accept', 'application/json')
  const response = await apiFetch(path, { ...init, headers })
  return (await response.json()) as T
}
