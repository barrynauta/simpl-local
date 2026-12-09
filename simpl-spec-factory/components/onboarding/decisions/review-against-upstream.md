# Decisions versus spec and upstream (41 open decisions, Onboarding)

Method: each decision text in decisions.json was read in full (including the 8 Dec 2026 amendments), then checked against the specs (stories, OpenAPI, Confluence review) and the upstream code. Only read-only file reads and GET calls on the live stack (localhost:51101, onboarding-be 3.0.4) were used.

Path abbreviations used below:

- BE = ~/src/gitlab/governance/participant-management/onboarding/onboarding/onboarding-be/src/main/java/eu/europa/ec/simpl/onboarding
- BERES = ~/src/gitlab/governance/participant-management/onboarding/onboarding/onboarding-be/src/main/resources (application.yml, db/changelog/changelogs)
- FE = ~/src/gitlab/governance/participant-management/onboarding/onboarding/onboarding-fe/src (applicant UI only)
- ADMINFE = ~/src/gitlab/security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-fe/src (the NOTARY and T2IAA_M pages live HERE, not in onboarding-fe)
- GW = ~/src/gitlab/security/access-control-and-trust/supporting-security-services/gateway/tier-1-gateway/src/main/resources/config/routes-authority.yml
- COMMON = ~/src/gitlab/security/access-control-and-trust/supporting-security-services/common/iaa-common/simpl-spring-boot-starter/src/main/java/eu/europa/ec/simpl/common
- DEMO = ~/src/wt-requirements/simpl-demo/real-stack/iaa
- SPECS = ~/src/simpl-local/simpl-spec-factory/components/onboarding/specs
- EXP = ~/src/simpl-local/simpl-spec-factory/components/onboarding/experiments/upstream/classes-gateway.md

Findings that cut across several decisions (verified):

1. Backend error media type: the backend itself answers application/problem+json (live GET on 51101: 400, 401, 404 all problem+json). Only the gateway-made 401 and 403 are application/json (EXP lines 68-71 show the gateway body with "instance":null,"properties":null). The EXP note "upstream errors are application/json" holds for the gateway, not the backend.
2. Upstream onboarding-be does NOT validate tokens or roles. It decodes the bearer JWT claims (COMMON/security/TierOneAuthInfoJwtCodec.java:20-30: roles from claim "client-roles", eIDAS from claim "idp" equal to "eidas"). Signature, audience and role checks are done by the Tier 1 gateway (GW lines 480-860, role per method and path).
3. Since 17 Mar 2026 rule executions are snapshots: validation_rule_execution.validation_rule_id is dropped (BERES/db/changelog/changelogs/2026-03-17-15-30-validation-rule-snapshot-migration.yaml:12-14), so a rule can always be deleted. SIMPL-24263 AC1 and AC2 (Created 2026-02-19) say the same.
4. Ids of seeded reference data (statuses, participant types) are random per deployment (EXP line 537: status ids differ between two runs). "Stable seeded ids" is not an upstream property.
5. Source/live mismatch: the checked-out source (application.yml:48 base-path "/") would serve /health/liveness, but the running 3.0.4 image serves /actuator/health, /actuator/health/liveness, /actuator/health/readiness, /actuator/info (all 200), and no /metrics or /actuator/metrics (404). Git log: commit 5fd0952d (12 Oct 2026, SIMPL-30601) moved the path in source; the image seems to predate it. Treat the live image as the 3.0.4 truth.
6. "Create by template" is what upstream does: the create call accepts onboardingProcedureTemplate.id (preferred) or participantType.id, and the applicant UI posts the template id (FE/app/application/create-onboarding-request/create-onboarding-request.component.ts:70).

Class legend: A = spec gap, upstream decides. B = spec clear, build follows the spec. C = mainly asks owners to fix a spec document. D = still open. "A (confirmed)" means the decision already matches upstream and the spec, no change needed.

---

## D1 Source hierarchy, legacy paths

- Class: C
- Verdict: The source order is a factory rule (kept, amended 8 Dec). The real ask is that owners fix the legacy paths in stories; the build already follows the OpenAPI paths, which are exactly what upstream serves.
- Evidence: SPECS/stories/SIMPL-5190.md:22-28 (`/onboarding-request/{id}/document`), SIMPL-5152.md:22-26 (`PATCH /onboarding-request/{id}/comment`), SIMPL-5504.md:22, SIMPL-6270.md:22 (`/request-revision`) use legacy paths. Upstream controllers implement the generated OpenAPI interfaces (BE/controllers/OnboardingRequestControllerV1.java:50-53 `@RequestMapping("v1")`, OnboardingRequestControllerTier1V2.java:27 `tier1/v2`). Gateway routes use the same paths (GW 672 and 768-856).
- Fix asked of owners: replace legacy paths and methods in SIMPL-5152, 5190, 5193, 8410, 9745, 24286, 31472 by the OpenAPI operation.
- Build becomes: unchanged, paths and methods from the published OpenAPI (= upstream).

## D3 Registration is Keycloak

- Class: A (confirmed). Part C: owners confirm the older stories are retired.
- Verdict: Spec and upstream agree: no registration form in the component.
- Evidence: SIMPL-22684 AC2 (Created 2025-12-31) says the Keycloak registration form. Upstream FE has no registration route or component (FE/app/app.routes.ts, whole file) and only text "Register to obtain new credentials" (FE/assets/i18n/en.json:30). The onboarding realm enables registration and carries the password policy: DEMO/keycloak/onboarding-realm.json (registrationAllowed true, passwordPolicy "length(10) and maxLength(64) and upperCase(1) and specialChars(1) and lowerCase(1) ...").
- Build becomes: no form; Keycloak onboarding realm does registration; password policy is a realm setting (take the upstream realm values).

## D4 One error format

