import { HttpErrorResponse } from '@angular/common/http';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Provider } from '@angular/core';
import { provideRouter } from '@angular/router';
import { APP_CONFIG, DEFAULT_CONFIG } from '../core/config';
import { AuthService } from '../core/auth.service';
import { Offboarding, Participant } from '../core/models';

export class FakeAuth {
  manage = true;
  ids = ['operator1-sub', 'operator1'];
  login = jest.fn();
  roles(): string[] {
    return this.manage ? ['IATTR_M'] : ['NOTARY'];
  }
  canManage(): boolean {
    return this.manage;
  }
  identities(): string[] {
    return this.ids;
  }
  userName(): string {
    return 'operator1';
  }
  roleLabel(): string {
    return this.manage ? 'IATTR_M' : 'NOTARY';
  }
}

export function testProviders(auth: FakeAuth, extra: Provider[] = []): unknown[] {
  return [
    provideHttpClient(),
    provideHttpClientTesting(),
    provideRouter([]),
    { provide: APP_CONFIG, useValue: DEFAULT_CONFIG },
    { provide: AuthService, useValue: auth },
    ...extra,
  ];
}

export const PID = '7d1e8f9a-3c4b-4d5e-9f6a-81b2c3d4e5f6';

export function participant(overrides: Partial<Participant> = {}): Participant {
  return {
    id: PID,
    organization: 'Initech Analytics',
    isAuthority: false,
    status: 'ACTIVE',
    creationTimestamp: '2025-04-15T10:00:00Z',
    statusChangeTimestamp: '2026-12-01T10:00:00Z',
    applicantEmail: 'contact@initech.example',
    credential: { credentialId: 'zCred1', status: 'VALID' },
    ...overrides,
  };
}

export function attempt(overrides: Partial<Offboarding> = {}): Offboarding {
  return {
    id: '11111111-2222-4333-8444-555555555555',
    participant: { id: PID, status: 'OFFBOARDED' },
    requestedBy: 'operator1-sub',
    requestedAt: '2026-12-12T10:00:00Z',
    finishedAt: '2026-12-12T10:00:05Z',
    result: 'COMPLETED',
    reason: 'Participant asked to leave the data space, case GA-2026-114.',
    checks: [
      { check: 'ACTIVE_CONTRACTS', outcome: 'PASSED' },
      { check: 'ACTIVE_RESOURCE_DESCRIPTIONS', outcome: 'PASSED' },
    ],
    revokedCredentials: 2,
    failedRevocations: 0,
    disabledAccounts: 3,
    disabledUserIds: [],
    failedAccounts: 0,
    notification: 'QUEUED',
    ...overrides,
  };
}

export const INSTANCE = 'urn:uuid:0f0e0d0c-0b0a-4908-8706-050403020100';

export function problem(status: number, code: string | null, extra: Record<string, unknown> = {}): HttpErrorResponse {
  const body =
    code === null
      ? null
      : {
          type: `urn:problem-type:simpl:offboarding:${code}`,
          title: 't',
          status,
          detail: 'detail text',
          instance: INSTANCE,
          ...extra,
        };
  return new HttpErrorResponse({ status, error: body, statusText: 'x', url: '/v1/x' });
}

export const REASON = 'Participant asked to leave the data space, case GA-2026-114.';

/** axe with the WCAG 2.5.3 rule switched on (REG-003): it is not part of the default rule set. */
export async function a11y(element: Element) {
  const { axe } = await import('jest-axe');
  return axe(element as HTMLElement, { rules: { 'label-content-name-mismatch': { enabled: true } } });
}
