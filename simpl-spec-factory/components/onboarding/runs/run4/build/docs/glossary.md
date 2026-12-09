# Glossary: Onboarding (build)

Taken over from `input/decisions/glossary.md` (step 30a) as the component's glossary (rule DDD-03). The build uses these terms in code comments, tests and UI text; API names stay as published (D1). Build notes: the store follows the CDM classes named here (`backend/src/main/resources/db/migration/V1__schema.sql`); the term 'returned for correction' is shown in the UI as the status label IN PROGRESS.


Decided from the draft in `validation/glossary.md`. Every term here is provisional and not approved by an owner or by the operator (run rule O8). Use the term in the build, the tests and the UI text; the retired synonyms are not used. API names stay as published (decision D1); where the term and the API name differ, the API column gives the mapping. Decision ids refer to `decisions.json`.

CDM ids are short for `CDM:onboarding-be-6b7b9d1:<Class>`.

## Requests and their parts

| Term | Definition | CDM class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| onboarding request | The application of one applicant organisation, made by an applicant, for one participant type. | OnboardingRequest | `OnboardingRequest`, `OnboardingRequestResponse`, `CreateOnboardingRequest`; path `onboardingRequestId` | application, participation request, onboarding application | D7, D14 |
| onboarding request id | The UUID that identifies a request. | none | `OnboardingRequest.id`, path `onboardingRequestId` | `{id}`, `onboardingRequestsId` | D1 |
| organisation name | The name of the applicant organisation, given at creation; unique per applicant, ignoring case. | OnboardingRequest.OrganisationName | `organization`; filter `organization` | organization name, company name | D14, D15 |
| organisation contact email | The contact e-mail of the applicant organisation; required at creation. | OnboardingRequest.OrganisationContactEmail | `contactEmail` | contact email | D14, D34 |
| applicant email | The e-mail of the applicant (person), taken from the token at creation. Shown as column 'Applicant email'. | ApplicantUser.Email | `applicant.email`; filter `email` | requester email | D34 |
| request date | When the request was created. | OnboardingRequest (to add: request date) | `creationTimestamp` | creation timestamp (in prose) | D34 |
| last update date | When the request last changed status. | OnboardingRequest (to add: last status change date) | `lastStatusUpdateTimestamp` | last change date | D34 |
| onboarding request status | The state of a request: one of five values, see the state table. | OnboardingRequest.Status | `status` as `{id, label, value}`, `OnboardingStatusValue` | new, pending, accepted | D7, D28 |
| rejection cause | The reason a request was rejected: given by the NOTARY (1 to 255 characters) or 'Closed due to inactivity' on expiry. | OnboardingRequest.RejectionCause | `rejectionCause`, `Reject.rejectionCause` | rejection reason | D7, D12 |
| expiration timeframe | How long a request in IN_PROGRESS may stay without a status change: an integer 1 to 1000 of the expiration time unit. Copied from the template at creation. | OnboardingRequest.ExpirationTimeframe, OnboardingTemplate.ExpirationTimeframe | `expirationTimeframe` | expirationTimeFrame, expiration_timeframe, expiration date | D12 |
| expiration time unit | The unit of the timeframe: HOUR, DAY or YEAR. | ...ExpirationTimeframeTimeUnit | `expirationTimeframeTimeUnit` | HOURS, DAYS, YEARS, MONTH | D12 |
| expiry | The move of an IN_PROGRESS request to REJECTED by the expiry job when its timeframe has passed since its last status change. | none (transition) | none (job) | expiration by deletion, closed (as a state) | D12 |
| comment | Plain text note on a request by the applicant (in IN_PROGRESS) or the NOTARY (in IN_REVIEW). | OnboardingComment | `Comment`, `AddCommentRequest`, `.../comments` | rich text comment | D10, D25 |
| document | A document slot of a request, from a document template or requested by the NOTARY, with or without content. | OnboardingDocument | `Document`, `UploadDocumentRequest`, `RequestAdditionalDocumentRequest`, path `documentId` | additional document (as a separate concept) | D10, D11 |
| eIDAS document | A document of type EIDAS whose content is fetched from the Tier 1 authentication provider after an eIDAS login. | OnboardingDocument.Type = EIDAS | `Document.type` = `EIDAS`; `.../eidasAttributes` | eID identity document, eIDAS data | D10, D24 |
| submit | The applicant sends an IN_PROGRESS request on (to EVALUATING or IN_REVIEW). | none (transition) | `POST .../submit` | | D7, D9 |
| request revision | The NOTARY sends an IN_REVIEW request back to IN_PROGRESS ('revision requested'). | none (transition) | `POST .../requestRevision` | request a review, temporary reject (for this move) | D7 |
| returned for correction | The automatic move EVALUATING to IN_PROGRESS when a required rule is REJECTED. | none (transition) | none (evaluation) | temporarily reject, rejection (for this move) | D7, D8 |

