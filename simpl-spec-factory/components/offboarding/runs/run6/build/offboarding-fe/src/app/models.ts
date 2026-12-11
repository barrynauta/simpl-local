export type Status = 'ACTIVE' | 'OFFBOARDING' | 'OFFBOARDED';
export const STATUSES: Status[] = ['ACTIVE', 'OFFBOARDING', 'OFFBOARDED'];

export interface Credential {
  credentialId: string;
  status?: string;
  credentialStatus?: string;
  tier2Fqdn?: string;
}

export interface Participant {
  id: string;
  organization: string;
  applicantEmail?: string;
  isAuthority?: boolean;
  status: Status;
  statusChangeTimestamp?: string;
  creationTimestamp?: string;
  credential?: Credential;
  agents?: Credential[];
}

export interface ParticipantPage {
  page: number;
  pageSize: number;
  total: number;
  items: Participant[];
}

export interface Check {
  check: 'ACTIVE_CONTRACTS' | 'ACTIVE_RESOURCE_DESCRIPTIONS';
  outcome: 'PASSED' | 'FAILED' | 'NOT_POSSIBLE' | 'NOT_APPLICABLE';
  activeCount?: number;
}

export interface ForcedSummary {
  id: string;
  requestedBy: string;
  confirmedBy: string;
  reason: string;
}

export interface Offboarding {
  id: string;
  participant: { id: string; status: Status };
  result: 'COMPLETED' | 'FORCED' | 'STOPPED' | 'INTERRUPTED';
  checks: Check[];
  revokedCredentials: number;
  failedRevocations: number;
  disabledAccounts: number;
  failedAccounts: number;
  notification: 'NOT_APPLICABLE' | 'QUEUED' | 'SENT' | 'NO_ADDRESS';
  forcedRequest?: ForcedSummary;
}

export interface ForcedRequest {
  id: string;
  participantId: string;
  state: 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';
  reason: string;
  basedOnOffboardingId: string;
  requestedBy: string;
  requestedAt: string;
  expiresAt: string;
}

export interface AppConfig {
  keycloakUrl: string;
  realm: string;
  clientId: string;
  apiBase: string;
  idpBase: string;
}
