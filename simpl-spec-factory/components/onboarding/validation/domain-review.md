# Domain review: onboarding (step 23b)

Review of the domain language of Onboarding: one name per concept across the stories, BP03A, the API `onboarding-be` (commit 6b7b9d1) and the CDM [`cdm/onboarding-be-6b7b9d1.md`](../../../cdm/onboarding-be-6b7b9d1.md). Findings: [`domain-findings.json`](./domain-findings.json). Glossary draft: [`glossary.md`](./glossary.md). Step 20b findings are referred to by F-id and not repeated.

The specs are in good shape on the main lines: the CDM exists next to the API, CDM and API enums agree for five of the seven value sets, external concepts are marked and agree with their owners, and every write goes through its aggregate root. The open points are mostly about names that drifted as the registration flow moved to the identity provider.

## Choices made where the brief left room

- **CDM copy.** `sources.yaml` maps the API to `onboarding-be-6b7b9d1.md` (the copy at the API commit). CDM ids are written `CDM:onboarding-be-6b7b9d1:<Class>.<Attribute>`. Its classes and attributes are the same as the register copy `onboarding-be` in `cdm/inventory.json`; only multiplicities differ (D-021).
- **Context CDMs.** `sources.yaml` has no `context:` key. External classes were compared with their owners through `cdm/inventory.json` (an allowed input). No other CDM file was opened.
- **Manual matching.** 23a matched nothing because its snapshot lacks the mapped CDM. The schema-to-class matching below was done by hand.
- **One rule per finding.** Each finding has one primary rule in `rule`; related rules are named in the text. Totals count the primary rule.
- **No repeats.** Status-value conflicts that 20b already holds (F-004, F-006, F-007, F-008, F-033, F-058) are shown in the glossary value sets and referenced, not raised again.
- **Not assessed.** The LDM and PDM rules (DATA-02, DATA-03, DATA-17 to DATA-25) and the change-process rules DATA-27 and DATA-28 need inputs this step does not have (models, merge history). They belong to steps 50 and 70.
- **Proposed terms.** Where stories and the process disagree with the CDM and the API, the glossary proposes the stories' term, as the brief orders, even where the CDM and the API agree with each other (for example "onboarding procedure template").

## Summary

23 findings: **2 blockers, 11 major, 10 minor**.

| Rule | Blocker | Major | Minor | Total |
|---|---|---|---|---|
| DDD-01 | | 1 | 2 | 3 |
| DDD-02 | | 3 | 1 | 4 |
| DDD-04 | | 1 | 1 | 2 |
| DDD-06 | | 1 | 1 | 2 |
| DDD-07 | | | 1 | 1 |
| DDD-08 | | 1 | | 1 |
| DDD-09 | 2 | | | 2 |
| DDD-10 | | 1 | | 1 |
| DDD-12 | | 1 | | 1 |
| DDD-14 | | | 1 | 1 |
| DDD-15 | | | 1 | 1 |
| MSV-01 | | 1 | | 1 |
| MSV-03 | | 1 | | 1 |
| DATA-01 | | | 1 | 1 |
| DATA-16 | | | 1 | 1 |
| **Total** | **2** | **11** | **10** | **23** |

### The 5 findings with most impact

1. **D-001 (blocker, DDD-09).** `OnboardingRequest` is defined twice with different applicants: v1 has username and password, v2 has neither. Test and code will build different objects under one name.
2. **D-002 (blocker, DDD-09).** The template of a request has three names (`onboardingProcedureTemplateId`, `onboardingProcedureTemplate`, `onboardingTemplate`) and two shapes on the create path, and stories use three terms.
3. **D-005 (major, DDD-02).** "Rejected" names a final decision, a rule outcome and a temporary return to IN_PROGRESS; IN_PROGRESS names both a request state and a rule state.
4. **D-009 (major, DDD-08).** Validation rules have different class names, attributes and value shapes in the CDM (Necessity, ApprovalMode, ValidityInterval), the API (required, forApproval, active, validSince, validTo) and the stories (autoapprove, enabled, Valid From).
5. **D-003 (major, DDD-02).** "Applicant" is an organisation in the business process and a person in the CDM, the API and the stories.

