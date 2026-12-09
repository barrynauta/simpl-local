/** Editable validation rule model and its validation (SIMPL-7923, 8500, 10511, 20250; D8, D24, D52). */
export type RuleType = 'DOCUMENT_PRESENCE_CHECK' | 'DOCUMENT_CONTENT_CHECK' | 'COMPOSITE' | 'EIDAS';

export interface EditableRule {
  id?: string;
  ruleType: RuleType;
  name: string;
  description: string;
  validSince: string; // yyyy-mm-dd
  validTo: string; // yyyy-mm-dd or ''
  active: boolean;
  required: boolean;
  forApproval: boolean;
  documentTemplateId: string;
  validationUri: string;
  strategy: 'ALL' | 'AT_LEAST_ONE';
  rules: EditableRule[];
  eidasPersonType: '' | 'NATURAL_PERSON' | 'LEGAL_PERSON';
  eidasAttributeId: string;
  eidasAttributeCondition: '' | 'IS_PRESENT' | 'CONTAINS';
  eidasAttributeValue: string;
  /** UI state only. */
  expanded?: boolean;
}

export function today(): string {
  return new Date().toISOString().substring(0, 10);
}

export function newRule(type: RuleType, eidasDocTemplateId = ''): EditableRule {
  return {
    ruleType: type,
    name: '',
    description: '',
    validSince: today(),
    validTo: '',
    active: true,
    required: false,
    forApproval: false,
    documentTemplateId: type === 'EIDAS' ? eidasDocTemplateId : '',
    validationUri: '',
    strategy: 'ALL',
    rules: [],
    eidasPersonType: type === 'EIDAS' ? 'NATURAL_PERSON' : '',
    eidasAttributeId: '',
    eidasAttributeCondition: type === 'EIDAS' ? 'IS_PRESENT' : '',
    eidasAttributeValue: '',
    expanded: true,
  };
}

function dateOnly(v: unknown): string {
  return typeof v === 'string' && v.length >= 10 ? v.substring(0, 10) : '';
}

/** From the API shape (OnboardingValidationRule and its children) to the editable model. */
export function fromApi(r: Record<string, unknown>): EditableRule {
  const dt = r['documentTemplate'] as { id?: string } | undefined;
  const ea = r['eidasAttribute'] as { id?: string } | undefined;
  return {
    id: (r['id'] as string) || undefined,
    ruleType: (r['ruleType'] as RuleType) ?? 'DOCUMENT_PRESENCE_CHECK',
    name: (r['name'] as string) ?? '',
    description: (r['description'] as string) ?? '',
    validSince: dateOnly(r['validSince']),
    validTo: dateOnly(r['validTo']),
    active: r['active'] !== false,
    required: r['required'] === true,
    forApproval: r['forApproval'] === true,
    documentTemplateId: dt?.id ?? '',
    validationUri: (r['validationUri'] as string) ?? '',
    strategy: (r['strategy'] as 'ALL' | 'AT_LEAST_ONE') ?? 'ALL',
    rules: Array.isArray(r['rules']) ? (r['rules'] as Record<string, unknown>[]).map(fromApi) : [],
    eidasPersonType: (r['eidasPersonType'] as EditableRule['eidasPersonType']) ?? '',
    eidasAttributeId: ea?.id ?? '',
    eidasAttributeCondition: (r['eidasAttributeCondition'] as EditableRule['eidasAttributeCondition']) ?? '',
    eidasAttributeValue: (r['eidasAttributeValue'] as string) ?? '',
    expanded: false,
  };
}

function isoStart(d: string): string {
  return `${d}T00:00:00Z`;
}

/** From the editable model to the API body (fields per rule type only). */
export function toApi(r: EditableRule): Record<string, unknown> {
  const out: Record<string, unknown> = {
    ruleType: r.ruleType,
    name: r.name.trim(),
    description: r.description.trim(),
    validSince: isoStart(r.validSince),
    active: r.active,
    required: r.required,
    forApproval: r.forApproval,
  };
  if (r.id) out['id'] = r.id;
  if (r.validTo) out['validTo'] = isoStart(r.validTo);
  if (r.ruleType !== 'COMPOSITE') out['documentTemplate'] = { id: r.documentTemplateId };
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') out['validationUri'] = r.validationUri.trim();
  if (r.ruleType === 'COMPOSITE') {
    out['strategy'] = r.strategy;
    out['rules'] = r.rules.map(toApi);
  }
  if (r.ruleType === 'EIDAS') {
    out['eidasPersonType'] = r.eidasPersonType;
    out['eidasAttribute'] = { id: r.eidasAttributeId };
    out['eidasAttributeCondition'] = r.eidasAttributeCondition;
    if (r.eidasAttributeCondition === 'CONTAINS') out['eidasAttributeValue'] = r.eidasAttributeValue;
  }
  return out;
}

function isAbsoluteUri(s: string): boolean {
  try {
    const u = new URL(s);
    return !!u.protocol && !!u.host;
  } catch {
    return false;
  }
}

/** Errors of one rule and all its children; an empty list means the rule can be saved. */
export function ruleErrors(r: EditableRule, path = ''): string[] {
  const p = path || r.name || 'rule';
  const e: string[] = [];
  if (!r.name.trim()) e.push(`${p}: the rule name is required.`);
  if (r.name.length > 255) e.push(`${p}: the rule name has more than 255 characters.`);
  if (!r.description.trim()) e.push(`${p}: the rule description is required.`);
  if (r.description.length > 500) e.push(`${p}: the rule description has more than 500 characters.`);
  if (!r.validSince) e.push(`${p}: the start of the validity interval is required.`);
  if (r.validTo && r.validSince && r.validTo < r.validSince) e.push(`${p}: the end of the validity interval is before its start.`);
  if (r.ruleType !== 'COMPOSITE' && !r.documentTemplateId) e.push(`${p}: a document is required.`);
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK' && !isAbsoluteUri(r.validationUri.trim()))
    e.push(`${p}: a valid external validation endpoint (absolute URI) is required.`);
  if (r.ruleType === 'COMPOSITE') {
    if (r.rules.length < 2) e.push(`${p}: a composite rule needs at least two child rules.`);
    r.rules.forEach((c, i) => e.push(...ruleErrors(c, `${p} > ${c.name || 'child ' + (i + 1)}`)));
  }
  if (r.ruleType === 'EIDAS') {
    if (!r.eidasPersonType) e.push(`${p}: "Applicable To" is required.`);
    if (!r.eidasAttributeId) e.push(`${p}: an eIDAS attribute is required.`);
    if (!r.eidasAttributeCondition) e.push(`${p}: a condition is required.`);
    if (r.eidasAttributeCondition === 'CONTAINS' && !r.eidasAttributeValue.trim()) e.push(`${p}: a value is required for CONTAINS.`);
  }
  return e;
}

/** Document template ids used by any rule (to block their deletion, SIMPL-18911). */
export function usedDocumentTemplateIds(rules: readonly { documentTemplate?: { id?: string }; rules?: unknown[] }[]): Set<string> {
  const ids = new Set<string>();
  const walk = (list: readonly unknown[]) => {
    for (const x of list) {
      const r = x as { documentTemplate?: { id?: string }; rules?: unknown[] };
      if (r.documentTemplate?.id) ids.add(r.documentTemplate.id);
      if (Array.isArray(r.rules)) walk(r.rules);
    }
  };
  walk(rules);
  return ids;
}
