export interface Ref {
  id: string;
  value?: string;
  label?: string;
  description?: string;
}
export interface MimeType {
  id: string;
  value: string;
  description?: string;
}
export interface DocumentTemplate {
  id?: string;
  name: string;
  description: string;
  mandatory: boolean;
  mimeType: MimeType | { id: string; value?: string };
  type?: 'UPLOAD' | 'EIDAS';
}
export interface Remark {
  code?: string;
  message: string;
  ruleName?: string;
}
export interface RuleExecution {
  id?: string;
  ruleType?: string;
  name?: string;
  status?: 'NOT_EXECUTED' | 'IN_PROGRESS' | 'SUCCESS' | 'REJECTED' | 'FAULT';
  remarks?: Remark[];
  executionStart?: string;
  executionEnd?: string;
}
export interface RequestDocument {
  id: string;
  documentTemplate?: DocumentTemplate;
  mimeType?: MimeType;
  description?: string;
  filename?: string;
  filesize?: number;
  hasContent?: boolean;
  mandatory?: boolean;
  content?: string;
  ruleExecutions?: RuleExecution[];
  type?: 'UPLOAD' | 'EIDAS';
  creationTimestamp?: string;
  updateTimestamp?: string;
}
export interface Comment {
  id: string;
  author: string;
  content: string;
  creationTimestamp: string;
}
export interface IdentityAttribute {
  code: string;
}
export type Status = 'IN_PROGRESS' | 'EVALUATING' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED';
export interface OnboardingRequest {
  id: string;
  participantId?: string;
  status: { id?: string; label?: string; value: Status };
  applicant?: { username?: string; firstName?: string; lastName?: string; email?: string };
  participantType: Ref;
  onboardingTemplate?: { applicationInstructions?: string };
  organization: string;
  contactEmail?: string;
  documents?: RequestDocument[];
  comments?: Comment[];
  identityAttributes?: IdentityAttribute[];
  rejectionCause?: string;
  expirationTimeframe?: number;
  expirationTimeframeTimeUnit?: 'HOUR' | 'DAY' | 'YEAR';
  creationTimestamp?: string;
  updateTimestamp?: string;
  lastStatusUpdateTimestamp?: string;
}
export interface PageOf<T> {
  content: T[];
  page: { size: number; number: number; totalElements: number; totalPages: number };
}
export interface Template {
  id: string;
  participantType: Ref;
  description?: string;
  documentTemplates: DocumentTemplate[];
  identityAttributes: IdentityAttribute[];
  expirationTimeframe: number;
  expirationTimeframeTimeUnit: 'HOUR' | 'DAY' | 'YEAR';
  applicationInstructions?: string;
}
export type RuleType = 'DOCUMENT_PRESENCE_CHECK' | 'DOCUMENT_CONTENT_CHECK' | 'COMPOSITE' | 'EIDAS';
export interface EidasAttribute {
  id: string;
  uri?: string;
  friendlyName?: string;
  humanReadableName?: string;
  category?: string;
  personType?: 'NATURAL_PERSON' | 'LEGAL_PERSON';
  value?: string;
}
export interface Rule {
  id?: string;
  ruleType: RuleType;
  name: string;
  description: string;
  validSince: string;
  validTo?: string;
  active?: boolean;
  required?: boolean;
  forApproval?: boolean;
  used?: boolean;
  documentTemplate?: { id: string; name?: string };
  validationUri?: string;
  rules?: Rule[];
  strategy?: 'ALL' | 'AT_LEAST_ONE';
  eidasPersonType?: 'NATURAL_PERSON' | 'LEGAL_PERSON';
  eidasAttribute?: { id: string; humanReadableName?: string; friendlyName?: string };
  eidasAttributeCondition?: 'IS_PRESENT' | 'CONTAINS';
  eidasAttributeValue?: string;
}
