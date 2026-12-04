/** Fixed labels (D28, D33, D12, D24 and the glossary value sets). */
export const STATUS_LABELS: Record<string, string> = {
  IN_PROGRESS: 'In progress',
  EVALUATING: 'Evaluating',
  IN_REVIEW: 'In review',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
}
export const STATUSES = Object.keys(STATUS_LABELS)
export const UNIT_LABELS: Record<string, string> = { HOUR: 'Hours', DAY: 'Days', YEAR: 'Years' }
export const DOC_TYPE_LABELS: Record<string, string> = { UPLOAD: 'User Upload', EIDAS: 'eIDAS document' }
export const RULE_TYPE_LABELS: Record<string, string> = {
  DOCUMENT_PRESENCE_CHECK: 'Presence check',
  DOCUMENT_CONTENT_CHECK: 'Content check',
  COMPOSITE: 'Composite',
  EIDAS: 'eIDAS',
}
export function fmtDate(v?: string): string {
  return v ? new Date(v).toLocaleString() : ''
}
