import type { Document, OnboardingRequest } from '../../generated/onboarding-v1';
import {
  buildListQuery,
  credentialButtonState,
  csrUploadEnabled,
  expirationDate,
  hasActiveFilter,
  hasFaultExecution,
  hasMissingRequestedDocument,
  isRequestedDocument,
  markRetryStarted,
  missingMandatoryDocuments,
  statusLabel,
  type ListQueryState,
} from './request-rules';

function doc(partial: Partial<Document>): Document {
  return { id: 'd', ...partial } as Document;
}

function request(documents: Document[]): Pick<OnboardingRequest, 'documents'> {
  return { documents };
}

describe('statusLabel (D28)', () => {
  it('uses the label the API sends', () => {
    expect(statusLabel({ status: { value: 'IN_REVIEW', label: 'Under review' } } as OnboardingRequest)).toBe('Under review');
  });
  it('falls back to the fixed label', () => {
    expect(statusLabel({ status: { value: 'IN_PROGRESS' } } as OnboardingRequest)).toBe('IN PROGRESS');
    expect(statusLabel(undefined)).toBe('');
  });
});

describe('D75 badge: hasMissingRequestedDocument', () => {
  it('is true for a mandatory requested slot without content', () => {
    expect(hasMissingRequestedDocument(request([doc({ mandatory: true, hasContent: false })]))).toBe(true);
  });
  it('treats a missing mandatory flag as mandatory', () => {
    expect(hasMissingRequestedDocument(request([doc({})]))).toBe(true);
  });
  it('is false once the requested slot has content', () => {
    expect(hasMissingRequestedDocument(request([doc({ mandatory: true, hasContent: true })]))).toBe(false);
  });
  it('is false for an optional requested slot', () => {
    expect(hasMissingRequestedDocument(request([doc({ mandatory: false })]))).toBe(false);
  });
  it('ignores template documents and the eIDAS slot', () => {
    const fromTemplate = doc({ mandatory: true, documentTemplate: { id: 't' } as Document['documentTemplate'] });
    const eidas = doc({ mandatory: true, type: 'EIDAS' } as Partial<Document>);
    expect(isRequestedDocument(fromTemplate)).toBe(false);
    expect(isRequestedDocument(eidas)).toBe(false);
    expect(hasMissingRequestedDocument(request([fromTemplate, eidas]))).toBe(false);
  });
  it('is false without documents', () => {
    expect(hasMissingRequestedDocument(undefined)).toBe(false);
  });
});

describe('missingMandatoryDocuments', () => {
  it('lists only mandatory documents without content', () => {
    const a = doc({ id: 'a', mandatory: true });
    const b = doc({ id: 'b', mandatory: true, hasContent: true });
    const c = doc({ id: 'c', mandatory: false });
    expect(missingMandatoryDocuments(request([a, b, c])).map((d) => d.id)).toEqual(['a']);
  });
});

describe('REG-008: hasFaultExecution', () => {
  it('is true when one rule execution is FAULT', () => {
    const d = doc({ ruleExecutions: [{ status: 'SUCCESS' }, { status: 'FAULT' }] } as Partial<Document>);
    expect(hasFaultExecution(request([d]))).toBe(true);
  });
  it('is false for REJECTED, SUCCESS or no executions', () => {
    const d = doc({ ruleExecutions: [{ status: 'REJECTED' }, { status: 'SUCCESS' }] } as Partial<Document>);
    expect(hasFaultExecution(request([d, doc({})]))).toBe(false);
    expect(hasFaultExecution(undefined)).toBe(false);
  });
});

describe('REG-009: markRetryStarted', () => {
  it('sets EVALUATING and turns FAULT executions into running ones', () => {
    const before = {
      status: { value: 'IN_REVIEW' as const, label: 'IN REVIEW' },
      documents: [doc({ ruleExecutions: [{ status: 'FAULT' }, { status: 'SUCCESS' }] } as Partial<Document>)],
    };
    const after = markRetryStarted(before, 'Evaluating');
    expect(after.status).toEqual({ value: 'EVALUATING', label: 'Evaluating' });
    expect(after.documents?.[0]?.ruleExecutions?.map((e) => e.status)).toEqual(['IN_PROGRESS', 'SUCCESS']);
    expect(before.documents[0]?.ruleExecutions?.[0]?.status).toBe('FAULT');
  });
});

