# Traceability: stories, decisions and threats to code and evidence

Scope: every story in the three story digests (`docs/ob5_digest_A.md`, `docs/ob5_digest_B.md`,
`docs/ob5_digest_C.md`): **141 stories** (A: 47, B: 47, C: 47), plus the settled decisions and the threat model rows.

Path shorthands:

- `be:` = `backend/src/main/java/eu/europa/ec/simpl/onboarding/`
- `ui:` = `ui/src/app/`
- `IT.x` = test method `x` in `backend/src/test/java/eu/europa/ec/simpl/onboarding/it/ApiIntegrationTest.java`
- `EidasDisabledTest`, `StoreDownTest` = the other two integration test classes in the same folder
- `PLT.x` = test method `x` in `backend/src/test/java/eu/europa/ec/simpl/onboarding/unit/PureLogicTest.java`
- `e2e:file "name"` = Playwright test in `ui/e2e/file` (all backend calls mocked)
- `smoke` = `smoke.sh` (`scripts/smoke.py`) through the real gateway; `fuzz` = `scripts/fuzz.py`

Status: **done** = built and covered by the evidence named; **partial** = built in part, the gap is stated;
**not built** = not in this build, the reason is stated. A story marked done with "no dedicated test" has the
behaviour in code but no test that targets it.

## Digest A (47 stories)