## Blockers and their questions

| Id | Finding | Question |
|---|---|---|
| D-001 | Two definitions of `OnboardingRequest`: v1 `applicant` is `OnboardingApplicant {username, firstName, lastName, email, password}`, v2 is `Applicant {firstName, lastName, email}`. Both are returned as `OnboardingRequestResponse`. | Which applicant shape does an onboarding request expose, and by which name is the applicant identified in the API? |
| D-002 | Create sends `onboardingProcedureTemplate` (a full `OnboardingTemplate`), the response returns `onboardingTemplate` (`OnboardingTemplateData`, only `applicationInstructions`), paths use `onboardingProcedureTemplateId`. Neither the template nor `participantType` is required on create. | What is the one name of the template concept, and on create does the client identify it by participant type, by template id, or by a full template object? |

## Rule by rule

| Rule | Verdict | Evidence | Findings |
|---|---|---|---|
| DDD-01 one term per concept | partly met | 53 concepts; 38 need a choice among synonyms (glossary). Examples: onboarding procedure template / onboarding template / onboarding procedure; organisation / organization / company name; NOTARY / Tier2 authorization operator. | D-002, D-011, D-016, D-017 |
| DDD-02 no term with two meanings | not met | "Applicant" (organisation in BP03A Assumptions, person in CDM ApplicantUser); REJECTED and IN_PROGRESS in two value sets; "requester email"; "credentials". | D-003, D-005, D-010, D-018 |
| DDD-03 glossary per component | not met before this step | No glossary in the input set. Drafted in `glossary.md`: 53 terms, every CDM class and exposed business schema listed. | none |
| DDD-04 same values everywhere | partly met | CDM and API agree for request status, rule execution status, time unit, document type, composite strategy, eIDAS person type and condition. They differ for participant type (no API enum) and authentication provider (OID4VP). ACs differ in several sets (F-004, F-006, F-007, F-033, F-058). | D-007, D-014 |
| DDD-05 UI label mapping written | not met | The only mapping is data: `OnboardingStatus.label`, changeable by PATCH `/onboardingStatus/{onboardingStatusId}`; example label "In Progress" only. UI stories use "accepted" (274/AC2). | D-006 (see F-033) |
| DDD-06 business objects map to CDM by name | partly met | Same name: OnboardingRequest, OnboardingTemplate, OnboardingValidationRuleExecution, Remark, IdentityAttribute. Different name: Document, DocumentTemplate, Comment, OnboardingApplicant and Applicant, OnboardingValidationRule and its four subtypes. No class: MimeType, EidasAttribute (and OnboardingStatus, ParticipantType, see DDD-10). | D-008, D-015 |
| DDD-07 wrappers add no concepts | partly met | Recognisable wrappers: `Create*`, `Update*`, `*Response`, `*PageResponse`, `*ListResponse`, `*AllOf*`, `Problem`, `PageMetadata`, `Reject`, `SearchFilterParameter`. Unclear: unused `CreateRequest`, `OnboardingTemplateData`, two user projections. | D-019 |
| DDD-08 attributes map by name | partly met | Request: `organization` vs OrganisationName, `contactEmail` vs OrganisationContactEmail. Rules: see D-009. Technical fields (`filesize`, `hasContent`, `content`, timestamps) have no CDM attribute, which is fine for DATA-05 except the business dates (D-011). | D-009 |
| DDD-09 one name per identity | not met | `onboardingRequestId`, `documentId`, `validationRuleId`, `mimeTypeId` are consistent. Template: three names. Applicant: `username` in v1 only. | D-001, D-002 |
| DDD-10 value objects have no id | not met | `OnboardingStatus {id (uuid), label, value}` and `ParticipantType {id (uuid), label, value}` are value sets in the CDM. `Remark` correctly has no id. | D-006, D-007 |
| DDD-11 changes through the aggregate root | met | Documents, comments, identity attributes and rule retries go through `/onboardingRequests/{onboardingRequestId}/...`; rules and template identity attributes through `/onboardingProcedureTemplates/{onboardingProcedureTemplateId}/...`; document templates only through PUT of the template. Only exception: PATCH `/onboardingStatus/{id}` (D-006). | none |
| DDD-12 lifecycle defined once | not met | CDM lists states but no transitions; transitions are spread over stories and an external Confluence diagram. See the entity table. | D-012 (see F-005) |
| DDD-13 external concepts marked, not redefined | partly met | Participant, ParticipantCredential, IdentityAttribute are `<<external context>>` and match their owners. ApplicantUser is owned here while Users and Roles owns User with the same attributes; IdentityAttribute repeats three owner attributes. | D-004, D-020 |
| DDD-14 own language, translation in one place | partly met | The API speaks onboarding terms. eIDAS terms (`uri`, `friendlyName`) enter only through `EidasAttribute` and the fetch operation, which is one place. Stories use the identity product's name for the applicant account; the API deletes the account. | D-023 |
| DDD-15 context map | partly met | CDM table "Referenced concepts, by owning CDM" agrees with the owners, but lacks Users and Roles, the external validation service and eIDAS. | D-020 |
| MACH-02 only published APIs or events | met | Dynamic views: onboarding calls Users and Roles, the Security Attributes Provider and the Identity Provider through their APIs behind the Tier 1 gateway. No story reads another component's store. | none |
| MSV-01 one owner per concept | partly met | Participant and ParticipantCredential: Identity Provider. IdentityAttribute: Security Attributes Provider. Applicant account: three owners. | D-004 |
| MSV-02 own data store | met | No shared store or schema in the specs. | none |
| MSV-03 state changes as events | not met | Approval calls the Identity Provider and the Security Attributes Provider synchronously; notification integration "not yet included"; no event for any status change. | D-013 |
| API-01 CDM delivered with each API | met | The CDM sits in the onboarding-be repository at the API commit and links `onboarding-v1.yaml` and `onboarding-tier1-v2.yaml`. `applicationinfo-v1.yaml` is technical (version info). | none |
| DATA-01 CDM exists | partly met | Exists; register status "In review", approved "No". | D-021 |
| DATA-02, DATA-03 LDM, PDM | not assessed | Not in the input set. | none |
| DATA-04 business focus | met | Classes and attributes are business terms. | none |
| DATA-05 no technical detail | met | No ids, keys or audit fields in the CDM. | none |
| DATA-06 associations, not attributes | met | Participant and credential are associations, not `participantId` attributes. | none |
| DATA-07 status values listed | met | Every status and type attribute lists its values. | none |
| DATA-08 verb labels | met | "includes", "template for", "validated by", "produces", "reviews and manages", and so on. | none |
| DATA-09 UML classes with noun names | met | All classes are nouns; Notary is an `<<actor>>`. | none |
| DATA-10 business types | met | No physical types. | none |
| DATA-11 business concepts, not flags | met in the CDM | Necessity and ApprovalMode instead of booleans. The API uses booleans (D-009). | none |
| DATA-12 dates named after business events | partly met | ExpirationTimeframe is a business period, but the request date and last status change date the UI shows are missing. | D-011 |
| DATA-13 multiplicities | met | Every association has both ends. | none |
| DATA-14 no API mechanics | met | OnboardingRequest is a business entity (see the rule note). | none |
| DATA-15 no technical and business mix | met | | none |
| DATA-16 no duplicates | partly met | ParticipantType, ExpirationTimeframe and unit on template and request; MimeType and type on document template and document; copy or derived not stated. | D-022 |
| DATA-17 to DATA-25 LDM and PDM | not assessed | Not in the input set. | none |
| DATA-26 every domain change updates the CDM | partly met | The API has concepts the CDM lacks: MIME type management, eIDAS attribute catalogue, status labels, OID4VP, rule `active` and `used`. | D-008, D-009, D-014 |
| DATA-27, DATA-28 | not assessed | Change history and documentation updates are not in the input set. | none |
| DATA-29 CDM and API versioned together | met | Same repository, same commit 6b7b9d1. A second copy on another branch is in the register (D-021). | none |

