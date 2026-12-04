# Traceability: Onboarding build

This file links every acceptance criterion (AC) of the 132 stories in `input/specs/stories/` to the decision that shapes it, the code that does it and the own test that covers it. It also lists where each decision D1 to D36, E1 to E7 and Q1 to Q8 lives, and what was not built.

## How to read this file

- One row per AC. The story files number their criteria as plain lists; AC1 is the first item, AC2 the second, and so on.
- Decisions win over the story text (D1). When a decision changes the outcome, the row says so.
- Code paths are relative to `work/`. Short forms:
  - `be/` = `backend/src/main/java/eu/simpl/onboarding/`
  - `ui/` = `ui/src/`
- Test short forms:
  - `DR.<group>.<name>` = `backend/src/test/java/eu/simpl/onboarding/domain/DomainRulesTest`, nested class and method.
  - `RL.<name>` = `it/RequestLifecycleIT`, `TR.<name>` = `it/TemplatesAndRulesIT`, `AP.<name>` = `it/ApiConventionsIT` (all under `backend/src/test/java/eu/simpl/onboarding/`).
  - `smoke.sh` = `work/smoke.sh` against the running stack.
  - `PW` = UI: Playwright check by the UI build, not automated.
  - `none` = no own test covers it.

### Status values

| Status | Meaning |
|---|---|
| Implemented | Built as the criterion says. |
| Implemented as decided | Built, but a decision changes the criterion (path, status code, field name, wording). The decision is in the row. |
| UI only | Built in the UI. The screen is checked by PW only. Any API behaviour behind it is covered by the named backend test. Story wording on screen may differ. |
| Not built | Not in this build. The reason is in the row. |
| Retired | The story or criterion is retired or superseded (D2, D3, or a later story that deprecates it). |
| Out of scope | Excluded by a decision (D18, D19, D35). |

## Totals

132 stories, 580 ACs, 582 rows. The two extra rows are SIMPL-10821 C1 and C2, the criteria carried over from SIMPL-6275 (D2).

| Status | Rows |
|---|---|
| Implemented | 194 |
| Implemented as decided | 138 |
| UI only | 128 |
| Not built | 47 |
| Retired | 71 |
| Out of scope | 4 |

## Stories

