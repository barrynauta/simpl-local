# DOC-CHECK: coverage and checks of the documentation

Written 5 Dec 2026 by the documentation step of run 1. Proposed, for the document owner to check.

Guides: UG = [user-guide.md](user-guide.md), OG = [operator-guide.md](operator-guide.md), AG = [api-guide.md](api-guide.md), RM = [README.md](README.md).

## 1. Source of the OpenAPI

The build serves no OpenAPI document: `/v3/api-docs`, `/v1/openapi.yaml`, `/v1/openapi.json`, `/v1/api-docs` and `/openapi.yaml` answer 404 with a token (401 without). The build's `docs/API.md` says it implements the decided contract `specs/api/offboarding-be/offboarding-v1.yaml` unchanged. The API guide is therefore generated from that file and checked against the running build (section 7). Difference X1.

## 2. Operations of the OpenAPI

| Operation | Covered in | Live check |
|---|---|---|
| offboardParticipant (`POST /participants/{participantId}/offboardings`) | AG 2, UG 3.3 to 3.6 and 5 | C05, C08 to C17, D4, D6 |
| getOffboarding (`GET .../offboardings/{offboardingId}`) | AG 3, UG 5 | C06, C07 |
| createForcedOffboardingRequest (`POST .../forcedOffboardingRequests`) | AG 4, UG 3.7 and 5 | C20, D3 |
| listForcedOffboardingRequests (`GET .../forcedOffboardingRequests`) | AG 5, UG 5 | C18, C19, D1, D2, D5 |
| confirmForcedOffboardingRequest (`POST .../{requestId}/confirmation`) | AG 6, UG 3.8 and 5 | C21 (404 only) |
| cancelForcedOffboardingRequest (`POST .../{requestId}/cancellation`) | AG 7, UG 3.9 and 5 | C22 (404 only) |
| Not in the contract: 405 on an undeclared method | AG 8 | C23 |
| Kafka message `EmailNotification` (AsyncAPI) | AG 9, UG 6, OG 6 | D7 |

The success paths of the forced operations (201 PENDING, 201 FORCED, 200 CANCELLED) were not run by this step: they need stub mappings that make a check NOT_POSSIBLE. Their examples in AG 4, 6 and 7 are the contract's. The test report has 26 of 26 OFFB-25 and 13 of 13 OFFB-26 scenarios passing.

## 3. Screens of the UX step

| Screen | Covered in |
|---|---|
| SC1 Participant list | UG 3.1, 3.3, 3.5, 3.10, 4 |
| SC2 Participant detail | UG 3.2, 3.8, 3.10, 4 |
| D1.1 Confirmation | UG 3.3 |
| D1.2 Repeat confirmation | UG 3.5 |
| D1.3 Running | UG 3.3 step 4, 3.5 step 4 |
| D1.4 Result: completed | UG 3.3 step 5 |
| D1.5 Result: stopped | UG 3.4 |
| D1.6 Result: interrupted | UG 3.5 |
| D1.7 Error | UG 3.6 |
| D1.8 Result: forced | UG 3.8 step 4 |
| D2.1 Request | UG 3.7 |
| D2.2 Request sent | UG 3.7 step 5 |
| D2.3 Review, another operator | UG 3.8 |
| D2.4 Review, the requester | UG 3.9 |
| D2.5 Cancelled | UG 3.9 |
| D2 errors | UG 3.6 (same table; the 409 texts are a known limit) |
| E1 E-mail to the participant | UG 6, AG 9 |

Every text quoted in the user guide was taken from `specs/ux/texts.json`. The build's copy `ui/src/texts.json` is identical (checked with a sorted JSON diff).

## 4. Settings the build reads

