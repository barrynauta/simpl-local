import type {
  CompositeRuleStrategy,
  DocumentTemplate,
  DocumentType,
  EidasAttributeCondition,
  EidasPersonType,
  ExpirationTimeframeTimeUnit,
  MimeType,
  OnboardingTemplateResponse,
  OnboardingValidationRule,
  UpdateOnboardingTemplateRequest,
  ValidationRuleType,
} from '../../generated/onboarding-v1';

export const EIDAS_DOCUMENT_PREFILL = {
  name: 'eIDAS Document',
  description: 'eIDAS Document. Upload your eID identity',
  mandatory: false,
} as const;

export const TEMPLATE_TEXTS = {
  instructionsWarning: 'Make sure the application instructions info accurately explains the required documents and rules defined in this section.',
  onlyOneEidas: 'Only one eIDAS document is allowed for each onboarding procedure template',
  createEidasFirst: 'Please create an eIDAS document template to enable eIDAS rules',
  linkedToRules: 'The document cannot be deleted because it is linked to one or more validation rules.',
  noRules: 'No rules have been created',
  noDocumentsForRules: 'No rules can be created without documents. Add a document template first.',
  documentNameRequired: 'Document Name is required.',
} as const;

let keySequence = 0;
export function nextKey(prefix: string): string {
  keySequence += 1;
  return `${prefix}-${keySequence}`;
}

/** Editable copy of a document template. */
export interface DocumentDraft {
  readonly key: string;
  id?: string;
  name: string;
  description: string;
  mandatory: boolean;
  mimeTypeId: string;
  type: DocumentType;
}

export function documentDraft(document: DocumentTemplate): DocumentDraft {
  return {
    key: nextKey('doc'),
    id: document.id,
    name: document.name ?? '',
    description: document.description ?? '',
    mandatory: document.mandatory === true,
    mimeTypeId: document.mimeType?.id ?? '',
    type: document.type ?? 'UPLOAD',
  };
}

export function newDocumentDraft(type: DocumentType, mimeTypes: readonly MimeType[]): DocumentDraft {
  if (type === 'EIDAS') {
    const xml = mimeTypes.find((m) => (m.value ?? '').toLowerCase().includes('xml'));
    return { key: nextKey('doc'), ...EIDAS_DOCUMENT_PREFILL, mimeTypeId: xml?.id ?? '', type: 'EIDAS' };
  }
  return { key: nextKey('doc'), name: '', description: '', mandatory: false, mimeTypeId: '', type: 'UPLOAD' };
}

export interface DocumentErrors {
  name?: string;
  mimeType?: string;
}

export function documentErrors(draft: DocumentDraft): DocumentErrors {
  const errors: DocumentErrors = {};
  if (draft.name.trim() === '') {
    errors.name = TEMPLATE_TEXTS.documentNameRequired;
  } else if (draft.name.length > 50) {
    errors.name = 'Document Name can have at most 50 characters.';
  }
  if (draft.mimeTypeId === '') {
    errors.mimeType = 'Mime type is required.';
  }
  return errors;
}

export function documentValid(draft: DocumentDraft): boolean {
  return Object.keys(documentErrors(draft)).length === 0;
}

export interface GeneralDraft {
  description: string;
  expirationTimeframe: number | null;
  expirationTimeframeTimeUnit: ExpirationTimeframeTimeUnit | '';
  applicationInstructions: string;
}

export function generalDraft(template?: OnboardingTemplateResponse): GeneralDraft {
  return {
    description: template?.description ?? '',
    expirationTimeframe: template?.expirationTimeframe ?? null,
    expirationTimeframeTimeUnit: template?.expirationTimeframeTimeUnit ?? '',
    applicationInstructions: template?.applicationInstructions ?? '',
  };
}

export interface GeneralErrors {
  description?: string;
  expirationTimeframe?: string;
  expirationTimeframeTimeUnit?: string;
  applicationInstructions?: string;
}

