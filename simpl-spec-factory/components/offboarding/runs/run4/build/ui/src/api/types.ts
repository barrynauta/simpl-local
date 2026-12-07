export type ParticipantStatus = 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED'
export type CheckName = 'ACTIVE_CONTRACTS' | 'ACTIVE_RESOURCE_DESCRIPTIONS'
export type CheckOutcomeKind = 'PASSED' | 'FAILED' | 'NOT_POSSIBLE' | 'NOT_APPLICABLE'

export interface CheckOutcome {
  check: CheckName
  outcome: CheckOutcomeKind
  activeCount?: number
}

export interface Participant {
  id: string
  organization: string
  applicantEmail?: string
  isAuthority?: boolean
  creationTimestamp?: string
  status: ParticipantStatus
  statusChangeTimestamp?: string
  credential?: { credentialId?: string; status?: string }
}

export interface ParticipantPage {
  items: Participant[]
  total?: number
  page?: number
  pageSize?: number
}

export interface Credential {
  credentialId: string
  status: string
  expiryDate?: string
  issuanceDate?: string
  lastStatusChangeDate?: string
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

export interface Offboarding {
  id: string
  participant: { id: string; status: ParticipantStatus }
  result: 'COMPLETED' | 'FORCED' | 'STOPPED' | 'INTERRUPTED'
  reason?: string
  checks: CheckOutcome[]
  revokedCredentials: number
  failedRevocations: number
  disabledAccounts: number
  failedAccounts: number
  notification?: 'NOT_APPLICABLE' | 'QUEUED' | 'SENT' | 'NO_ADDRESS'
  forcedRequest?: { id: string; requestedBy: string; confirmedBy: string; reason: string }
}
