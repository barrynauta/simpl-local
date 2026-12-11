/** Draft models of the template pages (documents and validation rules) and their mapping to the API. */

export const EIDAS_DOC_NAME = 'eIDAS Document';
export const EIDAS_DOC_DESCRIPTION = 'eIDAS Document. Upload your eID identity';
export const DOC_LINKED_MESSAGE =
  'The document cannot be deleted because it is linked to one or more validation rules.';
export const ONE_EIDAS_DOC_MESSAGE = 'Only one eIDAS document is allowed for each onboarding procedure template';
export const EIDAS_RULE_NEEDS_DOC_MESSAGE = 'Please create an eIDAS document template to enable eIDAS rules';
export const NO_DOCS_FOR_RULES_MESSAGE = 'No rules can be created if there are no documents';
export const NO_RULES_MESSAGE = 'No rules have been created';
export const INSTRUCTIONS_WARNING =
  'Make sure the application instructions info accurately explains the required documents and rules defined in this section.';

let keySeq = 0;
export function nextKey(prefix: string): string {
  keySeq += 1;
  return `${prefix}-${keySeq}`;
}

export interface MimeOption {
  id: string;
  value: string;
  description?: string;
}

export interface DocDraft {
  key: string;
  id?: string;
  name: string;
  description: string;
  mandatory: boolean;
  mimeTypeId: string;
  type: 'UPLOAD' | 'EIDAS';
}

export interface ApiDocTemplate {
  id?: string;
  name?: string;
  description?: string;
  mandatory?: boolean;
  mimeType?: { id?: string; value?: string };
  type?: string;
}

export function docFromApi(d: ApiDocTemplate): DocDraft {
  return {
    key: d.id ?? nextKey('doc'),
    id: d.id,
    name: d.name ?? '',
    description: d.description ?? '',
    mandatory: !!d.mandatory,
    mimeTypeId: d.mimeType?.id ?? '',
    type: d.type === 'EIDAS' ? 'EIDAS' : 'UPLOAD',
  };
}

export function docToApi(d: DocDraft): ApiDocTemplate & { mimeType: { id: string } } {
  const out: ApiDocTemplate & { mimeType: { id: string } } = {
    name: d.name.trim(),
    description: d.description.trim(),
    mandatory: d.mandatory,
    mimeType: { id: d.mimeTypeId },
    type: d.type,
  };
  if (d.id) {
    out.id = d.id;
  }
  return out;
}

/** The MIME type used for an eIDAS document (the API requires one): JSON if configured, else the first one. */
export function eidasMimeId(mimes: MimeOption[]): string {
  const json = mimes.find((m) => m.value === 'application/json');
  return (json ?? mimes[0])?.id ?? '';
}

export function newUploadDoc(): DocDraft {
  return { key: nextKey('doc'), name: '', description: '', mandatory: true, mimeTypeId: '', type: 'UPLOAD' };
}

export function newEidasDoc(mimes: MimeOption[]): DocDraft {
  return {
    key: nextKey('doc'),
    name: EIDAS_DOC_NAME,
    description: EIDAS_DOC_DESCRIPTION,
    mandatory: false,
    mimeTypeId: eidasMimeId(mimes),
    type: 'EIDAS',
  };
}

export function docErrors(d: DocDraft): string[] {
  const errs: string[] = [];
  if (!d.name.trim()) {
    errs.push('Document Name is mandatory');
  } else if (d.name.length > 255) {
    errs.push('Document Name must be at most 255 characters');
  }
  if (!d.description.trim()) {
    errs.push('Document Description is mandatory');
  }
  if (!d.mimeTypeId) {
    errs.push('MIME type is mandatory');
  }
  return errs;
}

export type RuleType = 'DOCUMENT_PRESENCE_CHECK' | 'DOCUMENT_CONTENT_CHECK' | 'COMPOSITE' | 'EIDAS';

export interface RuleDraft {
  key: string;
  id?: string;
  ruleType: RuleType;
  name: string;
  description: string;
  validSince: string;
  validTo: string;
  active: boolean;
  required: boolean;
  forApproval: boolean;
  used?: boolean;
  documentTemplateId: string;
  validationUri: string;
  strategy: string;
  rules: RuleDraft[];
  eidasPersonType: string;
  eidasAttributeId: string;
  eidasAttributeCondition: string;
  eidasAttributeValue: string;
}

export interface ApiRule {
  id?: string;
  ruleType?: string;
  name?: string;
  description?: string;
  validSince?: string;
  validTo?: string;
  active?: boolean;
  required?: boolean;
  forApproval?: boolean;
  used?: boolean;
  documentTemplate?: { id?: string; name?: string };
  validationUri?: string;
  strategy?: string;
  rules?: ApiRule[];
  eidasPersonType?: string;
  eidasAttribute?: { id?: string; humanReadableName?: string; friendlyName?: string };
  eidasAttributeCondition?: string;
  eidasAttributeValue?: string;
}

/** The date part (yyyy-MM-dd) of an ISO date or date-time, for a date input. */
export function datePart(v: string | undefined): string {
  return v ? v.substring(0, 10) : '';
}

export function today(): string {
  return new Date().toISOString().substring(0, 10);
}