| Story | AC | Status | Decisions | Code | Own test |
|---|---|---|---|---|---|
| SIMPL-246 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-246 | AC2 | Implemented as decided | D3, E1 (Keycloak login form) | keycloak/ | none |
| SIMPL-246 | AC3 | UI only | D27; path is /onboarding/administration/templates | ui/router.ts, be/security/SecurityConfig | AP.orderOfChecks, PW |
| SIMPL-255 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-255 | AC2 | Implemented as decided | D3, E1 | keycloak/ | none |
| SIMPL-255 | AC3 | UI only | D27 | ui/router.ts, ui/views/AccessDenied.vue | AP.orderOfChecks, PW |
| SIMPL-256 | AC1 | Retired | D2 (no public info page) | none | none |
| SIMPL-256 | AC2 | Retired | D2, D3 | none | none |
| SIMPL-257 | AC1 | Implemented as decided | D3, D14 (account first, then POST /tier1/v2/onboardingRequests) | be/api/Tier1Controller, be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-259 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-259 | AC2 | Implemented as decided | D3, E1 (Keycloak) | keycloak/ | none |
| SIMPL-259 | AC3 | Implemented as decided | D3, E1 (Keycloak) | keycloak/ | none |
| SIMPL-260 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-260 | AC2 | Implemented as decided | D3, E1 | keycloak/ | none |
| SIMPL-260 | AC3 | Implemented as decided | D15, SIMPL-22676 (lands on the request list, not a form) | ui/router.ts, ui/views/ApplicantRequests.vue | PW |
| SIMPL-261 | AC1 | UI only | D14, D33 | ui/views/CreateRequest.vue | PW |
| SIMPL-261 | AC2 | Implemented | D14, D9 (create and submit are separate) | be/api/Tier1Controller, be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-261 | AC3 | Implemented as decided | SIMPL-22676 AC6 (redirect to the new request detail) | ui/views/CreateRequest.vue | PW |
| SIMPL-261 | AC4 | UI only | D16 | ui/views/ApplicantRequests.vue, be/request/RequestSearch | RL.searchFiltersAndPaging, PW |
| SIMPL-263 | AC1 | UI only | D6 | ui/views/ApplicantRequests.vue | PW |
| SIMPL-263 | AC2 | Implemented as decided | D28 (label 'In progress') | ui/labels.ts, ui/components/StatusLabel.vue, be/domain/OnboardingStatus | DR.StateMachine.labelsAreFixed, PW |
| SIMPL-263 | AC3 | UI only | none | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-264 | AC1 | UI only | D6 | ui/views/ApplicantRequests.vue | PW |
| SIMPL-264 | AC2 | Implemented as decided | D28 (label 'Approved') | ui/labels.ts, be/domain/OnboardingStatus | DR.StateMachine.labelsAreFixed, PW |
| SIMPL-264 | AC3 | Out of scope | D35 (approver not shown; timestamps are shown) | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-266 | AC1 | UI only | D6 | ui/views/ApplicantRequests.vue | PW |
| SIMPL-266 | AC2 | Implemented as decided | D28 (label 'Rejected') | ui/labels.ts | DR.StateMachine.labelsAreFixed, PW |
| SIMPL-266 | AC3 | Implemented as decided | D35 (cause and timestamps, no rejecting user) | ui/views/ApplicantRequestDetail.vue, be/request/RequestMapper | RL.revisionRejectAndOwnership, PW |
| SIMPL-271 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-271 | AC2 | Implemented as decided | D3, E1 | keycloak/ | none |
| SIMPL-271 | AC3 | UI only | D27 (text 'You do not have a role that allows you to open this page.') | ui/router.ts, ui/views/AccessDenied.vue | AP.orderOfChecks, smoke.sh, PW |
| SIMPL-272 | AC1 | UI only | D26, E1 | ui/auth.ts | PW |
| SIMPL-272 | AC2 | Implemented as decided | D3, E1 | keycloak/ | none |
| SIMPL-272 | AC3 | UI only | D27 | ui/router.ts, ui/views/NotaryRequests.vue | PW |
| SIMPL-273 | AC1 | Implemented as decided | D34 (column 'Applicant email') | ui/views/NotaryRequests.vue | PW |
| SIMPL-273 | AC2 | UI only | none (text 'No onboarding requests found.') | ui/views/NotaryRequests.vue | PW |
| SIMPL-274 | AC1 | Implemented as decided | D34 | ui/views/NotaryRequests.vue | PW |
| SIMPL-274 | AC2 | Implemented as decided | D28, D34 | ui/views/NotaryRequests.vue, ui/labels.ts | RL.searchFiltersAndPaging, PW |
| SIMPL-274 | AC3 | UI only | D16 | ui/views/NotaryRequests.vue, be/request/RequestSearch | RL.searchFiltersAndPaging, PW |
| SIMPL-275 | AC1 | Not built | UI has no sort controls; list is fixed on lastStatusUpdateTimestamp,desc. The API sort parameter exists. | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-275 | AC2 | Not built | as AC1 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-275 | AC3 | Not built | as AC1 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-275 | AC4 | UI only | the fixed sort is sent with every page | ui/views/NotaryRequests.vue | PW |
| SIMPL-276 | AC1 | UI only | none | ui/views/NotaryRequests.vue | PW |
| SIMPL-276 | AC2 | Implemented | D28 | be/request/RequestSearch, ui/views/NotaryRequests.vue | RL.searchFiltersAndPaging, PW |
| SIMPL-276 | AC3 | Implemented as decided | D34 (filter 'email' on applicant.email, substring, any case) | be/request/RequestSearch | RL.searchFiltersAndPaging, PW |
| SIMPL-276 | AC4 | Implemented | none | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-277 | AC1 | UI only | none | ui/views/NotaryRequests.vue | PW |
| SIMPL-277 | AC2 | UI only | none | ui/router.ts | PW |
| SIMPL-277 | AC3 | UI only | D34 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-278 | AC1 | UI only | D7 (shown only in IN_REVIEW) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-278 | AC2 | Not built | no confirmation on approve | none | none |
| SIMPL-278 | AC3 | Implemented | D7, D17 | be/request/ApprovalService, be/api/RequestController | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-278 | AC4 | Not built | no confirmation on reject | none | none |
| SIMPL-278 | AC5 | Implemented | D7 | be/request/RequestService, be/request/StatusChanger | RL.revisionRejectAndOwnership |
| SIMPL-278 | AC6 | UI only | none | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-1148 | AC1 | Retired | D2 (identity attributes per request come from SIMPL-7929, SIMPL-8228) | none | none |
| SIMPL-1148 | AC2 | Retired | D2 | none | none |
| SIMPL-1148 | AC3 | Retired | D2 | none | none |
| SIMPL-1152 | AC1 | Retired | D2 (replaced by SIMPL-7929, SIMPL-8228) | none | none |
| SIMPL-1152 | AC2 | Retired | D2 | none | none |
| SIMPL-1152 | AC3 | Retired | D2 | none | none |
| SIMPL-2815 | AC1 | Retired | D3 (Keycloak registration) | none | none |
| SIMPL-2815 | AC2 | Retired | D3 | none | none |
| SIMPL-2815 | AC3 | Retired | D3 | none | none |
| SIMPL-2815 | AC4 | Retired | D3 | none | none |
| SIMPL-2815 | AC5 | Retired | D3 | none | none |
| SIMPL-3910 | AC1 | Retired | D3 | none | none |
| SIMPL-3910 | AC2 | Retired | D3 | none | none |
| SIMPL-3910 | AC3 | Retired | D3 | none | none |
| SIMPL-3910 | AC4 | Retired | D3 | none | none |
| SIMPL-3910 | AC5 | Retired | D3 | none | none |
| SIMPL-3910 | AC6 | Retired | D3 | none | none |
| SIMPL-4637 | AC1 | Implemented as decided | D18 (no CSR link), D35 (no managing user) | ui/views/ApplicantRequestDetail.vue, ui/components/Documents.vue | PW |
| SIMPL-4637 | AC2 | Out of scope | D18 (credential phase belongs to the Identity Provider) | none | none |
| SIMPL-4637 | AC3 | UI only | none | ui/views/ApplicantRequestDetail.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-4637 | AC4 | Implemented as decided | D25 (plain text), D10 | ui/components/Comments.vue, be/request/RequestService, be/domain/PlainText | RL.createUploadSubmitApproveAndCredential, DR.Values.plainTextAccepted |
| SIMPL-4637 | AC5 | UI only | none | ui/components/Comments.vue | PW |
| SIMPL-4649 | AC1 | UI only | D10 (only in IN_REVIEW) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4649 | AC2 | Implemented | D11 (mime type from the list) | be/request/DocumentService, be/api/RequestController | RL.revisionRejectAndOwnership |
| SIMPL-4649 | AC3 | UI only | none (button disabled until filled; API also refuses) | ui/views/NotaryRequestDetail.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-4649 | AC4 | UI only | none (message 'Document requested') | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4650 | AC1 | UI only | none | ui/components/Documents.vue | PW |
| SIMPL-4650 | AC2 | UI only | none | ui/components/Documents.vue | PW |
| SIMPL-4650 | AC3 | Implemented as decided | D11 (the server refuses content that does not match the slot mime type; the file picker does not filter) | be/domain/ContentSignature, be/request/DocumentService | DR.Values.contentSignatures, RL.createUploadSubmitApproveAndCredential |
| SIMPL-4650 | AC4 | UI only | none | ui/components/Documents.vue | PW |
| SIMPL-4650 | AC5 | Implemented | D9 | be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-4650 | AC6 | UI only | D4 (ErrorBox shows the problem detail; story text not used) | ui/components/ErrorBox.vue | PW |
| SIMPL-4652 | AC1 | UI only | none | ui/components/Documents.vue | PW |
| SIMPL-4652 | AC2 | Implemented | D6 | be/request/DocumentService, be/api/RequestController | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4652 | AC3 | Implemented | D11 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4652 | AC4 | UI only | D10 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4653 | AC1 | UI only | none | ui/components/Documents.vue | PW |
| SIMPL-4653 | AC2 | Implemented | D6 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4653 | AC3 | Implemented | D11 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4655 | AC1 | Implemented as decided | D25 (plain text), D10 (NOTARY comments in IN_REVIEW) | be/request/RequestService, ui/components/Comments.vue | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4655 | AC2 | UI only | D25 | ui/components/Comments.vue | PW |
| SIMPL-4655 | AC3 | UI only | none | ui/components/Comments.vue | PW |
| SIMPL-4655 | AC4 | Implemented | none | be/request/RequestService, be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4655 | AC5 | Implemented | D6 | be/request/RequestMapper, ui/components/Comments.vue | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4690 | AC1 | Implemented as decided | D10 (applicant comments in IN_PROGRESS), D25 | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4690 | AC2 | UI only | D25 | ui/components/Comments.vue | PW |
| SIMPL-4690 | AC3 | Implemented | none | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4690 | AC4 | Implemented | none | be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4690 | AC5 | Implemented | none | be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-4697 | AC1 | UI only | D7 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4697 | AC2 | UI only | none (text area always shown next to the button) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4697 | AC3 | UI only | D25 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4697 | AC4 | Implemented | D7 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-4697 | AC5 | Out of scope | D35 (cause and timestamp shown, no username) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-4699 | AC1 | Implemented as decided | D28 | ui/labels.ts | DR.StateMachine.labelsAreFixed, PW |
| SIMPL-4699 | AC2 | UI only | none | ui/views/ApplicantRequestDetail.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-4699 | AC3 | Out of scope | D35 | none | none |
| SIMPL-4746 | AC1 | UI only | D21 (one template per type; a list, not tabs) | ui/views/Templates.vue | PW |
| SIMPL-4746 | AC2 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-4746 | AC3 | UI only | none | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-4746 | AC4 | UI only | none | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-4746 | AC5 | UI only | none | ui/views/Templates.vue | PW |
| SIMPL-4747 | AC1 | UI only | D21 | ui/views/TemplateEdit.vue | PW |
| SIMPL-4747 | AC2 | Implemented | D21 | be/template/TemplateService | TR.templateCrud |
| SIMPL-4747 | AC3 | Implemented | none | be/template/TemplateService | TR.templateCrud |
| SIMPL-4747 | AC4 | Implemented | D11 (mime types from the list) | be/template/TemplateService, be/mimetype/MimeTypeService | TR.templateCrud, TR.mimeTypes |
| SIMPL-4747 | AC5 | Implemented | D21 | be/template/TemplateService | TR.templateCrud |
| SIMPL-4747 | AC6 | UI only | none | ui/views/Templates.vue | PW |
| SIMPL-4747 | AC7 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-5114 | AC1 | Implemented as decided | D1, D36 (OpenAPI path /v1/onboardingProcedureTemplates/{id}) | be/api/TemplateController, be/template/TemplateService | TR.templateCrud |
| SIMPL-5114 | AC2 | Implemented as decided | D1 | be/template/TemplateService | TR.templateCrud |
| SIMPL-5114 | AC3 | Implemented as decided | D1, D5 (409 resourceInUse when used) | be/template/TemplateService | TR.templateCrud |
| SIMPL-5114 | AC4 | Implemented as decided | D1, D21 | be/template/TemplateService | TR.templateCrud |
| SIMPL-5114 | AC5 | Implemented as decided | D1 | be/template/TemplateService | TR.templateCrud |
| SIMPL-5114 | AC6 | Implemented | D5, D26 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-5115 | AC1 | Implemented as decided | D1 (path /v1/mimeTypes/{id}) | be/api/MimeTypeController, be/mimetype/MimeTypeService | TR.mimeTypes |
| SIMPL-5115 | AC2 | Implemented as decided | D1 | be/mimetype/MimeTypeService | TR.mimeTypes |
| SIMPL-5115 | AC3 | Implemented as decided | D1, D5 (409 resourceInUse 'The mime type is still used') | be/mimetype/MimeTypeService | TR.mimeTypes |
| SIMPL-5115 | AC4 | Implemented as decided | D1 | be/mimetype/MimeTypeService | TR.mimeTypes |
| SIMPL-5115 | AC5 | Implemented as decided | D1 | be/mimetype/MimeTypeService | TR.mimeTypes |
| SIMPL-5115 | AC6 | Implemented | D5, D26 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-5123 | AC1 | Retired | D2 (creation is SIMPL-22686, SIMPL-22924, D14) | none | none |
| SIMPL-5123 | AC2 | Retired | D2 | none | none |
| SIMPL-5123 | AC3 | Retired | D2 | none | none |
| SIMPL-5152 | AC1 | Implemented as decided | D1 (POST /v1/onboardingRequests/{id}/comments), D10 | be/api/RequestController, be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5152 | AC2 | Implemented | none | be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5152 | AC3 | Implemented | D5, D26 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-5152 | AC4 | Implemented as decided | D5 (malformed id 400, unknown id 404) | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-5152 | AC5 | Implemented | D25 | be/domain/PlainText, be/request/RequestService | DR.Values.hasText |
| SIMPL-5152 | AC6 | Implemented | none | be/request/RequestService, be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5152 | AC7 | Implemented as decided | D6 (404, not 403) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC1 | Implemented as decided | D1 (POST /v1/onboardingRequests/{id}/documents), D10 | be/request/DocumentService | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC2 | Implemented | D4 | be/common/GlobalExceptionHandler | AP.problemFormat |
| SIMPL-5190 | AC3 | Implemented | D11 | be/request/DocumentService | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC4 | Implemented | D31 | be/api/Bodies | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC5 | Implemented | D25 | be/api/Bodies | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC6 | Implemented as decided | D11 (mime type must be one of the managed list) | be/request/DocumentService | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC7 | Implemented | none | be/request/DocumentService | RL.revisionRejectAndOwnership |
| SIMPL-5190 | AC8 | Implemented as decided | D5 (unknown request 404; unknown mime type 400) | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-5190 | AC9 | Implemented | D4 | be/common/GlobalExceptionHandler, be/common/ProblemErrorController | AP.containerErrorsArePoblems |
| SIMPL-5193 | AC1 | Implemented as decided | D10 (upload only in IN_PROGRESS) | be/request/DocumentService | RL.revisionRejectAndOwnership |
| SIMPL-5193 | AC2 | Implemented as decided | D11 (PATCH /v1/onboardingRequests/{id}/documents) | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-5193 | AC3 | Implemented | D4 | be/common/GlobalExceptionHandler | AP.problemFormat |
| SIMPL-5193 | AC4 | Implemented as decided | D11 (body id, filename, content; mime type comes from the slot) | be/api/Bodies | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC5 | Implemented as decided | D11 | be/api/Bodies | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC6 | Implemented | D11 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC7 | Implemented as decided | D11 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC8 | Implemented | D11 | be/domain/ContentSignature | DR.Values.contentSignatures, RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC9 | Implemented | none | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC10 | Implemented | D11 | be/request/DocumentService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5193 | AC11 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-5236 | AC1 | Implemented as decided | D1 (GET /v1/onboardingRequests/{id}) | be/api/RequestController | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5236 | AC2 | Retired | D2 | none | none |
| SIMPL-5236 | AC3 | Retired | D2 (deletion is SIMPL-31514, D13) | none | none |
| SIMPL-5236 | AC4 | Implemented as decided | D14 (POST /tier1/v2/onboardingRequests) | be/api/Tier1Controller | RL.creationRulesAndLimits |
| SIMPL-5236 | AC5 | Implemented | D16 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-5236 | AC6 | Implemented | D6 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-5236 | AC7 | Implemented | D5, D26 | be/security/SecurityConfig | AP.orderOfChecks, smoke.sh |
| SIMPL-5236 | AC8 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-5504 | AC1 | Implemented as decided | D7 ('new' = IN_REVIEW), D17 | be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-5504 | AC2 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks, smoke.sh |
| SIMPL-5504 | AC3 | Implemented as decided | D5 (409 invalidState) | be/domain/RequestStateMachine | DR.StateMachine.notaryCannotApproveOrRejectOutsideReview, RL.revisionRejectAndOwnership |
| SIMPL-5504 | AC4 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-5504 | AC5 | Implemented as decided | D5, D7 (later changes answer 409) | be/domain/RequestStateMachine | DR.StateMachine.finalStatesAllowNoTransition |
| SIMPL-5505 | AC1 | Implemented as decided | D7 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-5505 | AC2 | Implemented | D25 | be/api/Bodies | RL.revisionRejectAndOwnership |
| SIMPL-5505 | AC3 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-5505 | AC4 | Implemented as decided | D5 (409) | be/domain/RequestStateMachine | DR.StateMachine.notaryCannotApproveOrRejectOutsideReview |
| SIMPL-5505 | AC5 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-5505 | AC6 | Implemented as decided | D5, D7 | be/domain/RequestStateMachine | DR.StateMachine.finalStatesAllowNoTransition |
| SIMPL-5691 | AC1 | Retired | D2 (timeframe on templates: SIMPL-9745, D12) | none | none |
| SIMPL-5691 | AC2 | Retired | D2 | none | none |
| SIMPL-5691 | AC3 | Retired | D2 | none | none |
| SIMPL-5691 | AC4 | Retired | D2 | none | none |
| SIMPL-5691 | AC5 | Retired | D2 | none | none |
| SIMPL-5691 | AC6 | Retired | D2 | none | none |
| SIMPL-5691 | AC7 | Retired | D2 | none | none |
| SIMPL-5693 | AC1 | Retired | D2 (replaced by SIMPL-22405) | none | none |
| SIMPL-5693 | AC2 | Retired | D2 | none | none |
| SIMPL-5693 | AC3 | Retired | D2 | none | none |
| SIMPL-5693 | AC4 | Retired | D2 | none | none |
| SIMPL-5693 | AC5 | Retired | D2 | none | none |
| SIMPL-5698 | AC1 | Implemented as decided | D14 (form asks participant type; documents follow on the detail page) | ui/views/CreateRequest.vue | PW |
| SIMPL-5698 | AC2 | Implemented as decided | D9, D14 (create, upload, then submit) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-5698 | AC3 | Implemented | SIMPL-10821 ('Missing mandatory documents') | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-5698 | AC4 | UI only | none | ui/views/CreateRequest.vue | PW |
| SIMPL-5698 | AC5 | UI only | D14, D4 (ErrorBox shows the problem detail; story text not used) | ui/views/CreateRequest.vue, ui/components/ErrorBox.vue | RL.creationRulesAndLimits, PW |
| SIMPL-6248 | AC1 | Implemented as decided | D12, E6 (number plus unit; ONBOARDING_EXPIRY_JOB_INTERVAL) | be/jobs/LifecycleJobs, be/domain/ExpiryPolicy | DR.Values.expiryUsesHourLengthAndOnlyInProgress, RL.expiryRejectsAndRetentionDeletes |
| SIMPL-6248 | AC2 | Implemented | D12 | be/jobs/LifecycleJobs | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-6248 | AC3 | Implemented | D12 ('Closed due to inactivity') | be/jobs/LifecycleJobs | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-6248 | AC4 | Implemented | Q7 (database lock) | be/jobs/JobRunner | none |
| SIMPL-6248 | AC5 | Implemented | Q8 | be/jobs/JobRunner | none |
| SIMPL-6270 | AC1 | Implemented as decided | D1 (POST .../requestRevision), D7 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-6270 | AC2 | Implemented as decided | D5 (409 invalidState) | be/domain/RequestStateMachine | DR.StateMachine.singleStatusActions, RL.revisionRejectAndOwnership |
| SIMPL-6270 | AC3 | Implemented as decided | D5 (403) | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-6270 | AC4 | Implemented as decided | D5 (409) | be/domain/RequestStateMachine | DR.StateMachine.finalStatesAllowNoTransition |
| SIMPL-6270 | AC5 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-6273 | AC1 | Implemented | D7 | be/domain/RequestStateMachine, be/request/StatusChanger | DR.StateMachine.allowedTransitions, DR.StateMachine.eachTransitionHasExactlyOneSource |
| SIMPL-6273 | AC2 | Implemented | D7 (lastStatusUpdateTimestamp) | be/request/StatusChanger | RL.searchFiltersAndPaging |
| SIMPL-6275 | AC1 | Retired | D2 (replaced by SIMPL-10821) | none | none |
| SIMPL-6275 | AC2 | Retired | D2; message carries over to SIMPL-10821 (see C1 there) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-6275 | AC3 | Retired | D2 | none | none |
| SIMPL-6275 | AC4 | Retired | D2; status rule carries over to SIMPL-10821 (see C2 there) | be/domain/RequestStateMachine | DR.StateMachine.singleStatusActions |
| SIMPL-6275 | AC5 | Retired | D2 | none | none |
| SIMPL-6275 | AC6 | Retired | D2 | none | none |
| SIMPL-6275 | AC7 | Retired | D2 | none | none |
| SIMPL-6283 | AC1 | UI only | D7 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-6283 | AC2 | Not built | no confirmation on revision | none | none |
| SIMPL-6283 | AC3 | Implemented | D7 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-6283 | AC4 | UI only | none (message 'Revision requested') | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-6283 | AC5 | Implemented as decided | the button is hidden, not disabled, outside IN_REVIEW | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-6283 | AC6 | Implemented | D10 (409 outside IN_REVIEW) | be/request/RequestService, ui/views/NotaryRequestDetail.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-6284 | AC1 | UI only | D7 | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-6284 | AC2 | Not built | no confirmation on submit | none | none |
| SIMPL-6284 | AC3 | Implemented | D7, D8, D9 | be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-6284 | AC4 | UI only | none | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-6284 | AC5 | Implemented as decided | button stays enabled; the API answers 'Missing mandatory documents' | be/request/RequestService, ui/views/ApplicantRequestDetail.vue | RL.createUploadSubmitApproveAndCredential, PW |
| SIMPL-6284 | AC6 | UI only | D12 | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-6284 | AC7 | Implemented as decided | hidden, not disabled | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-6284 | AC8 | Implemented | D10 (409 outside IN_PROGRESS) | be/request/RequestService, ui/components/Documents.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-6362 | AC1 | Implemented as decided | D1 (POST .../evaluateFaultRules), D8 | be/request/RequestService, be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-6362 | AC2 | Implemented | D4 (400 preconditionNotMet, exact story text) | be/request/RequestService, be/common/Messages | none |
| SIMPL-6364 | AC1 | Implemented | D22 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-6364 | AC2 | Implemented | D22 | be/template/RuleService, be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-6364 | AC3 | Implemented | D22 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-6364 | AC4 | Implemented | D22 (https, no user info, allowed host) | be/domain/ValidationUriPolicy | DR.Values.validationUriPolicy, DR.Values.emptyAllowListRefusesEverything, TR.ruleCrudAndValidation |
| SIMPL-6364 | AC5 | Implemented | 'The rule type cannot be modified' | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-6364 | AC6 | Implemented | D5, D26 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-6620 | AC1 | Retired | D2 (business log D29 replaces the event log) | none | none |
| SIMPL-7923 | AC1 | UI only | none (text 'No validation rules.') | ui/views/Rules.vue | PW |
| SIMPL-7923 | AC2 | UI only | none | ui/views/Rules.vue | TR.ruleCrudAndValidation, PW |
| SIMPL-7923 | AC3 | Not built | no specific message; the document select is empty | ui/views/Rules.vue | none |
| SIMPL-7923 | AC4 | Implemented as decided | no separate edit mode; the create form is always shown | ui/views/Rules.vue | PW |
| SIMPL-7923 | AC5 | UI only | D22 | ui/views/Rules.vue | PW |
| SIMPL-7923 | AC6 | UI only | D22, D24 (field names) | ui/views/Rules.vue | PW |
| SIMPL-7923 | AC7 | Not built | rule editing is API only | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-7923 | AC8 | Not built | rule editing is API only; create works | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-7924 | AC1 | Implemented | D8, D9 | be/request/RequestService, be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-7924 | AC2 | Implemented as decided | D9 (200 with body) | be/request/RequestService | TR.evaluationOutcomes |
| SIMPL-7924 | AC3 | Implemented as decided | D5 (409) | be/domain/RequestStateMachine | DR.StateMachine.singleStatusActions |
| SIMPL-7924 | AC4 | Implemented | D8 (snapshot of active rules only) | be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-7928 | AC1 | Implemented | D17 | be/template/TemplateService | TR.templateCrud |
| SIMPL-7928 | AC2 | Implemented | D17 | be/template/TemplateService, be/integration/SecurityAttributesClient | TR.templateCrud |
| SIMPL-7928 | AC3 | Implemented | D4 | be/template/TemplateService | TR.templateCrud |
| SIMPL-7928 | AC4 | Implemented | D4, D31 | be/common/GlobalExceptionHandler | AP.problemFormat |
| SIMPL-7928 | AC5 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-7929 | AC1 | Implemented | D17 | be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-7929 | AC2 | Implemented | D17 (only in IN_REVIEW) | be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-7929 | AC3 | Implemented | D17 | be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-7929 | AC4 | Implemented | D17 | be/request/ApprovalService | RL.approvalCompensatesWhenAttributeAssignmentFails |
| SIMPL-7929 | AC5 | Implemented as decided | D4 (problem type invalidInput, not '/error/invalid-identity-attribute') | be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-7929 | AC6 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-8226 | AC1 | UI only | D8 | ui/views/NotaryRequestDetail.vue | TR.evaluationOutcomes, PW |
| SIMPL-8226 | AC2 | Implemented as decided | the button shows in every IN_REVIEW request; the API answers 400 when no FAULT executions exist | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-8226 | AC3 | Implemented as decided | as AC2 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-8227 | AC1 | UI only | D17 (codes typed in a comma-separated field) | ui/views/TemplateEdit.vue | PW |
| SIMPL-8227 | AC2 | Not built | no 'Edit Attributes' or 'Add Attribute' pop-up | none | none |
| SIMPL-8227 | AC3 | Not built | no pop-up | none | none |
| SIMPL-8227 | AC4 | UI only | save stores the codes | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-8227 | AC5 | UI only | remove a code and save | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-8228 | AC1 | UI only | D17 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-8228 | AC2 | Not built | no pop-up; codes are typed | none | none |
| SIMPL-8228 | AC3 | UI only | D17 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-8228 | AC4 | UI only | D17 | ui/views/NotaryRequestDetail.vue, be/request/ApprovalService | RL.createUploadSubmitApproveAndCredential, PW |
| SIMPL-8228 | AC5 | UI only | D17 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-8228 | AC6 | Not built | no warning pop-up on approve | none | none |
| SIMPL-8228 | AC7 | Not built | no warning pop-up on approve | none | none |
| SIMPL-8410 | AC1 | Implemented as decided | D1 (POST /v1/onboardingProcedureTemplates) | be/template/TemplateService | TR.templateCrud |
| SIMPL-8410 | AC2 | Implemented as decided | D1 | be/template/TemplateService | TR.templateCrud |
| SIMPL-8410 | AC3 | Implemented as decided | D1 | be/template/TemplateMapper | TR.templateCrud |
| SIMPL-8499 | AC1 | Implemented | D8 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-8499 | AC2 | Implemented | D8 | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-8499 | AC3 | Implemented | D8 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-8499 | AC4 | Implemented | D4 | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-8499 | AC5 | Implemented | D8, D16 | be/template/RuleValidator | DR.Evaluation.ruleTreeDepthChildrenAndDocuments, TR.ruleCrudAndValidation |
| SIMPL-8499 | AC6 | Implemented | 'The rule type cannot be modified' | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-8499 | AC7 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-8500 | AC1 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC2 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC3 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC4 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC5 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC6 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC7 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC8 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC9 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC10 | Not built | no composite rule UI (the API limit is tested) | be/template/RuleValidator | DR.Evaluation.ruleTreeDepthChildrenAndDocuments |
| SIMPL-8500 | AC11 | Not built | no composite rule UI | none | none |
| SIMPL-8500 | AC12 | Not built | no composite rule UI | none | none |
| SIMPL-8887 | AC1 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-8887 | AC2 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-8887 | AC3 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-9745 | AC1 | Implemented as decided | D12 (HOUR, DAY, YEAR; 1 to 1000), D1 | be/template/TemplateService, be/domain/ExpirationTimeUnit | DR.Values.timeUnits, TR.templateCrud |
| SIMPL-9745 | AC2 | Implemented as decided | D12, D1 | be/template/TemplateService | TR.templateCrud |
| SIMPL-9745 | AC3 | Implemented as decided | D12, D1 | be/template/TemplateMapper | TR.templateCrud |
| SIMPL-9746 | AC1 | Implemented as decided | D12 (HOUR, DAY, YEAR) | ui/views/TemplateEdit.vue | PW |
| SIMPL-9746 | AC2 | UI only | D12 | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-9746 | AC3 | UI only | D12 | ui/views/Templates.vue | PW |
| SIMPL-10115 | AC1 | Implemented | E6 (ONBOARDING_RETENTION_PERIOD, ONBOARDING_RETENTION_JOB_INTERVAL) | be/jobs/LifecycleJobs | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-10115 | AC2 | Implemented as decided | D13, SIMPL-24269 (account removed only without other open requests) | be/jobs/LifecycleJobs, be/request/AccountService | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-10115 | AC3 | Implemented | Q7 (database lock) | be/jobs/JobRunner | none |
| SIMPL-10115 | AC4 | Implemented | Q8 | be/jobs/JobRunner | none |
| SIMPL-10510 | AC1 | Implemented | D8 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-10510 | AC2 | Implemented | D8 | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-10510 | AC3 | Implemented | none | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-10510 | AC4 | Implemented | D4 | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-10510 | AC5 | Implemented | 'The rule type cannot be modified' | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-10510 | AC6 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-10511 | AC1 | UI only | none (text 'No validation rules.') | ui/views/Rules.vue | PW |
| SIMPL-10511 | AC2 | UI only | none | ui/views/Rules.vue | PW |
| SIMPL-10511 | AC3 | Not built | no specific message | ui/views/Rules.vue | none |
| SIMPL-10511 | AC4 | Implemented as decided | no separate edit mode | ui/views/Rules.vue | PW |
| SIMPL-10511 | AC5 | UI only | none | ui/views/Rules.vue | PW |
| SIMPL-10511 | AC6 | UI only | D24 | ui/views/Rules.vue | PW |
| SIMPL-10511 | AC7 | Not built | rule editing is API only | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-10511 | AC8 | Not built | rule editing is API only; create works | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-10611 | AC1 | Implemented | D8 | be/domain/EvaluationOutcome | DR.Evaluation.noApprovalRuleMeansReview, TR.evaluationOutcomes |
| SIMPL-10611 | AC2 | Implemented as decided | D8, D17 (auto approval also needs identity attributes) | be/domain/EvaluationOutcome, be/request/ApprovalService | DR.Evaluation.allSuccessWithApprovalRuleAndAttributesApproves, DR.Evaluation.noIdentityAttributeMeansReview, TR.evaluationOutcomes |
| SIMPL-10611 | AC3 | Implemented as decided | D8 (ERROR is FAULT) | be/domain/EvaluationOutcome | DR.Evaluation.faultGoesToReview, TR.evaluationOutcomes |
| SIMPL-10611 | AC4 | Implemented | D8 | be/domain/EvaluationOutcome | DR.Evaluation.optionalRejectedMeansReviewNeverApproval |
| SIMPL-10611 | AC5 | Implemented | D8 | be/domain/EvaluationOutcome | DR.Evaluation.requiredRejectedWinsOverEverything, TR.evaluationOutcomes |
| SIMPL-10820 | AC1 | Implemented as decided | D9 (200 with body), D8 | be/request/RequestService, be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-10820 | AC2 | Implemented as decided | D9, D8 | be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-10820 | AC3 | Implemented as decided | D9, D8 | be/evaluation/EvaluationService | TR.evaluationOutcomes |
| SIMPL-10820 | AC4 | Implemented as decided | D5 (409) | be/domain/RequestStateMachine | DR.StateMachine.singleStatusActions |
| SIMPL-10821 | AC1 | Implemented as decided | D9 (200 with body) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential, smoke.sh |
| SIMPL-10821 | AC2 | Implemented as decided | D5 (409) | be/domain/RequestStateMachine | DR.StateMachine.singleStatusActions |
| SIMPL-10821 | C1 (from 6275 AC2) | Implemented | D2 ('Missing mandatory documents') | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-10821 | C2 (from 6275 AC4) | Implemented as decided | D2, D10, D5 (409, not 400) | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-12206 | AC1 | Implemented | E6 (ONBOARDING_STUCK_JOB_INTERVAL) | be/jobs/LifecycleJobs | none |
| SIMPL-12206 | AC2 | Implemented as decided | D8, E6 (ONBOARDING_EVALUATION_TIMEOUT; open executions become FAULT) | be/jobs/LifecycleJobs | none |
| SIMPL-12206 | AC3 | Implemented | Q7 (one transaction per request) | be/jobs/JobRunner, be/jobs/LifecycleJobs | none |
| SIMPL-13256 | AC1 | Not built | no revision hint in the pop-up | none | none |
| SIMPL-13256 | AC2 | Not built | no hint next to the document | none | none |
| SIMPL-13256 | AC3 | Not built | no hint | none | none |
| SIMPL-13257 | AC1 | Not built | no hint for the applicant | none | none |
| SIMPL-13257 | AC2 | UI only | D10 | ui/components/Documents.vue | PW |
| SIMPL-15909 | AC1 | Retired | D3 | none | none |
| SIMPL-15909 | AC2 | Retired | D3 | none | none |
| SIMPL-15909 | AC3 | Retired | D3 | none | none |
| SIMPL-18234 | AC1 | UI only | D25 | ui/views/TemplateEdit.vue | PW |
| SIMPL-18234 | AC2 | UI only | D25 | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-18234 | AC3 | UI only | none | ui/views/TemplateEdit.vue | PW |
| SIMPL-18234 | AC4 | UI only | none | ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-18234 | AC5 | Not built | warning text not shown | none | none |
| SIMPL-18234 | AC6 | UI only | none | ui/views/Templates.vue | PW |
| SIMPL-18235 | AC1 | Implemented | D25 | be/template/TemplateService | TR.templateCrud |
| SIMPL-18235 | AC2 | Implemented | D25 | be/template/TemplateService | TR.templateCrud |
| SIMPL-18235 | AC3 | Implemented | D25 | be/template/TemplateService | TR.templateCrud |
| SIMPL-18235 | AC4 | Implemented | D25 | be/template/TemplateService | TR.templateCrud |
| SIMPL-18235 | AC5 | Implemented | D16, D25 | be/api/Bodies | TR.templateCrud |
| SIMPL-18329 | AC1 | UI only | D25 | ui/views/ApplicantRequestDetail.vue | RL.createUploadSubmitApproveAndCredential, PW |
| SIMPL-18603 | AC1 | Retired | D3 | none | none |
| SIMPL-18603 | AC2 | Retired | D3 | none | none |
| SIMPL-18603 | AC3 | Retired | D3 | none | none |
| SIMPL-18603 | AC4 | Retired | D3 | none | none |
| SIMPL-18603 | AC5 | Retired | D3 | none | none |
| SIMPL-18671 | AC1 | Retired | D2 (participant page of another component) | none | none |
| SIMPL-18671 | AC2 | Retired | D2 | none | none |
| SIMPL-18671 | AC3 | Retired | D2 | none | none |
| SIMPL-18671 | AC4 | Retired | D2 | none | none |
| SIMPL-18911 | AC1 | Implemented as decided | D5 (409 resourceInUse 'A validation rule uses the removed document template', shown by ErrorBox) | be/template/TemplateService, ui/views/TemplateEdit.vue | TR.templateCrud, PW |
| SIMPL-19809 | AC1 | Implemented as decided | D1 (GET /v1/onboardingRequests/{id}) | be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-19809 | AC2 | Implemented | none (field absent) | be/request/RequestMapper | none |
| SIMPL-19832 | AC1 | Implemented | D20 (SMTP after commit, 3 retries) | be/notification/NotificationService | RL.createUploadSubmitApproveAndCredential (mail sent; content not asserted) |
| SIMPL-19832 | AC2 | Implemented | D20 | be/notification/NotificationService | none |
| SIMPL-19833 | AC1 | Implemented | D20 | be/notification/NotificationService | RL.createUploadSubmitApproveAndCredential (mail sent; content not asserted) |
| SIMPL-19833 | AC2 | Implemented | D20 | be/notification/NotificationService | none |
| SIMPL-19833 | AC3 | Implemented | D20 | be/notification/NotificationService | none |
| SIMPL-19833 | AC4 | Implemented | D20 | be/notification/NotificationService | none |
| SIMPL-19833 | AC5 | Implemented | D20 | be/notification/NotificationService | none |
| SIMPL-19833 | AC6 | Implemented as decided | D12 (mail announces the rejection, not a deletion) | be/notification/NotificationService, be/jobs/LifecycleJobs | none |
| SIMPL-20243 | AC1 | UI only | D24 | ui/components/Documents.vue | PW |
| SIMPL-20243 | AC2 | UI only | D10 (fetch button in IN_PROGRESS; label differs) | ui/components/Documents.vue | PW |
| SIMPL-20243 | AC3 | UI only | none | ui/components/Documents.vue | RL.eidasDocumentFetch, PW |
| SIMPL-20243 | AC4 | UI only | none (attributes shown inline, not in a pop-up) | ui/components/Documents.vue | RL.eidasDocumentFetch, PW |
| SIMPL-20243 | AC5 | Implemented as decided | E1 (the API answers 409 with this text on fetch; no note before) | be/request/DocumentService, ui/components/ErrorBox.vue | RL.eidasDocumentFetch, PW |
| SIMPL-20243 | AC6 | UI only | D4 | ui/components/ErrorBox.vue | PW |
| SIMPL-20243 | AC7 | UI only | D4 | ui/components/ErrorBox.vue | PW |
| SIMPL-20249 | AC1 | Implemented as decided | D1, E6 (stub /t1auth/eidas/{userId}) | be/request/DocumentService, be/integration/Tier1AuthClient | RL.eidasDocumentFetch |
| SIMPL-20249 | AC2 | Implemented | E1 (409 authenticationMethodNotAllowed) | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20249 | AC3 | Implemented | D4 | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20249 | AC4 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20249 | AC5 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20250 | AC1 | UI only | D24 | ui/views/Rules.vue | PW |
| SIMPL-20250 | AC2 | Not built | no hint; the API refuses a rule without an eIDAS slot | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-20250 | AC3 | UI only | D24 | ui/views/Rules.vue | PW |
| SIMPL-20250 | AC4 | UI only | D24 (fields present, labels differ) | ui/views/Rules.vue | PW |
| SIMPL-20250 | AC5 | UI only | none | ui/views/Rules.vue | PW |
| SIMPL-20250 | AC6 | Not built | rule editing is API only | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-20250 | AC7 | UI only | none | ui/views/Rules.vue | TR.ruleCrudAndValidation, PW |
| SIMPL-20250 | AC8 | Not built | the UI has no eIDAS feature switch | none | none |
| SIMPL-20250 | AC9 | Not built | the UI has no eIDAS feature switch | none | none |
| SIMPL-20251 | AC1 | Implemented as decided | D24 (OpenAPI field names) | be/template/RuleValidator | TR.ruleCrudAndValidation |
| SIMPL-20251 | AC2 | Implemented | D24 | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-20251 | AC3 | Implemented | 'The rule type cannot be modified' | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-20251 | AC4 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20251 | AC5 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20251 | AC6 | Implemented | D4 (403 featureDisabled 'eIDAS Login feature disabled') | be/template/RuleValidator | none |
| SIMPL-20251 | AC7 | Implemented as decided | E6 (ONBOARDING_EIDAS_ENABLED, default true in this build, set in docker-compose.yml) | docker-compose.yml, be/config/OnboardingProperties | none |
| SIMPL-20516 | AC1 | UI only | D24 (document type select) | ui/views/TemplateEdit.vue | PW |
| SIMPL-20516 | AC2 | UI only | none (no prefilled texts) | ui/views/TemplateEdit.vue | PW |
| SIMPL-20516 | AC3 | Implemented as decided | the API answers 409 on a second eIDAS slot; the UI does not disable the item | be/template/TemplateService | TR.templateCrud |
| SIMPL-20516 | AC4 | Not built | the UI has no eIDAS feature switch | none | none |
| SIMPL-20516 | AC5 | Not built | the UI has no eIDAS feature switch | none | none |
| SIMPL-20517 | AC1 | UI only | D24 ('User Upload') | ui/labels.ts, ui/views/TemplateEdit.vue | PW |
| SIMPL-20519 | AC1 | Implemented | D24 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20519 | AC2 | Implemented | D24 (409 duplicateResource, story text) | be/template/TemplateService | TR.templateCrud |
| SIMPL-20519 | AC3 | Implemented | D24 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20519 | AC4 | Implemented | D4 (403 featureDisabled) | be/template/TemplateService | none |
| SIMPL-20519 | AC5 | Implemented | D4 | be/template/TemplateService | none |
| SIMPL-20519 | AC6 | Implemented as decided | E6 (see SIMPL-20251 AC7) | docker-compose.yml | none |
| SIMPL-20532 | AC1 | Implemented | D24 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC2 | Implemented | default UPLOAD | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC3 | Implemented | D4 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC4 | Implemented | none | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC5 | Implemented | 'The type of an existing document template cannot be changed' | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC6 | Implemented | D4 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20532 | AC7 | Implemented | D4 | be/template/TemplateService | TR.templateCrud |
| SIMPL-20596 | AC1 | Implemented | D24 | be/request/DocumentService, be/evaluation/EidasDocument | RL.eidasDocumentFetch |
| SIMPL-20596 | AC2 | Implemented | D24 | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20596 | AC3 | Implemented | story text | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20596 | AC4 | Implemented | story text | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20596 | AC5 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-20596 | AC6 | Implemented | story text | be/request/DocumentService | RL.eidasDocumentFetch |
| SIMPL-20596 | AC7 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20596 | AC8 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20623 | AC1 | Implemented | D24 | be/evaluation/RuleEngine, be/domain/EidasAttributeCondition | DR.Values.eidasConditions |
| SIMPL-20623 | AC2 | Implemented | D24 | be/evaluation/RuleEngine | DR.Values.eidasConditions |
| SIMPL-20623 | AC3 | Implemented | D24 | be/evaluation/RuleEngine | DR.Values.eidasConditions |
| SIMPL-20623 | AC4 | Implemented | D24 | be/evaluation/RuleEngine | DR.Values.eidasConditions |
| SIMPL-20623 | AC5 | Implemented as decided | D8 (ERROR is FAULT) | be/evaluation/EvaluationService | DR.Evaluation.faultGoesToReview |
| SIMPL-20636 | AC1 | Retired | D2 | none | none |
| SIMPL-20636 | AC2 | Retired | D2 | none | none |
| SIMPL-20636 | AC3 | Retired | D2 | none | none |
| SIMPL-20636 | AC4 | Retired | D2 | none | none |
| SIMPL-20636 | AC5 | Retired | D2 | none | none |
| SIMPL-20636 | AC6 | Retired | D2 | none | none |
| SIMPL-20637 | AC1 | Implemented as decided | D1 (GET /v1/eidasAttributes), D24 | be/api/ReferenceController, be/reference/EidasCatalogue | AP.referenceData |
| SIMPL-20637 | AC2 | Implemented | D5 | be/security/SecurityConfig | AP.referenceData |
| SIMPL-20637 | AC3 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-20637 | AC4 | Implemented | D4 (403 featureDisabled) | be/api/ReferenceController | none |
| SIMPL-20637 | AC5 | Implemented as decided | E6 (see SIMPL-20251 AC7) | docker-compose.yml | none |
| SIMPL-21599 | AC1 | UI only | none (attributes shown inline) | ui/components/Documents.vue | RL.eidasDocumentFetch, PW |
| SIMPL-21602 | AC1 | Retired | deprecated by SIMPL-22924 | none | none |
| SIMPL-21602 | AC2 | Retired | deprecated by SIMPL-22924 | none | none |
| SIMPL-21602 | AC3 | Retired | deprecated by SIMPL-22924 | none | none |
| SIMPL-21602 | AC4 | Retired | deprecated by SIMPL-22924 | none | none |
| SIMPL-21602 | AC5 | Retired | D2, deprecated by SIMPL-22677 | none | none |
| SIMPL-21602 | AC6 | Implemented | D14, D5 | be/api/Tier1Controller, be/security/SecurityConfig | RL.creationRulesAndLimits |
| SIMPL-21602 | AC7 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-21602 | AC8 | Implemented | D14, E6 ('A role request of the caller is pending') | be/request/RequestService, be/integration/UsersRolesClient | RL.creationRulesAndLimits |
| SIMPL-21608 | AC1 | Retired | deprecated by SIMPL-22684 | none | none |
| SIMPL-21608 | AC2 | Retired | deprecated by SIMPL-22684 | none | none |
| SIMPL-21608 | AC3 | Implemented as decided | SIMPL-23302, SIMPL-31308 (organisation name, participant type, contact e-mail only) | ui/views/CreateRequest.vue | PW |
| SIMPL-21608 | AC4 | Implemented as decided | D15 (lands on the request list) | ui/router.ts | PW |
| SIMPL-21608 | AC5 | Implemented as decided | D15 (several requests allowed; creation page open) | ui/views/CreateRequest.vue | PW |
| SIMPL-21608 | AC6 | Retired | deprecated by SIMPL-24271 | none | none |
| SIMPL-21608 | AC7 | UI only | D14 | ui/views/CreateRequest.vue | RL.creationRulesAndLimits, PW |
| SIMPL-22405 | AC1 | Implemented | D12 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC2 | Implemented | D18 | be/request/RequestService, be/domain/CredentialIdPolicy | RL.createUploadSubmitApproveAndCredential |
| SIMPL-22405 | AC3 | Implemented | D12, D18 | be/domain/CredentialIdPolicy, be/domain/ExpiryPolicy | DR.Values.credentialIdMustDecodeTo48Bytes, RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC4 | Implemented | D31 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC5 | Implemented | D5 | be/common/GlobalExceptionHandler | AP.orderOfChecks |
| SIMPL-22405 | AC6 | Implemented | D18 | be/domain/CredentialIdPolicy | RL.createUploadSubmitApproveAndCredential |
| SIMPL-22405 | AC7 | Implemented | 'Only the NOTARY may change the expiration timeframe' | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC8 | Implemented | none | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC9 | Implemented | D5 | be/common/GlobalExceptionHandler | AP.orderOfChecks |
| SIMPL-22405 | AC10 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC11 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-22405 | AC12 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-22405 | AC13 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks, smoke.sh |
| SIMPL-22405 | AC14 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-22676 | AC1 | Implemented as decided | no public info page; login lands on the list; empty text is 'No onboarding requests found.' | ui/views/ApplicantRequests.vue | PW |
| SIMPL-22676 | AC2 | UI only | D16 (columns and paging; no filter or sort controls on this list) | ui/views/ApplicantRequests.vue | RL.searchFiltersAndPaging, PW |
| SIMPL-22676 | AC3 | UI only | none (row link, no eye icon) | ui/views/ApplicantRequests.vue | PW |
| SIMPL-22676 | AC4 | Not built | no legacy route redirects | none | none |
| SIMPL-22676 | AC5 | UI only | D6 (API 404 shown by ErrorBox) | ui/views/ApplicantRequestDetail.vue | RL.revisionRejectAndOwnership, PW |
| SIMPL-22676 | AC6 | UI only | none | ui/views/CreateRequest.vue | PW |
| SIMPL-22677 | AC1 | Implemented | D15 | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-22677 | AC2 | Implemented | D15 (409 duplicateResource, story text; cap 10 answers 409 limitReached) | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-22684 | AC1 | Not built | no public info page | none | none |
| SIMPL-22684 | AC2 | Implemented as decided | D3, E1 (Keycloak login page) | ui/auth.ts, keycloak/ | none |
| SIMPL-22684 | AC3 | Implemented as decided | D3 (Keycloak registration, not this component) | keycloak/ | none |
| SIMPL-22684 | AC4 | Implemented as decided | D3 | keycloak/ | none |
| SIMPL-22684 | AC5 | Implemented as decided | D3, D15 (lands on the request list) | ui/router.ts | none |
| SIMPL-22684 | AC6 | Implemented as decided | D3, D15 | ui/router.ts | none |
| SIMPL-22684 | AC7 | UI only | D14 | ui/views/CreateRequest.vue | PW |
| SIMPL-22684 | AC8 | UI only | D14 | ui/views/CreateRequest.vue | RL.creationRulesAndLimits, PW |
| SIMPL-22684 | AC9 | UI only | none | ui/views/CreateRequest.vue | PW |
| SIMPL-22686 | AC1 | Implemented | D14, E1 (APPLICANT role via Keycloak admin API) | be/request/RequestService, be/integration/KeycloakAdminClient | RL.createUploadSubmitApproveAndCredential, RL.creationRulesAndLimits |
| SIMPL-22686 | AC2 | Implemented | D14 | be/api/Bodies | RL.creationRulesAndLimits |
| SIMPL-22686 | AC3 | Retired | deprecated by SIMPL-22677 | none | none |
| SIMPL-22686 | AC4 | Implemented | D5, D14 | be/security/SecurityConfig | RL.creationRulesAndLimits |
| SIMPL-22686 | AC5 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-22686 | AC6 | Implemented | D14, E6 | be/integration/UsersRolesClient | RL.creationRulesAndLimits |
| SIMPL-22924 | AC1 | Implemented as decided | D14 (applicant fields come from the token; body fields ignored) | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-22924 | AC2 | Implemented | D14 | be/api/Bodies | RL.creationRulesAndLimits |
| SIMPL-22924 | AC3 | Implemented | D14 | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-23296 | AC1 | Implemented as decided | E1 (path /tier1/v2/user; authProvider claim, absent = SIMPL_AUTH) | be/api/Tier1Controller, be/security/CurrentUser | DR.Values.authProviderClaim, RL.eidasDocumentFetch |
| SIMPL-23296 | AC2 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-23296 | AC3 | Implemented as decided | D4 (answer comes from the token; 500 internalError only on a fault) | be/common/GlobalExceptionHandler | AP.containerErrorsArePoblems |
| SIMPL-23302 | AC1 | UI only | D14 | ui/views/CreateRequest.vue | PW |
| SIMPL-23302 | AC2 | Implemented | D14 | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-23304 | AC1 | Not built | no public info page | none | none |
| SIMPL-23304 | AC2 | Not built | no legacy route redirects | none | none |
| SIMPL-23304 | AC3 | Not built | no legacy route redirects | none | none |
| SIMPL-23304 | AC4 | Not built | no legacy route redirects | none | none |
| SIMPL-23307 | AC1 | Implemented as decided | D14 (template id ignored; keyed by participantType.value) | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-23307 | AC2 | Implemented as decided | D14 (as AC1) | be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-24176 | AC1 | Implemented as decided | D5 (409 resourceInUse, not 422) | be/template/TemplateService | TR.templateCrud |
| SIMPL-24262 | AC1 | Implemented as decided | D5 (rule in use answers 409; delete works for unused rules) | ui/views/Rules.vue, be/template/RuleService | TR.ruleCrudAndValidation, PW |
| SIMPL-24263 | AC1 | Implemented as decided | D5 (409 resourceInUse 'The validation rule is used by an onboarding request'; requests keep a snapshot, D8) | be/template/RuleService | TR.ruleCrudAndValidation |
| SIMPL-24263 | AC2 | Implemented as decided | OpenAPI wording: bulk PUT keeps rules not in the list | be/template/RuleService | none |
| SIMPL-24263 | AC3 | Implemented as decided | D36 (contract changes listed in the decision, OpenAPI files not edited here) | work/docs/api-notes.md | none |
| SIMPL-24267 | AC1 | Implemented | D6, D16 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-24267 | AC2 | Implemented | D6 | be/request/RequestSearch | RL.searchFiltersAndPaging |
| SIMPL-24268 | AC1 | UI only | none | ui/views/NotaryRequests.vue | RL.searchFiltersAndPaging, PW |
| SIMPL-24268 | AC2 | UI only | none | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-24269 | AC1 | Implemented | D13 | be/jobs/LifecycleJobs, be/request/AccountService | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-24269 | AC2 | Implemented | D13 | be/request/AccountService, be/integration/KeycloakAdminClient | RL.expiryRejectsAndRetentionDeletes |
| SIMPL-24271 | AC1 | UI only | none (no prefill call) | ui/views/CreateRequest.vue | PW |
| SIMPL-24286 | AC1 | UI only | D14 (participant types from GET /v1/participantTypes; story text not used) | ui/views/CreateRequest.vue | PW |
| SIMPL-24286 | AC2 | Implemented as decided | D14, D33 (all four types listed; creation without a template answers an error) | ui/views/CreateRequest.vue | RL.creationRulesAndLimits, PW |
| SIMPL-24286 | AC3 | Implemented as decided | D14 (sends participant type, not template id) | ui/views/CreateRequest.vue | PW |
| SIMPL-24290 | AC1 | Implemented | D6, D26 (APPLICANT may list templates) | be/security/SecurityConfig, be/template/TemplateService | TR.templateCrud |
| SIMPL-31016 | AC1 | UI only | none | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31018 | AC1 | UI only | D13 | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-31018 | AC2 | Implemented as decided | hidden, not disabled | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-31018 | AC3 | UI only | none (inline confirm, story text not used) | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-31018 | AC4 | UI only | D13 | ui/views/ApplicantRequestDetail.vue | RL.createUploadSubmitApproveAndCredential, PW |
| SIMPL-31018 | AC5 | UI only | none | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-31019 | AC1 | UI only | D13 | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31019 | AC2 | Implemented as decided | hidden, not disabled | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31019 | AC3 | UI only | none (inline confirm, story text not used) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31019 | AC4 | UI only | none (inline confirm, story text not used) | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31019 | AC5 | UI only | D13 | ui/views/NotaryRequestDetail.vue | RL.createUploadSubmitApproveAndCredential, PW |
| SIMPL-31019 | AC6 | UI only | none | ui/views/NotaryRequestDetail.vue | PW |
| SIMPL-31308 | AC1 | UI only | none (label 'Organisation contact email'; no tooltip) | ui/views/CreateRequest.vue | PW |
| SIMPL-31308 | AC2 | UI only | none | ui/views/CreateRequest.vue | PW |
| SIMPL-31459 | AC1 | Implemented | D14 | be/api/Tier1Controller, be/request/RequestService | RL.creationRulesAndLimits |
| SIMPL-31459 | AC2 | Implemented | D14 | be/api/Bodies | RL.creationRulesAndLimits |
| SIMPL-31459 | AC3 | Implemented | D14 | be/api/Bodies | RL.creationRulesAndLimits |
| SIMPL-31472 | AC1 | Implemented as decided | D1, D36 (path /v1/onboardingRequests/{id}) | be/request/RequestMapper | RL.createUploadSubmitApproveAndCredential |
| SIMPL-31473 | AC1 | Implemented | none | be/request/RequestMapper | RL.searchFiltersAndPaging |
| SIMPL-31476 | AC1 | UI only | none | ui/views/ApplicantRequestDetail.vue | PW |
| SIMPL-31514 | AC1 | Implemented | D13 (participant stays) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-31514 | AC2 | Implemented | D13 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-31514 | AC3 | Implemented | D13 (409 invalidState) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-31514 | AC4 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-31514 | AC5 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-31514 | AC6 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-31515 | AC1 | Implemented | D13 | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-31515 | AC2 | Implemented | D13 (409) | be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| SIMPL-31515 | AC3 | Implemented | D13 (409) | be/request/RequestService | RL.revisionRejectAndOwnership |
| SIMPL-31515 | AC4 | Implemented as decided | D6 (404) | be/request/RequestAccess | RL.revisionRejectAndOwnership |
| SIMPL-31515 | AC5 | Implemented | D5 | be/request/RequestAccess | AP.orderOfChecks |
| SIMPL-31515 | AC6 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-31515 | AC7 | Implemented | D5 | be/security/SecurityConfig | AP.orderOfChecks |
| SIMPL-31516 | AC1 | Implemented as decided | D29 (operation onboarding_request_deleted, lower case per SIMPL-33480) | be/logging/BusinessLog, be/request/RequestService | none |
| SIMPL-31516 | AC2 | Implemented as decided | D29 | be/logging/BusinessLog | none |
| SIMPL-31516 | AC3 | Implemented as decided | D29 (applicant_account_deleted) | be/logging/BusinessLog, be/jobs/LifecycleJobs | none |
| SIMPL-31516 | AC4 | Implemented as decided | D29 | be/logging/BusinessLog, be/jobs/LifecycleJobs | none |
| SIMPL-32181 | AC1 | Implemented as decided | D29 (onboarding_request_created) | be/logging/BusinessLog, be/request/RequestService | none |
| SIMPL-32181 | AC2 | Implemented as decided | D29 (onboarding_request_status_changed, actor USER) | be/logging/BusinessLog, be/request/StatusChanger | none |
| SIMPL-32181 | AC3 | Implemented as decided | D29 (actor SYSTEM) | be/logging/BusinessLog, be/request/StatusChanger | none |

