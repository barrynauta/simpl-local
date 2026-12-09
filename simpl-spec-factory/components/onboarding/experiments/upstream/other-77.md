# The 77 "other: behaviour differs" scenarios of the gateway run, classified

Upstream under test: onboarding-be image 3.0.4 behind the Tier 1 gateway. Code read at tag v3.0.4 (extracted copy), v3.2.2 (repo HEAD, 3 commits past) checked where it matters. Note: the repo checkout is v3.2.2+, the stack runs 3.0.4; features added in 3.1 and 3.2 (business log, contactEmail, applicant and notary delete) are absent from the image.

Classes: 1 upstream bug, 2 build decision differs, 3 dropped decision, 4 test or environment problem, 5 unclear.

## Counts per class

| Class | Scenarios | Root causes |
|---|---:|---:|
| 1 upstream bug | 11 | 7 |
| 2 build decision differs | 41 | 20 |
| 3 dropped decision | 5 | 5 |
| 4 test or environment | 19 | 7 |
| 5 unclear | 1 | 1 |
| total | 77 | 40 |

## Root causes

| id | root cause | class | scenarios | evidence (spec id, code path) |
|---|---|---|---:|---|
| R01 | GET /info/version: build has no artifact and group (only name, time, version) | 1 | 1 | OpenAPI applicationinfo-v1.yaml ApplicationVersionBuild required artifact, group, name, time, version; live GET :51101/v1/info/version returns build {name,time,version}; ApplicationInfoController.version() delegates to common-lib ApplicationInfoService (same in v3.2.2). Minor. |
| R02 | CORS: gateway answers Access-Control-Allow-Origin: * for a foreign Origin (backend direct has none; passed in the direct run) | 4 | 1 | Live: curl with Origin header on :51100 returns ACAO *, not on :51101; header comes from the Tier 1 gateway, not onboarding-be. D26 CORS default none is about the component. |
| R03 | Business log: 3.0.4 has no business logging at all (SIMPL-32181 and 32182 landed in 3.2.0); expected status-change and create events never appear on stdout | 4 | 5 | git: commit 6022a565 [SIMPL-32181] is not an ancestor of v3.0.4; v3.0.4 tree has no BusinessLogger or common-logging; docker logs have no businessOperation line. In v3.2.2 BusinessLogger exists but names are upper case (ONBOARDING_REQUEST_CREATED, ONBOARDING_REQUEST_STATUS_CHANGE per story SIMPL-32181 AC1-AC2), keys snake_case (onboarding_request_id, actor): D29 lower-case names would still differ. |
| R04 | Business log: D29 events beyond the story (access_denied on 401 and 403, template_changed, validation_rule_changed, mime_type_changed, identity_attributes_changed) | 2 | 6 | D29 (provisional) lists them; SIMPL-32181 asks only for create, status change (and delete / account deleted in v3.2.2 BusinessLogger.java). No story asks for the other six; neither 3.0.4 nor v3.2.2 writes them. |
| R05 | JSON log lines carry key "logger", not "logger_name" | 2 | 1 | D56 (provisional) fixes logger_name (Logstash encoder default). Live log lines: {"timestamp","level","message","http","thread","logger"}. No story names the key. |
| R06 | Body above 15 MiB: 400, not 413 | 3 | 1 | Q3 (dropped 8 Dec 2026) gave the 15 MiB body limit; D5 step 3 still lists 413 by reference to Q3. Upstream answered 400 validationError (blank value/description) for the 16 MiB body. |
| R07 | GET /user/onboardingData is served (200); the build decided not to build it | 2 | 1 | D26 / D36 "not built (deprecated by SIMPL-24271)"; SIMPL-24271 deprecates only the UI call, published OpenAPI getUserOnboardingData exists, upstream OnboardingUserController serves it. |
| R08 | Trace id passed to the Identity Provider: nothing to read, the IdP stub journal does not exist in the upstream stack | 4 | 1 | Step "the participant creation call for R1 carried the trace id" errors with no message; gateway.env: STUBS_URL=http://localhost:1 (no WireMock). The 200 on approve passed before it. |
| R09 | POST /onboardingRequests/{id}/documents with an unknown mimeType id: 409 with a raw SQL foreign-key message | 1 | 1 | SIMPL-5190/AC8: unresolvable reference answers 404 (and D11 / OpenAPI 404, D36 reads 400); upstream answers neither: OnboardingRequestControllerV1.requestAdditionalDocument (3.0.4 lines ~355-370) has no MimeTypeNotFound case, the insert fails on fk_document_mime_type_id and the common handler maps it to 409 and leaks the SQL. Same in v3.2.2. |
| R10 | Comment author is the display name ("Applicant1 Test"), not the username | 2 | 2 | D77 (provisional) chose preferred_username; SIMPL-5152/AC6 says "username of the user" but the OpenAPI example author is "Aliza Clay" (D77 basis). Upstream AddCommentGuardHandler.createComment (line ~73) sets "%s %s" first and last name. |
| R11 | Applicant touching another applicant's request: 403, build decided 404 (comment, document upload) | 2 | 2 | D6 (confirmed) replaces the 403 of SIMPL-5152/AC7 and SIMPL-5193/AC10 by 404; upstream follows the stories (403 "User ... is not allowed to edit onboarding request"). |
| R12 | Comment with NUL (\u0000): 409 with raw SQL error instead of 400 | 3 | 1 | D25 amended 8 Dec 2026 (journal O43): "the 400 for control characters is dropped (upstream refuses nothing)". The test still encodes the old 400. Side note: \u0000 makes the insert fail (invalid byte sequence) and surfaces as 409 with SQL text, an upstream robustness defect with no spec behind it. |
| R13 | Tier 1 authentication provider failure and invalid-document cases: no stub for the provider | 4 | 2 | Steps "the Tier 1 authentication provider answers ... for eidas1" error without message; no WireMock in the upstream stack (gateway.env STUBS_URL=http://localhost:1). |
| R14 | eIDAS rules created by eidasAttribute.id: upstream binds eidasAttribute.uri (400 "validationRule.attributeUri must not be null"), and its response carries the uri only | 2 | 4 | D5 / D24 (provisional): unknown eIDAS attribute id answers 400, rule refers to the attribute by id. Upstream ValidationRuleMapperV1 maps eidasAttribute.uri to attributeUri (lines 149, 167, 272, 290); ValidationRuleModel.EidasValidationRule.attributeUri is @NotNull. OpenAPI EidasAttribute has id and uri both optional. Three of the four scenarios only fail in set-up and would probably run if the adapter also sent the uri; the create scenario also asserts eidasAttribute.id in the answer, which upstream does not return. |
| R15 | eIDAS-off scenarios: no second backend with ONBOARDING_EIDAS_ENABLED=false in the upstream stack (the stack runs eIDAS on) | 4 | 8 | Steps error without message (second backend unreachable); upstream/onboarding-eidas-on.yml; suite README "eIDAS-off variants" not provisioned. "Updating an eIDAS rule" additionally hits R14 in its set-up. |
| R16 | Upload of PNG bytes to a text/plain slot: upstream validates content against the slot type for every type (400) | 2 | 1 | D11 (confirmed): only pdf, png, jpeg get a signature check, "for other types only the size is checked". SIMPL-5193 AC (content not matching the mimeType answers 400) and upstream TikaDocumentValidator / TextPlainValidator (3.0.4 validation/validators/) check every type; TextPlainValidator rejects content that matches another supported type. |
| R17 | Concurrent uploads: all four answered 400 (the PDF content sent to a text/plain slot is refused, R16); the concurrency rule itself is dropped | 3 | 1 | D61 (dropped 8 Dec 2026) is the whole point of the scenario. Failure is [400,400,400,400], caused by the same content check as R16 (Notes slot is text/plain, content is {PDF64}), not by a concurrent-write conflict. |
| R18 | Applicant deletes a document's content in IN_REVIEW: 204, build decided 409 | 2 | 1 | D10 (confirmed, basis SIMPL-6275/AC4 which covers add documents and comments only). Upstream OnboardingRequestServiceImpl.deleteDocument (3.0.4 lines 382-419) checks owner and document only, no status; v3.2.2 added SIMPL-34674 (blocks APPROVED and REJECTED), IN_REVIEW is still allowed. |
| R19 | POST /tier1/v2/onboardingRequests: upstream picks the template from participantType.id / onboardingProcedureTemplate.id in the body; the build ignores both and uses participantType.value | 2 | 2 | D14 (provisional) "contract open". OnboardingRequestControllerTier1V2.getOnboardingTemplate (3.0.4): templateId first, else participantType.id, else 400 "Either onboarding procedure template id or participant type id must be provided"; participantType.value is never read. Same family as the existing class "create body, upstream needs an id". |
| R20 | Approve with no identity attributes: upstream approves (200) | 2 | 1 | D17 (provisional) reads SIMPL-8228/AC6 as "no approval without attributes". The story AC6 says the UI shows a warning that the participant will be onboarded without identity attributes, i.e. approval is allowed. AbstractApproveHandler.getIdentityAttributes (3.0.4) has no empty check. D1 puts newest story first: the decision contradicts its own basis. |
| R21 | GET /onboardingRequests/{id}/identityAttributes returns [] for a request created from a template with 2 attributes | 5 | 1 | SIMPL-7929/AC1 says an uncustomised request returns the template attributes. Upstream OnboardingRequestServiceImpl.getIdentityAttributes (3.0.4 lines 608-622) reads only the request own table; creation is meant to copy the template attributes (OnboardingRequestMapper, unit test OnboardingRequestCreationServiceImplTest:251) but the live answer was []. Would settle: after one scenario run, SELECT from onboarding_procedure_template_identity_attribute and onboarding_request_identity_attribute for that template and request (read-only); if the template has 2 rows and the request 0 it is an upstream bug (SIMPL-7929/AC1), if the template has none it is a set-up problem (SAP codes). |
| R22 | PUT identityAttributes on an IN_PROGRESS request: 204, build decided 409 | 2 | 1 | D17 (provisional): only IN_REVIEW. SIMPL-7929 has no status rule; upstream OnboardingRequestServiceImpl.updateIdentityAttributes (3.0.4 ~line 627) refuses only APPROVED and REJECTED. |
| R23 | 21st submit of one request: 200, no limit | 3 | 1 | Q3 (dropped) gave "at most 20 submits"; D15 (confirmed) still carries the sentence "At most 20 submits per request (the 21st answers 409 limitReached)" and "At most 10 requests per applicant" although both came from Q3. Upstream has no such limit. D15 text should be cleaned. |
| R24 | List items lack contactEmail: 3.0.4 predates the contact email feature | 4 | 1 | SIMPL-31459 / 31473 (contactEmail on create, response and search; OpenAPI tier1 v2 OnboardingRequestResponse requires contactEmail) are in v3.2.x (commits 91469da1, 8d62ec9e ...); grep contactEmail in the v3.0.4 tree: none. |
| R25 | email filter: upstream validates the filter as a full RFC e-mail address (400 for a fragment) | 2 | 1 | D34 (provisional) wants a case-insensitive substring match. Stories SIMPL-276 say "requests submitted by the specified requester email". Upstream OnboardingRequestService.SearchArgs.Notary has @RfcEmail String email (3.0.4 line 203) although OnboardingRequestSpecification.applicantEmailLike does a lower-case LIKE; OpenAPI declares email as plain string maxLength 255. |
| R26 | Applicant logged in with eIDAS reads authProvider SIMPL_AUTH: eIDAS login is not simulated | 4 | 1 | Same family as the existing class "eIDAS login is not simulated the way upstream detects it": authProvider comes from the common-lib TierOneAuthInfo, set from the gateway-forwarded token of an eIDAS login, which the test user eidas1 (plain Keycloak password grant) does not have. |
| R27 | PATCH /onboardingRequests/{id} by NOTARY with only credentialId: 400 "args.expirationTimeframe must not be null" | 1 | 4 | SIMPL-22405/AC1: body "at least one of the fields", "any field not provided in the request body remains unchanged". Upstream OnboardingRequestControllerV1.updateOnboardingRequest passes Optional.empty() for the timeframe into UpdateOnboardingRequestArgs.Notary whose record declares Optional<@Valid @NotNull ExpirationTimeFrame>; Hibernate Validator counts the empty Optional as null, so every NOTARY PATCH without a timeframe is refused. Same code in v3.2.2. Hits also the rows of "credentialId before APPROVED" for notary1 (@1.2, @1.3) which then never reach the status rule. |
| R28 | PATCH with expirationTimeframe but no unit: 400 "expirationTimeframeTimeUnit must not be null" (also hides the 404 of an unknown id) | 1 | 2 | SIMPL-22405/AC1 (any field not provided stays unchanged; unit is an optional field of UpdateOnboardingRequest in the OpenAPI). Upstream builds new ExpirationTimeFrame(value, unit) whenever either is present (controller lines ~436-442) and the record validates both @NotNull. The unknown-request scenario sends {"expirationTimeframe": 5} only, so the 404 (AC12) is never reached. Same in v3.2.2. Debatable: D12 treats value and unit as a pair. |
| R29 | credentialId stored by the applicant while IN_PROGRESS: 200, build decided 409 outside APPROVED | 2 | 1 | D18 (confirmed): only APPROVED. SIMPL-22405 has no status rule. Upstream stores it in any status (applicant row of the example table). |
| R30 | NOTARY changes the timeframe of an APPROVED or REJECTED request: 200, build decided 409 | 2 | 2 | D12 (provisional): 409 on APPROVED or REJECTED; SIMPL-22405 has no status rule; upstream updateOnboardingRequest (OnboardingRequestServiceImpl) has no final-state check. |
| R31 | GET of an unknown template answers 204; GET rule list of an unknown template answers 400 (build decided 404) | 2 | 5 | D5 step 7 (confirmed) and D36: "getOnboardingTemplate 204 becomes 404"; published OpenAPI declares 204 for the unknown template and 400 for getValidationRules. Upstream follows the OpenAPI ("Onboarding template not found with id ..." as 400 badRequest). |
| R32 | DELETE template that has validation rules: 409 with raw SQL FK error | 1 | 1 | SIMPL-5114/AC3: DELETE answers 204 and "the specified onboarding procedure template is removed"; D21 (confirmed): rules, document templates and attribute selection are deleted with it. Upstream OnboardingProcedureTemplateServiceImpl.deleteOnboardingTemplate (3.0.4 line 398, same line in v3.2.2) calls templateRepository.delete only, the FK fk_validation_rule_onboarding_procedure_template blocks it and the handler answers 409 with the SQL text. |
| R33 | Empty or whitespace application instructions are kept (field present, "" or whitespace) | 2 | 3 | D57 / D21: stored as absent. SIMPL-18235/AC2 and AC4 say "the applicationInstructions property is empty" / "emptied"; upstream returns "" (and keeps the whitespace string) which matches the story wording. |
| R34 | Removing a document template that a rule uses: 422, build decided 409 | 2 | 1 | D5 (confirmed): "SIMPL-24176, which says 422, also gives 409 resourceInUse". Upstream answers 422 "Document template is used by validation rules and cannot be updated", as SIMPL-24176 AC says. |
| R35 | evaluateFaultRules without FAULT executions: 204, no error | 1 | 1 | SIMPL-6362/AC2: 400 with "Validation rule executions in FAULT status not found". Upstream OnboardingRequestServiceImpl.handleStateMachineReEvaluateFaultExecuteResult (3.0.4 line ~738, same in v3.2.2) maps NoFaultValidationRuleExecutions to Success; the message string does not exist in the code. |
| R36 | MIME value differing only in case from a managed one: created / updated (201 / 200), no uniqueness | 2 | 2 | D63 (provisional): case-insensitive uniqueness, 409. No story or OpenAPI text asks for it; MimeTypeServiceImpl.createMimeType (3.0.4) only checks that Tika knows the type. |
| R37 | Unsupported / malformed MIME value on POST /mimeTypes: 415, build decided 400 | 2 | 2 | D5 / D36: "createMimeType 422 becomes 400". Published OpenAPI declares 422 "Mime type not supported"; upstream MimeTypeController.createMimeType answers 415 unsupportedMediaType with that detail. So upstream matches neither the OpenAPI (422) nor the build (400): minor upstream deviation from the OpenAPI as a side finding. |
| R38 | GET /mimeTypes/supported returns 1683 items | 3 | 1 | D16 (dropped): bare-array lists bounded at 500. OpenAPI declares no bound. |
| R39 | Presence rule update with an unknown document template id: 409 with raw SQL FK error | 1 | 1 | SIMPL-10510/AC4: PUT with invalid parameters answers 400 and the update is rejected. Upstream ValidationRuleServiceImpl update has no document-template existence check; the update fails on fk_validation_rule_document_template and the handler answers 409 with SQL text (same family as R09). Blank name / null document template rows pass the 400, only the unknown id row fails. |
| R40 | Deleting a rule that a request has run: 204, build decided 409 | 2 | 2 | D52 (provisional) says 409 resourceInUse. The newest story SIMPL-24263/AC1 (deprecates SIMPL-11767/AC2) says the rule is physically deleted and existing requests keep their snapshot; upstream ValidationRuleServiceImpl.deleteValidationRule does that. D1 order says the story wins, so D52 contradicts the newest source. |

## Scenarios per root cause

### R01 (class 1): GET /info/version: build has no artifact and group (only name, time, version)
- Authentication and roles on every operation / Any authenticated user reads the version, which keeps its published body

### R02 (class 4): CORS: gateway answers Access-Control-Allow-Origin: * for a foreign Origin (backend direct has none; passed in the direct run)
- Authentication and roles on every operation / No CORS origin is allowed by default

### R03 (class 4): Business log: 3.0.4 has no business logging at all (SIMPL-32181 and 32182 landed in 3.2.0); expected status-change and create events never appear on stdout
- Business and security log / Creating a request writes onboarding_request_created
- Business and security log / A status change by a user writes onboarding_request_status_changed with both statuses
- Business and security log / A status change by rule evaluation is logged with actor SYSTEM
- Business and security log / A rejection writes the status change IN_REVIEW to REJECTED
- Business and security log / A revision request writes the status change IN_REVIEW to IN_PROGRESS

### R04 (class 2): Business log: D29 events beyond the story (access_denied on 401 and 403, template_changed, validation_rule_changed, mime_type_changed, identity_attributes_changed)
- Business and security log / A 403 writes an access_denied event
- Business and security log / A 401 writes an access_denied event
- Business and security log / Creating a template writes template_changed
- Business and security log / Creating a validation rule writes validation_rule_changed
- Business and security log / Creating a MIME type writes mime_type_changed
- Business and security log / Replacing a request's identity attributes writes identity_attributes_changed

### R05 (class 2): JSON log lines carry key "logger", not "logger_name"
- Business and security log / Every JSON log line carries the logger name

### R06 (class 3): Body above 15 MiB: 400, not 413
- Error format, order of checks, content negotiation, limits and unknown methods / A body above 15 MiB answers 413

### R07 (class 2): GET /user/onboardingData is served (200); the build decided not to build it
- Error format, order of checks, content negotiation, limits and unknown methods / GET /user/onboardingData is not built

### R08 (class 4): Trace id passed to the Identity Provider: nothing to read, the IdP stub journal does not exist in the upstream stack
- Health, metrics, tracing, store outage and dependency failures / The trace id of a call is passed on to the Identity Provider

### R09 (class 1): POST /onboardingRequests/{id}/documents with an unknown mimeType id: 409 with a raw SQL foreign-key message
- The NOTARY requests an additional document / A mimeType id that names no managed MIME type answers 400, not 404

### R10 (class 2): Comment author is the display name ("Applicant1 Test"), not the username
- Comments on an onboarding request / A new comment carries the author's username, its content and the current time, newest first
- Comments on an onboarding request / The author is the NOTARY's username and an author sent in the body is ignored

### R11 (class 2): Applicant touching another applicant's request: 403, build decided 404 (comment, document upload)
- Comments on an onboarding request / An applicant cannot comment on another applicant's request
- The applicant uploads and deletes document content / An applicant cannot upload to another applicant's request

### R12 (class 3): Comment with NUL (\u0000): 409 with raw SQL error instead of 400
- Comments on an onboarding request / A comment with a control character other than newline and tab is refused -- @1.2 

### R13 (class 4): Tier 1 authentication provider failure and invalid-document cases: no stub for the provider
- eIDAS documents: fetch, attributes and rule evaluation / An eIDAS document that is not valid JSON is not stored and the fetch answers 503
- eIDAS documents: fetch, attributes and rule evaluation / The Tier 1 authentication provider failing answers 503 and nothing is stored

### R14 (class 2): eIDAS rules created by eidasAttribute.id: upstream binds eidasAttribute.uri (400 "validationRule.attributeUri must not be null"), and its response carries the uri only
- eIDAS documents: fetch, attributes and rule evaluation / An eIDAS rule on a request without a fetched eIDAS document is rejected with a remark
- Validation rules of an onboarding procedure template (API) / The template manager creates an eIDAS rule on the EIDAS document template
- Validation rules of an onboarding procedure template (API) / The template manager updates an eIDAS rule
- Validation rules of an onboarding procedure template (API) / Changing an eIDAS rule into another rule type is refused

### R15 (class 4): eIDAS-off scenarios: no second backend with ONBOARDING_EIDAS_ENABLED=false in the upstream stack (the stack runs eIDAS on)
- eIDAS documents: fetch, attributes and rule evaluation / With the eIDAS feature disabled the attribute list answers 403
- eIDAS feature switched off (API) / Creating an eIDAS rule is refused while the feature is off
- eIDAS feature switched off (API) / Updating an eIDAS rule is refused while the feature is off
- eIDAS feature switched off (API) / A bulk rule PUT that contains an eIDAS rule is refused while the feature is off
- eIDAS feature switched off (API) / Rules that do not need eIDAS can still be created while the feature is off
- eIDAS feature switched off (API) / Creating a template with an EIDAS document template is refused while the feature is off
- eIDAS feature switched off (API) / Adding an EIDAS document template on update is refused while the feature is off
- eIDAS feature switched off (API) / Without the T2IAA_M role the role check answers before the feature switch

### R16 (class 2): Upload of PNG bytes to a text/plain slot: upstream validates content against the slot type for every type (400)
- The applicant uploads and deletes document content / For other MIME types only the size is checked

### R17 (class 3): Concurrent uploads: all four answered 400 (the PDF content sent to a text/plain slot is refused, R16); the concurrency rule itself is dropped
- The applicant uploads and deletes document content / Concurrent uploads to one request all succeed

### R18 (class 2): Applicant deletes a document's content in IN_REVIEW: 204, build decided 409
- The applicant uploads and deletes document content / The applicant cannot delete a document's content outside IN_PROGRESS

### R19 (class 2): POST /tier1/v2/onboardingRequests: upstream picks the template from participantType.id / onboardingProcedureTemplate.id in the body; the build ignores both and uses participantType.value
- Creating an onboarding request (POST /tier1/v2/onboardingRequests) / participantType id and label in the body are ignored, the value decides
- Creating an onboarding request (POST /tier1/v2/onboardingRequests) / The request is linked to the template of its participant type; a template reference in the body is ignored

### R20 (class 2): Approve with no identity attributes: upstream approves (200)
- Onboarding request state machine: submit, request revision, approve, reject / Approving without identity attributes answers 400 preconditionNotMet and calls nothing

### R21 (class 5): GET /onboardingRequests/{id}/identityAttributes returns [] for a request created from a template with 2 attributes
- Onboarding request state machine: submit, request revision, approve, reject / The request starts with the identity attributes of its template

### R22 (class 2): PUT identityAttributes on an IN_PROGRESS request: 204, build decided 409
- Onboarding request state machine: submit, request revision, approve, reject / The identity attributes change only while the request is IN_REVIEW -- @1.1 

### R23 (class 3): 21st submit of one request: 200, no limit
- Onboarding request state machine: submit, request revision, approve, reject / The 21st submit of one request answers 409 limitReached

### R24 (class 4): List items lack contactEmail: 3.0.4 predates the contact email feature
- Reading and searching onboarding requests / An applicant lists only its own requests

### R25 (class 2): email filter: upstream validates the filter as a full RFC e-mail address (400 for a fragment)
- Reading and searching onboarding requests / The NOTARY filters by applicant email, ignoring case, as a substring

### R26 (class 4): Applicant logged in with eIDAS reads authProvider SIMPL_AUTH: eIDAS login is not simulated
- Reading and searching onboarding requests / An applicant logged in with eIDAS sees EIDAS as authentication provider

### R27 (class 1): PATCH /onboardingRequests/{id} by NOTARY with only credentialId: 400 "args.expirationTimeframe must not be null"
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / The credentialId is stored on an APPROVED request by the NOTARY or the owner -- @1.1 
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / The NOTARY replaces a stored credentialId
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / A credentialId before APPROVED answers 409 and is not stored -- @1.2 
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / A credentialId before APPROVED answers 409 and is not stored -- @1.3 

### R28 (class 1): PATCH with expirationTimeframe but no unit: 400 "expirationTimeframeTimeUnit must not be null" (also hides the 404 of an unknown id)
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / A field not in the body stays unchanged
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / The NOTARY updating an unknown request gets 404

### R29 (class 2): credentialId stored by the applicant while IN_PROGRESS: 200, build decided 409 outside APPROVED
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / A credentialId before APPROVED answers 409 and is not stored -- @1.1 

### R30 (class 2): NOTARY changes the timeframe of an APPROVED or REJECTED request: 200, build decided 409
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / The NOTARY cannot change the timeframe of a final request -- @1.1 
- Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId}) / The NOTARY cannot change the timeframe of a final request -- @1.2 