- Class: A (main). Parts: B (SIMPL-20249 says "title"), confirmed (media type on the backend).
- Verdict: problem+json on the backend is right. The type list, exact member list and message placement are the factory's invention; upstream uses a different scheme.
- Evidence:
  - Media type: live GET /v1/onboardingRequests/zzz answers 400 `application/problem+json` {"detail","instance","status","title"} (no type). Gateway-made 401/403 are `application/json` (EXP lines 68-71).
  - Types: upstream uses `urn:problem-type:simpl:<badRequest|conflict|notFound|unsupportedMediaType|unauthorized|forbidden|unprocessableEntity|serviceUnavailable|badGateway|gatewayTimeout|internalServerError>` with optional `:suffix` (COMMON/exceptions/http/HttpExceptionBuilder.java:17-123, 152-160). Spring-generated errors (400 on a bad UUID, 404, 405, 406) carry no type at all (EXP lines 213, 222-224: members detail, instance, status, title).
  - Message placement: upstream puts messages in `detail` and sets title to the HTTP reason phrase (HttpExceptionBuilder.java:156-160; e.g. BE/controllers/OnboardingRequestControllerV1.java:209 and :219 `.withDetail("Only users authenticated via eIDAS can upload this document")`). SIMPL-20249 AC (SPECS/stories/SIMPL-20249.md:33-38) says "the title of the error is ..." (spec clear, upstream differs). OpenAPI Problem schema (onboarding-v1.yaml:5737-5762) fixes no list of types.
  - Upstream adds a `traceId` property when a trace id is in the thread context (COMMON/exceptions/RestExceptionHandler.java:63, 74-77), which D4's "exactly these members" forbids.
- Build becomes: problem+json; type `urn:problem-type:simpl:<badRequest|conflict|notFound|...>` per upstream (drop the 17-name list); message in detail; for the two SIMPL-20249 messages also put the text in title (spec); allow traceId. D62 notes 405/406 come from Spring without type.

## D8 Rule evaluation: snapshot, outcomes, precedence

- Class: A (mostly confirmed). Parts: B (identity attribute precondition), A (caps).
- Verdict: Snapshot, outcome order and composite precedence match upstream. Three details differ: re-run of REJECTED rules, auto-approval attribute condition, composite caps.
- Evidence:
  - Snapshot of active, valid rules at creation: BE/services/mappers/OnboardingRequestMapper.java:106-118 (`filter(validationRule -> validationRule.isValid(instantSource))`), BE/entities/ValidationRule.java:114-123 (active, validSince before now, validTo empty or after now). Agrees with SIMPL-7924 AC4 and SIMPL-24263 AC1.
  - Outcome: BE/services/impl/RuleExecutionResultEvaluator.java:86-109: all SUCCESS gives AutoApprovalEvent when any execution has autoApproval else EvaluationSuccess (IN_REVIEW); otherwise a REJECTED execution of a required rule gives TemporaryReject (IN_PROGRESS), anything else EvaluationError (IN_REVIEW). Same result as D8 (1) to (4).
  - Composite: BE/ruleexecutors/CompositeValidationRuleExecutor.java:44-62: ALL: REJECTED, then FAULT, then SUCCESS; AT_LEAST_ONE: SUCCESS, then REJECTED, then FAULT. Equals the amended D8 (Confluence diagram wins).
  - Resubmit: BE/statemachine/SubmitWithRulesGuardHandler.java:22-24 sets only executions that are neither SUCCESS nor REJECTED to IN_PROGRESS; a document upload resets its executions to NOT_EXECUTED (BE/statemachine/UploadDocumentHandler.java:100-110). So a REJECTED rule is re-run only when its document changed. D8 says a REJECTED required rule is re-run on resubmit even if unchanged: upstream does not.
  - Shortcut: BE/services/impl/OnboardingRequestServiceImpl.java:116-125: Submit goes to the "with rules" event only when some execution is NOT_EXECUTED, FAULT or REJECTED, else "without rules" (straight to IN_REVIEW). So the D8 shortcut exists upstream (Confluence V2 says Submit With Rules always evaluates; the shortcut is a separate event).
  - Attribute condition: not in upstream (AbstractApproveHandler.java:24-34 reads attributes, no emptiness check). SIMPL-8228 AC6 (SPECS/stories/SIMPL-8228.md:37) says approve without attributes shows a warning "participant will be onboarded without identity attributes", i.e. allowed.
  - Caps: upstream requires at least 2 children (BE/model/ValidationRuleModel.java:149 `@Size(min = 2)`), no maximum of 10 and no depth limit found.
- Build becomes: keep snapshot, outcome order, composite precedence; REJECTED executions are re-run only when their document content changed (upstream); no "at least one identity attribute" condition for automatic approval; composite rules need at least 2 children, no max 10 or depth 3.

## D12 Expiration timeframe and expiry

- Class: B (main: minimum value, rejection text). Parts: A (YEAR length, PATCH states), C (SIMPL-19833 e-mail).
- Verdict: number plus unit, expiry only in IN_PROGRESS, clock from last status change, REJECTED with a comment all match. The minimum of 1, the cause text, the PATCH status rule and the e-mail text do not.
- Evidence:
  - Minimum: SIMPL-22405 (SPECS/stories/SIMPL-22405.md:27) "positive integer number, min 0, max 1000". Upstream BE/entities/Timeframe.java:22-23 `@Min(0) @Max(1000)`, BE/model/ExpirationTimeFrame.java:7 `@PositiveOrZero`. D12 refuses 0: spec wins the other way, accept 0.
  - YEAR: upstream `ChronoUnit.YEARS` (Timeframe.java:36) = 365.2425 days; spec silent. D12 says 365 days.
  - Expiry only IN_PROGRESS, based on lastStatusUpdateTimestamp: BE/scheduled/RejectStaleOnboardingRequestsTask.java:49-53 (matches SIMPL-6248 AC1).
  - Cause text: SIMPL-6248 AC3 says "closed due to inactivity" (no exact string). Upstream writes "Request expired" (BE/statemachine/TimeoutEventHandler.java:55) and adds a comment authored "Expiration timeframe bot" with that cause (RejectStaleOnboardingRequestsTask.java:81).
  - E-mail: upstream sends the "expired" template whose text says "has been deleted due to inactivity" (BERES/templates/onboarding-request-expired-email.tlf:3), as SIMPL-19833 AC6 says, although the request is only REJECTED. D12 asks to change the story.
  - PATCH: upstream has no state check; the NOTARY can change the timeframe in any status (BE/services/impl/OnboardingRequestServiceImpl.java:356-389; EXP line 728 shows 200 on a final request where the build expected 409).
- Fix asked of owners: SIMPL-19833 AC6 e-mail text (rejected vs deleted).
- Build becomes: accept 0 to 1000; YEAR as 365.2425 days; rejectionCause per spec wording (suggest "Closed due to inactivity", spec phrase; upstream literal is "Request expired"); PATCH timeframe allowed in any status; expiry e-mail text as upstream template until owners fix AC6.

## D14 Creating a request: who, body fields, template, account