| Story | Title | Implemented in | Evidence | Status |
|---|---|---|---|---|
| SIMPL-246 | Admin dashboard access (T2IAA_M) | ui:core/guards.ts, ui:app.routes.ts, ui:core/auth.service.ts | e2e:admin.spec.ts "T2IAA_M only is sent to the onboarding procedures" | done |
| SIMPL-257 | Applicant registers (standard Keycloak) | Keycloak realm `onboarding` (`iaa-slice/keycloak/onboarding-realm.json`, registrationAllowed); create flow ui:applicant/create-request.component.ts | smoke (applicant1 creates after login) | done (registration page is Keycloak's own) |
| SIMPL-261 | Applicant completes request form | ui:applicant/create-request.component.ts; be:web/Tier1Controller.java, be:service/RequestService.java | e2e:applicant.spec.ts "creates a request through tier1/v2 and opens it"; IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-266 | Applicant views rejected request | ui:applicant/applicant-detail.component.ts | IT.submitEvaluatesReviewRevisionAndReject (rejectionCause) | done |
| SIMPL-272 | NOTARY dashboard access | ui:core/guards.ts, ui:admin/admin-list.component.ts | e2e:admin.spec.ts "NOTARY lands on the request list with management API calls"; smoke (notary1 lists) | done |
| SIMPL-275 | NOTARY requests ordering | ui:admin/admin-list.component.ts, ui:shared/request-list.store.ts; be:service/Paging.java | IT.searchFiltersAndPaging; PLT.pagingClampsAndWhitelistsSort; e2e:applicant.spec.ts "shows the requests with API labels and the D75 badge, sends sort and filters" | done |
| SIMPL-278 | NOTARY approves or rejects | ui:admin/admin-detail.component.ts, ui:admin/reject-dialog.component.ts; be:service/ApprovalService.java, be:service/WorkflowService.java | IT.manualApprovalAndCredentialId; IT.submitEvaluatesReviewRevisionAndReject; e2e:admin.spec.ts "approve with the no-attributes warning", "reject needs a cause and sends it"; smoke | done |
| SIMPL-2815 | Registration form with organisation and participant type | none | none | not built: superseded, organisation and participant type moved to the creation form (SIMPL-23302, 24271, 24286); registration is Keycloak's page |
| SIMPL-4637 | Applicant request summary page | ui:applicant/applicant-list.component.ts, ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "shows the requests with API labels and the D75 badge, sends sort and filters" | done |
| SIMPL-4652 | NOTARY views all documents | ui:admin/admin-detail.component.ts; be:service/RequestService.java | IT.uploadChecksSignatureSizeAndStatus (GET document content) | done |
| SIMPL-4690 | Applicant writes comments | ui:shared/comments.component.ts; be:service/RequestService.java | IT.commentsFollowStatusRules | done |
| SIMPL-4746 | Templates summary page (T2IAA_M) | ui:templates/templates-page.component.ts | e2e:templates.spec.ts "REG-007: participant type tabs in fixed order with valid ARIA, arrow keys move" | done |
| SIMPL-5115 | Mime type management API | be:web/MimeTypeController.java, be:service/MimeTypeService.java | IT.mimeTypes | done (API; no UI screen, see UI-NOTES.md) |
| SIMPL-5190 | NOTARY requests additional documents (API) | be:service/RequestService.java, be:web/RequestController.java | IT.submitEvaluatesReviewRevisionAndReject (extra document) | done |
| SIMPL-5488 | Applicant submits CSR (API) | Identity Provider endpoint (consumed): `stubs/mappings` (idp-put-csr); caller ui:applicant/credential-block.component.ts | smoke (CSR upload); e2e:applicant.spec.ts "D78: upload CSR, then issue and download the credential" | done (endpoint owned by the Identity Provider, stubbed) |
| SIMPL-5594 | Participant downloads credentials | ui:applicant/credential-block.component.ts | smoke (certificate.pem twice); e2e:applicant.spec.ts "D78: upload CSR, then issue and download the credential" | done |
| SIMPL-5698 | Create request dynamic from template | ui:applicant/create-request.component.ts; be:service/RequestService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-6273 | Request states as a state machine | be:service/Transitions.java, be:service/WorkflowService.java, be:domain/RequestStatus.java | IT.submitEvaluatesReviewRevisionAndReject (400 "Operation not permitted") | done |
| SIMPL-6284 | Applicant submits for review (UI) | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "upload, then submit with confirmation" | done |
| SIMPL-6620 | Event log for status changes | be:logging/BusinessLog.java (statusChange) | stack logs (onboarding_request_status_change with traceId) | partial: no event log table; status changes go to the business log (SIMPL-32181) |
| SIMPL-7928 | Template identity attributes (API) | be:service/TemplateService.java, be:web/TemplateController.java | IT.templateCrud (identityAttributes GET and PUT) | done |
| SIMPL-8227 | Template identity attributes (UI) | ui:templates/template-attributes.component.ts | e2e:templates.spec.ts "REG-016: saved identity attributes show in the read-only list" | done |
| SIMPL-8499 | COMPOSITE validation rules (API) | be:service/RuleService.java, be:service/RuleDefinition.java | IT.rulesCrudAndBulkReplace | done |
| SIMPL-9745 | Time unit of the expiration timeframe | be:service/TemplateService.java, be:domain/TimeUnit.java | IT.templateCrud (HOUR); IT.manualApprovalAndCredentialId | done |
| SIMPL-10510 | PRESENCE CHECK rules (API) | be:service/RuleService.java | IT.rulesCrudAndBulkReplace; IT.automaticApprovalCreatesParticipant | done |
| SIMPL-10820 | Re-submit with validation rules | be:service/WorkflowService.java, be:service/EvaluationEngine.java | IT.submitEvaluatesReviewRevisionAndReject (re-submit after revision); IT.requiredRejectedRuleReturnsForCorrection | done |
| SIMPL-13256 | NOTARY revision step labels | ui:admin/admin-detail.component.ts (REQUEST_REVIEW_NOTE) | e2e:admin.spec.ts "request revision asks for confirmation" | done |
| SIMPL-15909 | Registration field validation | Keycloak realm `onboarding` passwordPolicy (length 10 to 64, upper, lower, special, not username, not email) | realm file | done (Keycloak registration page) |
| SIMPL-17945 | Download credentials (v2) | ui:applicant/credential-block.component.ts | e2e:applicant.spec.ts "D78: a linked credential is downloaded again with GET"; smoke | done |
| SIMPL-18329 | Applicant reads application instructions (UI) | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts (request page) | done (plain text, no rich text: UI-NOTES.md) |
| SIMPL-18911 | Block deleting a linked document template (UI) | ui:templates/documents-editor.component.ts | e2e:templates.spec.ts "REG-014: a document linked to rules stays and the page says why (422)" | done |
| SIMPL-19833 | Applicant mail on status change | be:notification/NotificationService.java, be:notification/MailComposer.java, be:client/AppriseClient.java | PLT.mailsFollowTheTemplates; mail seen in Mailpit (BUILD-LOG.md) | done |
| SIMPL-20250 | eIDAS rules on templates (UI) | ui:templates/rule-form.component.ts, ui:templates/rules-tab.component.ts | e2e:templates.spec.ts "rules: eIDAS rule needs an eIDAS document first" | done |
| SIMPL-20517 | Document template type (UI) | ui:templates/documents-editor.component.ts | e2e:templates.spec.ts "REG-015: the eIDAS document form is prefilled with the UI label" | done |
| SIMPL-20596 | Read eIDAS attributes of a document | be:service/RequestService.java, be:eidas/EidasDocumentParser.java | IT.eidasFetchAndRead; PLT.eidasParserUnwrapsEveryEncoding | done |
| SIMPL-20637 | List of eIDAS attributes | be:eidas/EidasCatalogue.java, be:web/ReferenceController.java | IT.eidasFetchAndRead; EidasDisabledTest.eidasOperationsAreRefused | done |
| SIMPL-21608 | Create or resume after eIDAS login | ui:app.routes.ts, ui:applicant/create-request.component.ts, ui:applicant/applicant-list.component.ts | e2e:applicant.spec.ts "old applicant routes redirect" | done |
| SIMPL-22676 | Applicant manages multiple requests (UI) | ui:applicant/applicant-list.component.ts | e2e:applicant.spec.ts "shows the requests with API labels and the D75 badge, sends sort and filters" | done |
| SIMPL-22686 | Keycloak applicant creates a request | be:web/Tier1Controller.java, be:service/RequestService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation; smoke | done |
| SIMPL-23302 | Remove user info fields from creation form | ui:applicant/create-request.component.ts | e2e:applicant.spec.ts "creates a request through tier1/v2 and opens it" | done |
| SIMPL-24176 | Block deleting a linked document template (API) | be:service/TemplateService.java (422) | IT.templateCrud | done |
| SIMPL-24267 | Search requests by organisation name | be:service/RequestService.java (search Specification), be:web/RequestController.java | IT.searchFiltersAndPaging | done |
| SIMPL-24271 | No prefilled organisation name | ui:applicant/create-request.component.ts | e2e:applicant.spec.ts "creates a request through tier1/v2 and opens it" | done |
| SIMPL-31016 | NOTARY views contact email | ui:admin/admin-detail.component.ts | e2e:admin.spec.ts (NOTARY request page) | done |
| SIMPL-31308 | Applicant provides contact email | ui:applicant/create-request.component.ts | e2e:applicant.spec.ts "invalid email keeps submit disabled" | done |
| SIMPL-31473 | Contact email in request list | be:web/ApiMapper.java, be:web/dto/Dtos.java | IT.searchFiltersAndPaging (list); e2e:applicant.spec.ts list | done |
| SIMPL-31515 | Applicant deletes a request (API) | be:service/RequestService.java (D13) | IT.submitEvaluatesReviewRevisionAndReject (409, 403, 204); IT.accountDeletionRemovesOpenRequests | done |

## Digest B (47 stories)

| Story | Title | Implemented in | Evidence | Status |
|---|---|---|---|---|
| SIMPL-255 | Admin dashboard access denied | ui:core/guards.ts, ui:shared/access-denied.component.ts | e2e:admin.spec.ts "user without roles sees Access denied on administration and templates" | done |
| SIMPL-259 | No account: access denied | ui:core/auth.service.ts (login-required); Keycloak | e2e:applicant.spec.ts "every API call carries the bearer token from memory"; smoke (no token gets 401) | done |
| SIMPL-263 | Applicant views in-progress request | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "upload, then submit with confirmation" | done |
| SIMPL-268 | Download credentials archive | none | none | not built: archive view left out (UI-NOTES.md); D78 delivers certificate.pem through the Identity Provider instead |
| SIMPL-273 | NOTARY dashboard with no requests | ui:admin/admin-list.component.ts (empty state) | IT.searchFiltersAndPaging (empty page) | done |
| SIMPL-276 | NOTARY requests filtering | ui:admin/admin-list.component.ts; be:service/RequestService.java (D34) | IT.searchFiltersAndPaging | done |
| SIMPL-1148 | NOTARY views identity attributes | ui:admin/admin-detail.component.ts, ui:shared/identity-attribute-catalogue.service.ts | e2e:admin.spec.ts "identity attributes: add and save" | done |
| SIMPL-3910 | Registration password rules | Keycloak realm `onboarding` passwordPolicy | realm file | done (Keycloak registration page) |
| SIMPL-4649 | GA requests more documents (UI) | ui:admin/additional-document-dialog.component.ts | e2e:admin.spec.ts "request an additional document and see the review note" | done |
| SIMPL-4653 | Applicant views attached documents | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "upload, then submit with confirmation" | done |
| SIMPL-4697 | GA writes a rejection cause | ui:admin/reject-dialog.component.ts; be:service/WorkflowService.java | e2e:admin.spec.ts "reject needs a cause and sends it"; IT.submitEvaluatesReviewRevisionAndReject | done |
| SIMPL-4747 | GA creates a template (UI) | ui:templates/template-editor.component.ts | e2e:templates.spec.ts "creates a procedure with a document" | done |
| SIMPL-5123 | Creating an onboarding request (API) | be:web/Tier1Controller.java, be:service/RequestService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation; IT.createValidatesBody | done |
| SIMPL-5193 | Applicant adds a document | be:service/RequestService.java | IT.uploadChecksSignatureSizeAndStatus | done |
| SIMPL-5504 | GA approves (API) | be:service/ApprovalService.java, be:client/IdentityProviderClient.java, be:client/SecurityAttributesClient.java | IT.manualApprovalAndCredentialId; IT.automaticApprovalCreatesParticipant; IT.dependencyFailureAnswers503; smoke | done |
| SIMPL-5691 | Template CRUD with expiration timeframe | be:service/TemplateService.java, be:web/TemplateController.java | IT.templateCrud | done |
| SIMPL-6248 | Automatic rejection of stale requests | be:jobs/Jobs.java (expire), be:service/Transitions.java | IT.expiryRejectsWithCause | done |
| SIMPL-6275 | Applicant submits for review (API) | be:service/WorkflowService.java | IT.submitEvaluatesReviewRevisionAndReject; IT.uploadChecksSignatureSizeAndStatus (missing mandatory) | done |
| SIMPL-6362 | Re-execute rules in error | be:service/WorkflowService.java (evaluateFaultRules) | IT.faultRulesCanBeReEvaluated | done |
| SIMPL-7923 | Content check rules (UI) | ui:templates/rule-form.component.ts, ui:templates/rules-tab.component.ts | e2e:templates.spec.ts (rules) | done |
| SIMPL-7929 | Select identity attributes before approval (API) | be:service/RequestService.java, be:client/SecurityAttributesClient.java | IT.manualApprovalAndCredentialId | done |
| SIMPL-8228 | Select identity attributes before approval (UI) | ui:admin/admin-detail.component.ts, ui:shared/add-attribute-dialog.component.ts | e2e:admin.spec.ts "identity attributes: add and save" | done |
| SIMPL-8500 | Composite rules (UI) | ui:templates/rule-form.component.ts, ui:templates/rule-view.component.ts | e2e:templates.spec.ts (rules) | done |
| SIMPL-9746 | Time unit selection (UI) | ui:templates/template-editor.component.ts | e2e:templates.spec.ts "creates a procedure with a document" | done |
| SIMPL-10511 | Presence check rules (UI) | ui:templates/rule-form.component.ts | e2e:templates.spec.ts (rules) | done |
| SIMPL-10821 | Submit without validation rules | be:service/EvaluationEngine.java (D8 rule 4: IN_REVIEW) | no dedicated test | done |
| SIMPL-13257 | Applicant uploads after revision request | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "REG-013: requested document while IN_REVIEW cannot be uploaded yet" | done |
| SIMPL-17750 | Disable download once credential installed | ui:applicant/credential-block.component.ts | e2e:applicant.spec.ts "D78: a linked credential is downloaded again with GET" | done |
| SIMPL-18234 | GA fills application instructions (UI) | ui:templates/template-editor.component.ts | e2e:templates.spec.ts "creates a procedure with a document" | partial: plain textarea, no rich text editing (UI-NOTES.md) |
| SIMPL-18603 | Registration without greetings page | Keycloak registration redirects to login | none | not built: organisation and participant type fields are superseded by the creation form (SIMPL-23302, 24286); the rest is Keycloak's page |
| SIMPL-19809 | Applicant reads instructions (API) | be:service/RequestService.java (template snapshot, D57) | IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-20243 | Applicant uploads and reads eIDAS document (UI) | ui:applicant/applicant-detail.component.ts, ui:shared/eidas-attributes-dialog.component.ts | e2e:applicant.spec.ts "eIDAS session retrieves and shows the eIDAS data", "eIDAS slot without an eIDAS session shows the note and no retrieve button" | done |
| SIMPL-20251 | eIDAS rules on templates (API) | be:service/RuleService.java | IT.rulesCrudAndBulkReplace (EIDAS child rule) | done |
| SIMPL-20519 | eIDAS document on templates (API) | be:service/TemplateService.java | IT.templateCrud (second eIDAS document gives 409) | done |
| SIMPL-20623 | Background evaluation of eIDAS rules | be:service/EvaluationEngine.java, be:eidas/EidasDocumentParser.java | PLT.eidasParserUnwrapsEveryEncoding; no test evaluates an eIDAS rule end to end | done |
| SIMPL-21599 | GA views eIDAS attributes (UI) | ui:admin/admin-detail.component.ts, ui:shared/eidas-attributes-dialog.component.ts | e2e:admin.spec.ts "eIDAS data of a document opens in a dialog" | done |
| SIMPL-22405 | Update expirationTimeframe and credentialId | be:service/RequestService.java (update, credentialId) | IT.manualApprovalAndCredentialId; PLT.credentialIdMustDecodeTo48Bytes | done |
| SIMPL-22677 | Applicant manages multiple requests (API) | be:service/RequestService.java | IT.applicantSeesOnlyOwnRequests | done |
| SIMPL-22924 | eIDAS applicant creates without prefill checks | be:web/Tier1Controller.java, be:service/RequestService.java | IT.createValidatesBody | done |
| SIMPL-23304 | Deprecate the legacy creation page | ui:app.routes.ts | e2e:applicant.spec.ts "old applicant routes redirect" | done |
| SIMPL-24262 | Delete a rule used in a request (UI) | ui:templates/rules-tab.component.ts | e2e:templates.spec.ts (rules) | done |
| SIMPL-24268 | Notary sees organisation name | ui:admin/admin-list.component.ts, ui:admin/admin-detail.component.ts | e2e:admin.spec.ts (NOTARY request page) | done |
| SIMPL-24286 | Create request by template id (UI) | ui:applicant/create-request.component.ts | e2e:applicant.spec.ts "creates a request through tier1/v2 and opens it" | done |
| SIMPL-31018 | Applicant deletes a request (UI) | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "delete asks with the organisation name and returns to the list" | done |
| SIMPL-31459 | Applicant provides contact email (API) | be:web/dto/Dtos.java, be:service/RequestService.java | IT.createValidatesBody; IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-31476 | Applicant views contact email | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts (request page) | done |
| SIMPL-31516 | Business log of deletions | be:logging/BusinessLog.java (deleted, accountDeleted), be:service/AccountService.java | IT.accountDeletionRemovesOpenRequests | done |

## Digest C (47 stories)

| Story | Title | Implemented in | Evidence | Status |
|---|---|---|---|---|
| SIMPL-256 | Onboarding resources on the public site | ui:public/info-page.component.ts | e2e:applicant.spec.ts "the info page is public and accessible" | done (register button replaced by "Access the onboarding portal", SIMPL-23304) |
| SIMPL-260 | Applicant access via Keycloak | ui:core/auth.service.ts, ui:core/realm.ts | e2e:applicant.spec.ts "every API call carries the bearer token from memory"; smoke | done |
| SIMPL-264 | Applicant views approved request | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "D78: upload CSR, then issue and download the credential" | done |
| SIMPL-271 | Users without NOTARY role denied | ui:core/guards.ts; gateway role table | e2e:admin.spec.ts "NOTARY without T2IAA_M is denied the onboarding procedures"; smoke (other1 gets 403) | done |
| SIMPL-274 | NOTARY requests table | ui:admin/admin-list.component.ts, ui:shared/paginator.component.ts | e2e:admin.spec.ts "NOTARY lands on the request list with management API calls" | done |
| SIMPL-277 | NOTARY request detail | ui:admin/admin-detail.component.ts | e2e:admin.spec.ts (NOTARY request page) | done |
| SIMPL-1152 | NOTARY selects identity attributes | ui:admin/admin-detail.component.ts, ui:shared/add-attribute-dialog.component.ts | e2e:admin.spec.ts "identity attributes: add and save" | done |
| SIMPL-4636 | Applicant submits CSR (UI) | ui:applicant/credential-block.component.ts | e2e:applicant.spec.ts "D78: invalid CSR shows the invalid text"; smoke | done |
| SIMPL-4650 | Applicant fills request for more documents | ui:applicant/applicant-detail.component.ts | e2e:applicant.spec.ts "REG-013: requested document while IN_REVIEW cannot be uploaded yet" | done |
| SIMPL-4655 | NOTARY writes comments | ui:shared/comments.component.ts; be:service/RequestService.java | IT.commentsFollowStatusRules | done |
| SIMPL-4699 | Applicant sees rejection cause | ui:applicant/applicant-detail.component.ts | IT.submitEvaluatesReviewRevisionAndReject | done |
| SIMPL-5114 | Template CRUD API | be:web/TemplateController.java, be:service/TemplateService.java | IT.templateCrud | done |
| SIMPL-5152 | Add a comment (API) | be:service/RequestService.java, be:web/RequestController.java | IT.commentsFollowStatusRules | done |
| SIMPL-5236 | Onboarding request CRUD API | be:web/RequestController.java, be:service/RequestService.java | IT.applicantSeesOnlyOwnRequests; IT.searchFiltersAndPaging; fuzz | done |
| SIMPL-5505 | NOTARY rejects (API) | be:service/WorkflowService.java | IT.submitEvaluatesReviewRevisionAndReject | done |
| SIMPL-5693 | NOTARY sets expiration on a request | be:service/RequestService.java | IT.manualApprovalAndCredentialId; IT.expiryRejectsWithCause | done |
| SIMPL-6270 | NOTARY requests revision (API) | be:service/WorkflowService.java | IT.submitEvaluatesReviewRevisionAndReject | done |
| SIMPL-6283 | NOTARY asks for revision (UI) | ui:admin/admin-detail.component.ts | e2e:admin.spec.ts "request revision asks for confirmation" | done |
| SIMPL-6364 | CONTENT CHECK rules (API) | be:service/RuleService.java, be:client/DocumentValidationClient.java | IT.requiredRejectedRuleReturnsForCorrection; IT.faultRulesCanBeReEvaluated | done |
| SIMPL-7924 | Submit with validation rules | be:service/EvaluationEngine.java | IT.submitEvaluatesReviewRevisionAndReject; IT.requiredRejectedRuleReturnsForCorrection | done |
| SIMPL-8226 | NOTARY retries rules in error (UI) | ui:admin/admin-detail.component.ts, ui:shared/rule-executions.component.ts | e2e:admin.spec.ts "REG-008 and REG-009: retry failed rules shows EVALUATING and polls" | done |
| SIMPL-8410 | "name" on document templates (API) | be:service/TemplateService.java (pattern, max 50) | IT.templateCrud | done |
| SIMPL-8887 | "name" on document templates (UI) | ui:templates/documents-editor.component.ts | e2e:templates.spec.ts "REG-005: Document Name is mandatory when creating a procedure" | done |
| SIMPL-10115 | Delete rejected requests (job) | be:jobs/Jobs.java (applyRetention), ShedLock in be:config/SchedulingConfig.java | no dedicated test (retention P30D in the stack) | partial: interval is an ISO duration (`onboarding.retention.job-interval`), not a cron expression |
| SIMPL-10611 | Evaluate rule results to set status | be:service/EvaluationEngine.java (D8) | IT.automaticApprovalCreatesParticipant; IT.requiredRejectedRuleReturnsForCorrection; IT.faultRulesCanBeReEvaluated | done |
| SIMPL-12206 | Abort stuck EVALUATING requests | be:jobs/Jobs.java (releaseStuckEvaluations) | no dedicated test | done |
| SIMPL-15726 | No CSR upload once credentials installed | ui:applicant/credential-block.component.ts | e2e:applicant.spec.ts "D78: a linked credential is downloaded again with GET" | done |
| SIMPL-17944 | Credentials request (v2) | ui:applicant/credential-block.component.ts | e2e:applicant.spec.ts "D78: upload CSR, then issue and download the credential"; smoke | done |
| SIMPL-18235 | Application instructions on template (API) | be:service/TemplateService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-18671 | Participant detail page, assign attributes (IATTR_M) | none | none | not built: participant management page of another component (participant/identity attributes UI), outside Onboarding |
| SIMPL-19832 | NOTARY mail on status change | be:notification/NotificationService.java, be:client/KeycloakAdminClient.java (notaryEmails) | PLT.mailsFollowTheTemplates | done |
| SIMPL-20249 | Applicant uploads eIDAS document | be:service/RequestService.java, be:client/EidasUserInfoClient.java | IT.eidasFetchAndRead | done |
| SIMPL-20516 | eIDAS document on templates (UI) | ui:templates/documents-editor.component.ts | e2e:templates.spec.ts "REG-015: the eIDAS document form is prefilled with the UI label" | done |
| SIMPL-20532 | Document template types (API) | be:service/TemplateService.java, be:domain/DocumentType.java | IT.templateCrud (type change 400, second eIDAS 409) | done |
| SIMPL-20636 | eIDAS prefill data | be:web/ReferenceController.java (/v1/user/onboardingData) | IT.referenceDataAndUser | partial: names and email come from token claims; the Legal Person mapping (Legal Name, legal email, representative) is not built |
| SIMPL-21602 | eIDAS applicant creates a request | be:web/Tier1Controller.java | IT.createValidatesBody; IT.referenceDataAndUser (authProvider EIDAS) | done (prefill checks deprecated by SIMPL-22924) |
| SIMPL-22408 | Applicant downloads credentials | ui:applicant/credential-block.component.ts | smoke; e2e:applicant.spec.ts "D78: a linked credential is downloaded again with GET" | done |
| SIMPL-22684 | Create or resume after Keycloak registration | ui:app.routes.ts, ui:applicant/create-request.component.ts | e2e:applicant.spec.ts "empty list shows the text and the create button" | done |
| SIMPL-23296 | Applicant basic user information | be:web/Tier1Controller.java (GET /tier1/v2/user) | IT.referenceDataAndUser | done |
| SIMPL-23307 | Create request referencing template | be:web/Tier1Controller.java, be:service/RequestService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation | done |
| SIMPL-24263 | Delete a rule used in requests (API) | be:service/RuleService.java (rule snapshots stay) | IT.rulesCrudAndBulkReplace | done |
| SIMPL-24269 | Delete applicant account only after final rejection | be:service/AccountService.java, be:jobs/Jobs.java (applyRetention, deleteAccounts), be:client/KeycloakAdminClient.java | IT.accountDeletionRemovesOpenRequests | done |
| SIMPL-24290 | Applicant fetches template list | be:web/TemplateController.java (role from gateway) | e2e:applicant.spec.ts "creates a request through tier1/v2 and opens it" | done |
| SIMPL-31019 | NOTARY deletes a request (UI) | ui:admin/admin-detail.component.ts | e2e:admin.spec.ts "delete of an approved request uses the approved text" | done |
| SIMPL-31472 | Contact email in request details | be:web/ApiMapper.java | e2e:admin.spec.ts (NOTARY request page) | done |
| SIMPL-31514 | NOTARY deletes a request (API) | be:service/RequestService.java (D13) | IT.submitEvaluatesReviewRevisionAndReject | done |
| SIMPL-32181 | Business logs of status changes | be:logging/BusinessLog.java, be:logging/JsonLogFormatter.java | stack logs (traceId on every business line, BUILD-LOG.md) | done |

## Totals

| Status | Count | Stories |
|---|---|---|
| done | 133 | all other rows |
| partial | 4 | SIMPL-6620, SIMPL-18234, SIMPL-10115, SIMPL-20636 |
| not built | 4 | SIMPL-2815, SIMPL-268, SIMPL-18603, SIMPL-18671 |
| total | 141 | |

## Settled decisions

| Decision | What it settles | Implemented in | Evidence |
|---|---|---|---|
| D4 | Error answers: problem+json, `urn:problem-type:simpl:<type>`, message in detail (two SIMPL-20249 messages also in title) | be:web/GlobalExceptionHandler.java, be:web/ProblemTypes.java, be:web/ProblemWriter.java, be:web/ApiException.java | IT.problemTypes (one assertion per problem type); IT.eidasFetchAndRead (titles); IT.dependencyFailureAnswers503; StoreDownTest.answers503AndReportsDown |
| D8 | Evaluation outcome order and composite strategies | be:service/EvaluationEngine.java | IT.requiredRejectedRuleReturnsForCorrection; IT.faultRulesCanBeReEvaluated; IT.automaticApprovalCreatesParticipant; IT.submitEvaluatesReviewRevisionAndReject |
| D12 | Expiry: timeframe 0 to 1000, YEAR 365.2425 days, cause "Closed due to inactivity" | be:jobs/Jobs.java (expire), be:service/TemplateService.java (timeframe) | IT.expiryRejectsWithCause; IT.manualApprovalAndCredentialId |
| D13 | Delete rules for NOTARY and applicant | be:service/RequestService.java | IT.submitEvaluatesReviewRevisionAndReject |
| D17 | Approval: IdP createParticipant, then SAP assign, then APPROVED; 503 when unreachable | be:service/ApprovalService.java, be:client/DependencyCalls.java | IT.manualApprovalAndCredentialId; IT.dependencyFailureAnswers503; smoke |
| D18 | credentialId base58 of 48 bytes, any status | be:service/RequestService.java (credentialId) | PLT.credentialIdMustDecodeTo48Bytes; IT.manualApprovalAndCredentialId |
| D20 | Mail through Apprise, plain text, subjects | be:notification/MailComposer.java, be:notification/NotificationService.java, be:client/AppriseClient.java | PLT.mailsFollowTheTemplates; Mailpit delivery in the stack |
| D28 | Status labels ("IN PROGRESS" and so on) | Flyway reference data (V2__reference_data.sql), be:service/ReferenceDataService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation; IT.referenceDataAndUser |
| D29 | Business logger operations | be:logging/BusinessLog.java | stack logs |
| D34 | Email filter exact, organisation substring, case-insensitive | be:service/RequestService.java | IT.searchFiltersAndPaging |
| D52 | Bulk PUT of rules replaces the list | be:service/RuleService.java (replaceAll) | IT.rulesCrudAndBulkReplace |
| D53 | GET eIDAS attributes before a fetch gives 200 [] | be:service/RequestService.java | IT.eidasFetchAndRead |
| D54 | Unknown upload slot gives 400 | be:service/RequestService.java | IT.uploadChecksSignatureSizeAndStatus |
| D57 | Instructions returned as sent | be:service/RequestService.java, be:service/TemplateService.java | IT.createCopiesTemplateAndRefusesDuplicateOrganisation |
| D62 | Spring handles 405 | be:web/GlobalExceptionHandler.java, be:web/MimeTypeController.java | IT.problemTypes; IT.mimeTypes; fuzz (undeclared methods) |
| D64 | Page past the end gives 200 and an empty list | be:service/Paging.java | IT.searchFiltersAndPaging; PLT.pagingClampsAndWhitelistsSort |
| D68 | eIDAS switch (backend and UI) | be:config/OnboardingProperties.java, `compose.yaml` (backend-eidas-off, ui-eidas-off), `ui/docker/40-onboarding-config.sh` | EidasDisabledTest.eidasOperationsAreRefused |
| D77 | Comment author is preferred_username | be:web/CallerResolver.java, be:service/RequestService.java | IT.commentsFollowStatusRules |
| D78 | CSR upload and credential download through the IdP | ui:applicant/credential-block.component.ts; `stubs/mappings` | smoke (certificate.pem twice, no second credential); e2e:applicant.spec.ts D78 tests |

## Threat model rows

The security section `docs/SECURITY.md` takes over `input/specs/security/THREAT-MODEL-DRAFT.md` and holds the status
per row. Where each row is handled:

| Row | Handled in |
|---|---|
| S1 | `compose.yaml` (backend bound to 127.0.0.1:8397, eIDAS-off and store-down likewise); docs/SECURITY.md |
| S2 | `scripts/setup-onboarding-extras.py` (brute-force protection on in realm authority); MFA: owner, DEVIATIONS.md |
| S3 | gap, DEVIATIONS.md |
| T1 | be:service/RequestService.java (owner check, 404); IT.applicantSeesOnlyOwnRequests |
| T2 | be:service/Transitions.java, be:service/WorkflowService.java; IT.commentsFollowStatusRules, IT.submitEvaluatesReviewRevisionAndReject |
| T3 | be:service/ContentTypeCheck.java (every type: signatures plus Tika), be:web/ResponseHeadersFilter.java (size); ContentTypeCheckTest, IT.uploadChecksSignatureSizeAndStatus; malware scan: gap |
| T4 | gateway role table; be:web/AdminAuditInterceptor.java (logger `audit`); IT.adminChangesAreAudited |
| R1 | be:logging/BusinessLog.java |
| R2 | owner (log shipping), DEVIATIONS.md |
| I1 | be:web/GlobalExceptionHandler.java; IT.problemTypes (no internals in bodies); fuzz; Schemathesis run |
| I2 | owner check as T1; encryption at rest: owner, DEVIATIONS.md |
| I3 | ui:core/auth.service.ts; e2e:applicant.spec.ts "the token is never stored in web storage" |
| I4 | owner (platform TLS), DEVIATIONS.md |
| I5 | `ui/docker/nginx.conf` (no proxy) |
| I6 | owner (gateway CORS), DEVIATIONS.md |
| D1 | be:web/ResponseHeadersFilter.java (413), be:service/Paging.java (max 100); rate limits: owner, DEVIATIONS.md |
| D2 | be:client/DependencyCalls.java; IT.dependencyFailureAnswers503 |
| E1 | gateway role table and realms; smoke (other1 403) |
| E2 | be:service/ApprovalService.java (one transaction); docs/SECURITY.md |
| E3 | be:service/RequestService.java (credentialId); Identity Provider check: owner, DEVIATIONS.md |
