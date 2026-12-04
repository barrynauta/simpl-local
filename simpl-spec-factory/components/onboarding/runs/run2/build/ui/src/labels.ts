// Fixed labels of the glossary value sets (D28, D33, glossary).
export const STATUS: Record<string, string> = {
  IN_PROGRESS: 'In progress', EVALUATING: 'Evaluating', IN_REVIEW: 'In review', APPROVED: 'Approved', REJECTED: 'Rejected',
}
export const PARTICIPANT: Record<string, string> = {
  CONSUMER: 'Consumer', DATA_PROVIDER: 'Data Provider', INFRASTRUCTURE_PROVIDER: 'Infrastructure Provider',
  APPLICATION_PROVIDER: 'Application Provider',
}
export const PARTICIPANT_IDS: Record<string, string> = {
  CONSUMER: '8c6b2d1a-5f3e-4a77-8d2c-000000000001', DATA_PROVIDER: '8c6b2d1a-5f3e-4a77-8d2c-000000000002',
  INFRASTRUCTURE_PROVIDER: '8c6b2d1a-5f3e-4a77-8d2c-000000000003', APPLICATION_PROVIDER: '8c6b2d1a-5f3e-4a77-8d2c-000000000004',
}
export const UNIT: Record<string, string> = { HOUR: 'Hours', DAY: 'Days', YEAR: 'Years' }
export const DOC_TYPE: Record<string, string> = { UPLOAD: 'User Upload', EIDAS: 'eIDAS document' }
export const RULE_TYPE: Record<string, string> = {
  DOCUMENT_PRESENCE_CHECK: 'Presence check', DOCUMENT_CONTENT_CHECK: 'Content check', COMPOSITE: 'Composite', EIDAS: 'eIDAS',
}
export const STRATEGY: Record<string, string> = { ALL: 'All', AT_LEAST_ONE: 'At least one' }
export const PERSON: Record<string, string> = { NATURAL_PERSON: 'Natural person', LEGAL_PERSON: 'Legal person' }
export const CONDITION: Record<string, string> = { IS_PRESENT: 'Is present', CONTAINS: 'Contains' }
export const EXEC: Record<string, string> = {
  NOT_EXECUTED: 'Not executed', IN_PROGRESS: 'Running', SUCCESS: 'Success', REJECTED: 'Rejected', FAULT: 'Fault',
}

export const fmt = (iso?: string) => (iso ? new Date(iso).toLocaleString('en-GB', { timeZone: 'UTC' }) + ' UTC' : '')

const HOUR_MS = 3600_000
const UNIT_HOURS: Record<string, number> = { HOUR: 1, DAY: 24, YEAR: 8760 }
/** D12: expiry instant = lastStatusUpdateTimestamp + timeframe in its unit. */
export const expiry = (last: string, n: number, unit: string) =>
  new Date(new Date(last).getTime() + n * (UNIT_HOURS[unit] ?? 1) * HOUR_MS).toISOString()

/** D75: a mandatory slot without content that the NOTARY requested (it has no document template). */
export const hasRequestedDocuments = (r: { documents: { documentTemplate?: unknown; mandatory: boolean; hasContent: boolean }[] }) =>
  r.documents.some((d) => !d.documentTemplate && d.mandatory && !d.hasContent)
