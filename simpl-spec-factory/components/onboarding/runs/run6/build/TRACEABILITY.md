# Traceability

Every story of the input set, where it is built and which test covers it. Backend classes are under `backend/src/main/java/eu/europa/ec/simpl/onboarding/`, backend tests under `backend/src/test/java/...`. UI stories are built in `ui/`; the UI agent keeps the per-story notes in `ui/UI-NOTES.md`. smoke.sh is the finish-line test through the real gateway.

## Stories

| Story | Summary | Built in | Covered by |
|---|---|---|---|
| [SIMPL-246](../input/specs/stories/SIMPL-246.md) | [UI] Onboarding administration dashboard - access granted | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-255](../input/specs/stories/SIMPL-255.md) | [UI] Onboarding administration dashboard - access denied | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-256](../input/specs/stories/SIMPL-256.md) | [UI] Dataspace participant user view ressources/documentation | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-257](../input/specs/stories/SIMPL-257.md) | [UI] Applicant dataspace participant user requests for onboarding credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-259](../input/specs/stories/SIMPL-259.md) | [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access deni | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-260](../input/specs/stories/SIMPL-260.md) | [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access gran | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-261](../input/specs/stories/SIMPL-261.md) | [UI] User Responsible for Onboarding Completes the Onboarding Request Form | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-263](../input/specs/stories/SIMPL-263.md) | [UI] Applicant dataspace participant user view "in progress" onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-264](../input/specs/stories/SIMPL-264.md) | [UI] Applicant dataspace participant user view "approved" onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-266](../input/specs/stories/SIMPL-266.md) | [UI] Applicant dataspace participant user view "rejected" onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-268](../input/specs/stories/SIMPL-268.md) | [UI] Applicant dataspace participant user with "approved" onboarding request download credentia | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-271](../input/specs/stories/SIMPL-271.md) | [UI] Onboarding administration dashboard for users without NOTARY role - access denied | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-272](../input/specs/stories/SIMPL-272.md) | [UI] Onboarding administration dashboard for users with NOTARY role - access granted | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-273](../input/specs/stories/SIMPL-273.md) | [UI] Onboarding administration dashboard for NOTARY role - no requests | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-274](../input/specs/stories/SIMPL-274.md) | [UI] Onboarding administration dashboard for NOTARY role - requests are present | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-275](../input/specs/stories/SIMPL-275.md) | [UI] Onboarding administration dashboard for NOTARY role - requests ordering | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-276](../input/specs/stories/SIMPL-276.md) | [UI] Onboarding administration dashboard for NOTARY role - requests filtering | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-277](../input/specs/stories/SIMPL-277.md) | [UI] Onboarding administration dashboard for NOTARY role - requests detail | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-278](../input/specs/stories/SIMPL-278.md) | [UI] Onboarding administration dashboard for NOTARY role - requests approval and rejection | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-1148](../input/specs/stories/SIMPL-1148.md) | [UI] Onboarding administration dashboard for NOTARY role - viewing Identity Attributes for appl | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-1152](../input/specs/stories/SIMPL-1152.md) | [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for ap | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-2815](../input/specs/stories/SIMPL-2815.md) | [UI] Improvement on Applicant dataspace participant user requests for onboarding credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-3910](../input/specs/stories/SIMPL-3910.md) | [UI] [Improvement] Applicant dataspace participant user requests for onboarding credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4636](../input/specs/stories/SIMPL-4636.md) | [UI] Applicant dataspace participant submits a credentials request for my approved onboarding r | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4637](../input/specs/stories/SIMPL-4637.md) | [UI] Onboarding request summary page | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4649](../input/specs/stories/SIMPL-4649.md) | [UI] Dataspace Governace Authority request more documents for an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4650](../input/specs/stories/SIMPL-4650.md) | [UI] Applicant dataspace participant fill the request of more documents | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4652](../input/specs/stories/SIMPL-4652.md) | [UI] Dataspace Governace Authority view all the documents attached to an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4653](../input/specs/stories/SIMPL-4653.md) | [UI] Applicant dataspace participant view all the documents attached to an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4655](../input/specs/stories/SIMPL-4655.md) | [UI] Dataspace Governace Authority write comments into an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4690](../input/specs/stories/SIMPL-4690.md) | [UI] Applicant dataspace participant write comments into an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4697](../input/specs/stories/SIMPL-4697.md) | [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4699](../input/specs/stories/SIMPL-4699.md) | [UI] Applicant dataspace participant see rejection cause in the reject onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4746](../input/specs/stories/SIMPL-4746.md) | [UI] Dataspace Governance Authority onboarding procedure templates summary page | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-4747](../input/specs/stories/SIMPL-4747.md) | [UI] Dataspace Governance Authority creates an onboarding procedure template for a given partip | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-5114](../input/specs/stories/SIMPL-5114.md) | [API] Management API for Onboarding procedure template | TemplateController, TemplateService | TemplateApiTest.templateCrud |
| [SIMPL-5115](../input/specs/stories/SIMPL-5115.md) | [API] Management API for mime types | ReferenceController, ReferenceService, MimeCheck (D63) | ReferenceApiTest.mimeTypes |
| [SIMPL-5123](../input/specs/stories/SIMPL-5123.md) | [API] Creating an onboarding request | RequestService.create (D14) | RequestFlowTest.createChecksAndDuplicates |
| [SIMPL-5152](../input/specs/stories/SIMPL-5152.md) | [API] Adding a comment to an onboarding request | RequestService comments (D10, D25, D77) | RequestFlowTest.fullHappyPathWithManualApproval |
| [SIMPL-5190](../input/specs/stories/SIMPL-5190.md) | [API] Dataspace Governance Authority requests additional documents for an onboarding request | RequestService additional documents (D10) | RequestFlowTest.rejectionRevisionAndAdditionalDocuments |
| [SIMPL-5193](../input/specs/stories/SIMPL-5193.md) | [API] Applicant dataspace participant adds document | RequestService upload, MimeCheck (D11, D54) | RequestFlowTest.uploadChecks |
| [SIMPL-5236](../input/specs/stories/SIMPL-5236.md) | [API] Management API for Onboarding Request | RequestController list, get, patch (D34, D64) | RequestFlowTest.listFiltersAndPaging |
| [SIMPL-5488](../input/specs/stories/SIMPL-5488.md) | [API] Applicant dataspace participant submits the credentials creation | Gateway route /identityApplicantApi to the Identity Provider (D18, D78) | smoke.sh (CSR and credential steps) |
| [SIMPL-5504](../input/specs/stories/SIMPL-5504.md) | [API] Dataspace Governance Authority approves an onboarding request | Approval, IdentityProviderClient, SecurityAttributesClient (D17) | RequestFlowTest.fullHappyPathWithManualApproval, RequestFlowTest.approvalDependencyFailures, StoreDownTest |
| [SIMPL-5505](../input/specs/stories/SIMPL-5505.md) | [API] Dataspace Governance Authority rejects an onboarding request | Lifecycle, RequestService.reject | RequestFlowTest.rejectionRevisionAndAdditionalDocuments |
| [SIMPL-5594](../input/specs/stories/SIMPL-5594.md) | [UI] Dataspace participant downloads credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-5691](../input/specs/stories/SIMPL-5691.md) | [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure t | TemplateService timeframe (D12) | TemplateApiTest.templateCrud |
| [SIMPL-5693](../input/specs/stories/SIMPL-5693.md) | [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests | RequestService.update timeframe (D12) | JobsTest.expiryRejectsEveryExpiredRequest |
| [SIMPL-5698](../input/specs/stories/SIMPL-5698.md) | [UI] Applicant dataspace participant creates and submits an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-6248](../input/specs/stories/SIMPL-6248.md) | [API] Automatic rejection of stale onboarding requests | Jobs.expiry, JobSteps.expire (D12) | JobsTest.expiryRejectsEveryExpiredRequest |
| [SIMPL-6270](../input/specs/stories/SIMPL-6270.md) | [API] Governance Authority requests a revision of the onboarding request to the Applicant | Lifecycle, RequestService.requestRevision (D7) | RequestFlowTest.rejectionRevisionAndAdditionalDocuments |
| [SIMPL-6273](../input/specs/stories/SIMPL-6273.md) | [API] Manage the Onboarding Request states as a state machine | Lifecycle (D7) | RequestFlowTest (all), UnitTest.evaluationOutcomeTable |
| [SIMPL-6275](../input/specs/stories/SIMPL-6275.md) | [API] Applicant submits onboarding request for review | RequestService.submit (D9) | EvaluationTest.submitWithoutRulesGoesStraightToReview |
| [SIMPL-6283](../input/specs/stories/SIMPL-6283.md) | [UI] Governance Authority asks for a revision of the onboarding request to the Applicant | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-6284](../input/specs/stories/SIMPL-6284.md) | [UI] Applicant submits onboarding request for review | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-6362](../input/specs/stories/SIMPL-6362.md) | [API] Governance Authority executes validation rules manually in case of Error | EvaluationService fault retry | EvaluationTest.faultsGoToReviewAndCanBeRetried |
| [SIMPL-6364](../input/specs/stories/SIMPL-6364.md) | [API] Governance Authority manages content check validation rules on onboarding procedure templ | TemplateService rules, ValidatorClient (D22, D52) | TemplateApiTest.validationRules, EvaluationTest.requiredRejectedReturnsForCorrection |
| [SIMPL-6620](../input/specs/stories/SIMPL-6620.md) | [API] Event Log for status changes | BusinessLog (D29) | live check of log lines (BUILD-LOG.md) |
| [SIMPL-7923](../input/specs/stories/SIMPL-7923.md) | [UI] Governance Authority manages content check validation rules on onboarding procedure templa | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-7924](../input/specs/stories/SIMPL-7924.md) | [API] Applicant submits onboarding request with validation rules for review | EvaluationService (D8) | EvaluationTest (all) |
| [SIMPL-7928](../input/specs/stories/SIMPL-7928.md) | [API] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Tem | RequestService identity attributes, SecurityAttributesClient (D17) | RequestFlowTest.fullHappyPathWithManualApproval |
| [SIMPL-7929](../input/specs/stories/SIMPL-7929.md) | [API] Governance Authority selects Security Identity Attributes before the approval of an Onboa | RequestService identity attributes (D17) | RequestFlowTest.fullHappyPathWithManualApproval |
| [SIMPL-8226](../input/specs/stories/SIMPL-8226.md) | [UI] Governance Authority executes validation rules manually in case of Error | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-8227](../input/specs/stories/SIMPL-8227.md) | [UI] Governance Authority selects Security Identity Attributes for an Onboarding Procedure Temp | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-8228](../input/specs/stories/SIMPL-8228.md) | [UI] Governance Authority selects Security Identity Attributes before the approval of an Onboar | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-8410](../input/specs/stories/SIMPL-8410.md) | [API] Add the "name" attribute to document templates | Document template name (D32) | TemplateApiTest.templateCrud |
| [SIMPL-8499](../input/specs/stories/SIMPL-8499.md) | [API] Governance Authority manages composite validation rules on onboarding procedure template | RuleEvaluator.combine (D8) | EvaluationTest.compositeAndEidasRules, UnitTest.compositeRanking |
| [SIMPL-8500](../input/specs/stories/SIMPL-8500.md) | [UI] Governance Authority manages composite validation rules on onboarding procedure template | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-8887](../input/specs/stories/SIMPL-8887.md) | [UI] Add the "name" attribute to document templates | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-9745](../input/specs/stories/SIMPL-9745.md) | [API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure | TimeUnit (D12) | UnitTest.timeUnits, TemplateApiTest.templateCrud |
| [SIMPL-9746](../input/specs/stories/SIMPL-9746.md) | [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure  | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-10115](../input/specs/stories/SIMPL-10115.md) | [API] Background service deleting rejected onboarding requests | Jobs.retention, JobSteps.retain (D13) | JobsTest.retentionSkipsFailingAccountsAndDeletesTheRest |
| [SIMPL-10510](../input/specs/stories/SIMPL-10510.md) | [API] Governance Authority manages presence check validation rules on onboarding procedure temp | RuleEvaluator presence check | EvaluationTest.allSuccessWithForApprovalApprovesAutomatically |
| [SIMPL-10511](../input/specs/stories/SIMPL-10511.md) | [UI] Governance Authority manages presence check validation rules on onboarding procedure templ | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-10611](../input/specs/stories/SIMPL-10611.md) | [API] Evaluate rule execution results to determine and update the onboarding request status | EvaluationService.outcome (D8) | UnitTest.evaluationOutcomeTable, EvaluationTest |
| [SIMPL-10820](../input/specs/stories/SIMPL-10820.md) | [API] Applicant re-submits onboarding request with validation rules for review | EvaluationService (D8 snapshot) | EvaluationTest.requiredRejectedReturnsForCorrection |
| [SIMPL-10821](../input/specs/stories/SIMPL-10821.md) | [API] Applicant submits onboarding request without validation rules for review | RequestService.submit | EvaluationTest.submitWithoutRulesGoesStraightToReview |
| [SIMPL-12206](../input/specs/stories/SIMPL-12206.md) | [API] Background service aborting rule evaluation of onboarding request stuck in the EVALUATING | Jobs.stuck, EvaluationService.recoverStuck | JobsTest.stuckEvaluationsGoToReview |
| [SIMPL-13256](../input/specs/stories/SIMPL-13256.md) | [UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-13257](../input/specs/stories/SIMPL-13257.md) | [UI] [IMPROVEMENT] Ensure applicant understands new documents can be uploaded after notary revi | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-15726](../input/specs/stories/SIMPL-15726.md) | [UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already install | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-15909](../input/specs/stories/SIMPL-15909.md) | [UI][IMPROVEMENT] Applicant dataspace participant user registration field validation refinement | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-17750](../input/specs/stories/SIMPL-17750.md) | [UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is inst | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-17944](../input/specs/stories/SIMPL-17944.md) | [UI][REFACTOR] Applicant dataspace participant submits a credentials request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-17945](../input/specs/stories/SIMPL-17945.md) | [UI][REFACTOR] Dataspace participant downloads credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-18234](../input/specs/stories/SIMPL-18234.md) | [UI] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding procedu | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-18235](../input/specs/stories/SIMPL-18235.md) | [API] [IMPROVEMENT] Governance Authority fills application instructions on an onboarding proced | TemplateService instructions (D57) | TemplateApiTest.templateCrud |
| [SIMPL-18329](../input/specs/stories/SIMPL-18329.md) | [UI] [IMPROVEMENT] Applicant reads application instructions on an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-18603](../input/specs/stories/SIMPL-18603.md) | [UI][IMPROVEMENT] Applicant dataspace participant user registration flow without greetings page | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-18671](../input/specs/stories/SIMPL-18671.md) | [UI] [IMPROVEMENT] Participant detail page - Assign attributes | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-18911](../input/specs/stories/SIMPL-18911.md) | [UI][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validatio | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-19809](../input/specs/stories/SIMPL-19809.md) | [API] [IMPROVEMENT] Applicant reads application instructions on an onboarding request | Template read for applicants (D57) | TemplateApiTest.templateCrud |
| [SIMPL-19832](../input/specs/stories/SIMPL-19832.md) | Governance Authority warned when onboarding request status changes | Notifier, AppriseClient (D20) | smoke.sh (Mailpit), EvaluationTest.allSuccessWithForApprovalApprovesAutomatically |
| [SIMPL-19833](../input/specs/stories/SIMPL-19833.md) | Applicant warned when onboarding request status changes | Notifier, AppriseClient (D20) | smoke.sh (Mailpit) |
| [SIMPL-20243](../input/specs/stories/SIMPL-20243.md) | [UI] Applicant uploads and reads eIDAS document on their onboarding procedure | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-20249](../input/specs/stories/SIMPL-20249.md) | [API] Applicant uploads eIDAS document on onboarding procedure template | EidasDocuments, EidasClient (D24) | RequestFlowTest.eidasFetchAndRead |
| [SIMPL-20250](../input/specs/stories/SIMPL-20250.md) | [UI] Governance Authority creates and updates eIDAS rules on onboarding procedure templates | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-20251](../input/specs/stories/SIMPL-20251.md) | [API] Governance Authority manages eIDAS rules on onboarding procedure templates | RuleEvaluator eIDAS rules (D24) | EvaluationTest.compositeAndEidasRules |
| [SIMPL-20516](../input/specs/stories/SIMPL-20516.md) | [UI] Governance Authority Manages eIDAS document on onboarding procedure templates | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-20517](../input/specs/stories/SIMPL-20517.md) | [UI][IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure  | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-20519](../input/specs/stories/SIMPL-20519.md) | [API] Governance Authority Manages eIDAS document on onboarding procedure templates | TemplateService EIDAS document (D21) | TemplateApiTest.templateCrud |
| [SIMPL-20532](../input/specs/stories/SIMPL-20532.md) | [API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding | TemplateService document types (REG-004) | TemplateApiTest.templateCrud |
| [SIMPL-20596](../input/specs/stories/SIMPL-20596.md) | [API] Governance Authority Users reads eIDAS attributes from the uploaded eIDAS document | EidasDocuments read (D53, REG-021) | RequestFlowTest.eidasFetchAndRead |
| [SIMPL-20623](../input/specs/stories/SIMPL-20623.md) | [API] Background service evaluates eIDAS rules | EvaluationService (async run) | EvaluationTest.compositeAndEidasRules |
| [SIMPL-20636](../input/specs/stories/SIMPL-20636.md) | [API] Applicant logged in with eIDAS retrieves application info to prefill onboarding creation  | Tier1Controller user data | RequestFlowTest.userEndpoints |
| [SIMPL-20637](../input/specs/stories/SIMPL-20637.md) | [API] Governance Authority retrieves the list of eIDAS attributes | EidasCatalogue | ReferenceApiTest.eidasCatalogue |
| [SIMPL-21599](../input/specs/stories/SIMPL-21599.md) | [UI] Governance Authority views eIDAS attributes from the uploaded eIDAS document | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-21602](../input/specs/stories/SIMPL-21602.md) | [API] Applicant authenticated with eIDAS creates onboarding request | RequestService.create, Caller.authProvider | RequestFlowTest.eidasFetchAndRead |
| [SIMPL-21608](../input/specs/stories/SIMPL-21608.md) | [UI] Applicant creates or resumes onboarding process after eIDAS login | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-22405](../input/specs/stories/SIMPL-22405.md) | [API][IMPROVEMENT] Dataspace Governance Authority updates onboarding expirationTimeframe and cr | RequestService.update (D12) | JobsTest.expiryRejectsEveryExpiredRequest |
| [SIMPL-22408](../input/specs/stories/SIMPL-22408.md) | [UI][IMPROVEMENT] Dataspace participant downloads credentials | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-22676](../input/specs/stories/SIMPL-22676.md) | [UI][IMPROVEMENT] Applicant to manage multiple onboarding requests | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-22677](../input/specs/stories/SIMPL-22677.md) | [API][IMPROVEMENT] Applicant to manage multiple onboarding requests | RequestService (D15) | RequestFlowTest.createChecksAndDuplicates, RequestFlowTest.userEndpoints |
| [SIMPL-22684](../input/specs/stories/SIMPL-22684.md) | [UI] Applicant creates or resume onboarding process after Keycloak registration | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-22686](../input/specs/stories/SIMPL-22686.md) | [API] Applicant registered with Keycloak creates an onboarding request | RequestService.create (D14) | RequestFlowTest.createChecksAndDuplicates |
| [SIMPL-22924](../input/specs/stories/SIMPL-22924.md) | [API][IMPROVEMENT] Applicant authenticated with eIDAS creates onboarding request without prefil | RequestService.create, eIDAS login | RequestFlowTest.eidasFetchAndRead |
| [SIMPL-23296](../input/specs/stories/SIMPL-23296.md) | [API] Authenticated applicant user retrieves their basic user information | Tier1Controller user (D14) | RequestFlowTest.userEndpoints |
| [SIMPL-23302](../input/specs/stories/SIMPL-23302.md) | [UI] Remove applicant user information input fields in the onboarding creation form | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-23304](../input/specs/stories/SIMPL-23304.md) | [UI] Deprecate the legacy onboarding request creation page | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-23307](../input/specs/stories/SIMPL-23307.md) | [API][IMPROVEMENT] Create onboarding request by referencing the onboarding template | RequestService.create by template (D14) | RequestFlowTest.createChecksAndDuplicates |
| [SIMPL-24176](../input/specs/stories/SIMPL-24176.md) | [API][IMPROVEMENT] Prevent the deletion of a document template linked to an onboarding validati | TemplateService (D21: 422 when in use) | TemplateApiTest.validationRules |
| [SIMPL-24262](../input/specs/stories/SIMPL-24262.md) | [UI][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboardin | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-24263](../input/specs/stories/SIMPL-24263.md) | [API][IMPROVEMENT] Allow the deletion of a validation rule even if used in an existing onboardi | TemplateService rule delete (D52) | TemplateApiTest.validationRules |
| [SIMPL-24267](../input/specs/stories/SIMPL-24267.md) | [API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests | RequestService list filter organization (D34) | RequestFlowTest.listFiltersAndPaging |
| [SIMPL-24268](../input/specs/stories/SIMPL-24268.md) | [UI][IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details  | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-24269](../input/specs/stories/SIMPL-24269.md) | [IMPROVEMENT] Delete Applicant account only after final request rejection | JobSteps.retain, KeycloakClient.deleteUser (D13) | JobsTest.retentionSkipsFailingAccountsAndDeletesTheRest |
| [SIMPL-24271](../input/specs/stories/SIMPL-24271.md) | [UI][IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-24286](../input/specs/stories/SIMPL-24286.md) | [UI][IMPROVEMENT] Create onboarding request by referencing the onboarding template id | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-24290](../input/specs/stories/SIMPL-24290.md) | [API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates | TemplateController list for applicants | TemplateApiTest.templateCrud |
| [SIMPL-31016](../input/specs/stories/SIMPL-31016.md) | [UI][IMPROVEMENT] Governance authority views contact email address of an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-31018](../input/specs/stories/SIMPL-31018.md) | [UI] Applicant deletes an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-31019](../input/specs/stories/SIMPL-31019.md) | [UI] Governance authority deletes an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-31308](../input/specs/stories/SIMPL-31308.md) | [UI][IMPROVEMENT] Applicant provides contact email address during onboarding | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-31459](../input/specs/stories/SIMPL-31459.md) | [API][IMPROVEMENT] Applicant provides organization contact email | RequestService.create contactEmail | RequestFlowTest.createChecksAndDuplicates |
| [SIMPL-31472](../input/specs/stories/SIMPL-31472.md) | [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request det | Mapper contactEmail | RequestFlowTest.listFiltersAndPaging |
| [SIMPL-31473](../input/specs/stories/SIMPL-31473.md) | [API][IMPROVEMENT] Governance authority returns contact email address in onboarding request lis | Mapper contactEmail | RequestFlowTest.listFiltersAndPaging |
| [SIMPL-31476](../input/specs/stories/SIMPL-31476.md) | [UI] Applicant views contact email address of an onboarding request | ui/ (Angular, EUI); see ui/UI-NOTES.md | ui unit tests (npm test) and e2e (npm run e2e) |
| [SIMPL-31514](../input/specs/stories/SIMPL-31514.md) | [API] Governance authority deletes an onboarding request | RequestService.delete notary (D13) | RequestFlowTest.deleteRules |
| [SIMPL-31515](../input/specs/stories/SIMPL-31515.md) | [API] Applicant deletes an onboarding request | RequestService.delete applicant (D13) | RequestFlowTest.deleteRules |
| [SIMPL-31516](../input/specs/stories/SIMPL-31516.md) | Governance Authority tracks business actions on onboarding data deletions | BusinessLog.deleted (D29, D58) | RequestFlowTest.deleteRules, JobsTest.accountDeletionSkipsFailingAccounts |
| [SIMPL-32181](../input/specs/stories/SIMPL-32181.md) | [IMPROVEMENT] Governance Authority tracks onboarding requests status changes via business logs | BusinessLog status changes (D29, REG-002) | live check of log lines (BUILD-LOG.md) |

## Decisions

| Decision | Where | Test |
|---|---|---|
| D1, D2, D74 (source order, retired criteria) | Applied while building; the published OpenAPI plus `input/specs/api/CORRECTIONS.md` is the contract | Schemathesis run (SECURITY-SCAN.md) |
| D3, D14, D15 (registration in Keycloak, create, several requests) | RequestService.create, Tier1Controller | RequestFlowTest.createChecksAndDuplicates, userEndpoints |
| D4 (one error format) | error/Problems, GlobalExceptionHandler, ProblemType | RequestFlowTest.authenticationAndErrors, StoreDownTest, UI e2e errors.e2e.ts |
| D5 (order of checks) | RequestService, TemplateService | RequestFlowTest, TemplateApiTest |
| D6 (applicant reach: 404) | RequestService owner check | RequestFlowTest.authenticationAndErrors |
| D7 (state machine) | service/Lifecycle | RequestFlowTest, UnitTest.evaluationOutcomeTable |
| D8 (evaluation, composites) | EvaluationService, RuleEvaluator | EvaluationTest, UnitTest.compositeRanking |
| D9, D10 (submit, per-status rules) | RequestService | RequestFlowTest.rejectionRevisionAndAdditionalDocuments |
| D11, D54 (upload, size, slot) | RequestService upload, util/MimeCheck | RequestFlowTest.uploadChecks, UnitTest.mimeChecks |
| D12 (timeframe, expiry) | TimeUnit, JobSteps.expiredAfter, Jobs.expiry | JobsTest.expiryRejectsEveryExpiredRequest, UnitTest.timeUnits |
| D13, D58 (deletion, retention, DELETE /user, account log) | RequestService.delete, JobSteps, KeycloakClient.deleteUser, BusinessLog | RequestFlowTest.deleteRules, JobsTest (retention, account deletion) |
| D17 (approval) | Approval, IdentityProviderClient, SecurityAttributesClient | RequestFlowTest.approvalDependencyFailures, StoreDownTest |
| D18, D78 (credential phase) | Gateway route /identityApplicantApi; credentialId check in util/Base58 | smoke.sh, UnitTest.base58RoundTripAndCredentialIds |
| D19 (no monetisation) | Not built | none needed |
| D20 (mail through Apprise) | Notifier, AppriseClient | smoke.sh (Mailpit), EvaluationTest |
| D21, D57 (templates) | TemplateService | TemplateApiTest.templateCrud |
| D22, REG-020 (validator call) | ValidatorClient | EvaluationTest.faultsGoToReviewAndCanBeRetried, validatorUnreachableOrWithoutAnswerIsFault, ValidatorTargetTest |
| D24 (eIDAS rules and documents) | RuleEvaluator, EidasDocuments, EidasClient, EidasCatalogue | EvaluationTest.compositeAndEidasRules, RequestFlowTest.eidasFetchAndRead |
| D25, D77 (plain text, comment author) | util/Check, RequestService comments | RequestFlowTest |
| D26, E2 (roles, gateway) | security/TokenDecoder, CallerFilter; tier-1-gateway in docker-compose.yml | UnitTest.tokenDecoding, smoke.sh (401, 403) |
| D27, D28, D35, D66, D67, D75 (UI behaviour) | ui/ | ui unit and e2e tests |
| D29 (business log) | service/BusinessLog, logback-spring.xml | live log check (BUILD-LOG.md) |
| D30 (traceparent, health) | Micrometer tracing, actuator on the API port (one port, E5) | live check (BUILD-LOG.md), StoreDownTest (health 503) |
| D32, D33 (names, participant types) | ParticipantTypes, seed in V1__schema.sql | ReferenceApiTest.participantTypesAndStatuses |
| D34 (list filters) | RequestController, RequestService | RequestFlowTest.listFiltersAndPaging |
| D36, D65 (contract and versions) | Served contracts at /openapi/*.yaml (OpenApiController) | RequestFlowTest.authenticationAndErrors, Schemathesis |
| D52, REG-001, REG-019 (bulk rule PUT) | TemplateService rules | TemplateApiTest.validationRules |
| D53, REG-021 (eIDAS reads) | EidasDocuments | RequestFlowTest.eidasFetchAndRead |
| D56 (log key `logger`, no metrics endpoint) | logback-spring.xml, application.yml | JobMetricsTest |
| D62 (405, 406 Spring defaults) | GlobalExceptionHandler | Schemathesis (direct backend 405), RequestFlowTest |
| D63 (unique MIME values) | ReferenceService | ReferenceApiTest.mimeTypes |
| D64 (pages past the last) | util/Paging | RequestFlowTest.listFiltersAndPaging, UnitTest.paging |
| D68 (eIDAS switch) | OnboardingProperties.eidasEnabled; backend-eidas-off service | live check on 8394 (BUILD-LOG.md) |
| E1, E3, E4, E5, E6, E7 (environment) | docker-compose.yml, stack.sh, stubs/ | stack.sh up, smoke.sh |

## Regressions

| Regression | Where | Test |
|---|---|---|
| REG-001 | TemplateService rules (replace list) | TemplateApiTest.validationRules |
| REG-002 | BusinessLog (trace id from MDC) | live check through the gateway (BUILD-LOG.md) |
| REG-003 | Comment author is the user name (D77) | RequestFlowTest |
| REG-004 | Document type immutable | TemplateApiTest.templateCrud |
| REG-005 to REG-010, REG-012 to REG-017 | ui/ | ui unit and e2e tests (see ui/UI-NOTES.md) |
| REG-011 | RequestService.update: no supported field gives 400 | RequestFlowTest |
| REG-018 | iaa-slice/setup-ui-client.py: idp mapper on frontend-cli | stack.sh up output |
| REG-019 | Rule type change gives 400 | TemplateApiTest.validationRules |
| REG-020 | Only 204 is SUCCESS | EvaluationTest.faultsGoToReviewAndCanBeRetried |
| REG-021 | eIDAS read of a non-eIDAS document | RequestFlowTest.eidasFetchAndRead |