## Templates and rules

| Term | Definition | CDM class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| onboarding procedure template | For one participant type: document templates, identity attributes, rules, expiration timeframe and application instructions. At most one per participant type. A template is active when it exists. | OnboardingTemplate | `OnboardingTemplate`, `OnboardingTemplateResponse`; path `onboardingProcedureTemplateId`; request field `onboardingTemplate` (instructions only) | onboarding template, onboarding procedure | D21, D32 |
| application instructions | Plain text instructions for the applicant on a template; empty means absent and the field is omitted from the request. | OnboardingTemplate.ApplicationInstructions | `applicationInstructions` | onboarding instructions | D21, D25 |
| document template | A document a template asks for: name, description, mandatory flag, document type, mime type. | OnboardingDocumentTemplate | `DocumentTemplate` | | D21 |
| mandatory (document) | A document whose content must be present before submit. | OnboardingDocumentTemplate.Necessity = MANDATORY | `mandatory` (boolean) | required document | D9 |
| document type | How content is provided: UPLOAD or EIDAS. | OnboardingDocumentType | `DocumentType` | User Upload (UI label only), EIDAS_REMOTE_FETCH | D24 |
| MIME type | A managed file format value (id, value, description) owned by this component; a document template refers to one. | to add: MimeType | `MimeType`, `/mimeTypes` | mime type (free text) | D11, D24 |
| validation rule | A check on a document or a request, snapshotted into a request at creation. | ValidationRule | `OnboardingValidationRule`, path `validationRuleId` | rule (alone), check | D8, D32 |
| rule type | The kind of rule: DOCUMENT_PRESENCE_CHECK, DOCUMENT_CONTENT_CHECK, COMPOSITE, EIDAS. | subclasses of ValidationRule | `ValidationRuleType` | PRESENCE, CONTENT, PRESENCE CHECK, CONTENT CHECK | D8 |
| presence check rule | SUCCESS when its document has content, else REJECTED. | PresenceCheckRule | `PresenceValidationRule`, `DOCUMENT_PRESENCE_CHECK` | | D8 |
| content check rule | Sends the document to an allow-listed external validation service and takes its outcome. | ContentCheckRule | `ContentValidationRule`, `DOCUMENT_CONTENT_CHECK`, `validationUri` | | D22 |
| composite rule | Two to ten child rules combined by ALL or AT_LEAST_ONE; depth at most 3. | CompositeRule | `CompositeValidationRule`, `rules`, `strategy` | | D8 |
| eIDAS rule | Checks one eIDAS attribute with IS_PRESENT or CONTAINS (case-sensitive substring). | EidasRule | `EidasValidationRule`, `EIDAS` | | D24 |
| eIDAS person type | NATURAL_PERSON or LEGAL_PERSON. | EidasRule.EidasPersonType | `EidasPersonType`, `eidasPersonType`, `personType` | Applicable To | D24 |
| required (rule) | A rule whose REJECTED outcome returns the request for correction. | ValidationRule.Necessity = MANDATORY | `required` | mandatory (for rules) | D8 |
| auto approval | A rule flagged to take part in automatic approval. | ValidationRule.ApprovalMode = AUTOMATIC | `forApproval` | autoapprove | D8 |
| validity interval | The period a rule is valid: from validSince, until validTo (open when empty). | ValidationRule.ValidityInterval | `validSince`, `validTo` | validation interval, Valid From | D8 |
| enabled (rule) | A rule that is snapshotted into new requests. | none (to add) | `active` | active (in prose), disabled | D8 |
| rule execution | One run record of a rule for one request. | OnboardingValidationRuleExecution | `OnboardingValidationRuleExecution`, `Document.ruleExecutions` | rule evaluation, rule execution results | D8 |
| rule execution status | The outcome of a rule execution, see the state table. | OnboardingValidationRuleExecution.Status | `ValidationRuleExecutionStatus` | ERROR, REJECTION | D8 |
| retry failed rules | The NOTARY re-runs the FAULT executions of an IN_REVIEW request. | none (transition) | `POST .../evaluateFaultRules` | retry rules in ERROR state | D7 |

## People, roles and organisations

