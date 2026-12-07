# Traceability

Paths are relative to `work/`. Backend code is under `backend/src/main/java/eu/simpl/offboarding/`. Tests:
- IT = `backend/src/test/.../IntegrationTest.java` (Testcontainers PostgreSQL, WireMock, Spring Boot)
- DT = `backend/src/test/.../domain/DomainTest.java` (unit)
- AT = `backend/src/test/.../client/AgentAdapterTest.java`
- UI = `ui/tests/*.test.ts` (vitest)
- SM = `smoke.sh`, PR = `e2e/probe.py` (against the running stack)

"none" means no own test covers it. Criteria of stubbed stories are not built here (D102, D117).

## Requirements

| Id | Code | Tests |
|---|---|---|
| OB-R01 | `web/OffboardingController`, `api/OffboardingService`; UI confirm dialog with reason | IT completedOffboardingRunsEveryStepInOrder, UI dialog, SM |
| OB-R02 | `api/Checks`, `domain/ContractCheck`, `client/SimplHttpClientAdapter` | DT contractCheck*, AT, IT failedChecksStopAndCannotBeForced |
| OB-R03 | `api/Checks`, `client/Neighbours` (Catalogue) | DT resourceDescriptionOutcomes, IT |
| OB-R04 | `api/OffboardingService` (STOPPED, no changes) | IT failedChecksStopAndCannotBeForced, UI views |
| OB-R05 | `api/Changes` | IT completedOffboardingRunsEveryStepInOrder, SM |
| OB-R06 | Identity Provider stub (status OFFBOARDED final) | IT (repeat refused), SM repeat 409. Refusal of new credentials is a neighbour: none here |
| OB-R07 | `api/Changes` (mark, suspend, read-back), `api/OffboardingService` lock | IT failedRevocationInterruptsAndRepeatCompletes |
| OB-R08 | `api/Checks` (NOT_POSSIBLE), `client/Retrying` | DT agentNotAskedMakesCheckNotPossibleWithoutCount, unansweredAgentWithActiveOtherIsNotPossible, AT |
| OB-R09 | Stubs (D109, D110); `domain/ContractCheck` sums counts | DT contractCheckSumsOverAgents |
| OB-R10 | Catalogue (stubbed) | none (neighbour) |
| OB-R11 | `web/SecurityConfig`, `web/Problems` | IT (D5 refusals), SM 403 and 401, PR |
| OB-R12 | `domain/EmailRenderer`, `jobs/MailPublisher`, `jobs/Jobs` relay | DT emailRendering, AT publisherReportsKafkaDown, PR notification SENT |
| OB-R13 | `store/Store`, `api/RecordLog` | IT (record read back with getOffboarding) |
| OB-R14 | `api/Checks` (roles decide which checks) | IT consumerWithAgent scenario, DT |
| OB-R15 | `api/OffboardingService` (invalidState) | IT, SM repeat 409 |
| OB-R16 | `api/ForcedService`, `domain/WorkingDayExpiry` | IT forcedFlowWithFourEyes, pendingRequestExpiresAfterThreeWorkingDays, DT onlyNotPossibleStopsCanBeForced, PR |
| OB-R17 | Connector work (OFFB-31), not built (D117) | none |

## Stories built (D102)

