export type ParticipantStatus = 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED';
export const KNOWN_STATUSES: ParticipantStatus[] = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'];

export type CredentialStatus = 'VALID' | 'EXPIRED' | 'REVOKED' | 'SUSPENDED';

export interface Participant {
  id: string;
  organization: string;
  applicantEmail?: string;
  isAuthority?: boolean;
  creationTimestamp?: string;
  updateTimestamp?: string;
  status: ParticipantStatus;
  statusChangeTimestamp?: string;
  credential?: { credentialId?: string; status?: CredentialStatus };
}

export interface ParticipantPage {
  page?: number;
  pageSize?: number;
  total?: number;
  items: Participant[];
}

export type CheckName = 'ACTIVE_CONTRACTS' | 'ACTIVE_RESOURCE_DESCRIPTIONS';
export type Outcome = 'PASSED' | 'FAILED' | 'NOT_POSSIBLE' | 'NOT_APPLICABLE';

export interface CheckOutcome {
  check: CheckName;
  outcome: Outcome;
  activeCount?: number;
}

export type OffboardingResult = 'COMPLETED' | 'FORCED' | 'STOPPED' | 'INTERRUPTED';
export type NotificationState = 'NOT_APPLICABLE' | 'QUEUED' | 'SENT' | 'NO_ADDRESS';

export interface Offboarding {
  id: string;
  participant: { id: string; status: ParticipantStatus };
  requestedBy: string;
  requestedAt: string;
  finishedAt: string;
  result: OffboardingResult;
  reason: string;
  checks: CheckOutcome[];
  revokedCredentials: number;
  failedRevocations: number;
  disabledAccounts: number;
  disabledUserIds: string[];
  failedAccounts: number;
  notification: NotificationState;
  recovered?: boolean;
  forcedRequest?: { id: string; requestedBy: string; confirmedBy: string; reason: string };
}

export type ForcedRequestState = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';

export interface ForcedOffboardingRequest {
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

/** The participant as the dialogs need it. */
export interface DialogParticipant {
  id: string;
  organization: string;
  status: ParticipantStatus;
}

/** A reason is valid with 20 to 2000 characters and at least one that is not a space (m28, V1). */
export function isValidReason(reason: string): boolean {
  return reason.length >= 20 && reason.length <= 2000 && /\S/.test(reason);
}