| Term | Definition | CDM class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| applicant | The person with the APPLICANT role who makes and manages requests for an applicant organisation. | ApplicantUser (snapshot of the external Keycloak user) | role `APPLICANT`; `applicant` `{username, firstName, lastName, email}` | user responsible for onboarding, applicant dataspace participant user | D14, D32 |
| applicant organisation | The organisation that applies (the 'Applicant' of BP03A). | none (two attributes of OnboardingRequest) | `organization`, `contactEmail` | applicant (for the organisation) | D32 |
| applicant account | The applicant's Keycloak account; owned by Keycloak, never by this component. | external (Users and Roles, Keycloak) | `UserSessionData`, `DELETE /user` | temporary credentials, login credentials | D13, D14 |
| authentication provider | How the applicant logged in: SIMPL_AUTH, EIDAS or OID4VP (token claim authProvider). | ApplicantUser.AuthenticationProvider | `AuthProvider`, `authProvider` | Tier1 authentication provider (for the value) | D10, E1 |
| governance authority | The organisation that runs the data space and decides on requests. | none | none | Dataspace Authority, DS Governance Authority, GA Representative | D32 |
| notary | The governance authority user with role NOTARY who reviews requests. | Notary | role `NOTARY` | Tier2 authorization operator (in prose) | D26, D27 |
| onboarding template manager | The governance authority user with role T2IAA_M who manages templates, rules and mime types. | none (to add as actor) | role `T2IAA_M` | Tier 2 authorization manager | D26, D27 |
| participant type | The role an organisation applies for: one of four values, one per request. | OnboardingRequest.ParticipantType | `ParticipantType {id, label, value}` | role (for this concept), participantTypeId | D33 |
| participant | An onboarded organisation in the Identity Provider; created at approval. | Participant (external) | `participantId` | onboarded participant | D17 |
| participant credential | A credential issued by the Identity Provider; the request only stores its id, after APPROVED. | ParticipantCredential (external) | `credentialId` | security credentials, CSR (for this concept) | D18 |
| identity attribute | A Tier 2 attribute (by code) chosen on the request before the decision and assigned to the participant at approval. | IdentityAttribute (external) | `IdentityAttribute {code}`, `.../identityAttributes` | Security Identity Attributes | D17 |
| eIDAS attribute | An attribute an eIDAS login provides about a natural or legal person, from the catalogue shipped with the component. | to add: EidasAttribute | `EidasAttribute`, `EidasAttributeWithValue`, `/eidasAttributes` | eIDAS identity attribute, eIDASAttribute | D24 |

## Other

| Term | Definition | CDM class | API names | Retired synonyms | Decision |
|---|---|---|---|---|---|
| business log | JSON log lines with logger 'business' for status changes, deletions and security events. | none | none | event log, STATUS CHANGED event | D29 |
| monetisation model | Not part of this build. | none | none | | D19 |
| Mail outbox | Table of e-mails written in the same transaction as a status change and sent by a job | none (component internal) | none | mail queue | D71 |
| Verified eIDAS document | A Tier 1 eIDAS document whose signature passed the EU DSS check; only a verified document feeds rule evaluation | Document (to add: verification result) | none yet | trusted document | D69 |
| Additional documents requested | Badge shown to the applicant while a NOTARY-requested slot has no content; not a status | none | none | 'awaiting documents' status | D75 |
| Public start page | The page at / for visitors without a session, with the 'Access the onboarding portal' button | none | none | info page, greetings page | D66 |
| applicants group | Keycloak group holding every applicant account onboarding-be may manage | none (identity provider) | none | none | D72 |

## States

### Onboarding request

| State (value) | Label (UI and API label) | Meaning | Retired names |
|---|---|---|---|
| IN_PROGRESS | In progress | The applicant prepares or corrects the request. | new, pending |
| EVALUATING | Evaluating | Rules run after submit or retry. | |
| IN_REVIEW | In review | The NOTARY reviews. | |
| APPROVED | Approved | Final. Participant created. | accepted |
| REJECTED | Rejected | Final. By the NOTARY or by expiry. | closed, deleted (as a state) |

### Request transitions

Any call not in this table that would change status answers 409 invalidState.

