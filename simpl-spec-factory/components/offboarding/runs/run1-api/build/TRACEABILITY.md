# Traceability

Code paths are under `backend/src/main/java/eu/simpl/offboarding/`. Tests: `UnitTests` (U) and `FlowIntegrationTest` (I) under `backend/src/test/java/eu/simpl/offboarding/`; `smoke.sh` (S). "stack" means checked by hand against the running stack during the build.

## Stories

| Story / AC | Code | Own test |
|---|---|---|
| OFFB-1/AC1, AC2, AC3, AC5, AC6 (flow, order, reasons, VALID then SUSPENDED lists, pageSize 100) | service/OffboardingService.execute, changeSteps; client/Neighbours.listCredentials, patchCredential | I completesAndRecordsAndSendsTheEmail, failedRevocationInterruptsAndRepeatCompletes; S |
| OFFB-1/AC4 | retired by D102 (GA Tier 2 gateway) | none |
| OFFB-1/AC7 (tokens per call) | client/TokenService (exchange, per-scope service tokens), AgentClient (no Authorization header) | S (exchange used on the stack) |
| OFFB-1/AC8 (Location, GET) | web/ApiController.offboard, get | I completes... |
| OFFB-2/AC1 to AC7 | web/SecurityConfig, Problems | I refusalsInTheD5Order; S |
| OFFB-2/AC8 (alert) | counter offboarding_refused_requests_total (D113) | stack (metrics) |
| OFFB-3/AC1 to AC14 | OffboardingService.readForAttempt, markOffboarding (read back, void), web/RequestGuardFilter, ErrorHandling | I refusalsInTheD5Order; stack (store-down 503) |
| OFFB-4/AC1 to AC10 (lock, owner token, expiry 120 s, unique end) | store/Store.takeLock, releaseLock; V1__init.sql unique indexes; OffboardingService.finish | not covered by an own concurrency test |
| OFFB-5/AC1 to AC12 | service/CheckRunner.contractCheck, askAgent; client/AgentClient | U contractCheck..., noAgentGivesNotApplicable...; S (agent-r over mTLS) |
| OFFB-6/AC1 to AC7 | CheckRunner.catalogueCheck, Domain.Participant.isProvider | U catalogueCountsAndRefusesBadBodies |
| OFFB-7/AC1 to AC14 (retry, breaker, address, certificate, suffix) | CheckRunner.withRetry, breaker; AgentClient.checkedAddress, trusted, AddressPolicy | U transientIsRetried..., circuitBreakerOpens..., addressPolicy |
| OFFB-8/AC1 to AC9 | OffboardingService.stopped; ApiController.offboardingJson (activeCount only with FAILED) | I stoppedThenForcedWithFourEyes |
| OFFB-9/AC1 to AC13 | OffboardingService.changeSteps, revoke (read back already revoked), hasPassedAttempt, Jobs.recoverOne | I failedRevocationInterruptsAndRepeatCompletes |
| OFFB-10/AC1 to AC11 | Neighbours.tier1Users, disableUser; OffboardingService.accounts | I completes... (one account disabled) |
| OFFB-11/AC1 to AC17 | Store.findEnded, insertEntry; logRecord; grants in V1__init.sql | I completes..., refusals... |
| OFFB-12/AC1 to AC12 | EmailRenderer; Jobs.relay; Store outbox; OffboardingProperties (@NotBlank, start refused) | U emailUsesGaTimeZoneDateAndCleansPlaceholders; I (SENT after relay); stack (message on topic) |
| OFFB-12/AC8 (AsyncAPI artefact) | input file unchanged | none |
| OFFB-25/AC1 to AC9 | service/ForcedRequestService.create, list, cancel; domain/WorkingDays | U fridayTen..., mondayPlusThree...; I stoppedThenForcedWithFourEyes |
| OFFB-26/AC1 to AC9 | OffboardingService.confirm | I stoppedThenForcedWithFourEyes |
| OFFB-18, OFFB-19, OFFB-20, OFFB-27 (UI) | NOT IMPLEMENTED: the UI was not built in this run (budget); see BUILD-LOG.md | none |
| OFFB-13 to 17, 21 to 24, 28 to 30 | stubbed neighbours (D102); default mappings in certs/gen.py | none |

## Decisions

| Decision | Where |
|---|---|
| D101 | contract files used unchanged; docs/API.md |
| D102 | backend built, neighbours as stubs; UI not built (gap) |
| D103 | stubs answer per participant id; journal readable on 8480 |
| D104 | domain/CredentialIdFunction; certs/gen.py fixture; AgentClient.trusted |
| D105 | Neighbours.tier1Users (any non-200 or bad shape is a failed read) |
| D106 to D110 | Catalogue 409 and agent 404 make NOT_POSSIBLE (CheckRunner) |
| D111 | UI not built |
| D112 | domain/WorkingDays; Store.expireRequests; confirm checks expiresAt before the job |
| D113 | web/Problems.refused |
| D114, D115 | domain/Domain.java names |
| E101 | keycloak/realm-simpl.json |
| E102, E103 | compose.yaml, certs/ |
| E104 | postgres/init.sh, V1__init.sql |
| E105 | Jobs.relay, Kafka service |
| E106 | ports in compose.yaml, application.yaml |
| E107 | OffboardingProperties, application.yaml, backend-short |
| E108 | container names follow build.yaml; store-down profile |
| E109 | not implemented (no UI) |
| E110 | Apache HttpClient 5 and JDK client, advisory-lock jobs, secrets from .env at start |
| Q101 to Q108 | QUALITY.md |