| Setting | Covered in |
|---|---|
| `server.port`, `management.server.port` | OG 3.1 |
| `offboarding.issuer`, `offboarding.audience`, JWKS URI (`OFFBOARDING_JWKS_URI`) | OG 3.1 |
| `offboarding.token-url`, `client-id`, `client-secret`, `exchange-audience` | OG 3.1 |
| `spring.datasource.url`, `username`, `password`, `hikari.maximum-pool-size`, `hikari.connection-timeout` | OG 3.1 |
| `spring.flyway.user`, `password`, `enabled` | OG 3.1 |
| `offboarding.idp-base-url`, `catalogue-base-url`, `onboarding-base-url`, `usersroles-base-url` | OG 3.1 |
| `offboarding.allowed-agent-suffixes`, `blocked-address-ranges`, `own-address-ranges`, `agent-port`, `agent-contract-path` | OG 3.1 |
| `offboarding.agent-keystore`, `agent-keystore-password`, `agent-truststore`, `agent-truststore-password` | OG 3.1 |
| `offboarding.max-parallel-calls`, `max-body-bytes` | OG 3.1 |
| `offboarding.call-timeout`, `retry-waits`, `checks-deadline`, `call-deadline`, `lock-ttl`, `breaker-failures`, `breaker-open` | OG 3.1 |
| `offboarding.forced-request-expiry-working-days`, `forced-request-expiry`, `time-zone` | OG 3.1 |
| `offboarding.audit-retention` | OG 3.1 (read, no effect: difference X17) |
| `offboarding.expiry-job-interval`, `recovery-job-interval`, `outbox-relay-interval` | OG 3.1, OG 6 |
| `offboarding.data-space-name`, `authority-name`, `authority-contact` | OG 3.1 |
| `spring.kafka.bootstrap-servers`, `offboarding.kafka-topic` | OG 3.1 |
| `management.endpoint.health.group.readiness.include` | OG 3.1 |
| Fixed in `application.yaml`, not meant to be changed: graceful shutdown 20 s, Tomcat body limits, Kafka producer settings, ECS log format, management base path and exposure | OG 2, OG 4, OG 5 (behaviour described, settings not listed one by one) |
| UI: `OIDC_ISSUER`, `OIDC_CLIENT_ID`, `OIDC_ORIGIN`, `BACKEND_URL`, `IDP_URL`, `UI_API_BASE`, `UI_IDP_BASE` | OG 3.2 |
| Store and certificates: `POSTGRES_PASSWORD`, `OFFBOARDING_DB_PASSWORD`, `OFFBOARDING_DB_OWNER_PASSWORD`, `CERT_PASSWORD` | OG 3.3 (no values) |
| Keycloak realm settings (`keycloak/realm-simpl.json`) | not covered: test realm imported as is; only the token lifespan (900 s) and the clients used are named, in AG 1 and OG 7 |
| WireMock stub mappings | not covered: test fixtures, not settings of the component |

## 5. Known failures of the report

| Report item | Covered in |
|---|---|
| 1. UI does not recognise any problem type: every 409 shows the unexpected-answer text (OFFB-19/AC8, AC9, AC16; OFFB-27/AC7) | UG 3.6, UG 7, RM |
| 2. Review dialog does not show the checks (OFFB-27/AC4) | UG 3.8, UG 7 |
| 3. No paging in the participant list (OFFB-20/AC10) | UG 3.1, UG 7 |
| 4. Attempt record not structured in the log line (OFFB-11/AC15, Q108) | OG 5, OG 10 |
| 5. Keyboard focus never reaches the dialog's button (OFFB-18/AC11) | UG 7 |
| 6. "Already revoked" not defined (OFFB-9/AC6) | AG 10 |
| 7. Decided aria texts fail WCAG 2.5.3 (NFR-10, D111) | UG 7 |
| 8. 400 with an unknown problem type (OFFB-19/AC14) | UG 7 |
| 9. Token lifespan too long to test expiry (OFFB-2/AC4) | AG 10 (as not verified), OG 7 |
| Not run: 7 `@wip` and 3 `@store-down` scenarios (OFFB-2/AC5, OFFB-3/AC7, AC10, OFFB-4/AC8, AC9, OFFB-11/AC10, AC11, OFFB-12/AC8, AC11) | AG 10, OG 7 |
| Not measured: load (Q101, Q102), restore drill (Q104), mutation score and coverage below target (Q106), fuzz run, design review 70c | OG 8, OG 10, AG 10 (Q106 and fuzz: not covered, they say nothing about how to use or run the component) |
| Open HIGH and CRITICAL findings in third-party images | OG 10 |

## 6. Differences between build and specifications

The guides document the build. Each difference below names the criterion or decision.