| From | Action | Who | To | Condition and other outcomes |
|---|---|---|---|---|
| (none) | create | APPLICANT or no role | IN_PROGRESS | D14 |
| IN_PROGRESS | submit | APPLICANT (owner) | EVALUATING | some rule execution must run (D8); 400 'Missing mandatory documents' |
| IN_PROGRESS | submit | APPLICANT (owner) | IN_REVIEW | no rule execution must run |
| EVALUATING | evaluation ends | system | IN_PROGRESS | a required rule REJECTED (returned for correction) |
| EVALUATING | evaluation ends | system | IN_REVIEW | a FAULT, or no automatic approval |
| EVALUATING | evaluation ends | system | APPROVED | all SUCCESS, a forApproval rule, at least one identity attribute, approval steps succeed (D17); on failure IN_REVIEW |
| EVALUATING | stuck job | system | IN_REVIEW | older than the evaluation timeout; unfinished executions become FAULT |
| IN_REVIEW | requestRevision | NOTARY | IN_PROGRESS | revision requested |
| IN_REVIEW | evaluateFaultRules | NOTARY | EVALUATING | 400 when no FAULT execution |
| IN_REVIEW | approve | NOTARY | APPROVED | 400 without identity attributes; 503 or 504 when a dependency fails (stays IN_REVIEW) |
| IN_REVIEW | reject | NOTARY | REJECTED | rejectionCause 1 to 255 characters |
| IN_PROGRESS | expiry job | system | REJECTED | timeframe passed since the last status change; cause 'Closed due to inactivity' |
| IN_PROGRESS, EVALUATING, IN_REVIEW | delete | APPLICANT (owner) | (deleted) | D13 |
| APPROVED, REJECTED | delete | NOTARY | (deleted) | D13 |
| REJECTED | retention job | system | (deleted) | older than the retention period (D13) |

### Actions allowed per status (no status change)

| Action | Who | Allowed in |
|---|---|---|
| add comment | APPLICANT (owner) | IN_PROGRESS |
| add comment | NOTARY | IN_REVIEW |
| upload or delete document content, fetch eIDAS attributes | APPLICANT (owner) | IN_PROGRESS |
| request additional document | NOTARY | IN_REVIEW |
| replace identity attributes | NOTARY | IN_REVIEW |
| set expiration timeframe | NOTARY | IN_PROGRESS, EVALUATING, IN_REVIEW |
| set credentialId | APPLICANT (owner) or NOTARY | APPROVED |
| read request, documents, eIDAS attributes | APPLICANT (owner) or NOTARY | every status |

### Rule execution

| State (value) | Meaning | Retired names |
|---|---|---|
| NOT_EXECUTED | Created or reset; waits for the next submit. | |
| IN_PROGRESS | Running. Called 'running' in prose to avoid the request state name. | |
| SUCCESS | The check passed. | |
| REJECTED | The check failed (business outcome). Called 'rule rejected' in prose. | REJECTION |
| FAULT | Technical failure; retryable. | ERROR, ERROR (FAULT) |

Transitions: NOT_EXECUTED to IN_PROGRESS when the evaluation starts; IN_PROGRESS to SUCCESS, REJECTED or FAULT; NOT_EXECUTED or IN_PROGRESS to FAULT by the stuck job; any to NOT_EXECUTED when its document content changes or is deleted; SUCCESS stays unless its document changes; REJECTED and FAULT run again on the next submit; FAULT runs again on retry failed rules.

## Value sets

| Value set | Values (build and API) | UI labels | Decision |
|---|---|---|---|
| participant type | CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER | Consumer, Data Provider, Infrastructure Provider, Application Provider | D33 |
| expiration time unit | HOUR, DAY, YEAR | Hours, Days, Years | D12 |
| document type | UPLOAD, EIDAS | User Upload, eIDAS document | D24 |
| rule type | DOCUMENT_PRESENCE_CHECK, DOCUMENT_CONTENT_CHECK, COMPOSITE, EIDAS | Presence check, Content check, Composite, eIDAS | D8 |
| composite strategy | ALL, AT_LEAST_ONE | All, At least one | D8 |
| eIDAS person type | NATURAL_PERSON, LEGAL_PERSON | Natural person, Legal person | D24 |
| eIDAS attribute condition | IS_PRESENT, CONTAINS | Is present, Contains | D24 |
| authentication provider | SIMPL_AUTH, EIDAS, OID4VP | not shown | E1 |

## CDM mapping for rule and document flags

| CDM | API | Mapping |
|---|---|---|
| Necessity MANDATORY, OPTIONAL (document template) | `mandatory` true, false | MANDATORY = true |
| Necessity MANDATORY, OPTIONAL (rule) | `required` true, false | MANDATORY = true |
| ApprovalMode AUTOMATIC, MANUAL | `forApproval` true, false | AUTOMATIC = true |
| ValidityInterval | `validSince`, `validTo` | start and end |
| none | `active` | enabled rule (to add to the CDM) |
