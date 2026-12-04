# Traceability

From each decision (input/decisions) to where it is built and how it is checked. Paths are under
`backend/src/main/java/eu/simpl/onboarding/` unless they start with `ui/`, `stubs/`, `keycloak/` or a file name.
Tests: `U:` unit test class, `IT:` integration test method (OnboardingFlowIntegrationTest unless noted),
`J:` JobsIntegrationTest, `S:` smoke.sh, `F:` Schemathesis run, `B:` browser check (Playwright, see QUALITY.md).

| Decision | Built in | Checked by |
|---|---|---|
| D1 source hierarchy | decided OpenAPI copy is the contract; legacy UI routes aliased in `ui/src/router.ts` | F, B |
| D2 retired stories | not built (registration form, CSR, credential download) | B (absent) |
| D3 registration in Keycloak | `keycloak/realm-simpl.json` (registrationAllowed), UI login button only | B |
| D4 one error format | `web/ProblemWriter`, `web/ProblemType`, `web/GlobalExceptionHandler`, `web/ErrorEndpoint` | IT authenticationAndRoles, S, F |
| D5 status codes and order | `config/SecurityConfig`, `web/RequestChecksFilter`, services check lookup, state, rules in that order | IT undeclaredMethodAndUnknownPath, malformedBodiesAre400, F |
| D6 reach per role | `service/RequestService.load` (applicant owner check, 404) and search filter | IT consumerLifecycle (bob gets 404), notarySearch |
| D7 state machine | `domain/StateMachine`, `service/Transitions` | U StateMachineTest, IT consumerLifecycle, rejectNeedsACause |
| D8 evaluation | `domain/Evaluation`, `service/EvaluationService`, `service/LifecycleService` | U EvaluationTest, IT successfulContentRuleApprovesAutomatically, faultingRuleGoesToReviewAndCanBeRetried, templateAdministrationAndRules |
| D9 create and submit separate | `api/ReferenceController.create`, `service/LifecycleService.submit` (`Missing mandatory documents`) | IT consumerLifecycle, S |
| D10 actions per status | `domain/StateMachine` allowed table, `service/DocumentService`, `service/RequestService.addComment` | U StateMachineTest, IT consumerLifecycle |
| D11 upload and MIME | `service/DocumentService.parseUpload`, `domain/Checks.signatureMatches` | U ChecksTest, IT consumerLifecycle (wrong signature 400) |
| D12 expiry | `domain/Checks.expiryInstant`, `jobs/Jobs.expiry`, PATCH timeframe | U ChecksTest, J inactiveRequestExpires |
| D13 deletion | `service/RequestService.delete`, `jobs/Jobs.retention`, `jobs/Jobs.accountDeletion`, `DELETE /tier1/v2/user` | IT consumerLifecycle, applicantDeletesOwnOpenRequestAndAccount, J rejectedRequestIsRemovedAfterRetention, deletedAccountLosesItsOpenRequests |
| D14 create: who and body | `service/RequestService.create`, `client/KeycloakAdminClient` (role and group) | IT consumerLifecycle, eidas flow, B (newuser2 lands on create) |
| D15 duplicates and limits | `service/RequestService.create`, `domain/Checks.organisationKey` | IT consumerLifecycle (409 detail) |
| D16 page and array limits | `service/Paging`, `web/Body.list`, `TemplateService.codes` | U PagingTest, IT notarySearch |
| D17 approval | `service/ApprovalService` | IT consumerLifecycle (attributes, approve, participantId) |
| D18 credential phase at IdP | `PATCH credentialId` only, `domain/Checks.isCredentialId` | U ChecksTest |
| D19 monetisation | not built (out of scope) | none |
| D20 mail, no events | `service/MailOutbox`, `jobs/MailJob` | manual: Mailpit shows Ready for Review and Approved mails (BUILD-LOG) |
| D21 templates | `service/TemplateService` | IT templateAdministrationAndRules, mimeTypeAdministration |
| D22 content check and allow list | `client/ValidationServiceClient`, `domain/Checks.validationUriAllowed` | U ChecksTest, IT templateAdministrationAndRules (evil host 400) |
| D23 slow or down dependency | `client/Dependencies` (timeouts, retry, circuit breaker), 503 and 504 mapping | IT faultingRule (validation 500 gives FAULT) |
| D24 eIDAS rules and attributes | `service/RuleService.parse`, `service/EvaluationService` eIDAS logic, `domain/ReferenceData` | U RuleParseTest, IT eidasDocumentIsFetchedAndVerified |
| D25 plain text | `web/Body.plainText`, UI text interpolation only (no `v-html`) | U BodyTest, IT consumerLifecycle (comment with `<script>` stored as text) |
| D26 authentication and roles | `config/SecurityConfig` (JWKS, issuer, audience), `web/ApiRoutes` | IT authenticationAndRoles, S |
| D27 admin pages per role | `ui/src/router.ts` guard, `ui/src/App.vue` navigation | B (other1 and applicant1 get Access denied) |
| D28 fixed status labels | `domain/Enums`, `ui/src/labels.ts` | IT referenceData, B |
| D29 business and security logs | `service/BusinessLog`, logger `business` | log lines seen in test output |
| D30 correlation and health | Micrometer tracing ids in logs, actuator probes | J jobMetricsAndProbesAreOnTheManagementPort |
| D31 strict bodies | `web/Body` | U BodyTest, RuleParseTest, F |
| D32 names | `TemplateService.DOC_NAME`, `RuleService.parse` | U RuleParseTest |
| D33 participant types | `domain/Enums.ParticipantTypeValue`, `ReferenceController` | IT referenceData |
| D34 dates and e-mails in lists | `service/Views`, search by `email`, `organization`, dates | IT notarySearch, B |
| D35 decider not shown | DTOs carry no decider | B |
| D36 contract changes | none made; see DEVIATIONS.md for behaviour the contract leaves open | F |
| D52 bulk PUT of rules | `service/RuleService.replaceAll` | IT templateAdministrationAndRules, faultingRule (409 on run rule) |
| D53 eIDAS read problem types | `service/DocumentService.eidasAttributes` | IT eidasDocumentIsFetchedAndVerified |
| D54 unknown slot id | `service/DocumentService.upload` (400 after lookup) | IT (upload paths) |
| D55 database down | `web/GlobalExceptionHandler` maps connection failures to 503; store-down backend | manual: `stack.sh store-down-up`, 503 in 2 s (BUILD-LOG) |
| D56 metrics and logs | Prometheus at `/metrics`, logstash JSON encoder | J jobMetricsAndProbes |
| D57 empty instructions | `TemplateService` stores blank as absent | IT consumerLifecycle (instructions returned as text) |
| D58 deleted account in log | `jobs/Jobs` business log uses the subject | log lines |
| D59 no username or password in create | `RequestService.parseCreate` | IT malformedBodiesAre400 |
| D60 validation stub over https | `compose.yaml` network mode, truststore, `stubs/mappings/validation.json` | IT successfulContentRule (https WireMock) |
| D61 concurrent writes | `Repositories.touch` with version checks, approval version check | design; not load tested |
| D62 405 | `web/RequestChecksFilter`, `config/SecurityConfig.requestRejectedHandler` | IT undeclaredMethodAndUnknownPath, F (ST204 clean) |
| D63 unique MIME values | `service/MimeTypeService` | IT mimeTypeAdministration |
| D64 page past the end | `service/Paging.pageRequest` | U PagingTest, IT notarySearch |
| D65 decided OpenAPI | Schemathesis runs against it | F |
| D66 public start page | `ui/src/pages/PublicHome.vue` | B |
| D67 landing route | `ui/src/router.ts landingRoute` | B (applicant1 list, newuser2 create, notary1 list, manager1 templates) |
| D68 runtime UI config | `ui/docker/40-runtime-config.sh`, second UI on 4634 | curl of `/config.js` on 4633 and 4634 |
| D69 eIDAS signature | `eidas/EidasDocuments` (DSS) | U EidasDocumentsTest, IT eidasDocumentIsFetchedAndVerified |
| D70 approval saga | `service/ApprovalService` compensation | IT consumerLifecycle (happy path); compensation by code review |
| D71 mail outbox | `persistence/OutboxEntity`, `jobs/MailJob` | J (job runs, failure path with closed SMTP port) |
| D72 Keycloak rights | `keycloak/realm-simpl.json` | manual (create by newuser and eidas1 assigns APPLICANT) |
| D73 attribute codes checked | `TemplateService.checkCodes`, `client/ExternalClients` SAP | IT templateAdministrationAndRules, consumerLifecycle |
| D74 retired ids | not built | none |
| D75 requested-documents badge | `ui/src/labels.ts hasRequestedDocuments`, `StatusLabel.vue` | B (code path), IT (slot without template) |
| D76 load test seed | not built (see DEVIATIONS.md) | none |
| E1 Keycloak realm | `keycloak/realm-simpl.json` | S |
| E2 token validation | `config/SecurityConfig` | IT authenticationAndRoles |
| E3 PostgreSQL | `images/postgres`, Flyway `V1__schema.sql` | IT (Testcontainers) |
| E4 no broker | none | none |
| E5 ports and base paths | `compose.yaml`, `application.yml` | S, F |
| E6 stubs and test controls | `stubs/`, short job intervals in `compose.yaml` | IT, S |
| E7 reuse choices | see REUSE.md | none |
| Q1 to Q8 | see QUALITY.md | QUALITY.md |
