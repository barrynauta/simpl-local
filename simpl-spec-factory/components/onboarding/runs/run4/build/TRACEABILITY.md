# Traceability: Onboarding, run 4

Written 9 Dec 2026 from the build in `work/` and the inputs in `input/`. No human was asked; assumptions are listed at the end.

## 1. What is traced and how to read it

- **Decisions**: all 78 entries of `input/decisions/decisions.json` (D1 to D36, E1 to E7, Q1 to Q8, D52 to D78).
- **Stories**: one row per story file in `input/specs/stories/` (141 files). `input/specs/stories-added-run4/` holds only `CHECK.md` (the D78 analysis of 9 credential stories that are already in `stories/`), so it adds no rows.
- The contract is the published OpenAPI plus `input/specs/api/CORRECTIONS.md` (D65). Where CORRECTIONS changes a code that an older decision named, the build follows CORRECTIONS and the row says so.
- Paths are short. `BE` means `backend/src/main/java/eu/simpl/onboarding/`. `UI` means `ui/src/app/`. Test names: backend ITs in `backend/src/test/java/eu/simpl/onboarding/it/`, unit tests `HelpersTest` and `CallerTest`, Playwright specs in `ui/e2e/`, UI unit specs `*.spec.ts` under `ui/src/app/`, and `smoke.sh` (through the real gateway and the stubs).
- "none" in the tested-by column means no own test of the build checks it. The backend ITs mock `Clients`, `KeycloakAdmin` and `Notifier`, so outgoing calls and e-mails are only seen by `smoke.sh` (partly) or not at all.

Status values:

- **implemented**: the build does what the decision or story asks (as amended by later decisions).
- **partial**: some of it is built, a named part is missing or differs.
- **not implemented**: nothing found in the build.
- **dropped by decision**: a decision removed it from scope; nothing is expected.

## 2. Decisions