## Entities

| Business object | CDM class | Owned or external; right? | Identity and its names | States | Operations and ACs that change state |
|---|---|---|---|---|---|
| Onboarding request | OnboardingRequest | owned; right | `id` (uuid); path `onboardingRequestId`; `{id}` in ACs | IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED | create -> IN_PROGRESS (v2 POST `/onboardingRequests`; dynamic view step 1). submit: IN_PROGRESS -> EVALUATING (7924/AC1) or IN_REVIEW (10820/AC3). Rule evaluation (job): EVALUATING -> IN_REVIEW (10611/AC1, AC3, AC4), APPROVED (10611/AC2), IN_PROGRESS (10611/AC5). requestRevision: IN_REVIEW -> IN_PROGRESS (6283). approve -> APPROVED, reject -> REJECTED (5504, 5505; source states open, F-004). evaluateFaultRules: IN_REVIEW -> EVALUATING (6362/AC1). Stuck job: EVALUATING -> IN_REVIEW (12206/AC2). Expiry job: -> REJECTED or deleted (6248, F-008). DELETE by status (31514, 31515). |
| Onboarding procedure template | OnboardingTemplate | owned; right | `id`; path `onboardingProcedureTemplateId`; fields `onboardingProcedureTemplate`, `onboardingTemplate` (D-002); older lookup by participant type (8410, 9745) | none in CDM; "active" in 24286 (F-063) | POST, PUT, DELETE `/onboardingProcedureTemplates...` (5114, 5691, 9745, 24286) |
| Document template | OnboardingDocumentTemplate | owned; right | `id`; no own path | none | changed only through PUT of the template (8410, 20532) |
| Document | OnboardingDocument | owned; right | `id`; path `documentId` | no status; `hasContent` (uploaded or not) | POST and PATCH `.../documents` (4649, 5190, 5193), DELETE `.../documents/{documentId}` (no AC), POST `.../eidasAttributes` (20249) |
| Comment | OnboardingComment | owned; right | `id` | none | POST `.../comments` (5152, 4655, 4690) |
| Validation rule (4 kinds) | ValidationRule and subclasses | owned; right | `id`; path `validationRuleId` | enabled (`active`), validity interval, `used` (read only) | POST, PUT, DELETE `.../validationRules` and bulk PUT (6364, 8499, 8500, 10510, 10511, 24176, 24263) |
| Rule execution | OnboardingValidationRuleExecution | owned; right | `id` (read only); no path | NOT_EXECUTED, IN_PROGRESS, SUCCESS, REJECTED, FAULT | started by submit (7924); results by the evaluator (10611, 20623); stuck job marks ERROR (12206/AC2, not a value); evaluateFaultRules retries FAULT (6362) |
| Remark | Remark | owned; right | none (value object, correct) | none | produced by rule execution |
| Applicant | ApplicantUser | owned here; questionable: Users and Roles owns User with the same attributes (D-004) | `username` (v1, UserSessionData, UserOnboardingData); none in v2 and CDM | account marked for deletion (DELETE `/user`); User.Status ENABLED, DISABLED in Users and Roles | DELETE `/user` (31516, F-068) |
| MIME type | none (attribute) | should be a class (D-008) | `id`; path `mimeTypeId` | none | POST, PUT, DELETE `/mimeTypes...` (5115) |
| eIDAS attribute | none (attribute of EidasRule) | should be a class, reference data (D-008) | `id`, `uri` | none | read only (GET `/eidasAttributes`) |
| Status (as object) | value set | API makes it an entity (D-006) | `id` (uuid); path `onboardingStatusId` | label | PATCH `/onboardingStatus/{onboardingStatusId}` (no AC) |
| Participant type (as object) | value set | API makes it an entity (D-007) | `id` (uuid) | none | read only (GET `/participantTypes`) |
| Identity attribute | IdentityAttribute | external (Security Attributes Provider); right | `code` | selected; enabled or disabled in the owner (1148, 8228) | PUT `.../identityAttributes` on request (7929) and template (7928) |
| Participant | Participant | external (Identity Provider); right | `participantId` (read only) | none here | created on approve through the Identity Provider (TCV view; F-070) |
| Participant credential | ParticipantCredential | external (Identity Provider); right | `credentialId` | none here (owner: VALID, SUSPENDED, REVOKED) | PATCH `/onboardingRequests/{onboardingRequestId}` by the applicant (22405) |

