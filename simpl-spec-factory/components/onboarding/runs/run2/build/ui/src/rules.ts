import type { DocumentTemplate, EidasAttribute, Rule } from './api'

export const MAX_DEPTH = 3
export const nowIso = () => new Date(Math.floor(Date.now() / 60000) * 60000).toISOString()

/** datetime-local value (UTC) from an ISO instant, and back. */
export const toLocal = (iso?: string) => (iso ? iso.slice(0, 16) : '')
export const fromLocal = (v: string) => (v ? new Date(v + ':00Z').toISOString() : undefined)

export function newRule(type: string, top: boolean, docs: DocumentTemplate[]): Rule {
  const r: Rule = { ruleType: type, name: '', description: '', validSince: nowIso() }
  if (top) Object.assign(r, { active: true, forApproval: false, required: true })
  if (type === 'COMPOSITE') Object.assign(r, { strategy: 'ALL', rules: [] })
  if (type === 'DOCUMENT_CONTENT_CHECK') r.validationUri = 'https://'
  if (type === 'EIDAS') {
    const d = docs.find((x) => x.type === 'EIDAS')
    Object.assign(r, { documentTemplate: d ? { id: d.id! } : undefined, eidasPersonType: 'NATURAL_PERSON', eidasAttributeCondition: 'IS_PRESENT' })
  }
  return r
}

/** Client-side checks that mirror the API (D8, D22, D24): errors keyed by a path, used to disable Save Changes. */
export function ruleErrors(r: Rule, depth: number, attrs: EidasAttribute[], recurse = true): string[] {
  const e: string[] = []
  if (!r.name.trim() || r.name.length > 255) e.push('A rule name of 1 to 255 characters is required')
  if (!r.description.trim() || r.description.length > 500) e.push('A rule description of 1 to 500 characters is required')
  if (!r.validSince) e.push('Valid From is required')
  if (r.validTo && r.validSince && r.validTo <= r.validSince) e.push('Valid To must be after Valid From')
  if (r.ruleType !== 'COMPOSITE' && !r.documentTemplate?.id) e.push('A document is required')
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK' && !/^https:\/\/[^/\s]+/.test(r.validationUri ?? '')) e.push('The validation endpoint must be an https URL')
  if (r.ruleType === 'EIDAS') {
    const a = attrs.find((x) => x.id === r.eidasAttribute?.id)
    if (!a || a.personType !== r.eidasPersonType) e.push('An eIDAS attribute of the selected person type is required')
    if (r.eidasAttributeCondition === 'CONTAINS' && !r.eidasAttributeValue?.trim()) e.push('A value is required for Contains')
  }
  if (r.ruleType === 'COMPOSITE') {
    const n = r.rules?.length ?? 0
    if (n < 2 || n > 10) e.push('A composite rule needs 2 to 10 child rules')
    if (depth > MAX_DEPTH) e.push('Composite rules may be nested at most 3 levels deep')
    if (recurse) for (const c of r.rules ?? []) e.push(...ruleErrors(c, depth + 1, attrs))
  }
  return e
}

/** The body of one rule for the bulk PUT (D52): only writable fields. */
export function ruleBody(r: Rule, top: boolean): Record<string, unknown> {
  const b: Record<string, unknown> = { ruleType: r.ruleType, name: r.name, description: r.description, validSince: r.validSince }
  if (r.id) b.id = r.id
  if (r.validTo) b.validTo = r.validTo
  if (top || r.active !== undefined) b.active = r.active ?? true
  if (top || r.forApproval !== undefined) b.forApproval = r.forApproval ?? false
  if (top || r.required !== undefined) b.required = r.required ?? true
  if (r.ruleType !== 'COMPOSITE') b.documentTemplate = { id: r.documentTemplate?.id }
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') b.validationUri = r.validationUri
  if (r.ruleType === 'EIDAS') {
    b.eidasPersonType = r.eidasPersonType
    b.eidasAttribute = { id: r.eidasAttribute?.id }
    b.eidasAttributeCondition = r.eidasAttributeCondition
    if (r.eidasAttributeCondition === 'CONTAINS') b.eidasAttributeValue = r.eidasAttributeValue
  }
  if (r.ruleType === 'COMPOSITE') {
    b.strategy = r.strategy ?? 'ALL'
    b.rules = (r.rules ?? []).map((c) => ruleBody(c, false))
  }
  return b
}
