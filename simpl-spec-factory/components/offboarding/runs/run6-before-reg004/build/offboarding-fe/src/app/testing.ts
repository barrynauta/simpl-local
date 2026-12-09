import { HttpErrorResponse } from '@angular/common/http';
import { of, throwError } from 'rxjs';
import { Check, Offboarding, Participant } from './models';

export const P: Participant = { id: 'p-1', organization: 'ACME Corp', status: 'ACTIVE', isAuthority: false };
export const REASON = 'The participant asked to leave the data space';

export function problem(status: number, code: string | null, extra: Record<string, unknown> = {}): HttpErrorResponse {
  const error =
    code === null
      ? null
      : {
          type: 'urn:problem-type:simpl:offboarding:' + code,
          title: 'x',
          status,
          detail: 'd',
          instance: 'urn:uuid:abc',
          ...extra,
        };
  return new HttpErrorResponse({ status, error });
}

export function attempt(
  result: Offboarding['result'],
  over: Partial<Offboarding> = {},
  checks: Check[] = []
): Offboarding {
  const status =
    result === 'COMPLETED' || result === 'FORCED' ? 'OFFBOARDED' : result === 'INTERRUPTED' ? 'OFFBOARDING' : 'ACTIVE';
  return {
    id: 'att-1',
    participant: { id: 'p-1', status },
    result,
    checks,
    revokedCredentials: 2,
    failedRevocations: 0,
    disabledAccounts: 1,
    failedAccounts: 0,
    notification: 'QUEUED',
    ...over,
  };
}

export function fakeApi(over: Record<string, unknown> = {}) {
  return {
    offboard: jest.fn(() => of(attempt('COMPLETED'))),
    confirmForced: jest.fn(() => of(attempt('FORCED'))),
    cancelForced: jest.fn(() => of({})),
    createForcedRequest: jest.fn(() => of({ id: 'req-1', reason: REASON, expiresAt: '2026-12-10T10:00:00Z' })),
    getParticipant: jest.fn(() => of(P)),
    getOffboarding: jest.fn(() => of(attempt('STOPPED', {}, [{ check: 'ACTIVE_CONTRACTS', outcome: 'NOT_POSSIBLE' }]))),
    listParticipants: jest.fn(() => of({ page: 0, pageSize: 10, total: 0, items: [] })),
    listPendingForced: jest.fn(() => of({ items: [] })),
    updateCredential: jest.fn(() => of({})),
    createCredential: jest.fn(() => of({})),
    ...over,
  };
}

export function fakeAuth(over: Record<string, unknown> = {}) {
  return {
    isOperator: () => true,
    isSelf: (id: string) => id === 'me',
    login: jest.fn(() => Promise.resolve()),
    userName: () => 'op',
    roles: () => ['IATTR_M'],
    ...over,
  };
}

export { throwError };