| Id | Short title | Where implemented | Tested by | Status |
|---|---|---|---|---|
| D1 | Source hierarchy; paths from the published OpenAPI | BE `web/*Controller` paths as published; UI clients generated from the published OpenAPI (`UI api/generated/`); `BE resources/static/v1/openapi/` | ReferenceApiIT (openApiAndHealthAreServed) | implemented |
| D2 | Retired and superseded stories | Nothing built for the retired stories; SIMPL-31019/AC5 redirect after delete in `UI pages/notary/request-detail.ts` | (see story rows) | implemented |
| D3 | Registration is Keycloak | No form in the UI; realm `onboarding` registration and password policy in `iaa/setup-realm.py`; `UI pages/public/start-page.ts` | public.spec (portal button logs in to realm onboarding) | implemented |
| D4 | One error format (problem+json, urn types) | `BE error/GlobalExceptionHandler`, `ProblemTypes`, `ApiException` (title for the SIMPL-20249 texts); `UI core/problem.ts` | ReferenceApiIT (errorsFollowTheContract), HelpersTest (problemTypes), problem.spec, errors.spec | implemented |
| D5 | Status codes and order of checks | 401/403 at the gateway (E2) and `BE web/Caller` (401 without token); 413 in `web/RequestFilter`; 400/404/409 in the services; wrong-state submit, approve, reject, requestRevision answer 400 per CORRECTIONS; unknown template GET answers 204 per CORRECTIONS | RequestFlowIT, TemplateApiIT, ReferenceApiIT, CallerTest, smoke.sh (401, 403) | implemented (assumption: evaluateFaultRules in a wrong state also answers 400, as the other status moves) |
| D6 | Whose objects each role reaches | `BE service/RequestService` load, loadAsOwner, loadAsNotary (404 for others), search filter on owner; template and admin roles by the gateway route table | RequestFlowIT (createReadAndAccess, deletionRulesAndSearch), RequestFlowIT (applicant PATCH of the timeframe answers 400) | implemented |
| D7 | Request state machine | `BE domain/RequestStatus`, `RequestService.changeStatus`, `EvaluationService.decide`, `Jobs.stuck`; no abort transition | RequestFlowIT, EvaluationIT | partial |
| D8 | Rule evaluation: snapshot, outcomes, precedence | `BE service/EvaluationService` (snapshot at creation in `RequestService.create`, REJECTED re-run only on changed content, composite precedence), `RuleService` (composite needs 2 children), `RuleDef` | EvaluationIT, TemplateApiIT, HelpersTest (ruleValidity) | implemented |
| D9 | Create and submit separate; submit answers 200 | `BE RequestService.submit`; `UI pages/applicant/request-create.ts` then detail with a Submit button | RequestFlowIT, applicant.spec | implemented |
| D10 | Comments, documents, eIDAS fetch per status | `BE RequestService.addComment`, `upload`, `deleteDocument`, `requestAdditionalDocument`, `fetchEidasAttributes` (409 for a non-eIDAS login); `UI shared/documents-panel.ts`, `comments-panel.ts` | RequestFlowIT, EvaluationIT | implemented |
| D11 | Upload body, MIME type, size | `BE RequestService.upload` (base64, 413 above max, content signature via `service/ContentTypes`), `requestAdditionalDocument` (mime type by id); no malware scan | RequestFlowIT, HelpersTest (contentTypesUseTika) | implemented |
| D12 | Expiration timeframe and expiry | `BE domain/TimeUnitValue` (YEAR 365.2425 days), `Checks.timeframe` (0 to 1000), `Jobs.expire` (cause 'Closed due to inactivity'), `Mails.expired` (upstream template) | JobsIT, TemplateApiIT, RequestFlowIT, HelpersTest (timeUnits) | implemented |
| D13 | Deletion by applicant, NOTARY, retention job, DELETE /user | `BE RequestService.delete`, `purge`; `Jobs.retention`, `Jobs.deleteAccounts`, `markForDeletion`; `client/KeycloakAdmin`; `web/Tier1Controller` DELETE /tier1/v2/user | RequestFlowIT, JobsIT, applicant.spec | implemented |
| D14 | Creating a request | `BE web/Tier1Controller` POST /tier1/v2/onboardingRequests, `RequestService.create` and `resolveTemplate` (template id wins), applicant snapshot from token, 409 same organisation; `UI request-create.ts`; APPLICANT as realm default role in `iaa/setup-realm.py` | RequestFlowIT (createReadAndAccess), smoke.sh | implemented |
| D15 | Several requests; duplicate organisation name | `BE RequestService.create` duplicate check; no caps | RequestFlowIT | partial |
| D16 | Limits on pages and arrays | not built (page size bound kept as upstream) | none | dropped by decision |
| D17 | Approval: identity attributes and cross-system steps | `BE RequestService.approveNow` (IdP create, SAP assign, status in one transaction, no compensation), `setIdentityAttributes` (any non-final status), `client/Clients`, `client/DependencyException` (503 or the dependency status) | RequestFlowIT (approvalAndCredential), smoke.sh | implemented |
| D18 | Credential phase belongs to the IdP; credentialId only | `BE RequestService.update` (credentialId only on APPROVED, base58 48 bytes via `service/Base58`) | RequestFlowIT, HelpersTest (base58RoundTripAndSha384Check), smoke.sh | implemented |
| D19 | Monetisation out of scope | nothing built (no agreement state, field or event) | none | implemented (exclusion respected) |
| D20 | E-mails through the notification service (Apprise) | `BE client/Notifier` (after commit, retries with backoff), `service/Mails`, `KeycloakAdmin.notaryEmails`; apprise and mailpit in `compose.yml` | smoke.sh (mails read from Mailpit) | implemented |
| D21 | Onboarding procedure templates | `BE service/TemplateService` (one per participant type 409, delete in use 409, one EIDAS document template, document template used by a rule 409, type rules on PUT/POST) | TemplateApiIT | implemented |
| D22 | Content check rules and the validation call | `BE client/Clients` validate (POST {uri}/v1/validate, 204/400/other mapping, 10 s timeout), `client/ServiceToken` (client credentials of onboarding-sa); `RuleService.validationUri` (http or https, no allow list) | TemplateApiIT, EvaluationIT (client mocked) | implemented |
| D23 | Dependency timeouts, retries, circuit breaker | not built | none | dropped by decision |
| D24 | eIDAS rules, documents, attributes | `BE service/EidasCatalogue`, `RuleService` (eIDAS checks), `EvaluationService` (CONTAINS, IS_PRESENT, first value only), `ReferenceService.requireEidasEnabled` (403) | EvaluationIT (presenceCompositeAndEidasRules), EidasOffIT, HelpersTest (eidasCatalogueHasStableIds) | implemented |
| D25 | Comments and instructions plain text | `BE domain/RequestComment` (stored as sent); `UI shared/comments-panel.ts`, `request-summary.ts` (interpolation) | components.spec (plain-text rendering), RequestFlowIT | implemented |
| D26 | Authentication, roles, exposed operations | As amended by E2: the gateway validates tokens and roles; `BE web/Caller` decodes claims (401 when missing or broken); `web/RequestFilter` (nosniff, no-store); `config/WebConfig` (CORS); setLabel and getUserOnboardingData built per D28 and D36 | CallerTest, ReferenceApiIT (headers, CORS), smoke.sh (401, 403) | implemented (as amended by E2, D28, D36) |
| D27 | Administration pages per role | `UI core/guards.ts`, `core/domain.ts` (landing by role), `pages/public/access-denied.ts` | guards.spec, domain.spec, management.spec, applicant.spec, public.spec | implemented |
| D28 | Status labels and setLabel | `BE domain/StatusLabel`, `db/migration/V1__schema.sql` (seeded labels), `ReferenceController` PATCH /onboardingStatus/{id}; `UI core/domain.ts` | ReferenceApiIT (statusesAndLabels), domain.spec | implemented |
| D29 | Business logs | `BE logging/BusinessLog` (four events, logger 'business', lower case), calls in `RequestService` and `Jobs` | none (no own test reads the business log) | implemented |
| D30 | Correlation id and health | `BE web/RequestFilter`, `logging/TraceContext`, `client/Http` (traceparent passed on); actuator health in `application.yml`, no /metrics | ReferenceApiIT (traceparent, health) | implemented |
| D31 | Unknown body properties answer 400 | not built | none | dropped by decision |
| D32 | Applicant, template, rule names | API names as published in `BE web/Dtos`; prose terms in UI | none specific | implemented |
| D33 | Four participant types | `BE domain/ParticipantType`, seeded in `V1__schema.sql` | ReferenceApiIT (participantTypesArePublicAndSeeded) | implemented |
| D34 | Dates and e-mails in lists | `UI pages/notary/request-list.ts` ('Requester email' column and filter), `shared/request-summary.ts`; `BE RequestService.predicates` (organisation substring, email exact, case-insensitive) | RequestFlowIT, management.spec | implemented |
| D35 | Who decided is not shown | `UI shared/request-summary.ts` (decision time only) | components.spec | implemented |
| D36 | Contract changes and versions | Serves /v1, /tier1/v2 and /v1/info/version; setLabel, getUserOnboardingData, SIMPL-24263 deletes, SIMPL-22405 limits, SIMPL-20249 messages built | ReferenceApiIT, RequestFlowIT, TemplateApiIT | implemented |
| E1 | Keycloak, two upstream realms | `iaa/setup-realm.py`, `iaa/setup-extra.py`, `iaa/keycloak/`; claims `client-roles` and `idp` read in `BE web/Caller` | CallerTest, public.spec, smoke.sh | implemented |
| E2 | Real Tier 1 gateway in front; no token validation in the component | `compose.yml` service tier1-gateway (3.0.5), `iaa/gateway.yml`; `BE web/Caller` reads claims without signature check | CallerTest (readsClaimsWithoutCheckingTheSignature), smoke.sh | implemented |
| E3 | PostgreSQL, documents in the database | `compose.yml` postgres; Flyway `V1__schema.sql`; `BE domain/DocumentContent` (bytea) | all ITs (Testcontainers PostgreSQL 16) | implemented |
| E4 | No broker | no Kafka in `compose.yml` or code | none | implemented |
| E5 | Ports and base paths | `application.yml` (API and actuator on 8080), `compose.yml` port map | smoke.sh | implemented |
| E6 | Stubs and test controls | `stubs/mappings/` (IdP, SAP, eIDAS user-info, validation), `config/OnboardingProperties`, job interval knobs in `application.yml` | JobsIT (short intervals), smoke.sh | implemented |
| E7 | Reuse choices | `BE service/Jobs` (scheduler with PostgreSQL advisory lock), `client/Http` (RestClient), Apprise notifier, EUI UI with generated clients | JobsIT | implemented |
| Q1 | Response time | not built | none | dropped by decision |
| Q2 | Throughput | not built | none | dropped by decision |
| Q3 | Limits and bounded resources | not built | none | dropped by decision |
| Q4 | Availability and backup | not built | none | dropped by decision |
| Q5 | Design load and scaling | not built | none | dropped by decision |
| Q6 | Maintainability targets | not built | none | dropped by decision |
| Q7 | Recoverability of jobs | not built as a target (stuck job exists, D7) | none | dropped by decision |
| Q8 | Observability metrics | not built | none | dropped by decision |
| D52 | Bulk PUT of rules replaces the list | `BE service/RuleService` replace; `UI pages/manager/template-detail.ts`, `rule-model.ts` | TemplateApiIT (validationRules) | implemented |
| D53 | eIDAS reads in the wrong state | `BE RequestService.eidasAttributes` (400 non-eIDAS, empty 200 before fetch) | EvaluationIT | implemented |
| D54 | Unknown slot id in upload | `BE RequestService.upload` (400) | RequestFlowIT | implemented |
| D55 | Database down answers 503 | not built (a store-down backend exists in `compose.yml` for the tests only) | none | dropped by decision |
| D56 | No metrics endpoint; log key `logger` | `BE logging/JsonLineFormatter`; actuator exposes health only | none specific | implemented |
| D57 | Instructions stored as sent | `BE TemplateService` (stored as sent), `Mapper` (omitted only when null) | RequestFlowIT, TemplateApiIT | implemented |
| D58 | Deleted account in the log | `BE Jobs.logAccountDeleted` (field applicant_account_id) | none | implemented |
| D59 | Username and password in create body | not built | none | dropped by decision |
| D60 | Validation stub over https | not built | none | dropped by decision |
| D61 | Concurrent additive writes | not built | none | dropped by decision |
| D62 | 405 and 406 are Spring defaults | `BE error/ProblemTypes`; `UI core/problem.ts` | problem.spec, errors.spec, ReferenceApiIT | implemented |
| D63 | MIME type values unique (exact) | `BE domain/MimeType`, `ReferenceService` (409); `UI pages/manager/mime-types.ts` | ReferenceApiIT (mimeTypesLifecycle), management.spec | implemented |
| D64 | Pages past the last one | `BE ReferenceService` (MAX_OFFSET), `RequestService.search` | RequestFlowIT (page=5 empty) | implemented |
| D65 | Contract = published OpenAPI plus CORRECTIONS | published YAML served from `BE resources/static/v1/openapi/`; generated UI clients | ReferenceApiIT | implemented |
| D66 | Public start page | `UI pages/public/start-page.ts` | public.spec | implemented |
| D67 | Landing after login: request list | `UI core/domain.ts`, `core/guards.ts`, `app.routes.ts` (legacy route redirect) | applicant.spec, public.spec, guards.spec, domain.spec | implemented |
| D68 | eIDAS switch and Keycloak URL at container start | `UI core/runtime-config.ts`, `main.ts`, `ui/docker/40-onboarding-ui-config.sh`; `eidas.enabled` in `application.yml`; eIDAS-off backend and UI in `compose.yml` | EidasOffIT, domain.spec (runtime config) | implemented |
| D69 | eIDAS signature check (DSS) | not built | none | dropped by decision |
| D70 | Approval saga compensation | not built | none | dropped by decision |
| D71 | Mail outbox | not built | none | dropped by decision |
| D72 | Keycloak fine-grained rights | not built | none | dropped by decision |
| D73 | Identity attribute codes checked against SAP | not built | none | dropped by decision |
| D74 | Retired criteria | retired criteria not built; SIMPL-24286/AC3 built (create by template id in `UI request-create.ts`) | applicant.spec | implemented |
| D75 | 'Additional documents requested' badge | `UI core/domain.ts`, `core/template-lookup.service.ts`, `shared/request-summary.ts`, `pages/applicant/request-list.ts`, `request-detail.ts` | domain.spec, components.spec | implemented |
| D76 | Seed for the load test | not built | none | dropped by decision |
| D77 | Comment author = preferred_username | `BE RequestService.addComment`, `domain/RequestComment`; `UI shared/comments-panel.ts` | RequestFlowIT (author 'bob') | implemented |
| D78 | CSR upload and credential download | `UI shared/credentials-panel.ts`, `core/credential.service.ts`, `pages/applicant/request-detail.ts`; IdP stubs in `stubs/mappings/idp-*.json` | credential.service.spec, components.spec, smoke.sh (CSR, issue, link, second download without a new credential) | implemented |

