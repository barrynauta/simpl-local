import { bearerToken, getConfig } from './config';

export interface Participant {
  id: string;
  organization: string;
  status?: string;
  statusChangeTimestamp?: string;
  applicantEmail?: string;
  participantRoles?: string[];
  creationTimestamp?: string;
}

export interface CheckOutcome {
  check: string;
  outcome: string;
  activeCount?: number;
}

export interface Offboarding {
  id: string;
  participant: { id: string; status: string };
  requestedBy: string;
  requestedAt: string;
  finishedAt: string;
  reason: string;
  result: string;
  checks: CheckOutcome[];
  revokedCredentials: number;
  failedRevocations: number;
  disabledAccounts: number;
  disabledUserIds: string[];
  failedAccounts: number;
  notification: string;
  forcedRequest?: { id: string; requestedBy: string; confirmedBy: string; reason: string };
  interruptionReason?: string;
}

export interface ForcedRequest {
  id: string;
  participantId: string;
  state: string;
  reason: string;
  basedOnOffboardingId: string;
  requestedBy: string;
  requestedAt: string;
  expiresAt: string;
  confirmedBy?: string;
  cancelledBy?: string;
}

export interface Paged<T> {
  items: T[];
  total?: number;
  page?: number;
  pageSize?: number;
}

async function request<T>(method: string, path: string, body?: unknown): Promise<{ status: number; body: T | null }> {
  const res = await fetch(getConfig().apiUrl + path, {
    method,
    headers: {
      Authorization: 'Bearer ' + bearerToken(),
      Accept: 'application/json',
      ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
    },
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  let parsed: T | null = null;
  try {
    parsed = text ? (JSON.parse(text) as T) : null;
  } catch {
    parsed = null;
  }
  return { status: res.status, body: parsed };
}

export class ApiError extends Error {
  constructor(public status: number, public problem?: { type?: string; detail?: string; instance?: string }) {
    super(problem?.detail ?? 'request failed');
  }
}

async function expectOk<T>(method: string, path: string, body?: unknown): Promise<T> {
  const { status, body: parsed } = await request<T>(method, path, body);
  if (status >= 400) {
    throw new ApiError(status, parsed as { type?: string; detail?: string; instance?: string });
  }
  return parsed as T;
}

export const api = {
  listParticipants(statuses?: string[], page = 0, pageSize = 20): Promise<Paged<Participant>> {
    const q = new URLSearchParams({ page: String(page), pageSize: String(pageSize) });
    if (statuses && statuses.length) {
      statuses.forEach((s) => q.append('statuses', s));
    }
    return expectOk('GET', getConfig().idpTier1Url + '/participants?' + q.toString());
  },
  getParticipant(id: string): Promise<Participant> {
    return expectOk('GET', getConfig().idpTier1Url + '/participants/' + id);
  },
  offboard(participantId: string, reason: string): Promise<Offboarding> {
    return expectOk('POST', '/participants/' + participantId + '/offboardings', { reason });
  },
  getOffboarding(participantId: string, id: string): Promise<Offboarding> {
    return expectOk('GET', '/participants/' + participantId + '/offboardings/' + id);
  },
  listForcedRequests(participantId: string): Promise<{ items: ForcedRequest[] }> {
    return expectOk('GET', '/participants/' + participantId + '/forcedOffboardingRequests');
  },
  createForcedRequest(participantId: string, reason: string): Promise<ForcedRequest> {
    return expectOk('POST', '/participants/' + participantId + '/forcedOffboardingRequests', { reason });
  },
  confirmForcedRequest(participantId: string, requestId: string): Promise<Offboarding> {
    return expectOk('POST', '/participants/' + participantId + '/forcedOffboardingRequests/' + requestId + '/confirmation');
  },
  cancelForcedRequest(participantId: string, requestId: string): Promise<ForcedRequest> {
    return expectOk('POST', '/participants/' + participantId + '/forcedOffboardingRequests/' + requestId + '/cancellation');
  },
};
