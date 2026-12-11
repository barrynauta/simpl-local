/** UI labels (glossary value sets) and request helpers. */

export const PARTICIPANT_TYPE_LABELS: Record<string, string> = {
  CONSUMER: 'Consumer',
  DATA_PROVIDER: 'Data Provider',
  INFRASTRUCTURE_PROVIDER: 'Infrastructure Provider',
  APPLICATION_PROVIDER: 'Application Provider',
};

export const TIME_UNIT_LABELS: Record<string, string> = { HOUR: 'Hours', DAY: 'Days', YEAR: 'Years' };

export const DOCUMENT_TYPE_LABELS: Record<string, string> = { UPLOAD: 'User Upload', EIDAS: 'eIDAS document' };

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

export const CONDITION_LABELS: Record<string, string> = { IS_PRESENT: 'IS PRESENT', CONTAINS: 'CONTAINS' };

export const EXECUTION_STATUS_LABELS: Record<string, string> = {
  NOT_EXECUTED: 'Not executed',
  IN_PROGRESS: 'IN PROGRESS',
  SUCCESS: 'SUCCESS',
  REJECTED: 'REJECTED',
  FAULT: 'FAULT',
};

/** Fallback status labels, as the backend sends them (D28 as settled). The UI shows `status.label` when present. */
export const STATUS_LABELS: Record<string, string> = {
  IN_PROGRESS: 'IN PROGRESS',
  EVALUATING: 'EVALUATING',
  IN_REVIEW: 'IN REVIEW',
  APPROVED: 'APPROVED',
  REJECTED: 'REJECTED',
};

export const STATUS_VALUES = ['IN_PROGRESS', 'EVALUATING', 'IN_REVIEW', 'APPROVED', 'REJECTED'];

export const ADDITIONAL_DOCUMENTS_BADGE = 'Additional documents requested';

export interface StatusLike {
  id?: string;
  label?: string;
  value?: string;
}

export interface DocTemplateLike {
  id?: string;
  name?: string;
  description?: string;
  mandatory?: boolean;
  mimeType?: { id?: string; value?: string; description?: string };
  type?: string;
}

export interface RuleExecutionLike {
  id?: string;
  name?: string;
  ruleType?: string;
  status?: string;
  remarks?: { code?: string; message?: string; ruleName?: string }[];
}

export interface DocumentLike {
  id?: string;
  documentTemplate?: DocTemplateLike | null;
  description?: string;
  mimeType?: { id?: string; value?: string; description?: string };
  filename?: string;
  filesize?: number;
  hasContent?: boolean;
  mandatory?: boolean;
  type?: string;
  ruleExecutions?: RuleExecutionLike[];
  creationTimestamp?: string;
  updateTimestamp?: string;
}

export interface RequestLike {
  id?: string;
  status?: StatusLike;
  documents?: DocumentLike[];
  expirationTimeframe?: number;
  expirationTimeframeTimeUnit?: string;
  lastStatusUpdateTimestamp?: string;
  [key: string]: unknown;
}

export function statusValue(r: { status?: StatusLike } | null | undefined): string {
  return r?.status?.value ?? '';
}

export function statusLabel(status: StatusLike | null | undefined): string {
  if (!status) {
    return '';
  }
  return status.label || STATUS_LABELS[status.value ?? ''] || status.value || '';
}

export function participantTypeLabel(pt: { label?: string; value?: string } | null | undefined): string {
  if (!pt) {
    return '';
  }
  return pt.label || PARTICIPANT_TYPE_LABELS[pt.value ?? ''] || pt.value || '';
}

export function documentHasContent(d: DocumentLike): boolean {
  if (typeof d.hasContent === 'boolean') {
    return d.hasContent;
  }
  return (d.filesize ?? 0) > 0;
}

export function isMandatory(d: DocumentLike): boolean {
  return d.mandatory ?? d.documentTemplate?.mandatory ?? false;
}

/** A document slot the NOTARY requested (it has no document template of the procedure). */
export function isRequestedDocument(d: DocumentLike): boolean {
  return !d.documentTemplate || !d.documentTemplate.id;
}

export function documentName(d: DocumentLike): string {
  return (
    d.documentTemplate?.name ||
    d.documentTemplate?.description ||
    d.description ||
    (isRequestedDocument(d) ? 'Additional document' : 'Document')
  );
}

export function documentDescription(d: DocumentLike): string {
  return d.documentTemplate?.description || d.description || '';
}

export function documentMime(d: DocumentLike): string {
  return d.mimeType?.value || d.documentTemplate?.mimeType?.value || '';
}

export function isEidasDocument(d: DocumentLike): boolean {
  return (d.type ?? d.documentTemplate?.type) === 'EIDAS';
}

/** D75: a NOTARY-requested mandatory slot without content. */
export function hasMissingRequestedDocuments(r: RequestLike | null | undefined): boolean {
  return (r?.documents ?? []).some((d) => isRequestedDocument(d) && isMandatory(d) && !documentHasContent(d));
}

export function allMandatoryDocumentsUploaded(r: RequestLike | null | undefined): boolean {
  return (r?.documents ?? []).every((d) => !isMandatory(d) || documentHasContent(d));
}

export function allExecutions(r: RequestLike | null | undefined): RuleExecutionLike[] {
  return (r?.documents ?? []).flatMap((d) => d.ruleExecutions ?? []);
}

/** REG-008: "Retry Failed Rules" only when at least one rule execution is FAULT. */
export function hasFaultExecution(r: RequestLike | null | undefined): boolean {
  return allExecutions(r).some((e) => e.status === 'FAULT');
}

const UNIT_MS: Record<string, number> = {
  HOUR: 3600_000,
  DAY: 86_400_000,
  YEAR: 365.2425 * 86_400_000,
};

/** Expiry instant of an IN_PROGRESS request: last status change plus the timeframe (D12). */
export function expirationDate(r: RequestLike | null | undefined): Date | null {
  if (!r || statusValue(r) !== 'IN_PROGRESS') {
    return null;
  }
  const start = r.lastStatusUpdateTimestamp ?? (r['creationTimestamp'] as string | undefined);
  const unit = UNIT_MS[r.expirationTimeframeTimeUnit ?? ''];
  if (!start || !unit || typeof r.expirationTimeframe !== 'number') {
    return null;
  }
  const t = Date.parse(start);
  if (Number.isNaN(t)) {
    return null;
  }
  return new Date(t + r.expirationTimeframe * unit);
}

/** Returns the text of a file as base64 (no data: prefix). */
export function fileToBase64(file: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const s = String(reader.result ?? '');
      const i = s.indexOf(',');
      resolve(i >= 0 ? s.substring(i + 1) : s);
    };
    reader.onerror = () => reject(reader.error ?? new Error('read failed'));
    reader.readAsDataURL(file);
  });
}

export function fileToText(file: Blob): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result ?? ''));
    reader.onerror = () => reject(reader.error ?? new Error('read failed'));
    reader.readAsText(file);
  });
}

export function base64ToBlob(b64: string, mime: string): Blob {
  const bin = atob(b64);
  const bytes = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) {
    bytes[i] = bin.charCodeAt(i);
  }
  return new Blob([bytes], { type: mime || 'application/octet-stream' });
}

/** Lets the browser save a blob under a file name. */
export function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.rel = 'noopener';
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
