import type { DocumentTemplate, Rule, RuleType } from './types';

/** Editable form of a validation rule; dates are plain yyyy-mm-dd strings for the date inputs. */
export interface RuleDraft {
  key: number;
  id?: string;
  used?: boolean;
  ruleType: RuleType;
  name: string;
  description: string;
  validSince: string;
  validTo: string;
  active: boolean;
  required: boolean;
  forApproval: boolean;
  documentTemplateId: string;
  validationUri: string;
  strategy: 'ALL' | 'AT_LEAST_ONE';
  rules: RuleDraft[];
  eidasPersonType: '' | 'NATURAL_PERSON' | 'LEGAL_PERSON';
  eidasAttributeId: string;
  eidasAttributeCondition: '' | 'IS_PRESENT' | 'CONTAINS';
  eidasAttributeValue: string;
}

export const MAX_DEPTH = 3;
let seq = 0;
const today = (): string => new Date().toISOString().substring(0, 10);

export function newDraft(ruleType: RuleType, documents: DocumentTemplate[] = []): RuleDraft {
  const eidasDoc = documents.find((d) => d.type === 'EIDAS');
  return {
    key: ++seq,
    ruleType,
    name: '',
    description: '',
    validSince: today(),
    validTo: '',
    active: true,
    required: true,
    forApproval: false,
    documentTemplateId: ruleType === 'EIDAS' && eidasDoc?.id ? eidasDoc.id : '',
    validationUri: '',
    strategy: 'ALL',
    rules: [],
    eidasPersonType: '',
    eidasAttributeId: '',
    eidasAttributeCondition: '',
    eidasAttributeValue: '',
  };
}

export function toDraft(r: Rule): RuleDraft {
  return {
    key: ++seq,
    id: r.id,
    used: r.used,
    ruleType: r.ruleType,
    name: r.name ?? '',
    description: r.description ?? '',
    validSince: (r.validSince ?? '').substring(0, 10),
    validTo: (r.validTo ?? '').substring(0, 10),
    active: r.active ?? true,
    required: r.required ?? true,
    forApproval: r.forApproval ?? false,
    documentTemplateId: r.documentTemplate?.id ?? '',
    validationUri: r.validationUri ?? '',
    strategy: r.strategy ?? 'ALL',
    rules: (r.rules ?? []).map(toDraft),
    eidasPersonType: r.eidasPersonType ?? '',
    eidasAttributeId: r.eidasAttribute?.id ?? '',
    eidasAttributeCondition: r.eidasAttributeCondition ?? '',
    eidasAttributeValue: r.eidasAttributeValue ?? '',
  };
}

const iso = (d: string): string => d + 'T00:00:00Z';

export function toRule(d: RuleDraft): Rule {
  const r: Rule = {
    ruleType: d.ruleType,
    name: d.name.trim(),
    description: d.description.trim(),
    validSince: iso(d.validSince),
    active: d.active,
    required: d.required,
    forApproval: d.forApproval,
  };
  if (d.id) r.id = d.id;
  if (d.validTo) r.validTo = iso(d.validTo);
  if (d.ruleType === 'COMPOSITE') {
    r.strategy = d.strategy;
    r.rules = d.rules.map(toRule);
  } else {
    r.documentTemplate = { id: d.documentTemplateId };
  }
  if (d.ruleType === 'DOCUMENT_CONTENT_CHECK') r.validationUri = d.validationUri.trim();
  if (d.ruleType === 'EIDAS') {
    r.eidasPersonType = d.eidasPersonType || undefined;
    r.eidasAttribute = { id: d.eidasAttributeId };
    r.eidasAttributeCondition = d.eidasAttributeCondition || undefined;
    if (d.eidasAttributeCondition === 'CONTAINS') r.eidasAttributeValue = d.eidasAttributeValue;
  }
  return r;
}

export type RuleErrors = Partial<Record<keyof RuleDraft, string>>;

export function ruleErrors(d: RuleDraft): RuleErrors {
  const e: RuleErrors = {};
  if (!d.name.trim()) e.name = 'Rule Name is required.';
  else if (d.name.length > 255) e.name = 'Rule Name must be at most 255 characters.';
  if (!d.description.trim()) e.description = 'Rule Description is required.';
  else if (d.description.length > 500) e.description = 'Rule Description must be at most 500 characters.';
  if (!d.validSince) e.validSince = 'The start of the validity interval is required.';
  if (d.validTo && d.validSince && d.validTo <= d.validSince) e.validTo = 'The end must be after the start.';
  if (d.ruleType === 'COMPOSITE') {
    if (d.rules.length < 2) e.rules = 'A composite rule needs at least two child rules.';
    else if (d.rules.length > 10) e.rules = 'A composite rule can have at most ten child rules.';
  } else if (!d.documentTemplateId) e.documentTemplateId = 'Document is required.';
  if (d.ruleType === 'DOCUMENT_CONTENT_CHECK') {
    const u = d.validationUri.trim();
    if (!u) e.validationUri = 'The validation service URL is required.';
    else if (!/^https:\/\/[^/?#@\s]+([/?#]\S*)?$/.test(u))
      e.validationUri = 'Enter an https URL without user information.';
  }
  if (d.ruleType === 'EIDAS') {
    if (!d.eidasPersonType) e.eidasPersonType = 'The eIDAS person type is required.';
    if (!d.eidasAttributeId) e.eidasAttributeId = 'eIDAS Attribute is required.';
    if (!d.eidasAttributeCondition) e.eidasAttributeCondition = 'Condition is required.';
    if (d.eidasAttributeCondition === 'CONTAINS' && !d.eidasAttributeValue.trim())
      e.eidasAttributeValue = 'Value is required.';
  }
  return e;
}

export function treeValid(d: RuleDraft): boolean {
  return Object.keys(ruleErrors(d)).length === 0 && d.rules.every(treeValid);
}

/** Ids of the document templates a rule tree refers to (SIMPL-18911). */
export function referencedDocuments(rules: Rule[]): Set<string> {
  const out = new Set<string>();
  const walk = (r: Rule) => {
    if (r.documentTemplate?.id) out.add(r.documentTemplate.id);
    (r.rules ?? []).forEach(walk);
  };
  rules.forEach(walk);
  return out;
}