| Story | Code | Tests |
|---|---|---|
| OFFB-1 completed off-boarding (AC4 retired) | `api/OffboardingService`, `api/Changes` | IT completedOffboardingRunsEveryStepInOrder, SM |
| OFFB-2 role IATTR_M only | `web/SecurityConfig` (E114 client role accepted) | IT, SM, PR (401 variants, short token, other audience, other issuer) |
| OFFB-3 refusals (unknown, offboarded, busy, body) | `web/RequestGate`, `web/Filters`, `api/OffboardingService` | IT, PR (400, 404, 405, 406, 413, 415) |
| OFFB-4 one attempt at a time | `participant_lock`, `api/OffboardingService` | IT (resourceInUse). Concurrency across two instances: none |
| OFFB-5 every agent checked | `api/Checks`, `domain/ContractCheck`, `client/SimplHttpClientAdapter` | DT atMostTwentyAgentsAreAsked, sameHostValidAndRevokedIsAskedOnce, AT hostOutsideTheSuffixesIsNotCalled, privateAddressIsRefusedWithoutRetry |
| OFFB-6 provider resource descriptions | `api/Checks` | DT resourceDescriptionOutcomes, IT |
| OFFB-7 check not possible | `api/Checks`, `client/Retrying` | DT, AT unresolvableHostIsRetriedAndOpensTheBreaker, retryingStopsAtTheDeadline |
| OFFB-8 report every failed check | `domain/ContractCheck` | DT checkOutcomeKeepsCountOnlyWhenFailed, IT |
| OFFB-9 interrupted and repeated | `api/Changes`, `jobs/Jobs` recovery | IT failedRevocationInterruptsAndRepeatCompletes, recoveryClosesAnOpenAttemptFromTheStatusReadBack, IT mark failure |
| OFFB-10 disable Tier 1 accounts | `api/Changes`, `client/Neighbours` | IT, SM (1 account disabled) |
| OFFB-11 record and read back | `store/Store`, `api/RecordLog`, getOffboarding | IT, PR |
| OFFB-12 e-mail | `domain/EmailRenderer`, outbox, `jobs/MailPublisher` | DT emailRendering, PR notification SENT |
| OFFB-18 UI start | `ui/src` dialog | UI dialog |
| OFFB-19 UI result | `ui/src` views | UI views (one test per problem type) |
| OFFB-20 UI list status | `ui/src` list | UI views |
| OFFB-25 forced request | `api/ForcedService` | IT forcedFlowWithFourEyes, DT onlyNotPossibleStopsCanBeForced, PR |
| OFFB-26 confirm with four eyes | `api/ForcedService` (sameOperator) | IT forcedFlowWithFourEyes, PR |
| OFFB-27 UI forced flow | `ui/src` forced dialogs | UI dialog |

Stubbed, not built: OFFB-13 to OFFB-17, OFFB-21 to OFFB-24, OFFB-28 to OFFB-31.

## Decisions

| Id | Code or artefact | Tests |
|---|---|---|
| D101, D114, D115, D116 | Whole build follows the specs; `docs/glossary.md`, `docs/data-model.md` | n/a |
| D102, D117, D118 | Scope above | n/a |
| D103 | Stubs keep a request journal (WireMock) | IT verifies calls on WireMock |
| D104, D119 | `domain/CredentialIdFunction` | DT (vector for "hello"), AT |
| D105 | `infra/stubs/mappings` tier1Users | IT, SM |
| D106 to D110 | Stub answers in `infra/stubs`, `infra/agents` | IT, DT |
| D111 | UI list layout | UI views |
| D112 | `domain/WorkingDayExpiry` | DT fridayRequestExpiresWednesdaySameTime, saturdayRequestCountsFromMonday, summerTimeEndKeepsLocalTime, mondayRequestExpiresThursday, fixedPeriodWins |
| D113 | `web/Problems` refused counter | IT managementPortServesHealthMetricsAndTestClock |
| D120 | `web/RequestGate` | PR (415, 413, 400 order) |
| D121 | `api/ForcedService` | IT forcedFlowWithFourEyes |
| D122 | `web/SecurityConfig` (zero skew) | PR (short-lived token) |
| D123 | `V1__schema.sql`, `jobs/Jobs` retention | none of our own (grants and purge not tested) |
| D124 | `docs/*`, compose limits, `REUSE.md`, `QUALITY.md` | n/a |
| D125 | `stack.sh` (store-down profile); restore and shutdown are for the suite | none of our own |
| D126 | `client/SimplHttpClientAdapter` breaker per tier2Fqdn | AT unresolvableHostIsRetriedAndOpensTheBreaker |
| D127 | `web/Filters`, `client/Http`, `jobs/MailPublisher` header | DT correlationIdRules, PR |
| D128 | `SECURITY-SCAN.md` | n/a |
| D129 | `ui/` | UI (106 tests) |
| E101, E111, E114 | `infra/keycloak` realms simpl and other | PR, SM |
| E102, E113, E116 | `infra/stubs` (stateful extension) | SM, IT |
| E103, E112, E118 | `infra/certgen`, `infra/agents-tls`, compose network `participants` | SM (agent-default) |
| E104, E115 | PostgreSQL service, Flyway | IT (Testcontainers) |
| E105 | Kafka service, `jobs/MailPublisher` | PR notification SENT |
| E106 | Two connectors 8080 and 8081 (`config/AppConfig`, `web/Filters`) | IT managementPortServesHealthMetricsAndTestClock |
| E107 | `config/OffboardingProperties`, compose `backend-short` | IT |
| E108 | `stack.sh store-down-up` | none of our own |
| E109 | `ui/` standalone app | UI |
| E110 | Apache HttpClient 5, database job lock, env secrets | AT |
| E117 | `config/AppClock`, `web/TestClockController` | IT pendingRequestExpiresAfterThreeWorkingDays |
| Q101 to Q108 | See `QUALITY.md` | |