### R31 (class 2): GET of an unknown template answers 204; GET rule list of an unknown template answers 400 (build decided 404)
- Onboarding procedure templates (API) / The template manager deletes a template that no request references
- Onboarding procedure templates (API) / An unknown template id answers 404 (GET) -- @1.1 
- Onboarding procedure templates (API) / An unknown template id answers 404 (GET) -- @1.4 
- Validation rules of an onboarding procedure template (API) / An unknown rule or template id answers 404 (template of rule list) -- @1.3 
- Validation rules of an onboarding procedure template (API) / Creating a rule on an unknown template answers 404

### R32 (class 1): DELETE template that has validation rules: 409 with raw SQL FK error
- Onboarding procedure templates (API) / A template with rules can be deleted

### R33 (class 2): Empty or whitespace application instructions are kept (field present, "" or whitespace)
- Onboarding procedure templates (API) / A template created with empty application instructions omits the field (empty) -- @1.1 
- Onboarding procedure templates (API) / A template created with empty application instructions omits the field (whitespace only) -- @1.2 
- Onboarding procedure templates (API) / A template update with empty application instructions removes them

### R34 (class 2): Removing a document template that a rule uses: 422, build decided 409
- Onboarding procedure templates (API) / Removing a document template that a rule uses is refused with 409