## Boundaries

| Concept | Owner | How onboarding uses it | Same in owner's CDM? |
|---|---|---|---|
| Participant | Identity Provider | `participantId`; created on approval through the Identity Provider | Yes. Owner has Organization and ContactEmail; onboarding's OrganisationName and OrganisationContactEmail feed them under other names (D-016). |
| Participant credential | Identity Provider | `credentialId` on the request | Yes |
| Identity attribute | Security Attributes Provider | by `code`; assigned on approval | Yes, onboarding repeats a subset (Code, Name, Description) (D-020) |
| Applicant account | Users and Roles (User), identity product per stories | onboarding CDM owns ApplicantUser; API takes username and password (v1) and deletes the account | No: three owners (D-004) |
| Keypair, CSR | Authentication Provider in the participant agent | not in the onboarding API; CSR upload goes from the onboarding UI to the Identity Provider (TCV view) | not modelled here |
| Credential issuance | Identity Provider (with EJBCA) | not in the onboarding API (F-035) | not modelled here |
| Monetisation model, Dunning policy | BP14 and a monetisation component | BP03A.02, 3A.5, 3A.6 only; no API, no CDM | open (glossary) |
| Notifications | notification service | e-mails in 19832, 19833; "not yet included" in the dynamic view | D-013 |
| External validation service | outside Simpl-Open | `validationUri` of a content check rule | not in the reference table (D-020) |
| eIDAS | eIDAS node via the authentication provider | `EidasAttribute`, fetch on an eIDAS document | translation in one place (DDD-14) |