Decision counts: implemented 55, partial 2, not implemented 0, dropped by decision 21.

## 3. Stories

| Story | Title (short) | Decisions | Implemented in | Tested by | Status |
|---|---|---|---|---|---|
| SIMPL-246 | Admin dashboard access granted (T2IAA_M) | D27 | `UI core/guards.ts`, realm authority | guards.spec, domain.spec, management.spec | implemented |
| SIMPL-255 | Admin dashboard access denied | D27, D66 | `UI pages/public/access-denied.ts`, guards | public.spec, guards.spec | implemented |
| SIMPL-256 | View onboarding resources (start page) | D2, D66 | `UI pages/public/start-page.ts` | public.spec | implemented (default button AC replaced by SIMPL-23304, D2) |
| SIMPL-257 | Register via Keycloak and create a request | D3, D14 | Keycloak realm onboarding; `Tier1Controller`; `request-create.ts` | applicant.spec, smoke.sh | implemented (registration page is Keycloak's) |
| SIMPL-259 | Site access denied without account | D3 | `UI core/auth.service.ts`, guards (login redirect); Keycloak refuses bad credentials | public.spec | implemented |
| SIMPL-260 | Site access granted | D3, D67 | guards, auth service | public.spec, applicant.spec | implemented (lands on the list, D67) |
| SIMPL-261 | Fill the request form, see the summary | D9, D14 | `request-create.ts` then `applicant/request-detail.ts` | applicant.spec | implemented |
| SIMPL-263 | View IN PROGRESS request | D28 | `applicant/request-detail.ts`, `shared/request-summary.ts` | applicant.spec, components.spec | implemented |
| SIMPL-264 | View APPROVED request | D35, D78 | `request-summary.ts`, `credentials-panel.ts` | components.spec, credential.service.spec | implemented |
| SIMPL-266 | View REJECTED request | D7, D25 | `request-summary.ts` (rejection cause) | components.spec | implemented |
| SIMPL-268 | Download credentials archive | D78 | none | none | dropped by decision (D78, superseded by SIMPL-22408) |
| SIMPL-271 | Dashboard without NOTARY denied | D27 | access-denied, guards | management.spec, guards.spec | implemented |
| SIMPL-272 | Dashboard with NOTARY granted | D27 | `UI pages/notary/request-list.ts` | management.spec | implemented |
| SIMPL-273 | NOTARY dashboard, no requests | | `notary/request-list.ts` (empty state) | none | implemented |
| SIMPL-274 | NOTARY dashboard, requests present | D6 | `notary/request-list.ts`; `RequestService.search` | management.spec, RequestFlowIT | implemented |
| SIMPL-275 | NOTARY dashboard ordering | | `notary/request-list.ts` sort; `RequestService.orders` | RequestFlowIT | implemented (UI sort not covered by e2e) |
| SIMPL-276 | NOTARY dashboard filtering | D34 | `notary/request-list.ts` filters; `RequestService.predicates` | management.spec, RequestFlowIT | implemented |
| SIMPL-277 | NOTARY request detail | D17 | `notary/request-detail.ts` | management.spec | implemented |
| SIMPL-278 | NOTARY approval and rejection | D7, D17 | `notary/request-detail.ts`; `RequestService.approve`, `reject` | RequestFlowIT, smoke.sh | implemented (UI buttons not covered by e2e) |
| SIMPL-1148 | View identity attributes (paged) | D2, D74 | none | none | dropped by decision (D2, replaced by SIMPL-8228) |
| SIMPL-1152 | Select identity attributes (old) | D2, D74 | none | none | dropped by decision (D2, replaced by SIMPL-7929, 8228) |
| SIMPL-2815 | Registration improvement | D2, D3 | none | none | dropped by decision (D3) |
| SIMPL-3910 | Registration improvement | D2, D3 | none | none | dropped by decision (D3) |
| SIMPL-4636 | CSR upload for an approved request | D18, D78 | `credentials-panel.ts`, `credential.service.ts` | credential.service.spec, components.spec, smoke.sh | implemented (CSR check is the IdP's) |
| SIMPL-4637 | Request summary page | D18, D25, D78 | `request-summary.ts` | components.spec | implemented (rich text not built, D25) |
| SIMPL-4649 | NOTARY requests more documents (UI) | D10, D75 | `notary/request-detail.ts` | RequestFlowIT (API only) | implemented |
| SIMPL-4650 | Applicant fills requested documents | D10, D75 | `shared/documents-panel.ts` | domain.spec, components.spec | implemented |
| SIMPL-4652 | NOTARY views documents | D10 | `documents-panel.ts` | none | implemented |
| SIMPL-4653 | Applicant views documents | D10 | `documents-panel.ts` | none | implemented |
| SIMPL-4655 | NOTARY writes comments | D25, D77 | `shared/comments-panel.ts` | components.spec | implemented (plain text; rich text dropped by D25) |
| SIMPL-4690 | Applicant writes comments | D25, D77 | `comments-panel.ts` | applicant.spec, components.spec | implemented |
| SIMPL-4697 | NOTARY writes rejection cause | D7 | `notary/request-detail.ts` reject dialog | RequestFlowIT | implemented |
| SIMPL-4699 | Applicant sees rejection cause | D25 | `request-summary.ts` | components.spec | implemented |
| SIMPL-4746 | Template summary page | D27 | `UI pages/manager/template-list.ts` | management.spec | implemented |
| SIMPL-4747 | Create a template per participant type (UI) | D21 | `manager/template-detail.ts` | TemplateApiIT (API only) | implemented |
| SIMPL-5114 | Template management API | D21, D57 | `TemplateController`, `TemplateService` | TemplateApiIT | implemented |
| SIMPL-5115 | MIME types API | D11, D63 | `ReferenceController`, `ReferenceService`; `manager/mime-types.ts` | ReferenceApiIT, management.spec | implemented |
| SIMPL-5123 | Public creation of a request | D2, D74 | none | none | dropped by decision (D2) |
| SIMPL-5152 | Add a comment (API) | D6, D10, D77 | `RequestService.addComment` | RequestFlowIT | implemented |
| SIMPL-5190 | Request additional documents (API) | D10, D11 | `RequestService.requestAdditionalDocument` | RequestFlowIT | implemented |
| SIMPL-5193 | Applicant adds a document (API) | D6, D10, D11, D54 | `RequestService.upload` | RequestFlowIT | implemented |
| SIMPL-5236 | Request management API | D2, D6 | `RequestController`, `RequestService` | RequestFlowIT | implemented (AC2, AC3 replaced, D2) |
| SIMPL-5488 | IdP PUT /participants/{id}/csr | D78 | IdP operation; stubbed in `stubs/mappings/idp-put-csr*.json` | smoke.sh (via stub) | dropped by decision (D78: not this component) |
| SIMPL-5504 | Approve (API) | D5, D7, D17 | `RequestService.approve`, `approveNow` | RequestFlowIT, smoke.sh | implemented |
| SIMPL-5505 | Reject (API) | D7 | `RequestService.reject` | RequestFlowIT | implemented |
| SIMPL-5594 | Download credentials | D78 | `credential.service.ts` | credential.service.spec, smoke.sh | implemented (AC2 renewed credential superseded, D78) |
| SIMPL-5691 | Template expiration timeframe (API) | D2, D12, D21 | `TemplateService`, `TimeUnitValue` | TemplateApiIT | implemented (AC1 to AC7 retired, D2) |
| SIMPL-5693 | Request expiration timeframe (API) | D2, D12 | `RequestService.update` | RequestFlowIT | implemented (AC1 to AC5 retired, D2) |
| SIMPL-5698 | Create and submit (UI) | D9 | `request-create.ts`, `applicant/request-detail.ts` | applicant.spec (create) | implemented (UI submit not covered by e2e) |
| SIMPL-6248 | Automatic rejection of stale requests | D12 | `Jobs.expire` | JobsIT | implemented |
| SIMPL-6270 | Request a revision (API) | D5, D7 | `RequestService.requestRevision` | RequestFlowIT | implemented (400 on a wrong status, CORRECTIONS) |
| SIMPL-6273 | State machine | D7 | `RequestStatus`, `RequestService.changeStatus`, `EvaluationService.decide` | RequestFlowIT, EvaluationIT | implemented |
| SIMPL-6275 | Submit for review (old) | D2, D9 | none | none | dropped by decision (D2, replaced by SIMPL-10821) |
| SIMPL-6283 | Ask for a revision (UI) | D10 | `notary/request-detail.ts` | none | implemented |
| SIMPL-6284 | Submit for review (UI) | D9 | `applicant/request-detail.ts`, `core/domain.ts` | domain.spec | implemented |
| SIMPL-6362 | Re-run FAULT rules (API) | D8 | `RequestService.evaluateFaultRules` | EvaluationIT | implemented |
| SIMPL-6364 | Content check rules (API) | D22 | `RuleService`, `Clients` validate | TemplateApiIT, EvaluationIT | implemented |
| SIMPL-6620 | Event log for status changes | D2 | none | none | dropped by decision (D2, replaced by SIMPL-32181) |
| SIMPL-7923 | Content check rules (UI) | D8, D22 | `manager/template-detail.html`, `rule-editor.ts`, `rule-model.ts` | none | implemented |
| SIMPL-7924 | Submit with rules (API) | D8, D9 | `RequestService.submit`, `EvaluationService` | EvaluationIT | implemented |
| SIMPL-7928 | Template identity attributes (API) | D17 | `TemplateController` identityAttributes | TemplateApiIT | implemented |
| SIMPL-7929 | Request identity attributes before approval (API) | D17 | `RequestService.setIdentityAttributes` | RequestFlowIT | implemented |
| SIMPL-8226 | Re-run FAULT rules (UI) | D8 | `notary/request-detail.ts` (Retry Failed Rules) | domain.spec | implemented |
| SIMPL-8227 | Template identity attributes (UI) | D17 | `template-detail.html` | none | implemented |
| SIMPL-8228 | Request identity attributes (UI) | D17 | `notary/request-detail.ts` | none | implemented |
| SIMPL-8410 | Name on document templates (API) | D21 | `TemplateService` | TemplateApiIT | implemented |
| SIMPL-8499 | Composite rules (API) | D8 | `RuleService`, `EvaluationService` | TemplateApiIT, EvaluationIT | implemented |
| SIMPL-8500 | Composite rules (UI) | D8 | `rule-editor.ts` | none | implemented |
| SIMPL-8887 | Name on document templates (UI) | D21 | `template-detail.html` | none | implemented |
| SIMPL-9745 | Time unit for the timeframe (API) | D12 | `TimeUnitValue`, `TemplateService` | TemplateApiIT, HelpersTest | implemented |
| SIMPL-9746 | Time unit for the timeframe (UI) | D12 | `template-detail.html` | none | implemented |
| SIMPL-10115 | Delete rejected requests (job) | D13 | `Jobs.retention` | JobsIT | implemented |
| SIMPL-10510 | Presence rules (API) | D8 | `RuleService`, `EvaluationService` | TemplateApiIT, EvaluationIT | implemented |
| SIMPL-10511 | Presence rules (UI) | D8 | `rule-editor.ts` | none | implemented |
| SIMPL-10611 | Rule results decide the status | D8 | `EvaluationService.decide` | EvaluationIT | implemented |
| SIMPL-10820 | Re-submit with rules | D8, D9 | `EvaluationService` (re-run on changed content) | EvaluationIT | implemented |
| SIMPL-10821 | Submit without rules | D9 | `RequestService.submit`, `EvaluationService.decide` | RequestFlowIT | implemented |
| SIMPL-12206 | Stuck evaluation job | D7 | `Jobs.stuck`, `EvaluationService.recover` | JobsIT | implemented |
| SIMPL-13256 | NOTARY revision hint | D10 | `documents-panel.ts`, `notary/request-detail.ts` | none | implemented |
| SIMPL-13257 | Applicant upload hint | D10 | `documents-panel.ts` | none | implemented |
| SIMPL-15726 | CSR upload blocked once a credential exists | D78 | `credential.service.ts` | credential.service.spec | implemented |
| SIMPL-15909 | Registration field validation | D2, D3 | none | none | dropped by decision (D3) |
| SIMPL-17750 | Disable download once installed | D78 | none | none | dropped by decision (D78: re-download stays enabled, SIMPL-22408 AC3) |
| SIMPL-17944 | CSR upload through tier1/v2 | D78 | `credentials-panel.ts`, `credential.service.ts` | credential.service.spec, smoke.sh | implemented |
| SIMPL-17945 | Download through POST credentials | D78 | `credential.service.ts` | credential.service.spec, smoke.sh | implemented (button hidden, not disabled, without CSR: D78) |
| SIMPL-18234 | Application instructions (UI, manager) | D25, D57 | `template-detail.html` | components.spec | implemented |
| SIMPL-18235 | Application instructions (API) | D57 | `TemplateService` | TemplateApiIT, RequestFlowIT | implemented |
| SIMPL-18329 | Applicant reads instructions (UI) | D25 | `request-summary.ts` | components.spec | implemented |
| SIMPL-18603 | Registration without greetings page | D2, D3 | none | none | dropped by decision (D3) |
| SIMPL-18671 | Participant detail, assign attributes | D2, D74 | none | none | dropped by decision (D2, out of scope) |
| SIMPL-18911 | Block deleting a document template used by a rule (UI) | D21 | `rule-model.ts`, `template-detail.ts` | none | implemented |
| SIMPL-19809 | Applicant reads instructions (API) | D57 | `Mapper` (onboardingTemplate.applicationInstructions) | RequestFlowIT | implemented |
| SIMPL-19832 | NOTARY warned on status change (mail) | D20 | `Mails.notaries`, `KeycloakAdmin.notaryEmails`, `Notifier` | smoke.sh (Ready for Review mail to notary1) | implemented |
| SIMPL-19833 | Applicant warned on status change (mail) | D7, D12, D20 | `Mails.statusChanged`, `Mails.expired`, `Notifier` | smoke.sh (APPROVED mail to applicant1) | implemented |
| SIMPL-20243 | Applicant eIDAS document (UI) | D10, D24 | `documents-panel.ts` | none | implemented |
| SIMPL-20249 | Applicant eIDAS document (API) | D4, D10 | `RequestService.fetchEidasAttributes` | EvaluationIT | implemented |
| SIMPL-20250 | eIDAS rules (UI) | D24, D68 | `rule-editor.ts`, `rule-model.ts` | none | implemented |
| SIMPL-20251 | eIDAS rules (API) | D24, D68 | `RuleService`, `ReferenceService.requireEidasEnabled` | TemplateApiIT, EidasOffIT | implemented |
| SIMPL-20516 | eIDAS document on templates (UI) | D21, D68 | `template-detail.html` | none | implemented |
| SIMPL-20517 | Document template types (UI) | D21 | `template-detail.html` | none | implemented |
| SIMPL-20519 | eIDAS document on templates (API) | D21, D68 | `TemplateService` (one EIDAS, 409) | TemplateApiIT, EidasOffIT | implemented |
| SIMPL-20532 | Document template types (API) | D21 | `TemplateService` | TemplateApiIT | implemented |
| SIMPL-20596 | Read eIDAS attributes (API) | D6, D53 | `RequestService.eidasAttributes` | EvaluationIT | implemented |
| SIMPL-20623 | Evaluate eIDAS rules | D24 | `EvaluationService` | EvaluationIT | implemented |
| SIMPL-20636 | Prefill info for eIDAS applicant | D2, D74 | none in the UI (GET /v1/user/onboardingData still served per D36) | RequestFlowIT (endpoint) | dropped by decision (D2, deprecated by SIMPL-24271) |
| SIMPL-20637 | eIDAS attribute list (API) | D24, D68 | `ReferenceController` /eidasAttributes, `EidasCatalogue` | ReferenceApiIT, HelpersTest | implemented |
| SIMPL-21599 | NOTARY views eIDAS attributes (UI) | D24 | `documents-panel.ts` | none | implemented |
| SIMPL-21602 | eIDAS applicant creates a request (API) | D2, D14 | `Tier1Controller`, `RequestService.create` | RequestFlowIT | implemented (AC5 deprecated, D2) |
| SIMPL-21608 | Create or resume after eIDAS login (UI) | D67, D74 | guards landing, `request-create.ts` | applicant.spec, guards.spec | implemented (lands on the list, D67; AC5 retired) |
| SIMPL-22405 | Update timeframe and credentialId (API) | D6, D12, D18 | `RequestService.update`, `Base58` | RequestFlowIT, HelpersTest | implemented |
| SIMPL-22408 | Download credentials (newest) | D78 | `credential.service.ts`, `credentials-panel.ts` | credential.service.spec, components.spec, smoke.sh | implemented |
| SIMPL-22676 | Multiple requests (UI) | D15, D67 | `applicant/request-list.ts`, `app.routes.ts` | applicant.spec | implemented |
| SIMPL-22677 | Multiple requests (API) | D2, D15 | `RequestService.create` | RequestFlowIT | partial (duplicate organisation check ignores REJECTED requests) |
| SIMPL-22684 | Create or resume after Keycloak registration (UI) | D3, D66, D67 | `start-page.ts`, `request-create.ts` | public.spec | implemented |
| SIMPL-22686 | Keycloak applicant creates a request (API) | D2, D14 | `Tier1Controller`, `RequestService.create` | RequestFlowIT, smoke.sh | implemented (AC3 deprecated, D2) |
| SIMPL-22924 | eIDAS create without prefill checks | D14 | `RequestService.create` | RequestFlowIT | implemented |
| SIMPL-23296 | Applicant reads basic user info | D14 | `Tier1Controller` GET /tier1/v2/user | RequestFlowIT | implemented |
| SIMPL-23302 | Remove applicant fields from the form | D3, D14 | `request-create.ts` | applicant.spec | implemented |
| SIMPL-23304 | Deprecate the legacy creation page | D66, D67 | `app.routes.ts` redirect | applicant.spec | implemented |
| SIMPL-23307 | Create by template reference (API) | D14 | `RequestService.resolveTemplate` | RequestFlowIT | implemented |
| SIMPL-24176 | Block deleting a document template used by a rule (API) | D5, D21 | `TemplateService` (409) | TemplateApiIT | implemented |
| SIMPL-24262 | Allow deleting a used rule (UI) | D52 | `template-detail.ts`, `rule-model.ts` | none | implemented |
| SIMPL-24263 | Allow deleting a used rule (API) | D8, D36, D52 | `RuleService` delete | TemplateApiIT | implemented |
| SIMPL-24267 | Search by organisation (API) | D34 | `RequestService.predicates` | RequestFlowIT | implemented |
| SIMPL-24268 | NOTARY sees organisation name (UI) | D34 | `notary/request-list.ts`, `request-summary.ts` | management.spec | implemented |
| SIMPL-24269 | Delete account only after final rejection | D13 | `Jobs.retention`, `KeycloakAdmin` | JobsIT | implemented |
| SIMPL-24271 | No prefill of organisation name | D2, D26 | `request-create.ts` | none | implemented |
| SIMPL-24286 | Create by template id (UI) | D1, D14, D74 | `request-create.ts` | applicant.spec | implemented |
| SIMPL-24290 | Applicant lists templates (API) | D6 | `TemplateController` GET list; `core/template-lookup.service.ts` | TemplateApiIT | implemented |
| SIMPL-31016 | NOTARY views contact e-mail (UI) | D34 | `request-summary.ts` | none | implemented |
| SIMPL-31018 | Applicant deletes a request (UI) | D13 | `applicant/request-detail.ts` | applicant.spec | implemented |
| SIMPL-31019 | NOTARY deletes a request (UI) | D2, D13 | `notary/request-detail.ts` | RequestFlowIT (API only) | implemented |
| SIMPL-31308 | Applicant gives contact e-mail (UI) | D14 | `request-create.ts` | applicant.spec | implemented |
| SIMPL-31459 | Contact e-mail on create (API) | D2, D14, D34 | `RequestService.create` (`Checks.email`) | RequestFlowIT | implemented |
| SIMPL-31472 | Contact e-mail in details (API) | D1 | `Mapper` | RequestFlowIT | implemented |
| SIMPL-31473 | Contact e-mail in the list (API) | | `Mapper`, `RequestService.search` | RequestFlowIT | implemented |
| SIMPL-31476 | Applicant views contact e-mail (UI) | | `request-summary.ts` | none | implemented |
| SIMPL-31514 | NOTARY deletes a request (API) | D2, D5, D13 | `RequestService.delete`, `purge` | RequestFlowIT | implemented |
| SIMPL-31515 | Applicant deletes a request (API) | D6, D7, D13 | `RequestService.delete`, `purge` | RequestFlowIT | implemented |
| SIMPL-31516 | Business log of deletions | D29, D58 | `BusinessLog`, `RequestService.purge`, `Jobs.logAccountDeleted` | none | implemented (not covered by own tests) |
| SIMPL-32181 | Business log of creation and status changes | D2, D29 | `BusinessLog`, `RequestService.create`, `changeStatus` | smoke.sh (business log record of the approval) | implemented |

Story counts (141): implemented 126, partial 1, not implemented 0, dropped by decision 14.

## 4. Partial and not implemented (feeds DEVIATIONS.md)

- D7 partial: the name 'temporarily rejected' for the automatic EVALUATING to IN_PROGRESS move appears nowhere; UI and e-mails show only the status label IN PROGRESS.
- D15 partial: the duplicate organisation check skips REJECTED requests, so an applicant can reuse a name while the rejected request still exists; D15 and SIMPL-22677 refuse it in any status.
- SIMPL-22677 partial: same cause as D15 (duplicate name allowed when the other request is REJECTED).

Fixed after the first pass (9 Dec): D6 and SIMPL-22405/AC7 (the applicant may set only credentialId, else 400) and D34 and SIMPL-276 (e-mail filter on the applicant's e-mail only), both with tests in RequestFlowIT. smoke.sh now reads the APPROVED and Ready for Review mails from Mailpit (D20, SIMPL-19832, SIMPL-19833) and the business log record of the approval (SIMPL-32181). JobsIT.stuckEvaluationIsFinishedByTheJob covers the stuck-evaluation job (SIMPL-12206).

Also for DEVIATIONS.md (implemented, but no own test checks it): D29, D58 and SIMPL-31516 (business log of deletions); D22 service token (client mocked in the ITs). Many UI-only stories have no e2e or unit test (rows with "none").

## Assumptions

1. Roles per path and token validation are the gateway's (E2, image 3.0.5, route table not inspected). Rows that rely on it (D6 template access, D14 403 without APPLICANT, D26) are marked from the build's wiring, not from a gateway test, except the 401 and 403 that smoke.sh checks.
2. CORRECTIONS.md wins over D5 where they differ: 400 on illegal status moves and 204 on an unknown template id are counted as implemented. evaluateFaultRules in a wrong status also answers 400; I read CORRECTIONS' "as upstream" as covering it.
3. D21's "empty instructions stored as absent" is replaced by D57 (stored as sent); D17 removes the non-empty attribute rule of D5 step 9; D26's "component validates tokens" is replaced by E2. Rows follow the later decision.
4. D19 and E4 are exclusions; "implemented" means nothing was built against them.
5. Q7 is a dropped target; the stuck-evaluation job itself is traced under D7 and SIMPL-12206.
