# Decisions: Onboarding (step 30a)

Run of 2 Dec 2026. Every decision is **provisional, not approved by an owner or by the operator** (run rule O8). Where only a spec owner could close a blocker, the decision takes the reading that promises least and is easiest to undo, and says so in its basis. The full text of each decision is in `decisions.json`; the table gives its first sentence. Terms and state tables are in `glossary.md`.

Inputs: findings of steps 20b (F-), 21b (P-), 22b (B-) and 23b (D-). The api and bp findings were already present when this step ran, so they are decided here and not in a later addendum.

## Source hierarchy

When sources disagree, the first one wins:

1. These decisions.
2. The acceptance criteria of the newest live story, for behaviour (which outcome, which status code). A story that says it replaces or deprecates another wins over it (D2).
3. The OpenAPI, for the wire format: paths, methods, field names, schemas, enum values (D1).
4. The CDM, for the meaning of terms.
5. Technical notes in stories.
6. The business process (BP03A), for the order of steps.

Why: criteria are the only testable statements of behaviour, the OpenAPI is the only complete and versioned statement of the wire format, and the process is the oldest and least detailed source. Where the decisions change the published contract, D36 lists every place.

## Sources and scope

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D1 | Source hierarchy, and legacy paths in the criteria | Apply this order when sources disagree: (1) these decisions; (2) the acceptance criteria of the newest live story for behaviour (which outcome, which status code); a story that says it replaces or deprecates another wins over it; (3) the OpenAPI for the wire .... | provisional | F-011 |
| D2 | Retired and superseded stories and criteria | The writers ignore these as sources: SIMPL-1152 (replaced by SIMPL-7929 and SIMPL-8228); SIMPL-6275 (replaced by SIMPL-10821, but its AC2 message 'Missing mandatory documents' and its AC4 status rule carry over, see D9 and D10); SIMPL-6619 and SIMPL-6620 .... | provisional | F-030, F-040, F-043, F-044, F-062, F-069, F-054, F-029, F-065 |
| D3 | Registration is Keycloak, not an onboarding form | The registration form is the Keycloak registration page (SIMPL-22684/AC2: username, first name, last name, e-mail, password), configured in the identity provider, not built by this component. | provisional | F-009 |

## API conventions

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D4 | One error format | Every 4xx and 5xx response has media type application/problem+json and an RFC 9457 body with exactly these members: type, title, status, detail, instance. | provisional | F-027 |
| D5 | Status codes and the order of checks | One rule for every operation, checked in this order, the first failing check answers: (1) 401 authenticationRequired: no token, or a token that fails signature, issuer, audience or expiry. | provisional | F-001, F-020, F-021, F-046, F-038, F-042, P-002 |
| D6 | Whose objects each role reaches, and which properties | APPLICANT: reaches only onboarding requests it created (owner = the Keycloak 'sub' of the creator). | provisional | F-028, F-025, F-041 |

## Request lifecycle

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D7 | The onboarding request state machine | States: IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED (no other state; 'new' in SIMPL-5504/AC1 and SIMPL-5505/AC1 means IN_REVIEW). | provisional | F-003, F-004, F-005, D-005, D-012, B-003, F-047 |
| D8 | Rule evaluation: snapshot, outcomes and precedence | Rule execution states: NOT_EXECUTED, IN_PROGRESS, SUCCESS, REJECTED, FAULT. | provisional | F-006, F-014, F-048, F-050, F-052, P-005 |
| D9 | Create and submit are separate; submit answers 200 | POST /onboardingRequests/{onboardingRequestId}/submit answers 200 OK with the full onboarding request in the body (OpenAPI and SIMPL-7924/AC1), not 204. | provisional | F-002, F-032 |
| D10 | Comments, documents and eIDAS fetch per status | APPLICANT (owner) may only in IN_PROGRESS: add a comment, upload a document (PATCH .../documents), delete a document's content (DELETE .../documents/{documentId}), fetch eIDAS attributes. | provisional | F-010, F-036, P-010, F-056 |
| D11 | Upload body, mime type and document size | Upload (PATCH .../documents) body: id (the document slot), filename (1 to 255 characters), content (base64). | provisional | F-012, F-013, F-016 |
| D12 | Expiration timeframe and expiry | The expiration timeframe is an integer 1 to 1000 plus a unit HOUR, DAY or YEAR (OpenAPI ExpirationTimeframeTimeUnit); 0 is refused with 400. | provisional | F-007, F-008, F-045, B-009 |
| D13 | Deletion: by the applicant, the NOTARY, the retention job and DELETE /user | Applicant delete (SIMPL-31515): owner, status IN_PROGRESS, EVALUATING or IN_REVIEW -> 204; APPROVED or REJECTED -> 409 invalidState. | provisional | F-051, F-064, F-066, F-068, B-010 |

