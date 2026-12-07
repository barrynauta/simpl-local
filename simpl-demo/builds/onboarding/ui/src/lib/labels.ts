import type { RequestDocument, OnboardingRequest } from './types';

export const STATUS_LABELS: Record<string, string> = {
  IN_PROGRESS: 'In progress',
  EVALUATING: 'Evaluating',
  IN_REVIEW: 'In review',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
};
export const STATUSES = Object.keys(STATUS_LABELS);

export const PARTICIPANT_TYPE_LABELS: Record<string, string> = {
  CONSUMER: 'Consumer',
  DATA_PROVIDER: 'Data Provider',
  INFRASTRUCTURE_PROVIDER: 'Infrastructure Provider',
  APPLICATION_PROVIDER: 'Application Provider',
};
export const PARTICIPANT_TYPES = Object.keys(PARTICIPANT_TYPE_LABELS);

export const UNIT_LABELS: Record<string, string> = { HOUR: 'Hours', DAY: 'Days', YEAR: 'Years' };
export const DOCUMENT_TYPE_LABELS: Record<string, string> = {
  UPLOAD: 'User Upload',
  EIDAS: 'eIDAS document',
};
export const RULE_TYPE_LABELS: Record<string, string> = {
  DOCUMENT_PRESENCE_CHECK: 'Presence check',
  DOCUMENT_CONTENT_CHECK: 'Content check',
  COMPOSITE: 'Composite',
  EIDAS: 'eIDAS',
};
export const STRATEGY_LABELS: Record<string, string> = { ALL: 'All', AT_LEAST_ONE: 'At least one' };
export const PERSON_TYPE_LABELS: Record<string, string> = {
  NATURAL_PERSON: 'Natural person',
  LEGAL_PERSON: 'Legal person',
};
export const CONDITION_LABELS: Record<string, string> = { IS_PRESENT: 'Is present', CONTAINS: 'Contains' };
export const EXECUTION_LABELS: Record<string, string> = {
  NOT_EXECUTED: 'Not executed',
  IN_PROGRESS: 'Running',
  SUCCESS: 'Success',
  REJECTED: 'Rejected',
  FAULT: 'Fault',
};

export const statusLabel = (v?: string): string => (v ? (STATUS_LABELS[v] ?? v) : '');
export const participantTypeLabel = (v?: string): string => (v ? (PARTICIPANT_TYPE_LABELS[v] ?? v) : '');

export function formatDate(v?: string): string {
  if (!v) return '';
  const d = new Date(v);
  if (Number.isNaN(d.getTime())) return v;
  return d.toLocaleString('en-GB', { dateStyle: 'medium', timeStyle: 'short' });
}

const UNIT_SECONDS: Record<string, number> = { HOUR: 3600, DAY: 86400, YEAR: 365 * 86400 };

/** Expiration date of an IN_PROGRESS request (decision D12). */
export function expirationDate(r: OnboardingRequest): string {
  if (!r.lastStatusUpdateTimestamp || !r.expirationTimeframe || !r.expirationTimeframeTimeUnit) return '';
  const start = new Date(r.lastStatusUpdateTimestamp).getTime();
  const end = start + r.expirationTimeframe * (UNIT_SECONDS[r.expirationTimeframeTimeUnit] ?? 0) * 1000;
  return formatDate(new Date(end).toISOString());
}

export function documentName(d: RequestDocument): string {
  return d.documentTemplate?.name || d.description || 'Document';
}

/** A slot the NOTARY asked for: mandatory, no document template (decision D75, open point OP-10). */
export const isRequestedSlot = (d: RequestDocument): boolean => !d.documentTemplate && d.mandatory !== false;

/** Badge 'Additional documents requested' while a requested slot has no content (decision D75). */
export const additionalDocumentsRequested = (r: OnboardingRequest): boolean =>
  (r.documents ?? []).some((d) => isRequestedSlot(d) && !d.hasContent);

export const isEidasDocument = (d: RequestDocument): boolean =>
  d.type === 'EIDAS' || d.documentTemplate?.type === 'EIDAS';