export function ruleFromApi(r: ApiRule): RuleDraft {
  return {
    key: r.id ?? nextKey('rule'),
    id: r.id,
    ruleType: (r.ruleType as RuleType) ?? 'DOCUMENT_PRESENCE_CHECK',
    name: r.name ?? '',
    description: r.description ?? '',
    validSince: datePart(r.validSince),
    validTo: datePart(r.validTo),
    active: r.active ?? true,
    required: r.required ?? false,
    forApproval: r.forApproval ?? false,
    used: r.used,
    documentTemplateId: r.documentTemplate?.id ?? '',
    validationUri: r.validationUri ?? '',
    strategy: r.strategy ?? 'ALL',
    rules: (r.rules ?? []).map(ruleFromApi),
    eidasPersonType: r.eidasPersonType ?? 'NATURAL_PERSON',
    eidasAttributeId: r.eidasAttribute?.id ?? '',
    eidasAttributeCondition: r.eidasAttributeCondition ?? 'IS_PRESENT',
    eidasAttributeValue: r.eidasAttributeValue ?? '',
  };
}

export function newRule(type: RuleType, docs: DocDraft[]): RuleDraft {
  const eidasDoc = docs.find((d) => d.type === 'EIDAS' && d.id);
  return {
    key: nextKey('rule'),
    ruleType: type,
    name: '',
    description: '',
    validSince: today(),
    validTo: '',
    active: true,
    required: true,
    forApproval: false,
    documentTemplateId: type === 'EIDAS' ? (eidasDoc?.id ?? '') : '',
    validationUri: '',
    strategy: 'ALL',
    rules: [],
    eidasPersonType: 'NATURAL_PERSON',
    eidasAttributeId: '',
    eidasAttributeCondition: 'IS_PRESENT',
    eidasAttributeValue: '',
  };
}

/** A date input value as the API date-time (start of the day, UTC). */
export function toDateTime(v: string): string | undefined {
  return v ? `${v}T00:00:00Z` : undefined;
}

export function ruleToApi(r: RuleDraft): ApiRule {
  const out: ApiRule = {
    ruleType: r.ruleType,
    name: r.name.trim(),
    description: r.description.trim(),
    validSince: toDateTime(r.validSince),
    active: r.active,
    required: r.required,
    forApproval: r.forApproval,
  };
  if (r.id) {
    out.id = r.id;
  }
  const validTo = toDateTime(r.validTo);
  if (validTo) {
    out.validTo = validTo;
  }
  if (r.ruleType === 'COMPOSITE') {
    out.strategy = r.strategy;
    out.rules = r.rules.map(ruleToApi);
    return out;
  }
  out.documentTemplate = { id: r.documentTemplateId };
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK') {
    out.validationUri = r.validationUri.trim();
  }
  if (r.ruleType === 'EIDAS') {
    out.eidasPersonType = r.eidasPersonType;
    out.eidasAttribute = { id: r.eidasAttributeId };
    out.eidasAttributeCondition = r.eidasAttributeCondition;
    if (r.eidasAttributeCondition === 'CONTAINS') {
      out.eidasAttributeValue = r.eidasAttributeValue.trim();
    }
  }
  return out;
}

export const COMPOSITE_CHILDREN_MESSAGE = 'A composite rule needs at least two child rules';

/** Validation errors of one rule (not its children). */
export function ruleErrors(r: RuleDraft): string[] {
  const errs: string[] = [];
  if (!r.name.trim()) {
    errs.push('Rule Name is mandatory');
  } else if (r.name.length > 255) {
    errs.push('Rule Name must be at most 255 characters');
  }
  if (!r.description.trim()) {
    errs.push('Rule Description is mandatory');
  } else if (r.description.length > 500) {
    errs.push('Rule Description must be at most 500 characters');
  }
  if (!r.validSince) {
    errs.push('Valid From is mandatory');
  }
  if (r.validTo && r.validSince && r.validTo < r.validSince) {
    errs.push('Valid To must not be before Valid From');
  }
  if (r.ruleType === 'COMPOSITE') {
    // D8 and SIMPL-8500 AC9: a composite rule needs at least two child rules.
    if (r.rules.length < 2) {
      errs.push(COMPOSITE_CHILDREN_MESSAGE);
    }
    return errs;
  }
  if (!r.documentTemplateId) {
    errs.push('Document is mandatory');
  }
  if (r.ruleType === 'DOCUMENT_CONTENT_CHECK' && !r.validationUri.trim()) {
    errs.push('Validation URI is mandatory');
  }
  if (r.ruleType === 'EIDAS') {
    if (!r.eidasAttributeId) {
      errs.push('eIDAS Attribute is mandatory');
    }
    if (r.eidasAttributeCondition === 'CONTAINS' && !r.eidasAttributeValue.trim()) {
      errs.push('Value is mandatory when the condition is CONTAINS');
    }
  }
  return errs;
}

/** True when the rule is the one with the key, or holds it at any depth. */
export function containsRule(r: RuleDraft, key: string): boolean {
  return r.key === key || r.rules.some((c) => containsRule(c, key));
}

/** True when the rule and all its children are valid. */
export function ruleTreeValid(r: RuleDraft): boolean {
  return ruleErrors(r).length === 0 && r.rules.every(ruleTreeValid);
}

/** The document template ids referenced by the rules, at any depth. */
export function linkedDocumentIds(rules: { documentTemplateId?: string; rules?: unknown[] }[]): Set<string> {
  const ids = new Set<string>();
  const walk = (list: { documentTemplateId?: string; rules?: unknown[] }[]) => {
    for (const r of list) {
      if (r.documentTemplateId) {
        ids.add(r.documentTemplateId);
      }
      walk((r.rules ?? []) as { documentTemplateId?: string; rules?: unknown[] }[]);
    }
  };
  walk(rules);
  return ids;
}
