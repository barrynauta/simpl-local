/** Backend data used by the e2e suite. Shapes follow the generated OpenAPI models. */

export const REQUEST_ID = '11111111-1111-4111-8111-111111111111';
export const DOC_TEMPLATE_ID = '22222222-2222-4222-8222-222222222222';
export const DOC_REQUESTED_ID = '33333333-3333-4333-8333-333333333333';
export const DOC_EIDAS_ID = '44444444-4444-4444-8444-444444444444';
export const PARTICIPANT_ID = '55555555-5555-4555-8555-555555555555';
export const TEMPLATE_ID = '66666666-6666-4666-8666-666666666666';

export const STATUSES = [
  { id: 's1', value: 'IN_PROGRESS', label: 'In progress' },
  { id: 's2', value: 'EVALUATING', label: 'Evaluating' },
  { id: 's3', value: 'IN_REVIEW', label: 'In review' },
  { id: 's4', value: 'APPROVED', label: 'Approved' },
  { id: 's5', value: 'REJECTED', label: 'Rejected' },
];

export const PARTICIPANT_TYPES = [
  { id: 'pt-app', value: 'APPLICATION_PROVIDER', label: 'Application provider' },
  { id: 'pt-con', value: 'CONSUMER', label: 'Consumer' },
  { id: 'pt-inf', value: 'INFRASTRUCTURE_PROVIDER', label: 'Infrastructure provider' },
  { id: 'pt-dat', value: 'DATA_PROVIDER', label: 'Data provider' },
];

export const MIME_TYPES = { content: [{ id: 'm1', value: 'application/pdf' }, { id: 'm2', value: 'application/xml' }], page: { size: 100, number: 0, totalElements: 2, totalPages: 1 } };

type Status = 'IN_PROGRESS' | 'EVALUATING' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED';

export interface RequestOptions {
  readonly status?: Status;
  readonly documents?: unknown[];
  readonly credentialId?: string;
  readonly participantId?: string;
  readonly identityAttributes?: unknown[];
}

export function templateDocument(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: DOC_TEMPLATE_ID,
    type: 'UPLOAD',
    mandatory: true,
    hasContent: false,
    mimeType: { id: 'm1', value: 'application/pdf' },
    documentTemplate: { id: 'dt1', name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { id: 'm1', value: 'application/pdf' }, type: 'UPLOAD' },
    ruleExecutions: [],
    ...overrides,
  };
}

export function requestedDocument(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: DOC_REQUESTED_ID,
    type: 'UPLOAD',
    mandatory: true,
    hasContent: false,
    description: 'Proof of address',
    mimeType: { id: 'm1', value: 'application/pdf' },
    ruleExecutions: [],
    ...overrides,
  };
}

export function eidasDocument(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: DOC_EIDAS_ID,
    type: 'EIDAS',
    mandatory: true,
    hasContent: false,
    mimeType: { id: 'm2', value: 'application/xml' },
    documentTemplate: { id: 'dt2', name: 'eIDAS identity', mandatory: true, type: 'EIDAS' },
    ruleExecutions: [],
    ...overrides,
  };
}

export function onboardingRequest(options: RequestOptions = {}): Record<string, unknown> {
  const status = options.status ?? 'IN_PROGRESS';
  const label = STATUSES.find((s) => s.value === status)?.label;
  return {
    id: REQUEST_ID,
    status: { value: status, label },
    applicant: { username: 'applicant1', email: 'applicant1@example.org' },
    participantType: PARTICIPANT_TYPES[3],
    onboardingTemplate: { applicationInstructions: 'Upload the company statute.' },
    organization: 'Acme Data',
    contactEmail: 'contact@acme.example',
    documents: options.documents ?? [templateDocument()],
    comments: [{ id: 'c1', author: 'notary1', content: 'Please check the statute.', creationTimestamp: '2026-03-02T10:00:00Z' }],
    identityAttributes: options.identityAttributes ?? [],
    expirationTimeframe: 10,
    expirationTimeframeTimeUnit: 'DAY',
    creationTimestamp: '2026-03-01T09:00:00Z',
    updateTimestamp: '2026-03-02T10:00:00Z',
    lastStatusUpdateTimestamp: '2026-03-01T09:00:00Z',
    rejectionCause: status === 'REJECTED' ? 'Statute missing a signature.' : undefined,
    participantId: options.participantId,
    credentialId: options.credentialId,
  };
}

export function page(content: unknown[], number = 0, size = 10, totalElements = content.length): Record<string, unknown> {
  return { content, page: { number, size, totalElements, totalPages: Math.ceil(totalElements / size) }, empty: content.length === 0 };
}

export function template(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    id: TEMPLATE_ID,
    participantType: PARTICIPANT_TYPES[3],
    description: 'Data provider onboarding',
    documentTemplates: [
      { id: 'dt1', name: 'Statute', description: 'Company statute', mandatory: true, mimeType: { id: 'm1', value: 'application/pdf' }, type: 'UPLOAD' },
    ],
    identityAttributes: [],
    expirationTimeframe: 10,
    expirationTimeframeTimeUnit: 'DAY',
    applicationInstructions: 'Upload the company statute.',
    ...overrides,
  };
}
