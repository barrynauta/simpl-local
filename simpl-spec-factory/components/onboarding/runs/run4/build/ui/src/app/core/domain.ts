/** Pure domain helpers shared by the pages (no Angular dependencies, unit tested). */
import { ROLE_APPLICANT, ROLE_MANAGER, ROLE_NOTARY } from './auth.service';

export type StatusValue = 'IN_PROGRESS' | 'EVALUATING' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED';
export const STATUS_VALUES: StatusValue[] = ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW', 'APPROVED', 'REJECTED'];

/** D28 as settled: labels IN PROGRESS, EVALUATING, IN REVIEW, APPROVED, REJECTED. */
export const STATUS_LABELS: Record<StatusValue, string> = {
  IN_PROGRESS: 'IN PROGRESS',
  EVALUATING: 'EVALUATING',
  IN_REVIEW: 'IN REVIEW',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
};

export interface StatusLike {
  label?: string;
  value?: string;
}

/** The label to show: the request's status.label (setLabel is built, D28), else the fixed label. */
export function statusLabel(status: StatusLike | undefined | null): string {
  if (!status) return '';
  if (status.label && status.label.trim()) return status.label;
  return STATUS_LABELS[status.value as StatusValue] ?? status.value ?? '';
}

export const PARTICIPANT_TYPE_LABELS: Record<string, string> = {
  CONSUMER: 'Consumer',
  DATA_PROVIDER: 'Data Provider',
  INFRASTRUCTURE_PROVIDER: 'Infrastructure Provider',
  APPLICATION_PROVIDER: 'Application Provider',
};

export function participantTypeLabel(pt: { label?: string; value?: string } | undefined | null): string {
  if (!pt) return '';
  return pt.label || PARTICIPANT_TYPE_LABELS[pt.value ?? ''] || pt.value || '';
}

export const TIME_UNIT_LABELS: Record<string, string> = { HOUR: 'Hours', DAY: 'Days', YEAR: 'Years' };

export const RULE_TYPE_LABELS: Record<string, string> = {
  DOCUMENT_PRESENCE_CHECK: 'Presence check',
  DOCUMENT_CONTENT_CHECK: 'Content check',
  COMPOSITE: 'Composite',
  EIDAS: 'eIDAS',
};

export const DOCUMENT_TYPE_LABELS: Record<string, string> = { UPLOAD: 'User Upload', EIDAS: 'eIDAS document' };

export const APPLICANT_LIST = '/onboarding/application/onboarding-requests';
export const APPLICANT_CREATE = '/onboarding/application/create-onboarding-request';
export const NOTARY_LIST = '/onboarding/administration';
export const TEMPLATES_PAGE = '/onboarding/administration/management/onboarding-procedures';
export const MIME_TYPES_PAGE = '/onboarding/administration/management/mime-types';
export const ACCESS_DENIED = '/access-denied';

/**
 * Landing after login (D67 settled: an applicant goes to the request list; D27: NOTARY to the
 * request management pages, T2IAA_M to the template pages; neither role: Access denied).
 * Decided by roles only. APPLICANT first, because every user of the onboarding realm carries
 * it as a default role.
 */
export function landingPath(roles: readonly string[]): string {
  if (roles.includes(ROLE_APPLICANT)) return APPLICANT_LIST;
  if (roles.includes(ROLE_NOTARY)) return NOTARY_LIST;
  if (roles.includes(ROLE_MANAGER)) return TEMPLATES_PAGE;
  return ACCESS_DENIED;
}

export interface DocLike {
  id?: string;
  documentTemplate?: { id?: string } | null;
  mandatory?: boolean;
  hasContent?: boolean;
  filesize?: number;
  type?: string;
}

export function docHasContent(d: DocLike): boolean {
  if (typeof d.hasContent === 'boolean') return d.hasContent;
  return (d.filesize ?? 0) > 0;
}

/**
 * A document slot was requested by the NOTARY (requestAdditionalDocument) when it does not come
 * from a document template of the request's onboarding procedure template: it has no document
 * template, or (when the template's document template ids are known) one that is not among them.
 */
export function isRequestedByNotary(d: DocLike, templateDocIds?: ReadonlySet<string>): boolean {
  const tid = d.documentTemplate?.id;
  if (!tid) return true;
  return templateDocIds ? !templateDocIds.has(tid) : false;
}

/**
 * D75: badge 'Additional documents requested' while a mandatory slot requested by the NOTARY
 * has no content. Not a status; shown next to the unchanged status.
 */
export const ADDITIONAL_DOCS_BADGE = 'Additional documents requested';

export function showAdditionalDocsBadge(docs: readonly DocLike[] | undefined | null, templateDocIds?: ReadonlySet<string>): boolean {
  return (docs ?? []).some((d) => d.mandatory !== false && !docHasContent(d) && isRequestedByNotary(d, templateDocIds));
}

/** SIMPL-6284/AC5: the Submit button is disabled while a mandatory document has no content. */
export function missingMandatoryDocuments(docs: readonly DocLike[] | undefined | null): boolean {
  return (docs ?? []).some((d) => d.mandatory === true && !docHasContent(d));
}

/** Comments newest first (D77 unchanged). */
export function newestFirst<T extends { creationTimestamp?: string }>(items: readonly T[] | undefined | null): T[] {
  return [...(items ?? [])].sort((a, b) => (b.creationTimestamp ?? '').localeCompare(a.creationTimestamp ?? ''));
}

/** SIMPL-8226: Retry Failed Rules only when the request is IN_REVIEW and some execution is FAULT. */
export function hasFaultExecutions(docs: readonly { ruleExecutions?: readonly { status?: string }[] }[] | undefined | null): boolean {
  return (docs ?? []).some((d) => (d.ruleExecutions ?? []).some((e) => e.status === 'FAULT'));
}

/** Expiration date of an IN_PROGRESS request (SIMPL-6284/AC6): last status change plus the timeframe. */
export function expirationDate(
  lastStatusUpdate: string | undefined,
  amount: number | undefined,
  unit: string | undefined,
): Date | null {
  if (!lastStatusUpdate || amount === undefined || amount === null || !unit) return null;
  const start = new Date(lastStatusUpdate);
  if (Number.isNaN(start.getTime())) return null;
  const hour = 3600 * 1000;
  const factor = unit === 'HOUR' ? hour : unit === 'DAY' ? 24 * hour : unit === 'YEAR' ? 365.2425 * 24 * hour : NaN;
  if (Number.isNaN(factor)) return null;
  return new Date(start.getTime() + amount * factor);
}

/** Base64 of a file's bytes (upload body, D11). */
export function bytesToBase64(bytes: Uint8Array): string {
  let bin = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    bin += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(bin);
}

export function base64ToBytes(b64: string): Uint8Array {
  const bin = atob(b64.replace(/\s+/g, ''));
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}