## Creation and the applicant

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D14 | Creating a request: who, which body fields, which template, and the account | Order (BP03A.01): the person registers or logs in first (Keycloak or eIDAS, outside this component), then calls POST /tier1/v2/onboardingRequests. | provisional | P-001, D-001, D-002, B-001, F-061, F-063, D-004 |
| D15 | Several requests, reapplication and loop limits | An applicant may hold several requests. | provisional | B-011, B-012 |
| D16 | Limits on pages and arrays | Page size: default 10, maximum 100; size above 100 or below 1 answers 400. | provisional | F-023, P-013, P-003 |

## Approval and beyond

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D17 | Approval: identity attributes and the cross-system steps | Identity attributes are chosen before the decision: at creation the request copies the template's identity attributes; the NOTARY may replace them with PUT .../identityAttributes only while the request is IN_REVIEW (409 otherwise, 404 for an unknown request, .... | provisional | B-004, B-006, F-019, F-070, D-013, F-049 |
| D18 | The credential phase belongs to the Identity Provider | The onboarding request ends at APPROVED. | provisional | B-005, F-035, F-024 |
| D19 | Monetisation is out of scope for this build | BP03A.02 agreement, BP03A.04 trigger, 3A.5 and 3A.6 are not built: no state, field, operation or event. | provisional | B-002 |
| D20 | Notifications by e-mail, no events | The onboarding component sends e-mails itself through SMTP, after the status change is committed; a failed send is retried 3 times with backoff and then logged, and never undoes the change. | provisional | B-007, B-008, F-055 |

