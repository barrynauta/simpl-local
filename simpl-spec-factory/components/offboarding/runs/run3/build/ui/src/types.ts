export type Status = 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED'
export const STATUSES: Status[] = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED']

export interface Agent {
  credentialId?: string
  credentialStatus?: string
  tier2Fqdn?: string
  registrationTimestamp?: string
}
export interface Participant {
  id: string
  organization: string
  creationTimestamp?: string
  statusChangeTimestamp?: string
  applicantEmail?: string
  status: Status
  isAuthority?: boolean
  participantRoles?: string[]
  agents?: Agent[]
}
export interface CheckOutcome {
  check: 'ACTIVE_CONTRACTS' | 'ACTIVE_RESOURCE_DESCRIPTIONS'
  outcome: 'PASSED' | 'FAILED' | 'NOT_POSSIBLE' | 'NOT_APPLICABLE'
  activeCount?: number
}
export interface Offboarding {
  id: string
  participant: { id: string; status: Status }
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
  notification: 'NOT_APPLICABLE' | 'QUEUED' | 'SENT' | 'NO_ADDRESS'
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

export interface CloseInfo {
  reload: boolean
  gone: boolean
  login: boolean
}