export function generalErrors(draft: GeneralDraft): GeneralErrors {
  const errors: GeneralErrors = {};
  if (draft.description.trim() === '') {
    errors.description = 'Description is required.';
  } else if (draft.description.length > 255) {
    errors.description = 'Description can have at most 255 characters.';
  }
  const tf = draft.expirationTimeframe;
  if (tf === null || !Number.isInteger(tf) || tf < 0 || tf > 1000) {
    errors.expirationTimeframe = 'Enter a whole number from 0 to 1000.';
  }
  if (draft.expirationTimeframeTimeUnit === '') {
    errors.expirationTimeframeTimeUnit = 'Time unit is required.';
  }
  if (draft.applicationInstructions.length > 2000) {
    errors.applicationInstructions = 'Application instructions can have at most 2000 characters.';
  }
  return errors;
}

/** The whole template for POST or PUT (PUT replaces, so every part is always sent). */
export function templateBody(input: {
  id?: string;
  participantTypeId: string;
  general: GeneralDraft;
  documents: readonly DocumentDraft[];
  identityAttributeCodes: readonly string[];
}): UpdateOnboardingTemplateRequest {
  const body: UpdateOnboardingTemplateRequest = {
    participantType: { id: input.participantTypeId },
    description: input.general.description.trim(),
    expirationTimeframe: input.general.expirationTimeframe ?? 0,
    expirationTimeframeTimeUnit: input.general.expirationTimeframeTimeUnit === '' ? 'DAY' : input.general.expirationTimeframeTimeUnit,
    documentTemplates: input.documents.map((d) => ({
      ...(d.id ? { id: d.id } : {}),
      name: d.name.trim(),
      description: d.description,
      mandatory: d.mandatory,
      mimeType: { id: d.mimeTypeId },
      type: d.type,
    })),
    identityAttributes: input.identityAttributeCodes.map((code) => ({ code })),
    applicationInstructions: input.general.applicationInstructions,
  };
  return input.id ? { ...body, id: input.id } : body;
}

/** Editable copy of a validation rule, recursive for composite rules. */
export interface RuleDraft {
  readonly key: string;
  id?: string;
  ruleType: ValidationRuleType;
  name: string;
  description: string;
  documentTemplateId: string;
  validSince: string;
  validTo: string;
  active: boolean;
  required: boolean;
  forApproval: boolean;
  validationUri: string;
  strategy: CompositeRuleStrategy;
  children: RuleDraft[];
  eidasPersonType: EidasPersonType | '';
  eidasAttributeId: string;
  eidasAttributeCondition: EidasAttributeCondition | '';
  eidasAttributeValue: string;
}

function dateOnly(value: string | undefined): string {
  return value ? value.slice(0, 10) : '';
}

export function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

export function ruleDraft(rule: OnboardingValidationRule): RuleDraft {
  return {
    key: nextKey('rule'),
    id: rule.id,
    ruleType: rule.ruleType,
    name: rule.name,
    description: rule.description,
    documentTemplateId: rule.documentTemplate?.id ?? '',
    validSince: dateOnly(rule.validSince),
    validTo: dateOnly(rule.validTo),
    active: rule.active !== false,
    required: rule.required === true,
    forApproval: rule.forApproval === true,
    validationUri: rule.validationUri ?? '',
    strategy: rule.strategy ?? 'ALL',
    children: (rule.rules ?? []).map((child) => ruleDraft(child as OnboardingValidationRule)),
    eidasPersonType: rule.eidasPersonType ?? '',
    eidasAttributeId: rule.eidasAttribute?.id ?? '',
    eidasAttributeCondition: rule.eidasAttributeCondition ?? '',
    eidasAttributeValue: rule.eidasAttributeValue ?? '',
  };
}

export function newRuleDraft(ruleType: ValidationRuleType, defaultDocumentId = ''): RuleDraft {
  return {
    key: nextKey('rule'),
    ruleType,
    name: '',
    description: '',
    documentTemplateId: ruleType === 'COMPOSITE' ? '' : defaultDocumentId,
    validSince: todayIso(),
    validTo: '',
    active: true,
    required: false,
    forApproval: false,
    validationUri: '',
    strategy: 'ALL',
    children: [],
    eidasPersonType: '',
    eidasAttributeId: '',
    eidasAttributeCondition: '',
    eidasAttributeValue: '',
  };
}