| Id | Build does | Specification says | Criterion or decision |
|---|---|---|---|
| X1 | Serves no OpenAPI document | Contract is the decided OpenAPI | D101 (no criterion asks to serve it) |
| X2 | UI shows `offb.error.unknown` for every 409 | Specific text per problem type | OFFB-19/AC8, AC9, AC16; OFFB-27/AC7 |
| X3 | Read-only view for every logged-in user without IATTR_M | Read-only for roles such as NOTARY; others do not reach the list | SCREENS.md SC1, R-019 |
| X4 | List shows one page, no paging control | Paging as published | OFFB-20/AC10, R-006 |
| X5 | Stub status does not change after an off-boarding (test stack) | Status read again shows the new status | E102, R-020 |
| X6 | Check order 413 before 415 | Contract text for offboardParticipant lists 415 before 413 | Contract description (D5 order) |
| X7 | listForcedOffboardingRequests: 200 empty list for an unknown participant | Contract declares 404 | R-009 |
| X8 | createForcedOffboardingRequest answers 413 on a body over 16 KiB | Contract declares no 413 for this operation | Q103 |
| X9 | 405 with type `methodNotAllowed` and `Allow` header | Not in the Problem enum | R-011 |
| X10 | Attempt record logged as one escaped JSON string | Structured log with the full record | Q108, OFFB-11/AC15, R-003 |
| X11 | A credential already revoked by someone else counts as revoked | Not counted | OFFB-9/AC6, R-001 |
| X12 | Review dialog lists no checks | Lists the checks that could not be performed | OFFB-27/AC4 |
| X13 | 400 with unknown type shows the invalid-input text | Unexpected-answer text (as the suite reads AC14) | OFFB-19/AC14, R-005 |
| X14 | Uses the decided aria texts, which differ from the visible labels | WCAG 2.1 AA | NFR-10, D111, R-004 (spec gap) |
| X15 | "Reason" in the existing credential flows and "Renew" written in the UI | All texts from texts.json | D111, U1 |
| X16 | Native multi-select for the status filter | PrimeVue MultiSelect | E109 |
| X17 | `audit-retention` is read but nothing deletes old entries | Retention of 10 years | E107 (setting); no criterion of the built stories |
| X18 | More than 20 agents: first 20 asked, contract check NOT_POSSIBLE | Not decided | Q103, R-008 |
| X19 | Operator id sent to Users and Roles in header `X-Simpl-Operator-Id` | Header not named | OFFB-10/AC1, R-007 |
| X20 | Base URL `http://localhost:8486/v1` | Contract server `https://localhost:8090/v1` | E106 |
| X21 | E-mail as plain JSON | CloudEvents (rule API-65) | AD-13 overrides the rule |
| X22 | Keyboard focus does not reach the list's Off-board button in the test | Focus order as P8 | OFFB-18/AC11, NFR-10 |

## 7. Claims checked against the running stack

Run on 5 Dec 2026 against the URLs of `build.yaml`, with the test users of E101. Script and raw output kept outside the docs folder (`/tmp/offb-doccheck/`).

