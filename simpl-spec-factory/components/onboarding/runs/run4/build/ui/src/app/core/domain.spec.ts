import {
  ACCESS_DENIED,
  APPLICANT_LIST,
  NOTARY_LIST,
  TEMPLATES_PAGE,
  bytesToBase64,
  base64ToBytes,
  expirationDate,
  hasFaultExecutions,
  landingPath,
  missingMandatoryDocuments,
  newestFirst,
  showAdditionalDocsBadge,
  statusLabel,
} from './domain';
import { realmFromIssuer, rolesFromClaims } from './auth.service';
import { resolveApiUrl } from './api.interceptor';
import { DEFAULT_CONFIG, normaliseConfig } from './runtime-config';

describe('landing by role (D67, D27)', () => {
  it('APPLICANT lands on the request list', () => {
    expect(landingPath(['APPLICANT'])).toBe(APPLICANT_LIST);
    expect(APPLICANT_LIST).toBe('/onboarding/application/onboarding-requests');
  });
  it('NOTARY lands on the request management page', () => {
    expect(landingPath(['NOTARY'])).toBe(NOTARY_LIST);
  });
  it('T2IAA_M lands on the template pages', () => {
    expect(landingPath(['T2IAA_M'])).toBe(TEMPLATES_PAGE);
  });
  it('NOTARY and T2IAA_M together land on the notary page', () => {
    expect(landingPath(['T2IAA_M', 'NOTARY'])).toBe(NOTARY_LIST);
  });
  it('no known role gives Access denied', () => {
    expect(landingPath([])).toBe(ACCESS_DENIED);
    expect(landingPath(['default-roles-authority', 'offline_access'])).toBe(ACCESS_DENIED);
  });
});

describe('token claims', () => {
  it('reads roles from client-roles only', () => {
    expect(rolesFromClaims({ 'client-roles': ['NOTARY', 'T2IAA_M'] })).toEqual(['NOTARY', 'T2IAA_M']);
    expect(rolesFromClaims({ realm_access: { roles: ['NOTARY'] } } as never)).toEqual([]);
    expect(rolesFromClaims(undefined)).toEqual([]);
  });
  it('realm from issuer', () => {
    expect(realmFromIssuer('http://localhost:8396/auth/realms/onboarding')).toBe('onboarding');
    expect(realmFromIssuer('http://localhost:8396/auth/realms/authority/')).toBe('authority');
    expect(realmFromIssuer(undefined)).toBeUndefined();
  });
});

describe('API prefix by realm', () => {
  const cfg = { ...DEFAULT_CONFIG };
  it('applicant realm uses the applicant prefix', () => {
    expect(resolveApiUrl('/__onboarding__/v1/onboarding-requests', cfg, 'applicant')).toBe(
      'http://localhost:8396/onboardingApplicantApi/v1/onboarding-requests',
    );
  });
  it('authority realm uses the management prefix', () => {
    expect(resolveApiUrl('/__onboarding__/v1/onboarding-requests', cfg, 'management')).toBe(
      'http://localhost:8396/onboardingManagementApi/v1/onboarding-requests',
    );
  });
  it('empty prefixes (direct backend instance)', () => {
    const direct = { ...cfg, apiUrl: 'http://localhost:8394', apiApplicantPrefix: '', apiManagementPrefix: '' };
    expect(resolveApiUrl('/__onboarding__/tier1/v2/onboarding-requests', direct, 'management')).toBe(
      'http://localhost:8394/tier1/v2/onboarding-requests',
    );
  });
  it('identity provider calls go to the IdP url', () => {
    expect(resolveApiUrl('/__identityprovider__/tier1/v2/credentials/c1', cfg, 'applicant')).toBe(
      'http://localhost:8396/identityApplicantApi/tier1/v2/credentials/c1',
    );
  });
  it('other urls are left alone (no token)', () => {
    expect(resolveApiUrl('/runtime-config.json', cfg, 'applicant')).toBeNull();
  });
});