### R35 (class 1): evaluateFaultRules without FAULT executions: 204, no error
- Rule snapshot and evaluation of an onboarding request (API) / Retrying failed rules without a FAULT execution is refused

### R36 (class 2): MIME value differing only in case from a managed one: created / updated (201 / 200), no uniqueness
- Managed MIME types (API) / A MIME value that differs only in case from a managed one is refused
- Managed MIME types (API) / Updating a MIME type to a value another one already has is refused

### R37 (class 2): Unsupported / malformed MIME value on POST /mimeTypes: 415, build decided 400
- Managed MIME types (API) / A MIME value that is not on the supported list is refused with 400
- Managed MIME types (API) / A MIME value that is not a type/subtype pair is refused with 400

### R38 (class 3): GET /mimeTypes/supported returns 1683 items
- Managed MIME types (API) / The supported MIME values list is bounded

### R39 (class 1): Presence rule update with an unknown document template id: 409 with raw SQL FK error
- Validation rules of an onboarding procedure template (API) / A presence check rule update with invalid parameters is refused (unknown document template) -- @1.3 

### R40 (class 2): Deleting a rule that a request has run: 204, build decided 409
- Validation rules of an onboarding procedure template (API) / A rule that a request has run cannot be deleted
- Validation rules of an onboarding procedure template (API) / A bulk PUT that would delete a rule a request has run changes nothing