## Templates and rules

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D21 | Onboarding procedure templates | At most one template per participant type; a second POST for the same type answers 409 duplicateResource. | provisional | F-037, F-039, F-053, F-059 |
| D22 | Content check rules and the external validation call | validationUri must use https, must not contain user information, and its host must be on the allow list ONBOARDING_VALIDATION_ALLOWED_HOSTS (comma-separated host names; empty = no content check rule can be saved); otherwise create and update answer 400. | provisional | F-017 |
| D23 | Behaviour when a dependency is slow or down | Keycloak admin API, Identity Provider, Security Attributes Provider, Users and Roles, Tier 1 authentication provider: connect timeout 2 s, read timeout 5 s, idempotent calls retried twice with 200 ms and 400 ms backoff, a circuit breaker per dependency (opens .... | provisional | F-018 |
| D24 | eIDAS rules, documents and attributes | OpenAPI field names bind: eidasAttribute, eidasAttributeCondition, eidasAttributeValue, eidasPersonType, validSince, validTo. | provisional | F-057, F-058, F-060, D-008 |

## Security and operations

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D25 | Comments and instructions are plain text | Comments and application instructions are plain text: newlines allowed, control characters other than newline and tab refused with 400, no markup interpreted. | provisional | F-015 |
| D26 | Authentication, roles and exposed operations | Every operation, including GET /participantTypes and GET /info/version, needs a valid Keycloak bearer token (signature from the realm JWKS, issuer, audience 'onboarding-be' or the realm's account audience as configured, expiry); without it 401. | provisional | F-022, P-006, P-007, P-008 |
| D27 | Administration pages per role | T2IAA_M reaches the onboarding procedure template pages (templates, document templates, rules, mime types, template identity attributes). | provisional | F-031 |
| D28 | Status labels are fixed | The labels are fixed: IN_PROGRESS 'In progress', EVALUATING 'Evaluating', IN_REVIEW 'In review', APPROVED 'Approved', REJECTED 'Rejected'. | provisional | F-033, D-006, P-009 |
| D29 | Business and security logs | The component writes one JSON log line per business or security event to stdout with logger name 'business': timestamp (ISO 8601 UTC), businessOperation, actorType (USER or SYSTEM), actorUsername (absent for SYSTEM), onboardingRequestId (when relevant), .... | provisional | F-026, F-067 |
| D30 | Correlation id and health | The component reads the W3C traceparent header, creates one when absent, passes it to every outgoing call and writes its trace id in every log line; it does not echo it in the response. | provisional | P-011, P-012 |
| D31 | Unknown and server-owned properties in request bodies | A request body property that the operation's schema does not define answers 400 invalidInput. | provisional | P-004 |

## Terms

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D32 | Applicant, template and validation rule names | 'Applicant' is the person with the APPLICANT role who acts for an organisation (API, CDM, stories); the organisation is the 'applicant organisation'. | provisional | D-003, D-009 |
| D33 | Participant type is a fixed set of four, one per request | Values: CONSUMER, DATA_PROVIDER, INFRASTRUCTURE_PROVIDER, APPLICATION_PROVIDER, exactly one per request; no combination. | provisional | D-007 |
| D34 | Dates and e-mails shown in lists | 'Requester email' is the applicant's e-mail (applicant.email); the column is renamed 'Applicant email' and the filter field 'email' matches applicant.email, ignoring case, as a substring. | provisional | D-010, D-011 |
| D35 | Who decided a request is not shown | The API has no field for the user who approved, rejected or manages a request, and none is added. | provisional | F-034 |

## Contract changes

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D36 | Every change to the published contract, and versions | Versions: served are onboarding v1 (/v1, 1.7.2), tier1 v2 (/tier1/v2, 2.2.2) and applicationinfo v1; no tier1 v1 and no older majors are built. | provisional | P-014 |

## Feedback from run 1 (added 3 Dec 2026)

Run 1 raised 25 owner questions (R-001 to R-025, report section 6). The operator answered all 25 on 3 Dec 2026 (run journal question log O9 to O33); 25 decisions take the answers over. They are provisional until an owner confirms them. Earlier decisions they change carry `refined_by` and `later_change` in `decisions.json`: D3, D5, D8, D10, D11, D13, D14, D15, D16, D17, D18, D20, D21, D22, D23, D24, D27, D29, D31, D36, E1, E6, Q1, Q8.

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D52 | Bulk PUT of validation rules replaces the list | PUT .../validationRules replaces the template's whole rule list: rules with an id are updated, rules without an id are created, and every stored rule the body leaves out is deleted. | provisional | R-001 |
| D53 | Problem type for eIDAS attribute reads in the wrong state | Reading eIDAS attributes before any fetch, or of a document that is not of type EIDAS, answers 400 with type preconditionNotMet. | provisional | R-002 |
| D54 | Unknown slot id in the upload body | An upload (PATCH .../documents) whose body id names no document slot of the request answers 400 invalidInput, as D5 step 6 says. | provisional | R-003 |
| D55 | Database down | When PostgreSQL is unreachable, every operation that needs it answers 503 dependencyUnavailable, never 500 internalError. | provisional | R-004 |
| D56 | Metrics and log formats | Metrics are served in Prometheus text format at /metrics on the management port (E5). | provisional | R-005 |
| D57 | Empty application instructions on the template response | A template whose application instructions are empty or whitespace-only is stored as absent (D21), and the template response omits the applicationInstructions field, as the request response already does. | provisional | R-006 |
| D58 | Identifying a deleted account in the log | The applicant_account_deleted event (actorType SYSTEM) identifies the account only by internal ids: deletedUserId (the Keycloak user id, sub) and onboardingRequestId of the request that triggered it. | provisional | R-007 |
| D59 | Applicant username and password in the create body | applicant.username and applicant.password in the body of POST /tier1/v2/onboardingRequests answer 400 invalidInput naming the fields (D31). | provisional | R-008 |
| D60 | Reaching the validation stub over https | No host override in the code. | provisional | R-009 |
| D61 | Concurrent additive writes | Adding a comment, uploading a document and requesting an additional document only add to a request; they never fail on a concurrent write to the same request. | provisional | R-010 |
| D62 | 405 handling | methodNotAllowed (405) is added to the D4 type list. | provisional | R-011 |
| D63 | Unique MIME type values | MIME type values are unique, compared case-insensitively. | provisional | R-012 |
| D64 | Pages past the last one | A page number past the last page answers 200 with an empty content list and the real totals. | provisional | R-013 |
| D65 | Our OpenAPI carries the decided contract | The spec factory keeps a decided copy of the three OpenAPI files next to the published ones (specs/api/decided/). | provisional | R-014 |
| D66 | Public start page | The UI has one public page at / for visitors without a session: the title, a short text on onboarding, and an 'Access the onboarding portal' button that starts the Keycloak login (and, from there, registration, D3). | provisional | R-015 |
| D67 | Landing route after login | After login an APPLICANT lands on the request creation form when they have no request, on the request's detail when they have exactly one, and on the request list when they have more than one. | provisional | R-016 |
| D68 | eIDAS switch and Keycloak URL at container start | The UI reads ONBOARDING_EIDAS_ENABLED and the Keycloak URL at container start (written to a runtime config file served with the UI), not at build time. | provisional | R-017 |
| D69 | eIDAS document signature check | The Tier 1 eIDAS document is verified before rule evaluation may use it: its signature is checked with the EU DSS library (the Commission's Digital Signature Service) against the trust list configured for the environment. | provisional | R-018 |
| D70 | Approval saga: compensation and idempotency | If the final transaction of an approval fails (for example on an optimistic-lock race), the saga compensates the steps already done: it deletes the participant in the Identity Provider and resets the identity attributes, then answers 409 invalidState. | provisional | R-019 |
| D71 | Mail outbox | E-mails are written to an outbox table in the same transaction as the status change and sent by a job (interval ONBOARDING_MAIL_JOB_INTERVAL, default PT10S, database lock as E7). | provisional | R-020 |
| D72 | Keycloak rights of onboarding-be | The onboarding-be service account gets realm-management view-users and query-users, plus Keycloak fine-grained admin permissions to create, update, assign roles to and delete users only in the group 'applicants' (every applicant account created or used by onboarding is put in that group). | provisional | R-021 |
| D73 | Identity attribute codes checked at template creation | Every write that sets a template's identity attribute codes, POST and PUT of the template and PUT .../identityAttributes, checks each code against the Security Attributes Provider catalogue; an unknown code answers 400 invalidInput. | provisional | R-022 |
| D74 | Retired criteria in the ids | 72 criteria are retired (list in the field 'retires' in decisions.json); SIMPL-21608/AC3 stays live, read with D14. | provisional | R-023 |
| D75 | Indicator for requested documents | When a request has a mandatory document slot without content that the NOTARY requested, the applicant's list and detail show a badge with the text 'Additional documents requested' next to the unchanged status. | provisional | R-024 |
| D76 | Seeding the store for the load test | The load test seeds 10,000 onboarding requests straight into PostgreSQL before it starts (a SQL seed script that is part of the test suite, never of the image). | provisional | R-025 |

## Feedback from run 2 (added 4 Dec 2026)

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D77 | Author of a comment | The author of a comment is the commenter's username (preferred_username of the token), not the display name; API and UI show the same value. | provisional | R2-001 |

## Environment

| Id | Topic | Decision | Status |
|---|---|---|---|
| E1 | Identity provider: Keycloak, one realm | Reuse Keycloak (catalogue identity-provider, status in use) in a container, realm 'simpl', client 'onboarding-be' (confidential, service account with realm-management roles manage-users and view-users for role assignment, user lookup and deletion) and public client 'onboarding-fe' for the UI. Realm roles: APPLICANT, NOTARY, T2IAA_M, SD_PUBLISHER (an unrelated role for 403 tests). Test users (password = user name + '-pw', test realm only): applicant1 and applicant2 (APPLICANT), newuser1 and newuser2 (no role), notary1 (NOTARY), manager1 (T2IAA_M), both1 (NOTARY and T2IAA_M), other1 (SD_PUBLISHER), eidas1 (no role; tokens carry claim authProvider = EIDAS). Every other user's tokens carry authProvider = SIMPL_AUTH or no claim, read as SIMPL_AUTH. Token audience includes 'onboarding-be'. | provisional |
| E2 | Gateway and token validation | In production the Tier 1 gateway (Spring Cloud Gateway, catalogue api-gateway-authorisation) sits in front. In the build and the tests no gateway runs; the component validates every token itself (D26) and the tests call it directly. | provisional |
| E3 | Store: PostgreSQL | Reuse PostgreSQL 16 (catalogue relational-store) for all component data, document content included (bytea). No object store: documents are small (D11) and MinIO is catalogued for connector files. The schema is the code writer's; tests never read the database. | provisional |
| E4 | No broker in this build | No Kafka: the component publishes and consumes no events (D20). The catalogue's messaging product (Kafka) is the one to use when events are added. | provisional |
| E5 | Ports and base paths | One process. API on port 8080: /v1 (onboarding-v1 and applicationinfo /v1/info/version) and /tier1/v2. Management port 8081: /health/liveness, /health/readiness, /metrics. Keycloak 8180. PostgreSQL 5432. Mailpit SMTP 1025 and its read API 8025. WireMock 8090 for every other dependency (E6). TLS is terminated outside the component in the build. | provisional |
| E6 | Stubs and test controls | WireMock on 8090 with base paths: /idp (Identity Provider: POST /idp/participants with body {onboardingRequestId, organization, contactEmail, participantType} answers 201 {participantId}; DELETE /idp/participants/{participantId} answers 204), /sap (Security Attributes Provider: GET /sap/identityAttributes answers the catalogue of codes; PUT /sap/participants/{participantId}/identityAttributes answers 204), /usersroles (GET /usersroles/roleRequests?userId= answers [] by default), /t1auth (GET /t1auth/eidas/{userId} answers the eIDAS document), /validation (external validation service, D22; its host 'localhost' is on the allow list in the test environment). Mail: Mailpit. Configuration by environment variables, ISO 8601 durations: ONBOARDING_EXPIRY_HOUR_LENGTH (default PT1H; the length used for one HOUR, DAY = 24 and YEAR = 8760 of it; tests set PT1S), ONBOARDING_EXPIRY_JOB_INTERVAL (PT5M), ONBOARDING_EVALUATION_TIMEOUT (PT15M), ONBOARDING_STUCK_JOB_INTERVAL (PT5M), ONBOARDING_RETENTION_PERIOD (P30D), ONBOARDING_RETENTION_JOB_INTERVAL (PT1H), ONBOARDING_ACCOUNT_DELETION_JOB_INTERVAL (PT1M), ONBOARDING_MAX_REQUESTS_PER_APPLICANT (10), ONBOARDING_MAX_SUBMISSIONS_PER_REQUEST (20), ONBOARDING_MAX_DOCUMENT_BYTES (10485760), ONBOARDING_EIDAS_ENABLED (true), ONBOARDING_VALIDATION_ALLOWED_HOSTS (empty), ONBOARDING_CORS_ALLOWED_ORIGINS (empty). Tests may set short intervals (for example PT2S) to observe jobs. | provisional |
| E7 | Reuse choices for the remaining capabilities | HTTP client for outgoing calls: simpl-http-client where it fits the Java stack (catalogue http-client), else the framework client with the same timeouts. UI: participant-fe-components (catalogue ui-components). Scheduler: the framework scheduler with a database lock so one replica runs each job run (REUSE-03; no separate product needed). Mail: plain SMTP client of the framework; no catalogue entry exists, so no product is built. Secrets (client secret, SMTP password) come from environment or OpenBao (catalogue secrets-and-keys), never from the image. | provisional |

## Quality targets

| Id | Topic | Decision | Status |
|---|---|---|---|
| Q1 | Response time (performance efficiency) | 95th percentile response time per operation at the design load of Q5 on one replica (1 vCPU, 1 GiB) with 10,000 requests in the store and stubs answering in 100 ms: reads (GET one, list pages up to 50) at most 300 ms; writes without dependency calls at most 500 ms; create, approve and fetchEidasAttributes (dependency calls) at most 1,500 ms; upload of a 10 MiB document at most 3 s. Error rate below 0.1 percent. Measured with a load test (NFR-03), p50, p95, p99 per operation. | provisional |
| Q2 | Throughput | Sustains 20 requests per second for 10 minutes (80 percent reads, 20 percent writes, no uploads above 1 MiB) on one replica within Q1, and 40 requests per second on two replicas. | provisional |
| Q3 | Limits and bounded resources (NFR-04, NFR-05) | Body at most 15 MiB, document at most 10 MiB (413 beyond); page size at most 100; array and text limits of D16; at most 10 requests per applicant and 20 submits per request (409); evaluation timeout 15 min; dependency timeouts of D22 and D23; database pool at most 20 connections; evaluation worker pool at most 8 threads with a queue of at most 1,000; container limits 1 vCPU and 1 GiB. Beyond a limit a defined error, never a crash or a timeout. | provisional |
| Q4 | Availability, recovery and backup (NFR-06) | Availability 99.5 percent per month in working hours (Monday to Friday, 08:00 to 20:00 CET), excluding announced maintenance. Recovery time objective 4 hours. Recovery point objective 24 hours. Backup: a daily logical dump of the PostgreSQL database, kept 30 days, stored outside the database host. Restore is tested in step 70: dump, drop, restore, then the request count and one request's documents match. Keycloak data is backed up by its own deployment. | provisional |
| Q5 | Design load and scaling (NFR-12) | Design load: 1,000 applicants per year, 5,000 requests per year, 50 concurrent users, 20 requests per second peak, 50 GB of documents. Stateless service (MACH-06): every replica serves any call; state lives in PostgreSQL and Keycloak. Scales horizontally; background jobs take a database lock so each run happens once. | provisional |
| Q6 | Maintainability (NFR-09) | Own test line coverage at least 80 percent; mutation score at least 60 percent on the domain logic (state machine, evaluation, limits); static analysis without HIGH findings; cyclomatic complexity at most 10 per method and methods at most 50 lines. | provisional |
| Q7 | Recoverability of jobs and shutdown (NFR-07) | Graceful shutdown within 20 s: in-flight calls finish or get 503; an evaluation cut off by a restart is recovered by the stuck job within evaluation timeout plus one job interval. No job run leaves a half-done change (SIMPL-12206/AC3). | provisional |
| Q8 | Observability (NFR-08) | Structured JSON logs with trace id (D30); metrics per operation for request rate, errors and duration on the management port; job metrics for runs, items handled and failures. | provisional |

## Questions for the owners, by impact

Highest impact first: the ones that change the state machine, the cross-system flows and the contract.

1. **D7 The onboarding request state machine.** Confirm the table against the Confluence state machine, in particular that the NOTARY cannot reject or approve a request in IN_PROGRESS or EVALUATING, and add it to the CDM.
2. **D14 Creating a request: who, which body fields, which template, and the account.** Confirm account-first, key by participantType.value, the ignore rule for applicant and template, and mark ApplicantUser in the onboarding CDM as a snapshot of the external Keycloak user.
3. **D17 Approval: identity attributes and the cross-system steps.** Confirm attribute selection before the decision, the compensation, and that automatic approval needs a non-empty attribute set; move BP03A.05 before the decision in the process.
4. **D5 Status codes and the order of checks.** Confirm the order, 409 for every wrong-status case, and 404 instead of 204 for an unknown template; add the codes listed in D36 to the OpenAPI.
5. **D6 Whose objects each role reaches, and which properties.** Confirm 404 for both cases for the APPLICANT, replacing 400 and 403 in the named criteria.
6. **D8 Rule evaluation: snapshot, outcomes and precedence.** Confirm the precedence, especially that one passing auto-approval rule never approves a request with other failures, and the composite semantics.
7. **D12 Expiration timeframe and expiry.** Confirm number plus unit, 1 as the minimum, expiry only in IN_PROGRESS, the cause text, and change the SIMPL-19833/AC6 e-mail to announce a rejection.
8. **D18 The credential phase belongs to the Identity Provider.** Confirm that the credential phase is out of the onboarding component, whether credentialId should be accepted before APPROVED, and who verifies credential ownership.
9. **D20 Notifications by e-mail, no events.** Confirm direct e-mail for now, the recipients, and whether a status event for BP14 and the notification service is wanted in the next version.
10. **D36 Every change to the published contract, and versions.** Update the three OpenAPI files with these changes in one minor or major release, and state how long each major stays.
11. **D13 Deletion: by the applicant, the NOTARY, the retention job and DELETE /user.** Confirm the 30-day default, that every status counts as pending, and what DELETE /user should do with APPROVED requests.
12. **D10 Comments, documents and eIDAS fetch per status.** Confirm the windows, that EVALUATING allows no change by anyone, and that deleting a document keeps the slot.
13. **D26 Authentication, roles and exposed operations.** Confirm that GET /participantTypes and GET /info/version need a token, that NOTARY no longer creates mime types, and that no service-to-service caller exists.
14. **D9 Create and submit are separate; submit answers 200.** Confirm 200 with body and change the criteria that say 204.
15. **D2 Retired and superseded stories and criteria.** Mark the listed stories [Replaced] or [Deprecated] in Jira and move SIMPL-6275/AC2 and AC4 into SIMPL-10821.
16. **D3 Registration is Keycloak, not an onboarding form.** Confirm that the four older registration stories are retired and that the Keycloak password policy is set by the deployment.
17. **D19 Monetisation is out of scope for this build.** Confirm that monetisation is a later step and move it off the main path of BP03A.
18. **D11 Upload body, mime type and document size.** Confirm the 10 MiB limit, the signature check, and whether a malware scan is required.
19. **D15 Several requests, reapplication and loop limits.** Confirm the limits (10 requests, 20 submits) and whether a rejected organisation may reapply.
20. **D21 Onboarding procedure templates.** Confirm one template per participant type and that only requests block deletion.
21. **D22 Content check rules and the external validation call.** Confirm the payload and answer format of the external validation service and how the call is authenticated.
22. **D23 Behaviour when a dependency is slow or down.** Confirm the timeouts and that 503 or 504 replaces 500 for dependency failures.
23. **D24 eIDAS rules, documents and attributes.** Confirm CONTAINS semantics and add MimeType and EidasAttribute as CDM classes.
24. **D4 One error format.** Confirm the type list and that quoted messages live in detail (SIMPL-20249 says title).
25. **D16 Limits on pages and arrays.** Confirm the values, and plan wrapper objects for the bare arrays in the next major version.
26. **D31 Unknown and server-owned properties in request bodies.** Confirm, and mark the server-owned properties readOnly in the OpenAPI.
27. **D28 Status labels are fixed.** Confirm fixed labels and the retirement of setLabel.
28. **D33 Participant type is a fixed set of four, one per request.** Confirm the four values and add the enum to the API; decide later whether a combination is wanted (BP 3A.1).
29. **D34 Dates and e-mails shown in lists.** Confirm both meanings and name the dates after business events in the CDM.
30. **D32 Applicant, template and validation rule names.** Confirm the terms and update BP03A to 'applicant organisation' where it means the organisation.
31. **D25 Comments and instructions are plain text.** Confirm plain text for comments and instructions.
32. **D29 Business and security logs.** Confirm the field names, the lower case values and the extra security events.
33. **D30 Correlation id and health.** Confirm traceparent and the health endpoints outside the contract.
34. **D27 Administration pages per role.** Confirm the page split and the access denied text.
35. **D35 Who decided a request is not shown.** Confirm, or add a decidedBy field and say who may see it.
36. **D1 Source hierarchy, and legacy paths in the criteria.** Confirm the order, and fix the legacy paths in SIMPL-5152, 5190, 5193, 8410, 9745, 24286 and 31472.

Environment choices (E1 to E7) and quality targets (Q1 to Q8): confirm for the integration environment, or replace a target with a programme NFR.
