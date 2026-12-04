import { keycloak } from './auth'

/** Error carrying the RFC 9457 problem detail of the API (D4). */
export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message)
  }
}

export async function api<T = unknown>(method: string, path: string, body?: unknown): Promise<T> {
  await keycloak.updateToken(30).catch(() => keycloak.login())
  const headers: Record<string, string> = {
    Accept: 'application/json',
    Authorization: `Bearer ${keycloak.token}`,
  }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const res = await fetch(path, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  })
  if (!res.ok) {
    let detail = `${res.status} ${res.statusText}`
    try {
      const problem = await res.json()
      detail = problem.detail ?? problem.title ?? detail
    } catch {
      /* not a problem body */
    }
    throw new ApiError(res.status, detail)
  }
  if (res.status === 204) return undefined as T
  const text = await res.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export function errorText(e: unknown): string {
  return e instanceof Error ? e.message : String(e)
}

/** Reads a file as base64 without the data URL prefix (D11 upload body). */
export function fileToBase64(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result).replace(/^data:[^,]*,/, ''))
    reader.onerror = () => reject(reader.error)
    reader.readAsDataURL(file)
  })
}
