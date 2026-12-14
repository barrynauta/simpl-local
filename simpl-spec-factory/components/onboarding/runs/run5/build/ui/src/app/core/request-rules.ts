import type {
  Document,
  ExpirationTimeframeTimeUnit,
  OnboardingRequest,
  OnboardingStatusValue,
  SearchFilterParameter,
} from '../../generated/onboarding-v1';

/** Fallback labels (D28) when the API sends no label. */
export const STATUS_LABELS: Readonly<Record<OnboardingStatusValue, string>> = {
  IN_PROGRESS: 'IN PROGRESS',
  EVALUATING: 'EVALUATING',
  IN_REVIEW: 'IN REVIEW',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
};

export const STATUS_VALUES: readonly OnboardingStatusValue[] = ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW', 'APPROVED', 'REJECTED'];

export const BADGE_ADDITIONAL_DOCUMENTS = 'Additional documents requested';

export function statusValue(request: Pick<OnboardingRequest, 'status'> | undefined): OnboardingStatusValue | undefined {
  return request?.status?.value;
}

/** The label the API sends (D28), else the fixed fallback. */
export function statusLabel(request: Pick<OnboardingRequest, 'status'> | undefined): string {
  const label = request?.status?.label;
  if (typeof label === 'string' && label.trim() !== '') {
    return label;
  }
  const value = statusValue(request);
  return value ? STATUS_LABELS[value] : '';
}

/** A slot the NOTARY requested: a document without document template that is not the eIDAS slot. */
export function isRequestedDocument(document: Document): boolean {
  return !document.documentTemplate && document.type !== 'EIDAS';
}

/** D75: a mandatory requested slot without content gives the badge 'Additional documents requested'. */
export function hasMissingRequestedDocument(request: Pick<OnboardingRequest, 'documents'> | undefined): boolean {
  return (request?.documents ?? []).some((d) => isRequestedDocument(d) && d.mandatory !== false && d.hasContent !== true);
}

/** Mandatory slots without content; submit stays disabled while any exists (SIMPL-6284 AC5). */
export function missingMandatoryDocuments(request: Pick<OnboardingRequest, 'documents'> | undefined): Document[] {
  return (request?.documents ?? []).filter((d) => d.mandatory === true && d.hasContent !== true);
}

/** REG-008: "Retry Failed Rules" is shown only when at least one rule execution is FAULT. */
export function hasFaultExecution(request: Pick<OnboardingRequest, 'documents'> | undefined): boolean {
  return (request?.documents ?? []).some((d) => (d.ruleExecutions ?? []).some((e) => e.status === 'FAULT'));
}

/** REG-009: after the retry the request shows EVALUATING and the failed executions show as running. */
export function markRetryStarted<T extends Pick<OnboardingRequest, 'documents' | 'status'>>(request: T, evaluatingLabel: string): T {
  return {
    ...request,
    status: { ...request.status, value: 'EVALUATING', label: evaluatingLabel },
    documents: (request.documents ?? []).map((d) => ({
      ...d,
      ruleExecutions: (d.ruleExecutions ?? []).map((e) => (e.status === 'FAULT' ? { ...e, status: 'IN_PROGRESS' as const } : e)),
    })),
  };
}

const HOUR_MS = 3_600_000;
const UNIT_MS: Readonly<Record<ExpirationTimeframeTimeUnit, number>> = {
  HOUR: HOUR_MS,
  DAY: 24 * HOUR_MS,
  YEAR: 365.2425 * 24 * HOUR_MS,
};

/** Expiry of an IN_PROGRESS request: lastStatusUpdateTimestamp plus the timeframe in its unit (D12). */
export function expirationDate(
  request: Pick<OnboardingRequest, 'lastStatusUpdateTimestamp' | 'expirationTimeframe' | 'expirationTimeframeTimeUnit'>,
): Date | null {
  const start = request.lastStatusUpdateTimestamp;
  const amount = request.expirationTimeframe;
  const unit = request.expirationTimeframeTimeUnit;
  if (!start || amount === undefined || !unit) {
    return null;
  }
  const startMs = Date.parse(start);
  if (Number.isNaN(startMs)) {
    return null;
  }
  return new Date(startMs + amount * UNIT_MS[unit]);
}

/** D78: state of the "Download Credentials" button. */
export interface CredentialButtonState {
  readonly visible: boolean;
  readonly enabled: boolean;
  readonly mode: 'issue' | 'redownload';
}

export function credentialButtonState(input: { csrUploaded: boolean; credentialId?: string | null; busy?: boolean }): CredentialButtonState {
  const linked = typeof input.credentialId === 'string' && input.credentialId !== '';
  return {
    visible: input.csrUploaded || linked,
    enabled: (input.csrUploaded || linked) && input.busy !== true,
    mode: linked ? 'redownload' : 'issue',
  };
}

/** D78: the CSR upload is disabled once the request has a credentialId. */
export function csrUploadEnabled(credentialId: string | null | undefined): boolean {
  return !(typeof credentialId === 'string' && credentialId !== '');
}

export type SortDirection = 'asc' | 'desc';

export interface ListQueryState {
  readonly page: number;
  readonly size: number;
  readonly sortField: string;
  readonly sortDirection: SortDirection;
  readonly status?: string;
  readonly email?: string;
  readonly organization?: string;
}

export interface ListQuery {
  readonly page: number;
  readonly size: number;
  readonly sort: string[];
  readonly filter: SearchFilterParameter;
}

/** Builds the GET /onboardingRequests query: empty filters are left out, sort is "field,dir". */
export function buildListQuery(state: ListQueryState): ListQuery {
  const filter: Record<string, string> = {};
  const status = state.status?.trim();
  const email = state.email?.trim();
  const organization = state.organization?.trim();
  if (status) {
    filter['status'] = status;
  }
  if (email) {
    filter['email'] = email;
  }
  if (organization) {
    filter['organization'] = organization;
  }
  return {
    page: Math.max(0, state.page),
    size: Math.max(1, state.size),
    sort: [`${state.sortField},${state.sortDirection}`],
    filter: filter as SearchFilterParameter,
  };
}

export function hasActiveFilter(state: ListQueryState): boolean {
  return [state.status, state.email, state.organization].some((v) => (v ?? '').trim() !== '');
}
