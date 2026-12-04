export interface Ref {
  id: string
  label?: string
  value?: string
}
export interface MimeType {
  id: string
  value: string
  description?: string
}
export interface Execution {
  id?: string
  name?: string
  ruleType?: string
  status?: string
  remarks?: { code?: string; message: string }[]
}
export interface DocumentTemplate {
  id?: string
  name: string
  description: string
  mandatory: boolean
  mimeType: MimeType | { id: string }
  type?: string
}
export interface Doc {
  id: string
  documentTemplate?: DocumentTemplate
  mimeType?: MimeType
  description?: string
  filename?: string
  filesize?: number
  hasContent?: boolean
  mandatory?: boolean
  type?: string
  ruleExecutions?: Execution[]
}
export interface Comment {
  id: string
  author?: string
  content: string
  creationTimestamp?: string
}
export interface OnboardingRequest {
  id: string
  participantId?: string
  status: Ref
  applicant?: { username?: string; firstName?: string; lastName?: string; email?: string }
  participantType?: Ref
  onboardingTemplate?: { applicationInstructions?: string }
  organization: string
  contactEmail?: string
  documents?: Doc[]
  comments?: Comment[]
  identityAttributes?: { code: string }[]
  rejectionCause?: string
  expirationTimeframe?: number
  expirationTimeframeTimeUnit?: string
  creationTimestamp?: string
  lastStatusUpdateTimestamp?: string
  credentialId?: string
}
export interface Page<T> {
  content: T[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}
export interface Template {
  id?: string
  participantType: Ref
  description: string
  documentTemplates: DocumentTemplate[]
  identityAttributes: { code: string }[]
  expirationTimeframe: number
  expirationTimeframeTimeUnit: string
  applicationInstructions?: string
}