describe('expirationDate (D12)', () => {
  const start = '2026-01-01T00:00:00Z';
  it('adds hours, days and years', () => {
    expect(expirationDate({ lastStatusUpdateTimestamp: start, expirationTimeframe: 5, expirationTimeframeTimeUnit: 'HOUR' })?.toISOString()).toBe(
      '2026-01-01T05:00:00.000Z',
    );
    expect(expirationDate({ lastStatusUpdateTimestamp: start, expirationTimeframe: 2, expirationTimeframeTimeUnit: 'DAY' })?.toISOString()).toBe(
      '2026-01-03T00:00:00.000Z',
    );
    const year = expirationDate({ lastStatusUpdateTimestamp: start, expirationTimeframe: 1, expirationTimeframeTimeUnit: 'YEAR' });
    expect(year?.getUTCFullYear()).toBe(2027);
  });
  it('gives null when data is missing or invalid', () => {
    expect(expirationDate({ lastStatusUpdateTimestamp: start, expirationTimeframeTimeUnit: 'DAY' })).toBeNull();
    expect(expirationDate({ lastStatusUpdateTimestamp: 'x', expirationTimeframe: 1, expirationTimeframeTimeUnit: 'DAY' })).toBeNull();
  });
});

describe('D78: credentialButtonState and csrUploadEnabled', () => {
  it('is hidden before a CSR upload and without a credential', () => {
    expect(credentialButtonState({ csrUploaded: false })).toEqual({ visible: false, enabled: false, mode: 'issue' });
  });
  it('issues a new credential after the CSR upload', () => {
    expect(credentialButtonState({ csrUploaded: true, credentialId: null })).toEqual({ visible: true, enabled: true, mode: 'issue' });
  });
  it('re-downloads once a credential is linked, even without a CSR in this session', () => {
    expect(credentialButtonState({ csrUploaded: false, credentialId: 'cred-1' })).toEqual({ visible: true, enabled: true, mode: 'redownload' });
  });
  it('is disabled while busy', () => {
    expect(credentialButtonState({ csrUploaded: true, busy: true }).enabled).toBe(false);
  });
  it('treats an empty credentialId as not linked', () => {
    expect(credentialButtonState({ csrUploaded: true, credentialId: '' }).mode).toBe('issue');
  });
  it('disables the CSR upload once a credential is linked', () => {
    expect(csrUploadEnabled(undefined)).toBe(true);
    expect(csrUploadEnabled('')).toBe(true);
    expect(csrUploadEnabled('cred-1')).toBe(false);
  });
});

describe('buildListQuery', () => {
  const base: ListQueryState = { page: 0, size: 10, sortField: 'creationTimestamp', sortDirection: 'desc' };
  it('builds page, size and sort with no filters', () => {
    expect(buildListQuery(base)).toEqual({ page: 0, size: 10, sort: ['creationTimestamp,desc'], filter: {} });
  });
  it('keeps only non-empty trimmed filters', () => {
    expect(buildListQuery({ ...base, status: 'IN_REVIEW', email: ' ', organization: ' Acme ' }).filter).toEqual({
      status: 'IN_REVIEW',
      organization: 'Acme',
    });
  });
  it('clamps page and size', () => {
    const q = buildListQuery({ ...base, page: -2, size: 0, sortField: 'lastStatusUpdateTimestamp', sortDirection: 'asc' });
    expect(q).toMatchObject({ page: 0, size: 1, sort: ['lastStatusUpdateTimestamp,asc'] });
  });
  it('hasActiveFilter', () => {
    expect(hasActiveFilter(base)).toBe(false);
    expect(hasActiveFilter({ ...base, email: 'a@b.c' })).toBe(true);
  });
});
