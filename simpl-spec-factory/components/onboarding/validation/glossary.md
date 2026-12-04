# Glossary draft: Onboarding (step 23b)

Draft for the spec owners. One row per concept. The proposed term follows the order in the brief: the term the business process and the stories use most, then the CDM, then the API. Nothing here is decided; step 30 settles the `proposed` and `open` rows. Findings are in [`domain-findings.json`](./domain-findings.json) (D-ids) and [`ac-findings.json`](./ac-findings.json) (F-ids).

Sources: CDM [`cdm/onboarding-be-6b7b9d1.md`](../../../cdm/onboarding-be-6b7b9d1.md) (CDM ids are written `CDM:onboarding-be-6b7b9d1:<Class>.<Attribute>`; the class names are the same as in the register copy `onboarding-be`), API `specs/api/onboarding-be/` (`v1` = `onboarding-v1.yaml`, `v2` = `onboarding-tier1-v2.yaml`), business process BP03A, the 132 stories. Story ids are written without `SIMPL-`.

Status: `agreed` = all sources already use one term; `proposed` = a choice among synonyms; `open` = the sources disagree on the meaning.

## Terms

### Requests and their parts

| Term | Definition (from the specs) | CDM class id | API schema and field | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| onboarding request | An instance of an onboarding procedure, submitted by an applicant on behalf of an organisation seeking to join the data space (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest` | `OnboardingRequest`, `OnboardingRequestResponse`, `CreateOnboardingRequest` (v2); path `/onboardingRequests/{onboardingRequestId}` | 109 stories, e.g. 5504, 5505, 6275, 7924, 10611, 22686 | application (BP03A.06 "If the application is approved"); participation request, onboarding application (BP 3A.1.1) | proposed |
| onboarding request id | Unique identifier of the onboarding request (API). | none (DATA-05) | `OnboardingRequest.id`; path parameter `onboardingRequestId` | 22686, 31472 | `{id}` (7924, 10820), `onboardingRequestsId` (22686 tester note) | agreed |
| organisation name | Name of the organisation the applicant is representing (v2). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest.OrganisationName` | `OnboardingRequest.organization`; `UserOnboardingData.organizationName`; filter `SearchFilterParameter.organization` | 19832, 19833, 22676, 22924, 23302, 24267 | organization name (22924, 23302), company name (24267, 24271); `Participant.Organization` in the Identity Provider CDM (D-016) | proposed |
| organisation contact email | Contact email of the organisation (v1). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest.OrganisationContactEmail` | `OnboardingRequest.contactEmail` | 31016, 31308/AC1, 31459, 31472, 31473, 31476 | contact email, "Organization contact email" (31308), "Organisation contact email" (31476) | proposed |
| requester email | Shown in the dashboard and used as a filter (273, 276). Which email it is, is not stated. | none | `SearchFilterParameter.email` (undocumented) | 273/AC1, 274/AC1, 274/AC2, 276/AC3, 276/AC4, 277/AC3 | applicant email (`applicant.email`) or contact email (`contactEmail`) (D-010) | open |
| request date | The date the request was made; column and sort key in the dashboard. | none (DATA-12) | `OnboardingRequest.creationTimestamp` (assumed) | 273/AC1, 274/AC1, 275/AC1-3, 277/AC3, 22676/AC2 | creation timestamp (API) (D-011) | proposed |
| last update date | Second date column and sort key in the dashboard. | none | `updateTimestamp` or `lastStatusUpdateTimestamp` | 275/AC1-3, 4637, 22676/AC2 | Last change date (22676/AC2) (D-011) | open |
| onboarding request status | Current status of the request: in progress, under evaluation, in review, approved or rejected (CDM purpose). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest.Status` | `OnboardingRequest.status` -> `OnboardingRequestStatus` -> `OnboardingStatus {id, label, value}` -> `OnboardingStatusValue`; `/onboardingStatus` | see value sets | Request Status (22676/AC2); status as entity with id and label in the API (D-006) | proposed |
| rejection cause | The reason why a request was rejected (CDM: "if rejected, the reason why"). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest.RejectionCause` | `OnboardingRequest.rejectionCause`; body `Reject.rejectionCause` | 4697, 4699, 5505, 6248 | rejection reason (266, 4637) | proposed |
| expiration timeframe | Time frame for automatic rejection of the onboarding request (v1). | `CDM:onboarding-be-6b7b9d1:OnboardingRequest.ExpirationTimeframe`, `OnboardingTemplate.ExpirationTimeframe` | `OnboardingRequest.expirationTimeframe`, `OnboardingTemplate.expirationTimeframe`, `UpdateOnboardingRequest.expirationTimeframe` | 5691, 5693, 6248, 6270, 9745, 9746, 22405 | expirationTimeFrame (9745), expiration_timeframe (6248), expiration date (6284/AC2) | proposed |
| expiration time unit | Unit of the expiration timeframe. | `...OnboardingRequest.ExpirationTimeframeTimeUnit`, `...OnboardingTemplate.ExpirationTimeframeTimeUnit` | `expirationTimeframeTimeUnit` -> `ExpirationTimeframeTimeUnit` | 9745, 9746, 22405 | timeUnit (9745); values HOURS, DAYS, YEARS (9745, 9746), see F-007 | proposed |
| expiry | What happens to a request that sees no change within its expiration timeframe. | none | none (background job) | 6248, 10115, 19833 | expires, "closed due to inactivity", rejected, deleted (6248, 19833); see F-008 | open |
| comment | A note added to an onboarding request by an applicant user or a notary, to record communication during onboarding (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingComment` | `Comment {id, author, content}`; `AddCommentRequest`; POST `/onboardingRequests/{onboardingRequestId}/comments` | 4637, 4650, 4652, 4655, 4690, 5152, 6275, 6283, 6284 | OnboardingComment (CDM) (D-015) | proposed |
| document | A document uploaded by an applicant as part of an onboarding request, based on a document template (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingDocument` | `Document`; `UploadDocumentRequest`, `RequestAdditionalDocumentRequest`; `/onboardingRequests/{onboardingRequestId}/documents/{documentId}` | 4637, 4649, 4650, 4652, 4653, 5190, 5193, 6275, 13256 | OnboardingDocument (CDM); additional document (4649), mandatory or required document (4650, 6275) (D-015) | proposed |
| eIDAS document | A document of type EIDAS whose attributes are fetched from the eIDAS login. | `...OnboardingDocument.Type` = EIDAS | `Document.type` = EIDAS; `.../documents/{documentId}/eidasAttributes` | 20243, 20249, 20596, 21599 | eID identity document (20249), eIDAS data (20243, 21599) | proposed |
| submit | The applicant sends the request for review; the request leaves IN_PROGRESS. | none (transition) | POST `/onboardingRequests/{onboardingRequestId}/submit` | 6275, 7924, 10820, 10821, 6284 | "Submit the documents for review" (4650/AC5, F-082) | agreed |
| request revision | The notary sends a request in IN_REVIEW back to the applicant (IN_PROGRESS) to address deficiencies. | none (transition) | POST `/onboardingRequests/{onboardingRequestId}/requestRevision` | 6283/AC1-6, 13256, 19833 | "Request review" (13256 hint), "REQUEST A REVIEW" (BP03A dynamic view step 3), deficiencies (BP03A.03) | proposed |

### Templates and rules

| Term | Definition (from the specs) | CDM class id | API schema and field | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| onboarding procedure template | Defines, for a participant type, the document templates, identity attributes and validation rules required to complete onboarding, with its own expiration rules (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingTemplate` | `OnboardingTemplate`, `OnboardingTemplateResponse`, `UpdateOnboardingTemplateRequest`; path `/onboardingProcedureTemplates/{onboardingProcedureTemplateId}`; `CreateOnboardingRequest.onboardingProcedureTemplate`; `OnboardingRequest.onboardingTemplate` (`OnboardingTemplateData`) | 40 stories, e.g. 4746, 4747, 5114, 9745, 24286 | onboarding template (17 stories; CDM, schema, tag), onboarding procedure (12 stories; BP03A prerequisite) (D-002) | proposed |
| application instructions | Instructions for the applicant, set on the template and shown with the request. | `...OnboardingTemplate.ApplicationInstructions` | `OnboardingTemplate.applicationInstructions`, `OnboardingTemplateData.applicationInstructions` | 18234, 18235, 18329, 19809 | onboarding instructions (18329, 19809) | proposed |
| document template | Defines a type of document an onboarding template may require: whether it is mandatory, the document type and the MIME type (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingDocumentTemplate` | `DocumentTemplate`; `Document.documentTemplate` | 5190, 5691, 7923, 8410, 8500, 20516, 20517, 20519, 20532 | OnboardingDocumentTemplate (CDM) (D-015) | proposed |
| mandatory (document) | True if a matching document is required to submit the request (v1). | `...OnboardingDocumentTemplate.Necessity` (MANDATORY, OPTIONAL) | `DocumentTemplate.mandatory`, `Document.mandatory` (booleans) | 4650, 6275, 20637 | required document (6275), Necessity (CDM) | proposed |
| document type | How a document is provided: uploaded by the applicant or fetched from eIDAS. | `...OnboardingDocumentTemplate.OnboardingDocumentType`, `...OnboardingDocument.Type` | `DocumentType` (UPLOAD, EIDAS) | 20517/AC1, 20519, 20532 | User Upload, EIDAS_REMOTE_FETCH (20517/AC1), see F-058 | proposed |
| MIME type | The accepted file format of a document template; managed as a list by the template manager. | attribute only: `...OnboardingDocumentTemplate.MimeType`, `...OnboardingDocument.MimeType` | `MimeType {id, value, description}`; `/mimeTypes`, `/mimeTypes/{mimeTypeId}`, `/mimeTypes/supported` | 4649, 4650, 4747, 5115, 5190, 5193 | mime type, mimeType; value set in CDM, entity in API (D-008) | open |
| validation rule | The parameters to validate a document or a request: whether it is mandatory, whether approval is automatic or manual, and its validity period (CDM). | `CDM:onboarding-be-6b7b9d1:ValidationRule` | `OnboardingValidationRule`; `/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId}` | 5691, 6364, 7923, 8499, 8500, 10510, 10511, 18911, 24176, 24262, 24263 | OnboardingValidationRule (API), rule, child rule (8500) (D-009) | proposed |
| rule type | The kind of validation rule. | subclasses of `ValidationRule` | `OnboardingValidationRule.ruleType` -> `ValidationRuleType` | see value sets | (D-009) | proposed |
| presence check rule | A rule that checks whether a required document has been provided (CDM). | `CDM:onboarding-be-6b7b9d1:PresenceCheckRule` | `PresenceValidationRule`, `PresenceValidationRuleChild`; `ruleType` DOCUMENT_PRESENCE_CHECK | 10510, 10511, 8500 | PRESENCE CHECK (10511), PRESENCE (8500) | proposed |
| content check rule | A rule that validates a document's content against an external validation service (CDM). | `CDM:onboarding-be-6b7b9d1:ContentCheckRule` | `ContentValidationRule`, `ContentValidationRuleChild`; `ruleType` DOCUMENT_CONTENT_CHECK; `validationUri` | 6364, 7923, 8500 | CONTENT CHECK (7923), CONTENT (8500) | proposed |
| composite rule | A rule made of two or more validation rules, combined by a strategy (CDM). | `CDM:onboarding-be-6b7b9d1:CompositeRule` | `CompositeValidationRule`, `CompositeValidationRuleChild`; `ruleType` COMPOSITE; `rules`, `strategy` | 8499, 8500 | child rule (8500) | proposed |
| composite strategy | How the child rules of a composite rule combine: all must pass, or at least one. | `...CompositeRule.Strategy` | `CompositeRuleStrategy` | none (F-050) | none | agreed |
| eIDAS rule | A rule that checks an eIDAS attribute of a natural or legal person against a condition (CDM). | `CDM:onboarding-be-6b7b9d1:EidasRule` | `EidasValidationRule`, `EidasValidationRuleChild`; `ruleType` EIDAS | 20250, 20251, 20623 | ruleType EIDAS (20251) | proposed |
| eIDAS person type | Whether an eIDAS attribute belongs to a natural or a legal person. | `...EidasRule.EidasPersonType` | `EidasPersonType`; `eidasPersonType`, `EidasAttribute.personType` | 20250/AC4, 20251, 20636, 20637, 21602 | Applicable To (20250), personType (20251, 20637) | proposed |
| eIDAS attribute condition | The check an eIDAS rule applies to the attribute. | `...EidasRule.EidasAttributeCondition` | `EidasAttributeCondition` | 20250, 20251, 20623 | IS PRESENT (20250, 20623) | agreed |
| required (rule) | True if the rule is required for the request to pass to the next state (v1). | `...ValidationRule.Necessity` (MANDATORY, OPTIONAL) | `OnboardingValidationRule.required` | 10611/AC4-5, 8500 | Necessity (CDM), mandatory | proposed |
| auto approval | True if the rule concurs in the automatic approval of the request (v1). | `...ValidationRule.ApprovalMode` (AUTOMATIC, MANUAL) | `OnboardingValidationRule.forApproval` | 7923/AC6, 8500/AC3, 8500/AC12, 10511/AC6, 20250/AC4, 10611/AC2, 20251 | autoapprove (7923, 8500, 10511, 20250), forApproval (20251), ApprovalMode (CDM) | proposed |
| validity interval | The period during which a rule is valid. | `...ValidationRule.ValidityInterval` | `OnboardingValidationRule.validSince`, `validTo` | 8500/AC7-9, 20250/AC4, 20251 | validation interval (8500), Valid From (20250), validSince (20251) | proposed |
| enabled (rule) | Whether the rule is currently in use; a disabled rule is not linked to new requests (7924/AC4). | none | `OnboardingValidationRule.active` | 7923, 7924/AC4, 20250, 20251 | active (20251, API), enabled (7923, 20250), disabled (7924); "active" template (24286, F-063) | proposed |
| rule execution | The record of one validation rule run against a document, with its status (CDM). | `CDM:onboarding-be-6b7b9d1:OnboardingValidationRuleExecution` | `OnboardingValidationRuleExecution`; `Document.ruleExecutions` | 6362, 8226, 10611, 31514, 31515 | rule execution results (10611), rule evaluation | proposed |
| rule execution status | The outcome of a rule execution. | `...OnboardingValidationRuleExecution.Status` | `ValidationRuleExecutionStatus` | see value sets | ERROR, "ERROR (FAULT)", REJECTION (D-005, F-006) | open |
| remark | A finding produced by a rule execution: a code and a message (CDM). | `CDM:onboarding-be-6b7b9d1:Remark` | `Remark {code, message, ruleName}` | none | none | agreed |
| retry failed rules | The notary re-runs rule executions in FAULT for a request in IN_REVIEW. | none (transition) | POST `/onboardingRequests/{onboardingRequestId}/evaluateFaultRules` | 6362/AC1-2 | "retry the evaluation of the rules in ERROR state" (6362) | proposed |

### People, roles and organisations

| Term | Definition (from the specs) | CDM class id | API schema and field | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| applicant | BP: the organisation that applies ("assumed to be an organisation and not an individual person"). CDM, API and stories: the person who applies. | `CDM:onboarding-be-6b7b9d1:ApplicantUser` (person) | `OnboardingApplicant` (v1), `Applicant` (v2), `OnboardingRequest.applicant` | role APPLICANT in 46 stories | user responsible for onboarding (44), applicant dataspace participant user (11), applicant user (5) (D-003) | open |
| applicant account | The applicant's login account, created at registration and used to log in. | none in onboarding; `User` in Users and Roles CDM | `UserSessionData`, `UserOnboardingData`; `/user`, `/user/onboardingData`; DELETE `/user` | 22684, 22686, 22924, 23302, 24269, 31516 | temporary credentials (5123, 10115), login credentials (2815, 3910), Keycloak profile or account (22686/AC1, 22924) (D-004, D-018, D-023) | proposed |
| authentication provider | The provider the applicant used to log in. | `...ApplicantUser.AuthenticationProvider` | `UserSessionData.authProvider` -> `AuthProvider` | 20249, 23296 | Tier1 authentication provider (20249) (D-014) | proposed |
| governance authority | The organisation that runs the data space and reviews onboarding requests (BP03A actor). | none (organisation) | none | most stories; BP03A.01-.09 | Dataspace Governance Authority, DS Governance Authority, Dataspace Authority (261, 278, 6283), GA Representative (TCV view) | proposed |
| notary | The governance authority user who reviews requests: comments, rejects, requests a revision, approves and deletes (CDM). | `CDM:onboarding-be-6b7b9d1:Notary` (actor) | role NOTARY (descriptions of requestRevision, PATCH and DELETE request) | 60 stories | Tier2 authorization operator (29 stories), "Governance Authority user" (CDM OnboardingComment) (D-017) | proposed |
| onboarding template manager | The governance authority user who manages templates, document templates, rules and MIME types (role T2IAA_M). | none (D-017) | none | 32 stories, e.g. 4746, 5114, 5115, 7923 | T2IAA_M, Tier 2 authorization manager (30 stories) | proposed |
| participant type | The role an organisation applies for in the data space. | `...OnboardingRequest.ParticipantType`, `...OnboardingTemplate.ParticipantType` | `ParticipantType {id, label, value}`; GET `/participantTypes` | 35 stories, e.g. 273, 2815, 3910, 9745, 24286 | role (BP 3A.1 "with a certain role ... or a combination of these"), participantTypeId (9745) (D-007) | open |
| participant | An organisation that has completed onboarding, bound to its onboarding request (CDM; owned by the Identity Provider). | `CDM:onboarding-be-6b7b9d1:Participant` (external) | `OnboardingRequest.participantId` | 31019, 31514, 31516 | onboarded participant (31019) | agreed |
| participant credential | The credential issued to a participant once onboarding is approved (CDM; owned by the Identity Provider). | `CDM:onboarding-be-6b7b9d1:ParticipantCredential` (external) | `OnboardingRequest.credentialId`, `UpdateOnboardingRequest.credentialId` | 22405, 4637 | security credentials, identity credential (BP03A.08, dynamic view step 5), credentials, CSR (4637) (D-018) | proposed |
| identity attribute | A Tier 2 identity attribute, declared on a request, required by a template or held by a participant (CDM; owned by the Security Attributes Provider). | `CDM:onboarding-be-6b7b9d1:IdentityAttribute` (external) | `IdentityAttribute {code}`; `/onboardingRequests/{onboardingRequestId}/identityAttributes`, `/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/identityAttributes` | 1148, 1152, 7928, 7929, 8227, 8228; BP03A.05 | Security Identity Attributes (7928, 8227) | proposed |
| eIDAS attribute | An attribute that an eIDAS login provides about a natural or legal person (catalogue). | none (only `...EidasRule.EidasAttribute`) | `EidasAttribute`, `EidasAttributeWithValue`; GET `/eidasAttributes` | 20243/AC4, 20249, 20250, 20251, 21599/AC1, 22924 | eIDASAttribute, "eIDAS identity attributes" (20243/AC4, 21599/AC1) (D-008) | open |

### Other

| Term | Definition (from the specs) | CDM class id | API schema and field | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| business log | Log entries for business operations such as request created, status change, request deleted, account deleted. | none | none | 31516, 32181 | event log, event of type STATUS CHANGED (6620) | proposed |
| monetisation model | The configured model the applicant agrees to, with its Dunning policy (BP03A.02). | none | none | none | none; BP03A.02, 3A.5, 3A.6 only, in scope but with no API or CDM | open |

### Counts

| Status | Terms |
|---|---|
| agreed | 6 |
| proposed | 38 |
| open | 9 |
| total | 53 |

## Value sets

Per entity, each state and its name in every source. "none" means the source has no name for it. UI means the labels in UI stories.

### Onboarding request status

| State | CDM `OnboardingRequest.Status` | API `OnboardingStatusValue` | API `OnboardingStatus.label` | ACs | UI | Notes |
|---|---|---|---|---|---|---|
| in progress | IN_PROGRESS | IN_PROGRESS | "In Progress" (example only) | "IN PROGRESS" (6270, 6283, 7924/AC1-3, 10611/AC5, 10820/AC1-4) | "in progress" (263, 274/AC2, 276/AC2, 4637/AC1) | Also "new" (5504/AC1, 5505/AC1) and "pending" (4637, 24269) for what may be this state: F-004, F-064 |
| evaluating | EVALUATING | EVALUATING | none | EVALUATING (6362/AC1, 7924/AC1-2, 10820/AC1-2, 12206/AC2) | none (F-033) | |
| in review | IN_REVIEW | IN_REVIEW | none | "IN REVIEW" (6283/AC1, 8228/AC6, 10611/AC1, AC3, AC4, 12206/AC2) | none (F-033) | |
| approved | APPROVED | APPROVED | none | APPROVED (10611/AC2, 31514, 31515) | "approved" (4637/AC1), "accepted" (274/AC2, 276/AC2) | |
| rejected | REJECTED | REJECTED | none | REJECTED (4697, 5505, 31514) | "rejected" (274/AC2, 276/AC2, 4637/AC1) | Expired requests: rejected or deleted (F-008) |

### Rule execution status

| State | CDM `OnboardingValidationRuleExecution.Status` | API `ValidationRuleExecutionStatus` | ACs | UI | Notes |
|---|---|---|---|---|---|
| not executed | NOT_EXECUTED | NOT_EXECUTED | none | none | Not used by any criterion |
| in progress | IN_PROGRESS | IN_PROGRESS | "IN PROGRESS" (8226) | none | Same word as a request status (D-005) |
| success | SUCCESS | SUCCESS | SUCCESS (8226, 10820/AC3, 20623) | none | |
| rejected | REJECTED | REJECTED | REJECTED (20623), REJECTION (10611/AC4-5) | none | Same word as a request status (D-005) |
| fault | FAULT | FAULT | FAULT, ERROR, "ERROR (FAULT)" (6362/AC1-2, 8226, 10611/AC3, 10820/AC2, 12206/AC2) | none | ERROR is not a value; F-006 |

### Participant type

| Value | CDM | API | ACs and UI | Notes |
|---|---|---|---|---|
| consumer | CONSUMER | `ParticipantType.value` (string, no enum) | "Consumer" (2815, 3910, 18603) | D-007 |
| data provider | DATA_PROVIDER | same | "Data Provider" | |
| infrastructure provider | INFRASTRUCTURE_PROVIDER | same | "Infrastructure Provider" | |
| application provider | APPLICATION_PROVIDER | same | "Application Provider" | |
| combination | none | none | none | BP 3A.1 "or a combination of these" |

### Expiration time unit

| Value | CDM | API `ExpirationTimeframeTimeUnit` | ACs |
|---|---|---|---|
| hour | HOUR | HOUR | HOURS (9745, 9746), HOUR (22405) |
| day | DAY | DAY | DAYS (9745, 9746), DAY (22405); days only (6248), see F-007 |
| year | YEAR | YEAR | YEARS (9745, 9746), YEAR (22405) |

### Document type

| Value | CDM `OnboardingDocumentType`, `OnboardingDocument.Type` | API `DocumentType` | ACs | UI |
|---|---|---|---|---|
| upload | UPLOAD | UPLOAD | UPLOAD (20532) | "User Upload" (20517/AC1) |
| eIDAS | EIDAS | EIDAS | EIDAS (20519, 20532) | EIDAS_REMOTE_FETCH (20517/AC1), F-058 |

### Validation rule type

| Value | CDM class | API `ValidationRuleType` | API schema | ACs |
|---|---|---|---|---|
| presence check | PresenceCheckRule | DOCUMENT_PRESENCE_CHECK | PresenceValidationRule | DOCUMENT_PRESENCE_CHECK (10510), PRESENCE CHECK (10511), PRESENCE (8500) |
| content check | ContentCheckRule | DOCUMENT_CONTENT_CHECK | ContentValidationRule | DOCUMENT_CONTENT_CHECK (6364), CONTENT CHECK (7923), CONTENT (8500) |
| composite | CompositeRule | COMPOSITE | CompositeValidationRule | COMPOSITE (8499, 8500) |
| eIDAS | EidasRule | EIDAS | EidasValidationRule | EIDAS (20251), "eIDAS rule" (20250) |

### Rule and document flags

| Concept | CDM value set | API | ACs |
|---|---|---|---|
| required rule | Necessity: MANDATORY, OPTIONAL | `required` (boolean) | required (10611/AC4-5) |
| mandatory document | Necessity: MANDATORY, OPTIONAL | `mandatory` (boolean) | mandatory (4650, 6275) |
| auto approval | ApprovalMode: AUTOMATIC, MANUAL | `forApproval` (boolean) | autoapprove, auto approval, forApproval |
| enabled rule | none | `active` (boolean) | enabled, active, disabled |

### Composite strategy, eIDAS person type, eIDAS condition

| Value set | CDM | API | ACs |
|---|---|---|---|
| composite strategy | ALL, AT_LEAST_ONE | ALL, AT_LEAST_ONE | none (F-050) |
| eIDAS person type | NATURAL_PERSON, LEGAL_PERSON | NATURAL_PERSON, LEGAL_PERSON | NATURAL_PERSON (20251, 20637); "Natural Person", "Legal Person" (20250, 20636, 21602) |
| eIDAS attribute condition | IS_PRESENT, CONTAINS | IS_PRESENT, CONTAINS | IS_PRESENT (20251), "IS PRESENT" (20250, 20623), CONTAINS (20250, 20251, 20623) |
| eIDAS attribute category | none | MANDATORY_MDS, OPTIONAL_MDS, COMMON, SECTOR_SPECIFIC | MANDATORY, OPTIONAL (20637) |

### Authentication provider

| Value | CDM `ApplicantUser.AuthenticationProvider` | API `AuthProvider` | ACs |
|---|---|---|---|
| Simpl authentication | SIMPL_AUTH | SIMPL_AUTH | SIMPL_AUTH (23296) |
| eIDAS | EIDAS | EIDAS | EIDAS (20249) |
| OID4VP | none (handled as SIMPL_AUTH, CDM assumption) | OID4VP | none (D-014) |