## Decisions

| Id | Topic | Where implemented | Where tested |
|---|---|---|---|
| D1 | Source hierarchy, OpenAPI paths bind | All controllers in be/api/ use the OpenAPI paths; legacy story paths are not served | AP.orderOfChecks, all IT tests call OpenAPI paths |
| D2 | Retired stories | Not built; see the Retired rows. Carry-overs of SIMPL-6275 AC2 and AC4 are in be/request/RequestService | RL.createUploadSubmitApproveAndCredential |
| D3 | Registration is Keycloak | keycloak/ realm import; ui/auth.ts redirects to Keycloak | none (Keycloak behaviour) |
| D4 | One error format | be/common/GlobalExceptionHandler, ProblemType, ProblemBody, ProblemErrorController. Build fact: 405 answers use the problem type methodNotAllowed, which is not in the D4 list | AP.problemFormat, AP.containerErrorsArePoblems |
| D5 | Status codes and order of checks | be/security/SecurityConfig, be/request/RequestAccess, be/domain/RequestStateMachine, be/common/AcceptHeaderInterceptor. Build fact: deleting a rule that was snapshotted into a request answers 409 resourceInUse | AP.orderOfChecks, DR.StateMachine.*, TR.ruleCrudAndValidation |
| D6 | Whose objects each role reaches | be/request/RequestAccess, be/request/RequestSearch | RL.revisionRejectAndOwnership, RL.searchFiltersAndPaging, smoke.sh |
| D7 | State machine | be/domain/RequestStateMachine, be/request/StatusChanger | DR.StateMachine.allowedTransitions, finalStatesAllowNoTransition, eachTransitionHasExactlyOneSource, notaryCannotApproveOrRejectOutsideReview |
| D8 | Rule evaluation, snapshot, precedence | be/evaluation/EvaluationService, RuleEngine, be/domain/EvaluationOutcome, CompositeStrategy | DR.Evaluation.*, TR.evaluationOutcomes |
| D9 | Create and submit separate; submit answers 200 | be/request/RequestService, be/api/RequestController | RL.createUploadSubmitApproveAndCredential |
| D10 | Comments, documents, eIDAS fetch per status | be/request/RequestService, DocumentService; ui/components/Documents.vue, Comments.vue | DR.StateMachine.singleStatusActions, RL.revisionRejectAndOwnership |
| D11 | Upload body, mime type, size | be/request/DocumentService, be/domain/ContentSignature, be/common/RequestSizeLimitFilter | DR.Values.contentSignatures, RL.createUploadSubmitApproveAndCredential, AP.bodySizeLimit |
| D12 | Expiration timeframe and expiry | be/domain/ExpiryPolicy, ExpirationTimeUnit, be/jobs/LifecycleJobs (expiry) | DR.Values.expiryUsesHourLengthAndOnlyInProgress, DR.Values.timeUnits, RL.expiryRejectsAndRetentionDeletes |
| D13 | Deletion by applicant, NOTARY, retention job, DELETE /user | be/request/RequestService, AccountService, be/jobs/LifecycleJobs (retention, accountDeletions) | DR.StateMachine.deletionAndExpirationWindows, RL.deleteUserMarksAndJobDeletesOpenRequests, RL.expiryRejectsAndRetentionDeletes |
| D14 | Creating a request | be/api/Tier1Controller, be/request/RequestService, be/integration/UsersRolesClient, KeycloakAdminClient. Keyed by participantType.value; template id ignored | RL.creationRulesAndLimits |
| D15 | Several requests and limits | be/request/RequestService (duplicate name 409, cap 10, submit cap 20) | RL.creationRulesAndLimits |
| D16 | Limits on pages and arrays | be/request/RequestSearch (size 1 to 100), be/api/Bodies, be/template/RuleService (100 rules). Build fact: rate limiting is left to the gateway | RL.searchFiltersAndPaging, DR.Evaluation.ruleTreeDepthChildrenAndDocuments |
| D17 | Identity attributes and cross-system approval | be/request/ApprovalService, be/integration/IdentityProviderClient, SecurityAttributesClient | RL.createUploadSubmitApproveAndCredential, RL.approvalCompensatesWhenAttributeAssignmentFails |
| D18 | Credential phase belongs to the IdP | Request ends at APPROVED. The credentialId check is in be/domain/CredentialIdPolicy | DR.Values.credentialIdMustDecodeTo48Bytes, RL.createUploadSubmitApproveAndCredential |
| D19 | Monetisation out of scope | Not built: no state, field, operation or event | none |
| D20 | Notifications by e-mail | Mails are sent in be/notification/NotificationService (after commit, 3 retries) | RL.createUploadSubmitApproveAndCredential (a mail is sent; content not asserted) |
| D21 | Onboarding procedure templates | be/template/TemplateService (one per type, 409 duplicateResource) | TR.templateCrud |
| D22 | Content check rules and external call | be/domain/ValidationUriPolicy, be/evaluation/ValidationServiceClient | DR.Values.validationUriPolicy, DR.Values.emptyAllowListRefusesEverything, TR.ruleCrudAndValidation, TR.evaluationOutcomes |
| D23 | Dependency slow or down | be/integration/DependencyCaller (2 s connect, 5 s read, retries 200/400 ms, breaker per dependency, HTTP/1.1). Store-down behaviour is shown with `stack.sh store-down-up` | RL.approvalCompensatesWhenAttributeAssignmentFails; store down: manual run of `stack.sh store-down-up` |
| D24 | eIDAS rules, documents, attributes | be/template/RuleValidator, TemplateService, be/evaluation/EidasDocument, be/reference/EidasCatalogue | DR.Values.eidasConditions, RL.eidasDocumentFetch, TR.ruleCrudAndValidation |
| D25 | Plain text | be/domain/PlainText | DR.Values.plainTextAccepted, DR.Values.controlCharactersRefused, DR.Values.hasText |
| D26 | Authentication, roles, exposed operations | be/security/SecurityConfig, TokenValidators, Roles | AP.orderOfChecks, AP.referenceData, smoke.sh |
| D27 | Administration pages per role | ui/router.ts guards, ui/views/AccessDenied.vue | PW |
| D28 | Status labels fixed | be/domain/OnboardingStatus, ui/labels.ts | DR.StateMachine.labelsAreFixed, AP.referenceData |
| D29 | Business and security logs | The business log is in be/logging/BusinessLog, JsonLineFormatter | none |
| D30 | Correlation id and health | be/security/SecurityConfig (traceparent), application.yml management port 8081 | none |
| D31 | Unknown and server-owned properties | be/api/Bodies, be/config/JacksonConfig | AP.problemFormat |
| D32 | Names | Field and label names in be/api/Dtos and ui/labels.ts | none |
| D33 | Participant type fixed set of four | be/domain/ParticipantType, be/api/ReferenceController | DR.Values.participantTypesAreFixed, AP.referenceData |
| D34 | Dates and e-mails in lists | be/request/RequestSearch (email filter), ui/views/NotaryRequests.vue ('Applicant email') | RL.searchFiltersAndPaging |
| D35 | Who decided is not shown | No such field in be/api/Dtos | none |
| D36 | Contract changes and versions | Served bases /v1 and /tier1/v2; GET /v1/info/version in be/api/ReferenceController. Build fact: bulk PUT validationRules keeps rules not in the list (OpenAPI wording), in be/template/RuleService | AP.referenceData |
| E1 | Keycloak, one realm | keycloak/, be/security/TokenValidators, be/integration/KeycloakAdminClient | AP.orderOfChecks, smoke.sh |
| E2 | No gateway in the build; component validates tokens | be/security/SecurityConfig, TokenValidators. Rate limiting left to the gateway (D16) | AP.orderOfChecks |
| E3 | PostgreSQL | docker-compose.yml, backend/src/main/resources/db/migration/V1__schema.sql | all IT tests (Testcontainers) |
| E4 | No broker | Not built by design | none |
| E5 | Ports and base paths | backend/src/main/resources/application.yml, docker-compose.yml | smoke.sh |
| E6 | Stubs and test controls | wiremock/, docker-compose.yml, be/config/OnboardingProperties, be/jobs/LifecycleJobs, be/jobs/JobRunner (database lock) | IntegrationTestBase stubs used by RL and TR |
| E7 | Reuse choices | be/integration/DependencyCaller (framework client with D23 timeouts), ui/ (Vue 3, PrimeVue unstyled, Tailwind) | none |
| Q1 | Response time | Not measured; load test not run. See QUALITY.md | none |
| Q2 | Throughput | Not measured; load test not run. See QUALITY.md | none |
| Q3 | Limits and bounded resources | be/common/RequestSizeLimitFilter, be/request/RequestSearch, RequestService, be/template/RuleValidator | AP.bodySizeLimit, RL.creationRulesAndLimits, RL.searchFiltersAndPaging |
| Q4 | Availability, recovery, backup | Operational target; see QUALITY.md | none |
| Q5 | Design load and scaling | Stateless service, jobs with a database lock in be/jobs/JobRunner; see QUALITY.md | none |
| Q6 | Maintainability | Line coverage 88.6 percent, PIT mutation score 91.2 percent on domain, 86 tests green; see QUALITY.md | whole test suite |
| Q7 | Recoverability of jobs and shutdown | application.yml (graceful shutdown 20 s), be/jobs/LifecycleJobs (stuckEvaluations), be/jobs/JobRunner | none; see QUALITY.md |
| Q8 | Observability | be/logging/JsonLineFormatter, management port /metrics; see QUALITY.md | none |