The onboarding API does not use the terms of the signer, wallet, issuer, connector or catalogue. The only overlap is the name `Document`, which the signer's CDM owns; the onboarding CDM avoids it with the `Onboarding` prefix (D-015). The Identity Provider's CDM lists ApplicantUser as external, which agrees with the onboarding CDM's "CDMs that reference this one".

## 23a triage

7 hits: **2 real, 5 harmless**.

| Hit | Rule | Verdict | Reason |
|---|---|---|---|
| `onboarding-be`: no CDM for this API in the snapshot | DDD-06 | harmless | The mapped CDM exists (`cdm/onboarding-be-6b7b9d1.md`, named in `sources.yaml`); the 23a snapshot `cdm/inventory.json` predates it. Same classes as the register copy. Matching done by hand above; see D-021 for the engine. |
| "Operation not permitted" (6 clauses) | DDD-04 | harmless | An error message in 6275/AC3-6, 7924/AC3, 10820/AC4, not a status. Its wording is in F-027. |
| "Operation Not Permitted" (1 clause) | DDD-04 | harmless | Same message, other case (10821/AC2); F-027. |
| "Request Revision" (4 clauses) | DDD-04 | harmless | A button label (6283/AC1-3, AC5) for the action `requestRevision`, not a status. Glossary term "request revision". |
| "No rules have been created" (2 clauses) | DDD-04 | harmless | A condition in 7923/AC1 and 10511/AC1, not a status. |
| "Requester Email" (2 clauses) | DDD-04 | real | Not a status, but a term with two possible meanings (applicant email or contact email): D-010 under DDD-02. |
| "Request Date" (2 clauses) | DDD-04 | real | Not a status, but a term with no named field in the API or CDM: D-011 under DDD-01. |