| Id | Guide | Claim | Result |
|---|---|---|---|
| C01 | OG 4 | Liveness on 8487 answers `{"status":"UP"}` | Pass |
| C02 | OG 4 | Readiness on 8487 answers `{"status":"UP"}` | Pass |
| C03 | OG 4 | Metrics `offboarding_refused_requests_total`, `offboarding_job_runs_total`, `offboarding_job_items_total` exist; `offboarding_job_failures_total` only after a failure | Pass (the failure counter was absent) |
| C04 | OG 4 | The API port does not serve metrics | Pass (401) |
| C05 | AG 2 | offboardParticipant with a valid reason gives 201 COMPLETED, `notification` QUEUED, absolute-path Location | Pass |
| C06 | AG 3, OG 6 | getOffboarding returns the same record; `notification` becomes SENT after the relay | Pass (SENT after 4 s) |
| C07 | AG 3 | Attempt read under another participant gives 404 | Pass |
| C08 | AG 8, UG 1 | other1 (no IATTR_M) gets 403 accessDenied | Pass |
| C09 | UG 1 | notary1 gets 403 on the API | Pass |
| C10 | AG 8 | No token gives 401 authenticationRequired | Pass |
| C11 | AG 2 | Reason under 20 characters gives 400 | Pass |
| C12 | AG 8 | `text/plain` body gives 415 | Pass |
| C13 | AG 8, OG 3.1 | Body over 16384 bytes gives 413 | Pass |
| C14 | AG 8 | `Accept: application/xml` gives 406 | Pass |
| C15 | AG 8 | Path id not a UUID gives 400 | Pass |
| C16 | AG 2, UG 2 | Demo participant `...0004` (governance authority) gives 409 invalidState | Pass |
| C17 | UG 2 | Demo participant `...0003` (Offboarded) gives 409 invalidState | Pass |
| C18 | AG 5 | listForcedOffboardingRequests with `states=PENDING` gives `{"items":[]}` | Pass |
| C19 | AG 5 | Unknown `states` value gives 400 | Pass |
| C20 | AG 4 | Forced request after a COMPLETED attempt gives 409 invalidState | Pass |
| C21 | AG 6 | Confirm of an unknown request gives 404 | Pass |
| C22 | AG 7 | Cancel of an unknown request gives 404 | Pass |
| C23 | AG 8 | DELETE on a POST path gives 405 with `Allow: POST` and type `methodNotAllowed` | Pass |
| C24 | OG 3.2, OG 4, UG 2 | UI answers on 4733, `/healthz` gives `ok`, `/config.json` holds issuer, client `offboarding-ui`, `/v1`, `/tier1/v2` | Pass |
| C25 | OG 1 | UI proxies `/v1/` to the backend | Pass (401 without token) |
| C26 | OG 1 | UI proxies `/tier1/v2/` to the Identity Provider stub | Pass (200) |
| C27 | OG 1 | `backend-short` answers on 8484 | Pass |
| C28 | OG 1, OG 2 | `backend-store-down` runs only after `store-down-up` | Pass (no answer on 8489) |
| C29 | OG 1 | The listed services run and are healthy | Pass (9 containers healthy; `certs` is not running, which fits a one-shot generator) |
| C30 | OG 5 | Log lines are ECS JSON; `off-boarding attempt ended` carries the record as an escaped string in `offboarding`; `call refused` carries `correlationId`, `operation`, `status`, `problemType` | Pass |
| D1 | AG 5 | `states` may be comma separated | Pass |
| D2 | AG 5 | A repeated `states` value gives 400 | Pass |
| D3 | AG 4, X8 | createForcedOffboardingRequest gives 413 on a large body | Pass |
| D4 | AG 2 | An extra body member gives 400 | Pass |
| D5 | AG 1 | `Accept: application/problem+json` is accepted | Pass (200) |
| D6 | AG 2 | Unknown participant gives 404 resourceNotFound | Pass |
| D7 | AG 9, UG 6 | Kafka message on `notifications`: key = attempt id, value `{"channel":"email","to","subject","message"}`, subject as in the catalogue | Pass |
| E1 | AG 1 | Access tokens of the test realm live 900 seconds | Pass (`expires_in` 900) |
| E2 | OG 8 | The backup command produces a dump | Pass (about 190 KB); restore not run |
| E3 | UG 3, UG 7 | The served UI bundle holds the catalogue texts, the 75 s limit, `statuses=` per chosen status, and the problem type split on `/` and `#` only (cause of X2) | Pass |

Not checked live by this step: the UI screens in a browser (the test report's 81 UI scenarios cover them, 63 passing), the success paths of the forced operations, readiness while the store is down, recovery after a crash, and the restore.

## 8. Summary

- Operations: 6 of 6 covered, plus 405 and the Kafka message.
- Screens: 17 of 17 covered (SC1, SC2, D1.1 to D1.8, D2.1 to D2.5 and D2 errors, E1).
- Settings: every setting the backend and UI read is covered. Not covered: the Keycloak realm file and the stub mappings (test fixtures).
- Known failures: 9 of 9 covered as known limits, plus the 10 scenarios not run. Q106 coverage and the missing fuzz run and design review are not covered in the guides because they do not change how the component is used or run.
- Claims checked live: 40, all passing.
- Differences between build and specifications: 22 (X1 to X22).