describe('runtime config (D68)', () => {
  it('keeps empty prefixes and booleans from strings', () => {
    const c = normaliseConfig({ eidasEnabled: 'false', apiUrl: 'http://localhost:8394/', apiApplicantPrefix: '', apiManagementPrefix: '' });
    expect(c.eidasEnabled).toBe(false);
    expect(c.apiApplicantPrefix).toBe('');
    expect(c.apiManagementPrefix).toBe('');
    expect(c.apiUrl).toBe('http://localhost:8394');
  });
  it('falls back to defaults', () => {
    const c = normaliseConfig(null);
    expect(c.keycloakRealm).toBe('onboarding');
    expect(c.keycloakManagementRealm).toBe('authority');
    expect(c.keycloakClientId).toBe('frontend-cli');
  });
});

describe('additional documents badge (D75)', () => {
  const templateIds = new Set(['dt-1', 'dt-2']);
  it('shown when a NOTARY-requested mandatory slot has no content', () => {
    const docs = [
      { id: 'a', documentTemplate: { id: 'dt-1' }, mandatory: true, hasContent: true },
      { id: 'b', documentTemplate: { id: 'dt-extra' }, mandatory: true, hasContent: false },
    ];
    expect(showAdditionalDocsBadge(docs, templateIds)).toBe(true);
  });
  it('shown for a slot without document template', () => {
    expect(showAdditionalDocsBadge([{ id: 'b', mandatory: true, filesize: 0 }])).toBe(true);
  });
  it('not shown once the requested slot has content', () => {
    expect(showAdditionalDocsBadge([{ id: 'b', documentTemplate: { id: 'x' }, mandatory: true, hasContent: true }], templateIds)).toBe(false);
  });
  it('not shown for empty template-derived slots', () => {
    expect(showAdditionalDocsBadge([{ id: 'a', documentTemplate: { id: 'dt-2' }, mandatory: true, hasContent: false }], templateIds)).toBe(false);
  });
  it('not shown for an optional requested slot', () => {
    expect(showAdditionalDocsBadge([{ id: 'b', mandatory: false, hasContent: false }])).toBe(false);
  });
  it('not shown without documents', () => {
    expect(showAdditionalDocsBadge(undefined)).toBe(false);
  });
});

describe('other domain rules', () => {
  it('status label prefers the label of the answer', () => {
    expect(statusLabel({ value: 'IN_PROGRESS' })).toBe('IN PROGRESS');
    expect(statusLabel({ value: 'IN_REVIEW', label: 'In review' })).toBe('In review');
  });
  it('missing mandatory documents', () => {
    expect(missingMandatoryDocuments([{ mandatory: true, hasContent: false }])).toBe(true);
    expect(missingMandatoryDocuments([{ mandatory: false, hasContent: false }])).toBe(false);
  });
  it('newest comments first', () => {
    const sorted = newestFirst([
      { id: '1', creationTimestamp: '2026-01-01T10:00:00Z' },
      { id: '2', creationTimestamp: '2026-02-01T10:00:00Z' },
    ]);
    expect(sorted.map((c) => c.id)).toEqual(['2', '1']);
  });
  it('fault executions', () => {
    expect(hasFaultExecutions([{ ruleExecutions: [{ status: 'FAULT' }] }])).toBe(true);
    expect(hasFaultExecutions([{ ruleExecutions: [{ status: 'SUCCESS' }] }])).toBe(false);
  });
  it('expiration date', () => {
    expect(expirationDate('2026-01-01T00:00:00Z', 2, 'DAY')?.toISOString()).toBe('2026-01-03T00:00:00.000Z');
    expect(expirationDate(undefined, 2, 'DAY')).toBeNull();
  });
  it('base64 round trip', () => {
    const bytes = new Uint8Array([0, 1, 2, 250, 255]);
    expect(Array.from(base64ToBytes(bytesToBase64(bytes)))).toEqual(Array.from(bytes));
  });
});
