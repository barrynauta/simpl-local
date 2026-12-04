import { token } from './auth'

/** An RFC 9457 problem answer of the API (D4). */
export class ApiError extends Error {
  constructor(
    public status: number,
    public type: string,
    public detail: string,
  ) {
    super(detail || `HTTP ${status}`)
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  const t = await token()
  if (t) headers.Authorization = `Bearer ${t}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
  if (res.status === 204) return undefined as T
  const text = await res.text()
  const data = text ? JSON.parse(text) : undefined
  if (!res.ok) {
    throw new ApiError(res.status, data?.type ?? '', data?.detail ?? data?.title ?? `HTTP ${res.status}`)
  }
  return data as T
}

export const api = {
  get: <T>(p: string) => request<T>('GET', p),
  post: <T>(p: string, b?: unknown) => request<T>('POST', p, b),
  put: <T>(p: string, b?: unknown) => request<T>('PUT', p, b),
  patch: <T>(p: string, b?: unknown) => request<T>('PATCH', p, b),
  del: <T>(p: string) => request<T>('DELETE', p),
}

export const errorText = (e: unknown) => (e instanceof ApiError ? e.detail : String((e as Error)?.message ?? e))

export interface Ref { id: string; label?: string; value?: string }
export interface MimeType { id: string; value: string; description?: string }
export interface DocumentTemplate {
  id?: string; name: string; description?: string; mandatory: boolean; mimeType?: MimeType; type?: string
  creationTimestamp?: string; updateTimestamp?: string
}
export interface Remark { code?: string; message?: string; ruleName?: string }
export interface Execution { id: string; ruleType: string; name: string; status: string; remarks?: Remark[] }
export interface Doc {
  id: string; documentTemplate?: DocumentTemplate; mimeType?: MimeType; description?: string; filename?: string
  filesize?: number; hasContent: boolean; mandatory: boolean; content?: string; ruleExecutions?: Execution[]
  type?: string; creationTimestamp?: string; updateTimestamp?: string; eidasSignatureVerified?: boolean
}
export interface Comment { id: string; author: string; content: string; creationTimestamp: string }
export interface OnboardingRequest {
  id: string; participantId?: string; status: Ref; applicant: { username?: string; firstName?: string; lastName?: string; email?: string }
  participantType: Ref; onboardingTemplate?: { applicationInstructions?: string }; organization: string
  contactEmail: string; documents: Doc[]; comments: Comment[]; identityAttributes: { code: string }[]
  rejectionCause?: string; expirationTimeframe: number; expirationTimeframeTimeUnit: string
  creationTimestamp: string; updateTimestamp: string; lastStatusUpdateTimestamp: string; credentialId?: string
}
export interface Page<T> { content: T[]; page: { size: number; number: number; totalElements: number; totalPages: number } }
export interface Template {
  id: string; participantType: Ref; description?: string; documentTemplates: DocumentTemplate[]
  identityAttributes: { code: string }[]; expirationTimeframe: number; expirationTimeframeTimeUnit: string
  applicationInstructions?: string
}
export interface EidasAttribute { id: string; uri: string; friendlyName: string; humanReadableName?: string; personType: string; value?: string }
export interface Rule {
  id?: string; ruleType: string; name: string; description: string; validSince: string; validTo?: string
  active?: boolean; forApproval?: boolean; required?: boolean; used?: boolean; documentTemplate?: { id: string; name?: string }
  validationUri?: string; rules?: Rule[]; strategy?: string; eidasPersonType?: string
  eidasAttribute?: { id: string; friendlyName?: string }; eidasAttributeCondition?: string; eidasAttributeValue?: string
}