## Not implemented

- The UI has no composite rule creation and no rule editing (API only). Affects SIMPL-7923 AC7 and AC8, SIMPL-8500, SIMPL-10511 AC7 and AC8, SIMPL-20250 AC6.
- The Q1 and Q2 load tests were not run.
- No public onboarding info page (/onboarding/application/info) and no legacy route redirects. Affects SIMPL-22676 AC4, SIMPL-22684 AC1, SIMPL-23304.
- No sort controls on the NOTARY list (SIMPL-275 AC1 to AC3). The API supports sort.
- No confirmation step on approve, reject, request revision and submit (SIMPL-278 AC2 and AC4, SIMPL-6283 AC2, SIMPL-6284 AC2). Delete does have a confirmation.
- No pop-up pickers for identity attributes; codes are typed in a field (SIMPL-8227 AC2 and AC3, SIMPL-8228 AC2). No approval warnings about empty or disabled attributes (SIMPL-8228 AC6 and AC7).
- No eIDAS feature switch in the UI, and no frontend deployment note for it (SIMPL-20250 AC8 and AC9, SIMPL-20516 AC4 and AC5). The backend switch is ONBOARDING_EIDAS_ENABLED.
- Hint texts not shown: SIMPL-7923 AC3, SIMPL-10511 AC3, SIMPL-13256, SIMPL-13257 AC1, SIMPL-18234 AC5, SIMPL-20250 AC2.
- No own automated test for: the job database lock and ERROR logging (JobRunner), the stuck evaluation job, the business log lines, the e-mail content, the eIDAS-disabled answers (403 featureDisabled), SIMPL-6362 AC2, the traceparent handling (D30), and store-down behaviour (shown manually with `stack.sh store-down-up`).
- UI screens are checked by the UI build with Playwright only, not by an automated suite in this build.