export interface RuleErrors {
  name?: string;
  description?: string;
  documentTemplate?: string;
  validSince?: string;
  validTo?: string;
  validationUri?: string;
  children?: string;
  eidasPersonType?: string;
  eidasAttribute?: string;
  eidasAttributeCondition?: string;
  eidasAttributeValue?: string;
}

function validUri(value: string): boolean {
  try {
    const url = new URL(value);
    return url.protocol === 'http:' || url.protocol === 'https:';
  } catch {
    return false;
  }
}

export function ruleErrors(rule: RuleDraft): RuleErrors {
  const errors: RuleErrors = {};
  if (rule.name.trim() === '') {
    errors.name = 'Rule Name is required.';
  } else if (rule.name.length > 255) {
    errors.name = 'Rule Name can have at most 255 characters.';
  }
  if (rule.description.trim() === '') {
    errors.description = 'Rule Description is required.';
  } else if (rule.description.length > 500) {
    errors.description = 'Rule Description can have at most 500 characters.';
  }
  if (rule.validSince === '') {
    errors.validSince = 'Valid From is required.';
  }
  if (rule.validTo !== '' && rule.validSince !== '' && rule.validTo <= rule.validSince) {
    errors.validTo = 'Valid To must be after Valid From.';
  }
  if (rule.ruleType !== 'COMPOSITE' && rule.documentTemplateId === '') {
    errors.documentTemplate = 'Document is required.';
  }
  if (rule.ruleType === 'DOCUMENT_CONTENT_CHECK' && !validUri(rule.validationUri.trim())) {
    errors.validationUri = 'Enter the http or https address of the validation service.';
  }
  if (rule.ruleType === 'COMPOSITE') {
    if (rule.children.length < 2) {
      errors.children = 'A composite rule needs at least two child rules.';
    } else if (!rule.children.every((child) => ruleValid(child))) {
      errors.children = 'Correct the errors in the child rules.';
    }
  }
  if (rule.ruleType === 'EIDAS') {
    if (rule.eidasPersonType === '') {
      errors.eidasPersonType = 'Applicable To is required.';
    }
    if (rule.eidasAttributeId === '') {
      errors.eidasAttribute = 'eIDAS Attribute is required.';
    }
    if (rule.eidasAttributeCondition === '') {
      errors.eidasAttributeCondition = 'Condition is required.';
    }
    if (rule.eidasAttributeCondition === 'CONTAINS' && rule.eidasAttributeValue.trim() === '') {
      errors.eidasAttributeValue = 'Value is required for the condition CONTAINS.';
    }
  }
  return errors;
}

export function ruleValid(rule: RuleDraft): boolean {
  return Object.keys(ruleErrors(rule)).length === 0;
}

function isoStart(date: string): string {
  return `${date}T00:00:00Z`;
}

/** One rule of the bulk PUT body; children carry no active, required or forApproval flag. */
export function ruleBody(rule: RuleDraft, child = false): Record<string, unknown> {
  const body: Record<string, unknown> = {
    ruleType: rule.ruleType,
    name: rule.name.trim(),
    description: rule.description.trim(),
    validSince: isoStart(rule.validSince),
  };
  if (rule.id) {
    body['id'] = rule.id;
  }
  if (rule.validTo !== '') {
    body['validTo'] = isoStart(rule.validTo);
  }
  if (!child) {
    body['active'] = rule.active;
    body['required'] = rule.required;
    body['forApproval'] = rule.forApproval;
  }
  if (rule.ruleType !== 'COMPOSITE') {
    body['documentTemplate'] = { id: rule.documentTemplateId };
  }
  if (rule.ruleType === 'DOCUMENT_CONTENT_CHECK') {
    body['validationUri'] = rule.validationUri.trim();
  }
  if (rule.ruleType === 'COMPOSITE') {
    body['strategy'] = rule.strategy;
    body['rules'] = rule.children.map((c) => ruleBody(c, true));
  }
  if (rule.ruleType === 'EIDAS') {
    body['eidasPersonType'] = rule.eidasPersonType;
    body['eidasAttribute'] = { id: rule.eidasAttributeId };
    body['eidasAttributeCondition'] = rule.eidasAttributeCondition;
    if (rule.eidasAttributeCondition === 'CONTAINS') {
      body['eidasAttributeValue'] = rule.eidasAttributeValue.trim();
    }
  }
  return body;
}