- Class: B (main: template by id; participantType by id). Parts: A (role assignment, applicant snapshot, one request per organisation).
- Verdict: The decision (value of participantType, template ignored) departs from both the newest stories and upstream, which agree with each other: create by template id.
- Evidence:
  - SIMPL-23307 (Created 2026-01-21) AC: request body carries a link to the onboarding procedure template, participant type ignored when a template id is given; invalid template id gives 400. SIMPL-24286 (Created 2026-02-20) UI creates by template id. Both newer than SIMPL-22686 (2025-12-31).
  - Upstream: BE/controllers/OnboardingRequestControllerTier1V2.java:95-125 (template id first, else participantType.id, else 400 "Either onboarding procedure template id or participant type id must be provided"). UI: FE/app/application/create-onboarding-request/create-onboarding-request.component.ts:67-70. One template per participant type: BERES/db/changelog/changelogs/2024-11-25-11-00-migration.yaml (uc_onboarding_procedure_template_participant_type).
  - Role: stories (SIMPL-21602 AC1, 22686 AC1, 22924 AC1) say the APPLICANT role is assigned. Upstream onboarding-be never assigns a role (BE/services/impl/OnboardingRequestCreationServiceImpl.java:104 is only a log line). The gateway requires APPLICANT for POST /tier1/v2/onboardingRequests (GW 480-482) and the onboarding realm gives APPLICANT as default role to every registered user (DEMO/keycloak/onboarding-realm.json, default-roles-onboarding composite: offline_access, APPLICANT, uma_authorization).
  - Applicant data: upstream copies applicant data from the token (CreationServiceImpl.java:60-66, 74-77, 150) and ignores name fields; email lookup via findByEmail.
  - One request per organisation per applicant, case-insensitive: CreationServiceImpl.java:111-130 gives 409 "An applicant can create only one onboarding request for the same organization" (SIMPL-22677 AC, Created 2025-12-30). No 10-request cap upstream.
  - Pending role request check (SIMPL-21602 AC8): only mentioned in a javadoc (OnboardingRequestControllerTier1V2.java:50), no code found.
  - Contact email required: SIMPL-31459.
- Build becomes: body {organization, contactEmail, onboardingProcedureTemplate.id (preferred) or participantType.id}; template id wins; no role assignment by the component (APPLICANT comes from the realm default role; callers without APPLICANT get 403 from the gateway); applicant snapshot from token; 409 on same organisation for the same applicant.

## D17 Approval: identity attributes and cross-system steps

- Class: A (main). Parts: B (attribute precondition), C (BP03A.05 order).
- Verdict: The compensation is already dropped (amendment). Remaining differences: attribute precondition, when attributes can be edited, status-first order, IdP reference.
- Evidence:
  - Attribute edit: upstream allows PUT identityAttributes in IN_PROGRESS, EVALUATING and IN_REVIEW and answers 409 only for APPROVED or REJECTED (BE/services/impl/OnboardingRequestServiceImpl.java:699-708; BE/controllers/OnboardingRequestControllerV1.java:521-537; unknown code gives 400 at :526). Spec silent (SPECS/stories/SIMPL-7929.md AC2, OpenAPI updateOnboardingRequestIdentityAttributes description "If the list is empty, all existing attributes will be deleted" onboarding-v1.yaml:2881). D17 says IN_REVIEW only.
  - Precondition: SIMPL-8228 AC6 (SPECS/stories/SIMPL-8228.md:37) allows approval without attributes after a warning. Upstream has no check (BE/statemachine/AbstractApproveHandler.java:24-34, 72-82). D17 answers 400 preconditionNotMet: against spec and upstream.
  - Order: upstream sets the status first, then creates the participant, then assigns attributes (AbstractApproveHandler.java:24-33), inside one `@Transactional` approve (OnboardingRequestServiceImpl.java:129-130), so a failure rolls back the status. Identity Provider is called with organization, contactEmail, applicant id and email (ParticipantAdapter.java:45-50), not with the request id; no idempotency reference, no compensation.
  - Failures: unreachable dependency gives 503 "A dependent service is temporarily unavailable" (COMMON/exceptions/RestExceptionHandler.java:215-224), an HTTP error from the dependency is passed on with its own status (:248-258). There is no 504.
  - Participant created by IdP at `/tier1/v2/participants` and attributes assigned at SAP `/tier1/v2/participants/{id}/identityAttributes` (openapi/tier-1 files).
