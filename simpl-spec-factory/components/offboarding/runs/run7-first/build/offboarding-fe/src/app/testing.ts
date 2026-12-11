import { Observable, of } from 'rxjs';
import axe from 'axe-core';
import { HttpErrorResponse } from '@angular/common/http';
import { ForcedRequest, Offboarding, Participant, ParticipantPage } from './models';
import { Session } from './auth.service';

export function participant(over: Partial<Participant> = {}): Participant {
  return {
    id: '5a0e0000-0000-4000-8000-000000000001',
    organization: 'Acme Data',
    applicantEmail: 'ops@acme.example',
    isAuthority: false,
    creationTimestamp: '2026-11-01T10:00:00Z',
    status: 'ACTIVE',
    statusChangeTimestamp: '2026-11-02T10:00:00Z',
    credential: { credentialId: 'zCred1', status: 'VALID' },
    ...over,
  };
}

export function page(items: Participant[], total = items.length): ParticipantPage {
  return { page: 0, pageSize: 10, total, items };
}

export function attempt(over: Partial<Offboarding> = {}): Offboarding {
  return {
    id: '11111111-1111-4111-8111-111111111111',
    participant: { id: '5a0e0000-0000-4000-8000-000000000001', status: 'OFFBOARDED' },
    result: 'COMPLETED',
    checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'PASSED' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
    ],
    revokedCredentials: 2,
    failedRevocations: 0,
    disabledAccounts: 1,
    failedAccounts: 0,
    notification: 'QUEUED',
    ...over,
  };
}

export function forcedRequest(over: Partial<ForcedRequest> = {}): ForcedRequest {
  return {
    id: '22222222-2222-4222-8222-222222222222',
    participantId: '5a0e0000-0000-4000-8000-000000000001',
    state: 'PENDING',
    reason: 'The agent of the participant has been shut down for good.',
    basedOnOffboardingId: '33333333-3333-4333-8333-333333333333',
    requestedBy: 'user-op1',
    requestedAt: '2026-12-01T09:00:00Z',
    expiresAt: '2026-12-04T09:00:00Z',
    ...over,
  };
}

export function problem(status: number, code: string, instance = 'urn:uuid:aaaa'): HttpErrorResponse {
  return new HttpErrorResponse({
    status,
    error: { type: `urn:problem-type:simpl:offboarding:${code}`, title: 'x', status, detail: 'y', instance },
  });
}

export function session(roles: string[] = ['IATTR_M'], extra: Record<string, unknown> = {}): Session {
  return {
    token: 'tok',
    tokenParsed: { sub: 'user-op2', preferred_username: 'operator2', realm_access: { roles }, ...extra },
    updateToken: () => Promise.resolve(true),
    login: jest.fn(() => Promise.resolve()),
  };
}

export const REASON = 'Participant asked to leave the data space, case GA-2026-114.';

/** A fake ApiService: every call is a jest mock returning the given observable. */
export function fakeApi(over: Record<string, (...args: any[]) => Observable<any>> = {}) {
  const overrides = Object.fromEntries(Object.entries(over).map(([key, fn]) => [key, jest.fn(fn)]));
  return {
    listParticipants: jest.fn(() => of(page([participant()]))),
    getParticipant: jest.fn(() => of(participant())),
    rereadParticipant: jest.fn(() => of(participant())),
    setCredentialStatus: jest.fn(() => of({})),
    renewCredential: jest.fn(() => of({})),
    offboard: jest.fn(() => of(attempt())),
    getOffboarding: jest.fn(() =>
      of(attempt({ result: 'STOPPED', checks: [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }] })),
    ),
    createForcedRequest: jest.fn(() => of(forcedRequest())),
    listPendingForcedRequests: jest.fn(() => of([])),
    confirmForcedRequest: jest.fn(() => of(attempt({ result: 'FORCED' }))),
    cancelForcedRequest: jest.fn(() => of(forcedRequest({ state: 'CANCELLED' }))),
    ...overrides,
  };
}

/** axe-core on a DOM element, with the rule of REG-003 (label in name) on; colour contrast needs a real browser. */
export async function axeViolations(root: Element): Promise<string[]> {
  const result = await axe.run(root as HTMLElement, {
    rules: {
      'color-contrast': { enabled: false },
      region: { enabled: false },
      'label-content-name-mismatch': { enabled: true },
    },
  });
  return result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.html).join(' | ')}`);
}
