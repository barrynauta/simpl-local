export type ParticipantStatus = 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED';
export const PARTICIPANT_STATUSES: readonly ParticipantStatus[] = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'];

export type CredentialStatus = 'VALID' | 'EXPIRED' | 'REVOKED' | 'SUSPENDED';

export interface CredentialRef {
  credentialId?: string;
  status?: CredentialStatus;
}

export interface Participant {
  id: string;
  organization: string;
  applicantEmail?: string;
  isAuthority?: boolean;
  creationTimestamp?: string;
  status: ParticipantStatus;
  statusChangeTimestamp?: string;
  credential?: CredentialRef | null;
}

export interface ParticipantPage {
  page: number;
  pageSize: number;
  total: number;
  items: Participant[];
}

export type CheckName = 'ACTIVE_CONTRACTS' | 'ACTIVE_RESOURCE_DESCRIPTIONS';
export type CheckOutcomeValue = 'PASSED' | 'FAILED' | 'NOT_POSSIBLE' | 'NOT_APPLICABLE';

export interface CheckOutcome {
  check: CheckName;
  outcome: CheckOutcomeValue;
  activeCount?: number;
}

export type OffboardingResult = 'COMPLETED' | 'FORCED' | 'STOPPED' | 'INTERRUPTED';
export type NotificationState = 'NOT_APPLICABLE' | 'QUEUED' | 'SENT' | 'NO_ADDRESS';

export interface ForcedRequestSummary {
  id: string;
  requestedBy: string;
  confirmedBy: string;
  reason: string;
}

export interface Offboarding {
  id: string;
  participant: { id: string; status: ParticipantStatus };
  requestedBy?: string;
  requestedAt?: string;
  reason?: string;
  finishedAt?: string;
  result: OffboardingResult;
  checks: CheckOutcome[];
  revokedCredentials: number;
  failedRevocations: number;
  disabledAccounts: number;
  failedAccounts: number;
  notification: NotificationState;
  forcedRequest?: ForcedRequestSummary;
}

export type ForcedRequestState = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';

export interface ForcedRequest {
  id: string;
  participantId: string;
  state: ForcedRequestState;
  reason: string;
  basedOnOffboardingId: string;
  requestedBy: string;
  requestedAt: string;
  expiresAt: string;
  confirmedBy?: string;
  offboardingId?: string;
  cancelledBy?: string;
}

export interface AppConfig {
  issuer: string;
  realm: string;
  clientId: string;
  apiBase: string;
  idpBase: string;
}