- Fix asked of owners: BP03A.05 before the decision (TCV view already shows participant and attributes before "approved").
- Build becomes: PUT attributes allowed in any non-final status; approval allowed with an empty set; steps and rollback as upstream (status, IdP create, SAP assign in one transaction, no compensation, no reference); dependency errors 503 (or the dependency's status).

## D22 Content check rules and the validation call

- Class: A. Part D: the OAuth2 question.
- Verdict: The amended D22 now equals upstream.
- Evidence: BE/services/impl/ValidationEngineServiceImpl.java: call `validateDocument` with {documentName, documentContent}; 204 SUCCESS; 400 with errors REJECTED (handleBadRequestException, errors mapped to remarks); 400 without errors, 5xx or other exception FAULT (toFaultResult, timeout gives TIMEOUT_ERROR remark); validation URL has "/v1/validate" stripped then re-appended by the client; read timeout from `document-validation-engine.timeout: 10s` (BERES/application.yml:93). No token is sent. Spec: documentvalidator-v1.yaml:17-19 declares oauth2AuthCode and oauth2ClientCredentials, with example URLs only (lines 135-149); no client or scope is named.
- Open: does onboarding authenticate to the validator. The spec declares OAuth2 but does not say with which client; upstream sends nothing. Not decidable from sources, so that single question stays D.
- Build becomes: as the amended D22 (no token sent, 10 s read timeout, no allow list).

## D24 eIDAS rules, documents, attributes

- Class: A (confirmed). Part C: add MimeType and EidasAttribute CDM classes.
- Verdict: All behaviours in D24 match upstream.
- Evidence: enum `DocumentType {UPLOAD, EIDAS}` (BE/model/DocumentType.java), OpenAPI enum (onboarding-v1.yaml:6507-6509); CONTAINS is case-sensitive `String.contains` and IS_PRESENT is attribute presence (BE/ruleexecutors/EidasRuleExecutor.java:100-150); a rule on a request without a fetched eIDAS document is REJECTED with remark EIDAS_DOCUMENT_NOT_PRESENT (EidasRuleExecutor.java:100-110, 195-200); eIDAS disabled gives 403 "eIDAS Login feature disabled" on create and update of rules and templates (BE/controllers/ValidationRuleController.java:322-324, BE/services/impl/ValidationRuleServiceImpl.java:536-556, BE/services/impl/OnboardingProcedureTemplateServiceImpl.java:71-73, 134-136, 210); the eIDAS catalogue is shipped data (EidasAttributeServiceImpl.java:31 `attributesFilePath`). "Multi-valued any value" is not visible in code: getValueByUri returns the first match (BE/model/EidasAttributesValues.java:11-15). Experiment EXP:732-733 shows the build and upstream agree on the 403 "disabled" case.
- Build becomes: unchanged, except multi-valued: first value only, as upstream.

## D27 Administration pages per role

- Class: A (confirmed).
- Verdict: Upstream does exactly this split.
- Evidence: ADMINFE/app/app.routes.ts: `onboarding-requests` and `onboarding-requests/:id` with roles NOTARY; `onboarding-templates` with role T2IAA_M; `unauthorized` page (ADMINFE/assets/i18n/en.json:254-257 title "Role Restricted Access", message "Access denied. Your role does not grant permission to view this content."). Spec: SIMPL-246 AC3, SIMPL-271 AC3.
- Build becomes: same split; use the upstream access denied text above.

## D28 Status labels are fixed

- Class: B (spec and upstream agree against the decision).
- Verdict: Labels are upper case with a space, and setLabel exists upstream and in the OpenAPI. D28 changes both.
- Evidence: seeded labels "IN REVIEW", "IN PROGRESS" (BERES/db/changelog/changelogs/2024-11-26-12-00-update-table-onboarding-status.yaml:24,30); live GET /v1/onboardingStatus returns IN REVIEW, IN PROGRESS, APPROVED, REJECTED, EVALUATING; stories write IN PROGRESS and IN REVIEW (SIMPL-6270.md:15, 13257.md:34); admin UI shows "IN PROGRESS" etc. (ADMINFE/assets/i18n/en.json:278-282). `PATCH /onboardingStatus/{id}` (setLabel) is in the OpenAPI (operationId setLabel) and implemented (BE/controllers/OnboardingStatusController.java:38-47); gateway role T2IAA_M (GW 664). Ids are not stable across deployments (EXP:537). "accepted" appears only in old story text.
- Build becomes: labels IN PROGRESS, EVALUATING, IN REVIEW, APPROVED, REJECTED; build setLabel; no promise of stable ids.

## D29 Business and security logs

- Class: B (spec and upstream agree against the decision).
- Verdict: D29 renames events and fields and adds security events that neither spec nor upstream have.
- Evidence:
  - Spec: SIMPL-32181 (Created 2026-08-27) names ONBOARDING_REQUEST_CREATED and ONBOARDING_REQUEST_STATUS_CHANGE with fields: request id, organisation name, participant type, applicant account id, initiator user id, previous status, new status, actor USER or SYSTEM; SIMPL-31516 (2026-08-12) ONBOARDING_REQUEST_DELETED and APPLICANT_ACCOUNT_DELETED, with a note that after SIMPL-33480 operations are lower case.
  - Upstream: BE/constants/BusinessOperationsConstants.java (operations upper case: ONBOARDING_REQUEST_CREATED, ONBOARDING_REQUEST_STATUS_CHANGE, ONBOARDING_REQUEST_DELETED, APPLICANT_ACCOUNT_DELETED; keys onboarding_request_id, organisation_name, participant_type, applicant_account_id, previous_status, new_status, initiator_user_id, actor, creation_date, participant_id) and BE/logging/BusinessLogger.java:25-110; custom log level BUSINESS (COMMON-LOGGING log4j2.xml, ~/src/gitlab/administration/observability/logging/common-logging/common-logging-java-utils/src/main/resources/log4j2.xml:3-5, 18-30).
  - Not found anywhere: events access_denied, template_changed, validation_rule_changed, mime_type_changed, identity_attributes_changed, and the names onboarding_request_status_changed, actorUsername, fromStatus, toStatus. EXP lines 695-705 show the upstream does not emit them.
  - Case: spec says lower case after the logging library upgrade (not in 3.0.4, which is upper case).
- Build becomes: only the four events and the field set of SIMPL-32181 and SIMPL-31516; operation names as spec (lower case as the note says; upstream 3.0.4 emits upper case, pick lower case per spec note); no extra security events.

## D30 Correlation id and health

- Class: A (amended to upstream).
- Verdict: Health and metrics follow upstream's actuator, traceparent stays.
- Evidence: BERES/application.yml:40-62: actuator exposure health,info, probes enabled, tracing sampling 1.0, OTLP endpoint. Live 3.0.4: /actuator/health (groups liveness, readiness), /actuator/health/liveness and /actuator/health/readiness 200, /actuator/info 200, no metrics. Source HEAD with base-path "/" would give /health/liveness. Project rule API-75 names traceparent. Upstream puts a traceId into error bodies when present (RestExceptionHandler.java:74-77). Not verified in code: traceparent parsing and forwarding (done by the Spring tracing library; no onboarding class touches it).
- Build becomes: as the amended D30; use the actuator paths of the image you replicate (live: /actuator/health/..., HEAD source: /health/...), no /metrics.

## D32 Applicant, template, rule names

- Class: C
- Verdict: A glossary and BP03A wording change; the build keeps the API names, which is what upstream does.
- Evidence: API names in SPECS/api/onboarding-be/onboarding-v1.yaml (OnboardingTemplate, onboardingProcedureTemplateId, OnboardingValidationRule, required, forApproval, active, validSince, validTo); upstream UI uses "Organization name", "Requester email" (ADMINFE/assets/i18n/en.json:289-290).
- Fix asked of owners: update BP03A to "applicant organisation" where the organisation is meant; confirm "onboarding procedure template" as the prose term.
- Build becomes: API names as published; prose terms per D32.

## D33 Participant type: fixed four, one per request

- Class: A (confirmed). Part C: add the enum to the API.
- Verdict: Upstream has exactly the four seeded values, one per request.
- Evidence: seeds BERES/db/changelog/changelogs/2024-09-30-17-00-participant_type-table.yaml:73 and 2024-11-28-13-00-seeding-participant-type.yaml; live GET /v1/participantTypes returns CONSUMER, APPLICATION_PROVIDER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER with the labels in D33; only a GET exists (BE/controllers/ParticipantTypeController.java:26). The request has a single participantType (BE/model/OnboardingRequestModel.java:16). Ids are random per deployment (finding 4).
- Build becomes: unchanged, but "stable seeded ids" is not guaranteed upstream; create requests carry the id from GET (D14).

## D34 Dates and e-mails in lists

- Class: A (main). Part B: column name.
- Verdict: Upstream differs on the last-change date and the e-mail filter match; the rename is not in the spec.
- Evidence: admin list shows `row.applicant.email` under "Requester email", `creationTimestamp` as "Request date", and `updateTimestamp` as "Last change date" (ADMINFE/app/administration/requests/requests.component.html:73-74, 90, 99-100; en.json:289-296). Upstream filter: applicant email is matched with `equal` on lower-cased value, an exact match, not substring (BE/repositories/specifications/OnboardingRequestSpecification.java:20-34); organisation is case-insensitive substring (:46-53); status is exact enum (:37-43); invalid status value gives 500 upstream (EXP:586). SIMPL-274 AC (heading "Requester Email", "Request Date"), SIMPL-275 AC ("last update date"), SIMPL-22676 ("Last change date") fix the column names; none says which timestamp.
- Build becomes: email column "Requester email" per spec; "Last change date" = updateTimestamp (upstream); email filter exact, case-insensitive on applicant email; organisation filter substring, case-insensitive.

## D35 Who decided is not shown

- Class: A
- Verdict: Upstream has no such field or UI item; the stories ask for it but the OpenAPI cannot carry it.
- Evidence: BE/model/OnboardingRequestModel.java:14-36 has no decidedBy; applicant UI and admin UI show none. Stories ask: SIMPL-264.md:26 (name and role of the approving authority user), SIMPL-4637.md:21 and :38 (username that manages the request), SIMPL-266.md:26.
- Build becomes: unchanged (drop the items; show the decision time from updateTimestamp or lastStatusUpdateTimestamp per D34).

## D36 Contract changes, versions

- Class: C
- Verdict: A list of 100+ departures from the published OpenAPI. Under the new rule most are not built; the owners are asked to update the OpenAPI, which is what C means here.
- Evidence (checked items):
  - Versions: served v1, tier1/v2, applicationinfo v1; no tier1 v1 (BE/controllers). FE pins onboarding v1 1.7.2 and tier1 v2 2.2.2 (FE package.json: @simpl-iaa/api-client-onboarding-v1 1.7.2, onboarding-tier1-v2 2.2.2). Confirmed.
  - getOnboardingTemplate 204 stays 204 upstream (live GET /v1/onboardingProcedureTemplates/{unknown} answers 204; EXP:733 shows the same). createMimeType unsupported value answers 415 upstream (BE/controllers/MimeTypeController.java:30-36, EXP:749-750), OpenAPI says 422.
  - Illegal state moves answer 400 "Operation not permitted" upstream (OnboardingRequestControllerV1.java:55 and :570-572), published OpenAPI has no 409 on submit/approve/reject/requestRevision (operation list in onboarding-v1.yaml), and the stories say 400 (SIMPL-6270.md:23, 25). EXP:464-505 shows upstream 400 or 403 where the build says 409.
  - deleteValidationRule in-use: becomes 204 upstream (EXP:758, finding 3), not 409 (SIMPL-24263 AC1).
  - Unknown body properties accepted upstream (EXP:24-25, 28), page size above 100: onboardingRequests is clamped to 100 (BE/services/impl/OnboardingRequestServiceImpl.java:494-498), mimeTypes accepts 101 and more (live GET /v1/mimeTypes?size=500 answers 200).
  - Not built list: setLabel and getUserOnboardingData both exist upstream and in the OpenAPI (BE/controllers/OnboardingStatusController.java:38, BE/controllers/OnboardingUserController.java).
  - Roles: upstream getStatus is APPLICANT and NOTARY (GW 659-662), createMimeType NOTARY and T2IAA_M (GW 502-506), getParticipantTypes open without a token (GW 48-51 public-urls).
- Fix asked of owners: take the proposed OpenAPI diff, and state how long each major stays (the latter is D: not decided by spec or upstream).
- Build becomes: follow the published OpenAPI plus upstream behaviour; keep from the list only what a clear story requires (SIMPL-24263 deletes, SIMPL-22405 limits, SIMPL-20249 messages); build setLabel and getUserOnboardingData.

## E1 Identity provider: Keycloak, one realm

- Class: A
- Verdict: Keycloak yes; one realm "simpl" and the claims differ from upstream.
- Evidence: upstream runs two realms, authority (NOTARY, T2IAA_M, ONBOARDER_M, FED_M, IATTR_M, T1UAR_M, APPLICANT among others) and onboarding (only APPLICANT; registration enabled; default role APPLICANT) (DEMO/keycloak/authority-realm.json, onboarding-realm.json; DEMO/config/gateway.yml:2-6 `jwt-configuration.primary.realm: authority`, `applicant.realm: onboarding`). Service account client `onboarding-sa` with realm-management manage-users (DEMO/config/onboarding.yml:12-13, onboarding-realm.json). Roles come from claim `client-roles`, eIDAS from claim `idp` equal to "eidas" (COMMON/security/TierOneAuthInfoJwtCodec.java:20-30, 73-80); E1 uses `authProvider`. Keycloak version 26.4.7 (DEMO/docker-compose.yml).
- Build becomes: two realms (authority, onboarding) as upstream; client `onboarding-sa`; token claims `client-roles` and `idp`; test users per realm (D14 applicants in onboarding realm, notary and manager in authority realm). SD_PUBLISHER role not present upstream (not found), keep only as test data if needed.

## E2 Gateway and token validation

- Class: A
- Verdict: Upstream puts the Tier 1 gateway in front and the backend trusts it; the component does not validate tokens.
- Evidence: finding 2; GW holds the role table; EXP:576-581 shows the backend lets a request through without the role check (403 expected, 400 or 201 answered) and without a token for GET /v1/participantTypes (EXP:539-541). The backend only decodes claims (COMMON/security/AuthServiceImpl.java:24-45).
- Build becomes: either run the real gateway (authority profile, routes-authority.yml, as DEMO/docker-compose.yml service tier1-gateway) in the test environment, or copy its role table into the component; do not invent a second token validator. Needs Barry's call on which of the two (the choice is environment, both follow upstream).

## E3 Store: PostgreSQL

- Class: A (confirmed)
- Evidence: DEMO/docker-compose.yml postgres:16-alpine; document content is bytea (BERES/db/changelog/changelogs/2024-10-01-12-00-create-onboarding_procedure_template-tables.yaml:338); no object store; Liquibase changelogs under BERES/db/changelog.
- Build becomes: unchanged. (Upstream schema is Liquibase; "schema is the code writer's" is fine.)

## E4 No broker

- Class: A (confirmed)
- Evidence: outbox table dropped (BERES/db/changelog/changelogs/2025-03-28-11-00-drop-outbox-table.yaml); DEMO/docker-compose.yml:40 "Onboarding no longer uses Kafka"; Kafka is only for users-roles.
- Build becomes: unchanged.

## E5 Ports and base paths

- Class: A
- Verdict: Upstream has one port (8080), no management port, no TLS in the pod.
- Evidence: BERES/application.yml:40-62 has no management.server.port; live: /actuator/health on the same port 51101 as the API; gateway listens separately (DEMO/docker-compose.yml:204-206). Keycloak is 8080 in its container. Mail goes through Apprise, not SMTP (BERES/application.yml:109-116, DEMO/config/onboarding.yml:16-21 `simpl.notification.apprise`).
- Build becomes: API and actuator on one port; no /metrics (D56); mail via the Apprise notifier abstraction (see D20/E7; Mailpit can stand behind Apprise).

## E6 Stubs and test controls

- Class: A (part D: time controls)
- Verdict: The WireMock base paths and the env variable names are build inventions; upstream endpoints and config names differ.
- Evidence: Identity Provider is `/tier1/v2/participants` (openapi/tier-1/identityprovider-tier1-v2.yaml:38, :499), SAP `/tier1/v2/identityAttributes` and `/tier1/v2/participants/{id}/identityAttributes` (securityattributesprovider-tier1-v2.yaml:53,267,719), users-roles `/tier1/v2/users`, `/roleRequests` (usersroles-tier1-v2.yaml:401,1637). eIDAS comes from `eidas.integration.properties.user-info-endpoint` (BE/services/impl/EidasAssertionDemoFetcherImpl.java:46), not /t1auth. Job settings upstream are cron strings and durations in application.yml: `scheduled-tasks.rejection-of-stale-onboarding-requests.cron` "0 */15 * * * *", evaluate-not-executed every 15 s, delete-rejected retention-time 10d (not P30D), stuck retention-time 1d (BERES/application.yml:73-89); page limit `pagination.page-size-limit: 100` (:123); validation `document-validation-engine.timeout: 10s` (:93). No upstream knob for HOUR length, max requests per applicant or max submissions: those limits do not exist (EXP:718 shows the 21st submit answers 200).
- Why part D: the spec says jobs are configurable by cron (SIMPL-6248 AC1, SIMPL-10115, SIMPL-12206) but nothing says how a test shortens an expiry; upstream cannot do it (EXP "env: expiry cannot be shortened upstream" section).
- Build becomes: stubs at the real tier1/v2 paths; config keys as upstream application.yml; drop MAX_REQUESTS_PER_APPLICANT and MAX_SUBMISSIONS_PER_REQUEST; keep a test-only clock or interval override as an explicit test knob.

## E7 Reuse choices

- Class: A
- Evidence: scheduler is Spring with ShedLock JDBC (BE pom.xml:74-79 shedlock-spring, shedlock-provider-jdbc-template; configurations/SchedulingConfig.java), as E7 says. HTTP client is Spring RestClient via HttpServiceProxyFactory (BE/configurations/ClientConfig.java:84-91), not simpl-http-client. Mail goes through the Apprise sender of simpl-spring-boot-starter (BE pom.xml:28 comment; COMMON/notifications/apprise), not plain SMTP. UI uses EUI (@eui/deps-base 21.4.4) and generated @simpl-iaa api clients (FE package.json:47-55), not participant-fe-components.
- Build becomes: scheduler as E7; HTTP client Spring RestClient; mail through Apprise; UI on EUI with generated clients. Secrets from environment (DEMO/docker-compose.yml:167).

## D52 Bulk PUT of validation rules replaces the list

- Class: B
- Verdict: Replacement is right; the 409 when a left-out rule is in use contradicts spec and upstream.
- Evidence: SPECS/stories/SIMPL-24263.md AC2 (Created 2026-02-19): left-out rule that is used "is physically deleted ... existing onboarding requests continue to use a snapshot". Upstream replaces in one `@Transactional` call: create without id, update with id, delete missing (BE/services/impl/ValidationRuleServiceImpl.java:392-460, deleteAllByIdInBatch at :445). No in-use check; execution rows hold the snapshot and have no foreign key to the rule (finding 3; EXP:758 shows DELETE of a rule used by a request answers 204 where the build expects 409).
- Build becomes: replace; no 409; a rule used by requests is deleted, snapshots stay.

## D53 Problem type for eIDAS attribute reads in the wrong state

- Class: A
- Verdict: Non-eIDAS document gives 400 upstream, matching; "before any fetch" is not an error upstream.
- Evidence: BE/controllers/OnboardingRequestControllerV1.java:283-291 non-eIDAS document gives 400 badRequest "eIDAS attributes are available only on documents of type eIDAS"; before a fetch the service returns the success outcome and the controller yields `null` (OnboardingRequestControllerV1.java:272-281), i.e. an empty 200. OpenAPI getEidasDocumentAttributes declares 400 and 404 (onboarding-v1.yaml, operation getEidasDocumentAttributes). Type name is `urn:problem-type:simpl:badRequest` (D4).
- Build becomes: 400 for a non-eIDAS document (type badRequest); empty 200 when nothing was fetched.

## D54 Unknown slot id in the upload body

- Class: A (confirmed)
- Evidence: BE/statemachine/UploadDocumentHandler.java:41-47 returns InvalidDocument(DOCUMENT_NOT_REQUIRED) when the id is not a slot of the request, mapped to 400 (BE/controllers/OnboardingRequestControllerV1.java:546-548). OpenAPI uploadDocument lists 404 but without a described case. Note: a DocumentNotFound outcome (404) exists for a failing second lookup (:544).
- Fix asked of owners: update uploadDocument OpenAPI (small C part).
- Build becomes: unchanged (400).

## D56 Metrics and log formats

- Class: A
- Verdict: No /metrics (amended); the log key is `logger`, not `logger_name`.
- Evidence: logs are JSON from the common-logging templates, key `"logger"` (log4j2-template.json and log4j2-business-template.json in ~/src/gitlab/administration/observability/logging/common-logging/common-logging-java-utils/src/main/resources/, "logger": {"$resolver": "logger"}); EXP:690 shows lines lack `logger_name`. Actuator exposes only health and info (BERES/application.yml:49-52).
- Build becomes: no metrics endpoint; log key `logger`.

## D57 Empty application instructions on the template response

- Class: A
- Verdict: Upstream stores the value as sent; only null is omitted.
- Evidence: `spring.jackson.default-property-inclusion: NON_NULL` (BERES/application.yml:20); no trimming or normalising in BE/controllers/mappers/OnboardingProcedureTemplateMapperV1.java:45-56 or the template service (grep for isBlank, trimToNull found nothing); EXP:735-736 confirm empty string and whitespace are returned as is. Spec: SIMPL-18235 ACs say "the applicationInstructions property is empty" and SIMPL-19809 says the field is absent when "not filled in". Unclear for "".
- Build becomes: store and return the string as sent; omit only when null.

## D58 Identifying a deleted account in the log

- Class: A
- Verdict: Upstream logs the onboarding applicant id under applicant_account_id, not a Keycloak sub plus a request id.
- Evidence: BE/logging/BusinessLogger.java:112-116 `applicantAccountDeleted(UUID applicantAccountId)` with key applicant_account_id; callers BE/services/impl/ApplicantAccountPurgeServiceImpl.java:108 and BE/scheduled/DeletionOfRejectedOnboardingRequestsTask.java:118 pass the OnboardingApplicant id. SIMPL-31516 AC3 "the ID of the deleted account".
- Build becomes: field `applicant_account_id` with the onboarding applicant id; no deletedUserId, no request id.

## D62 405 handling

- Class: A (confirmed for 405 and 406; the not-built part falls away with D26/D28)
- Evidence: undeclared method answers 405 with Spring's problem body (members detail, instance, status, title; no type) (EXP:222-224); Spring's default also sets the Allow header (not separately verified in the run). Accept header for neither JSON nor problem JSON answers 406 in the same shape (EXP:213). D4 type list `methodNotAllowed` is not an upstream type. The two "not built" paths exist upstream (see D36).
- Build becomes: Spring defaults for 405 and 406; no custom type; both "not built" operations are built.

## D63 Unique MIME type values

- Class: A
- Verdict: Upstream enforces uniqueness only on the exact value, case-sensitive.
- Evidence: BERES/db/changelog/changelogs/2024-11-25-11-00-migration.yaml:156-159 `uc_mime_type_value` on mime_type.value; duplicate-key errors map to 409 (COMMON/exceptions/RestExceptionHandler.java:96-103 UniqueConstraintProblemDetail). A case-only variant is accepted (EXP:747-748: APPLICATION/PDF created with 201, update to "Application/Pdf" 200). Spec silent.
- Build becomes: exact-value uniqueness, 409 on duplicates; no case-insensitive rule.

## D64 Pages past the last one

- Class: A (confirmed)
- Evidence: Spring Data paging gives 200 with empty content and real totals (BE/services/impl/OnboardingRequestServiceImpl.java:494-501, `findAll(spec, safePageable)`); EXP:26 shows the empty page structure {"content":[],"empty":true,"page":{...,"totalPages":0}}.
- Build becomes: unchanged.

## D65 Our OpenAPI carries the decided contract

- Class: C
- Verdict: A factory meta-decision. Under the new rule the decided copy should shrink to the published OpenAPI plus the corrections a clear story forces.
- Evidence: see D36 for what upstream really does; SIMPL-24263 DOCUMENTATION AC asks to update OpenAPI error codes; SIMPL-22405 sets expirationTimeframe min 0, max 1000.
- Fix asked of owners: take the diff into the next release, limited to spec-backed changes (D52, D12, D77, D29).
- Build becomes: writers and fuzzer use the published OpenAPI plus a short list of story-backed corrections, not the full D36 list.

## D66 Public start page

- Class: A (confirmed)
- Evidence: upstream root redirects to application/info (FE/app/app.routes.ts: path '' to application/info) with title, a three-step text and a button "Access the onboarding portal" (FE/app/application/info-page/info-page.component.html:1-17; FE/assets/i18n/en.json:27-35 "info.accessOnboarding"). SIMPL-23304 AC1 (Created 2026-01-21) says the button is shown "regardless eIDAS is enabled or not". The three-step text in upstream is more than "a short text".
- Build becomes: unchanged, with the upstream texts (en.json info.*).

## D67 Landing route after login

- Class: A (uncertain, see below)
- Verdict: Upstream always lands on the request list; the list has the create button, and creation redirects to the detail.
- Evidence: info page button navigates to application/onboarding-requests (FE/app/application/info-page/info-page.component.ts:17-19); the list shows an empty state and a create button (FE/app/application/onboarding-requests/onboarding-requests.component.html:51-57, .ts:67 `hasRequests`); after creation navigates to the detail (create-onboarding-request.component.ts:78); `application/request` always redirects to the creation page (FE/app/app.routes.ts, redirectTo create-onboarding-request). Spec: SIMPL-23304 AC3-4 (legacy URL: existing request goes to details, none goes to creation page) and SIMPL-22684 AC5-7 predate or ignore multiple requests (SIMPL-22677 of 2025-12-30 allows several).
- Why not B: with several requests per applicant allowed (SIMPL-22677) "the details of my request" is no longer defined; the stories were not updated. If the owners read 23304 AC3-4 literally for 0 and 1 request, this becomes B.
- Build becomes: after login go to the request list (upstream); legacy URL application/request redirects to the creation page.

## D68 eIDAS switch and Keycloak URL at container start

- Class: A (confirmed)
- Evidence: FE/assets/env.template.js: `eidas_enabled = parseYaml11Boolean("${EIDAS_ENABLED}")`, `keycloakConfig_url = "${KEYCLOAK_URL}"`, realm, client id, API URL, all filled at container start; backend `eidas.enabled` (BE/configurations/AuthConfig.java:23; EidasProperties). One image serves every environment.
- Build becomes: unchanged; use upstream variable names (EIDAS_ENABLED, KEYCLOAK_URL, KEYCLOAK_REALM, KEYCLOAK_CLIENT_ID, API_URL) for the FE and `eidas.enabled` for the backend.

## D74 Retired criteria in the ids

- Class: B (part). Rest depends on other decisions.
- Verdict: The retired list (72 entries: 50 by D2, 19 by D3, one each by D14, D15, D18) cannot all stay. SIMPL-24286 AC3 (Created 2026-02-20, "created by passing the onboarding template id") is live under the latest-wins rule and upstream does exactly this.
- Evidence: decisions.json D74.retires (SIMPL-24286/AC3 retired by D14); FE/app/application/create-onboarding-request/create-onboarding-request.component.ts:67-70 posts the template id. The D3 group (SIMPL-2815, 3910, 15909, 18603) is consistent with upstream (no form, D3). The D2 group (50 criteria, e.g. SIMPL-5691, 5693, 6275, 1148, 1152) and D15, D18 entries were not judged here (not in my list); SIMPL-21608/AC5 is covered by SIMPL-22677.
- Build becomes: un-retire SIMPL-24286/AC3; keep the D3 group retired; leave D2, D15, D18 entries to their own decisions.

## D75 Indicator for requested documents

- Class: D
- Verdict: The spec asks for an indicator but gives no text, and upstream shows none.
- Evidence: SIMPL-4649 AC4 "an update to the onboarding request status indicating that additional documents are requested". Upstream: requesting a document is IN_REVIEW to IN_REVIEW (BE/statemachine/RequestAdditionalDocument.java getSource/getTarget); the applicant UI only shows a "Mandatory" or "Not mandatory" chip per document (FE/app/application/onboarding-request/onboarding-request.component.html:120) and enables upload only in IN_PROGRESS (:184). No badge text found in FE/assets/i18n/en.json. SIMPL-13256 (2025-05-14, newer than 4649) says the notary must explicitly request a revision.
- Why D: neither the badge text nor its existence is decided; and since upload needs IN_PROGRESS upstream, the applicant only sees the slots after a revision request.
- Build becomes: still open; minimal build is the "Mandatory" chip plus the status after request revision, until Barry or the owners choose the text.

## D77 Author of a comment

- Class: B
- Verdict: Spec says the username; upstream stores first and last name.
- Evidence: SIMPL-4655 AC4 (SPECS/stories/SIMPL-4655.md:25) and SIMPL-4690 AC4 (SIMPL-4690.md:25) "with a timestamp and my username". Upstream: `comment.setAuthor("%s %s".formatted(firstName, lastName))` (BE/statemachine/AddCommentGuardHandler.java:71-73), the reject comment the same (BE/statemachine/RejectGuardHandler.java:39-50), and the account purge anonymises by "first last" (BE/services/impl/ApplicantAccountPurgeServiceImpl.java:64). The OpenAPI example "Aliza Clay" looks like a display name. EXP lines 700-702 (comment author) show the build (username) differs from upstream (display name).
- Caveat: "username" in the stories may be loose language for the display name; purge logic relies on the display name. Keep a note for the owners.
- Build becomes: author = preferred_username (spec); if the purge anonymiser is built, key it on the same value.

---

## Summary table

| id | class | verdict |
|---|---|---|
| D1 | C | build follows OpenAPI paths (= upstream); owners fix legacy paths in 7 stories |
| D3 | A | Keycloak registration confirmed by spec and upstream |
| D4 | A | problem+json fine on backend; type list and members invented; upstream types and message in detail; 20249 title part B |
| D8 | A | snapshot, outcome order, composite order match; no re-run of unchanged REJECTED, no attribute condition, no caps |
| D12 | B | minimum is 0 (22405), cause text per 6248, PATCH any status, YEAR as ChronoUnit; e-mail text C |
| D14 | B | create by template id (23307, 24286, upstream); no role assignment by component; one request per organisation |
| D17 | A | status-first single transaction, no compensation; attributes editable in any open state; approval without attributes allowed (8228 AC6) |
| D22 | A | amended call equals upstream; OAuth2 question stays D |
| D24 | A | all behaviours match upstream (confirmed) |
| D27 | A | page split matches admin UI routes (confirmed) |
| D28 | B | labels IN PROGRESS etc.; setLabel exists in spec and upstream; ids not stable |
| D29 | B | spec and upstream events and fields; extra security events dropped |
| D30 | A | actuator health as upstream; traceparent stays |
| D32 | C | glossary and BP03A wording; API names unchanged |
| D33 | A | four seeded types confirmed; ids not stable |
| D34 | A | last change = updateTimestamp; email filter exact; column "Requester email" |
| D35 | A | no decidedBy upstream; drop items |
| D36 | C | owners update OpenAPI; most listed changes not built (build follows upstream/published) |
| E1 | A | two realms, client onboarding-sa, claims client-roles and idp |
| E2 | A | upstream has a gateway in front; component does not validate tokens |
| E3 | A | PostgreSQL 16, bytea confirmed |
| E4 | A | no broker confirmed |
| E5 | A | one port; actuator on same port; mail through Apprise |
| E6 | A | stub paths and config keys must follow upstream; time controls part D |
| E7 | A | ShedLock yes; RestClient, Apprise, EUI instead of the E7 choices |
| D52 | B | bulk PUT replaces; no 409 (24263 AC2, snapshots) |
| D53 | A | non-eIDAS read 400 as upstream; before fetch is empty 200 |
| D54 | A | unknown slot id 400 confirmed |
| D56 | A | no /metrics; log key logger |
| D57 | A | value stored as sent, only null omitted |
| D58 | A | log applicant_account_id with applicant id |
| D62 | A | Spring default 405/406 |
| D63 | A | exact-value uniqueness, 409 |
| D64 | A | empty 200 confirmed |
| D65 | C | decided copy shrinks to published plus story-backed fixes |
| D66 | A | public page confirmed, upstream texts |
| D67 | A | always the list (uncertain, may be B for 0 and 1 requests) |
| D68 | A | runtime env.js confirmed |
| D74 | B | un-retire 24286 AC3; rest follows other decisions |
| D75 | D | no text in spec, no indicator upstream |
| D77 | B | spec says username, upstream stores first and last name |

Counts per class (main class): A = 29, B = 7, C = 4, D = 1. Total 41.

- A (29): D3, D4, D8, D17, D22, D24, D27, D30, D33, D34, D35, E1, E2, E3, E4, E5, E6, E7, D53, D54, D56, D57, D58, D62, D63, D64, D66, D67, D68. Of these, already matching upstream and spec with no change: D3, D24, D27, D33, D54, D64, D66, D68, E3, E4.
- B (7): D12, D14, D28, D29, D52, D74, D77. In D14, D28, D29, D52 and D74 the spec and upstream agree and it is the decision that departs from both.
- C (4): D1, D32, D36, D65.
- D (1): D75. Open sub-questions inside other decisions: D22 (OAuth2 client for the validator), D36 (how long each major stays), E6 (how tests shorten expiry).

Unsure or to be checked by Barry:

- D67: class A versus B, see the section.
- D77: "username" in stories might mean display name.
- D4/D29/D12 text choices where spec gives a phrase and upstream another (cause text, lower case operations).
- Upstream health paths: live image differs from source HEAD.
- Not verified in code: traceparent handling (D30), Allow header on 405 (D62), multi-valued eIDAS attribute matching (D24).
- The ADMINFE repo (identity-provider-fe) holds the NOTARY and T2IAA_M pages; onboarding-fe is the applicant UI only.
