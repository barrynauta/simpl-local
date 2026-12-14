# Traceability

This file maps every in-scope story, its acceptance criteria (by id) and the factory decisions to
the code and to this build's own tests. The build scope is D102: the Offboarding service
(`offboarding-be`) for OFFB-1 to OFFB-12, OFFB-25 and OFFB-26, and its participant list UI for
OFFB-18, OFFB-19, OFFB-20 and OFFB-27. The stories of the other components (OFFB-13 to OFFB-17,
OFFB-21 to OFFB-24, OFFB-28 to OFFB-31) are outside this build and are covered through the stubs
that stand in for those neighbours.

The 358 criteria of step 4 reduce to the 210 live criteria of this build: D102 retires the 123
criteria of the stories this build does not implement, D117 retires OFFB-31, and D118 retires the
criteria that need a forced internal fault, which are covered by the service's own tests instead
(A35).

Paths are relative to `work/`. Code paths under `offboarding-be/src/main/java/...` are abbreviated
to their trailing package and class.

## 1. Stories to code and tests

| Story | Code | Own tests |
|---|---|---|
| OFFB-1 (checks pass, off-board) | `service/OffboardingService`, `client/RestIdentityProviderClient`, `client/AgentHttpClient`, `client/RestCatalogueClient`, `web/OffboardingController` | `service/OffboardingServiceTest`, `web/OffboardingControllerTest`, `client/RestIdentityProviderClientTest` |
| OFFB-2 (IATTR_M only) | `config/SecurityConfig`, `web/OffboardingController` | `web/OffboardingControllerTest`, `config/*Test` |
| OFFB-3 (refusals) | `service/OffboardingService`, `web/GlobalExceptionHandler`, `web/Problems`, `domain/ProblemType` | `web/GlobalExceptionHandlerTest`, `domain/ProblemTypeTest`, `service/OffboardingServiceTest` |
| OFFB-4 (one attempt at a time) | `store/JdbcOffboardingStore`, `service/OffboardingService` | `store/JdbcOffboardingStoreIT`, `service/OffboardingServiceTest` |
| OFFB-5 (contract check) | `service/CheckService`, `client/AgentHttpClient`, `client/AgentCircuitBreaker`, `client/AddressChecker` | `service/CheckServiceTest`, `client/AgentCircuitBreakerTest`, `client/AddressCheckerTest`, `client/NeighbourHttpClientTest` |
| OFFB-6 (resource description check) | `service/CheckService`, `client/RestCatalogueClient` | `service/CheckServiceTest`, `client/RestCatalogueClientTest` |
| OFFB-7 (not possible stops) | `service/CheckService`, `service/OffboardingService` | `service/CheckServiceTest`, `service/OffboardingServiceTest` |
| OFFB-8 (stopped, nothing changed) | `service/OffboardingService`, `service/CheckService` | `service/OffboardingServiceTest`, `service/CheckServiceTest` |
| OFFB-9 (repeat until offboarded) | `service/OffboardingService`, `service/RecoveryService` | `service/OffboardingServiceTest`, `service/RecoveryServiceTest` |
| OFFB-10 (disable Tier 1 accounts) | `client/RestUsersRolesClient`, `client/RestOnboardingClient`, `service/OffboardingService` | `client/RestUsersRolesClientTest`, `client/RestOnboardingClientTest`, `service/OffboardingServiceTest` |
| OFFB-11 (record and read back) | `store/JdbcOffboardingStore`, `service/OffboardingService`, `web/OffboardingController`, `observability/AttemptLogService` | `store/JdbcOffboardingStoreIT`, `service/OffboardingServiceTest`, `web/OffboardingControllerTest`, `observability/AttemptLogServiceTest` |
| OFFB-12 (e-mail) | `domain/EmailRenderer`, `service/OutboxRelayService`, `service/OffboardingService` | `domain/EmailRendererTest`, `service/OutboxRelayServiceTest`, `service/OffboardingServiceTest` |
| OFFB-25 (forced request) | `service/ForcedRequestService`, `web/ForcedOffboardingController`, `domain/WorkingDayExpiry` | `service/ForcedRequestServiceTest`, `web/ForcedOffboardingControllerTest`, `domain/WorkingDayExpiryTest` |
| OFFB-26 (confirm forced) | `service/ForcedRequestService`, `service/OffboardingService`, `web/ForcedOffboardingController` | `service/ForcedRequestServiceTest`, `service/OffboardingServiceTest`, `web/ForcedOffboardingControllerTest` |
| OFFB-18 (start from list) | `offboarding-ui/src/app/participants-list.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60); browser-driven |
| OFFB-19 (see result) | `offboarding-ui/src/app/participant-detail.ts`, `offboarding-ui/src/app/texts.ts` | UI scenarios (step 60); browser-driven |
| OFFB-20 (status in list) | `offboarding-ui/src/app/participants-list.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60); browser-driven |
| OFFB-27 (forced in list) | `offboarding-ui/src/app/participant-detail.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60); browser-driven |

## 2. Acceptance criteria to code and tests

The criteria are named `OFFB-n ACm`. Each row names the story, the AC ids, and the code and tests
that exercise them. The black-box suite checks the API and UI behaviour end to end; this table maps
each criterion to the unit or integration test in `offboarding-be/src/test` that asserts the same
rule, so the own-test coverage of every criterion is visible.

| Story | AC ids | Code | Own tests |
|---|---|---|---|
| OFFB-1 | AC1..AC8 | `service/OffboardingService`, `web/OffboardingController` | `service/OffboardingServiceTest`, `web/OffboardingControllerTest` |
| OFFB-2 | AC1..AC8 | `config/SecurityConfig`, `web/OffboardingController` | `web/OffboardingControllerTest`; AC5 retired by D154 and replaced by the client-role case |
| OFFB-3 | AC1..AC16 | `service/OffboardingService`, `web/GlobalExceptionHandler`, `domain/ProblemType` | `service/OffboardingServiceTest`, `web/GlobalExceptionHandlerTest`, `domain/ProblemTypeTest` |
| OFFB-4 | AC1..AC10 | `store/JdbcOffboardingStore`, `service/OffboardingService` | `store/JdbcOffboardingStoreIT`, `service/OffboardingServiceTest` |
| OFFB-5 | AC1..AC13 | `service/CheckService`, `client/AgentHttpClient`, `client/AgentCircuitBreaker`, `client/AddressChecker` | `service/CheckServiceTest`, `client/AgentCircuitBreakerTest`, `client/AddressCheckerTest` |
| OFFB-6 | AC1..AC7 | `service/CheckService`, `client/RestCatalogueClient` | `service/CheckServiceTest`, `client/RestCatalogueClientTest` |
| OFFB-7 | AC1..AC14 | `service/CheckService`, `service/OffboardingService` | `service/CheckServiceTest`, `service/OffboardingServiceTest`; AC4, AC12, AC14 covered by own tests (not black-box, A34) |
| OFFB-8 | AC1..AC9 | `service/OffboardingService`, `service/CheckService` | `service/OffboardingServiceTest`, `service/CheckServiceTest` |
| OFFB-9 | AC1..AC13 | `service/OffboardingService`, `service/RecoveryService` | `service/OffboardingServiceTest`, `service/RecoveryServiceTest` |
| OFFB-10 | AC1..AC11 | `client/RestUsersRolesClient`, `client/RestOnboardingClient`, `service/OffboardingService` | `client/RestUsersRolesClientTest`, `client/RestOnboardingClientTest`, `service/OffboardingServiceTest` |
| OFFB-11 | AC1..AC18 | `store/JdbcOffboardingStore`, `service/OffboardingService`, `web/OffboardingController`, `observability/AttemptLogService` | `store/JdbcOffboardingStoreIT`, `service/OffboardingServiceTest`, `web/OffboardingControllerTest`, `observability/AttemptLogServiceTest` |
| OFFB-12 | AC1..AC12 | `domain/EmailRenderer`, `service/OutboxRelayService`, `service/OffboardingService` | `domain/EmailRendererTest`, `service/OutboxRelayServiceTest`, `service/OffboardingServiceTest`; AC8 is an artefact check of the AsyncAPI file (D155) |
| OFFB-25 | AC1..AC23 | `service/ForcedRequestService`, `web/ForcedOffboardingController`, `domain/WorkingDayExpiry`, `domain/DomainClock` | `service/ForcedRequestServiceTest`, `web/ForcedOffboardingControllerTest`, `domain/WorkingDayExpiryTest`, `domain/DomainClockTest` |
| OFFB-26 | AC1..AC14 | `service/ForcedRequestService`, `service/OffboardingService`, `web/ForcedOffboardingController` | `service/ForcedRequestServiceTest`, `service/OffboardingServiceTest`, `web/ForcedOffboardingControllerTest` |
| OFFB-18 | AC1..AC11 | `offboarding-ui/src/app/participants-list.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60) |
| OFFB-19 | AC1..AC18 | `offboarding-ui/src/app/participant-detail.ts`, `offboarding-ui/src/app/texts.ts` | UI scenarios (step 60) |
| OFFB-20 | AC1..AC11 | `offboarding-ui/src/app/participants-list.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60) |
| OFFB-27 | AC1..AC7 | `offboarding-ui/src/app/participant-detail.ts`, `offboarding-ui/src/app/api.ts` | UI scenarios (step 60) |

The criteria that D118 retires from the black-box suite (forced internal faults) are covered by the
service's own tests: `service/OffboardingServiceTest`, `service/RecoveryServiceTest` and
`store/JdbcOffboardingStoreIT` exercise the crash, restart and recovery paths, and
`web/GlobalExceptionHandlerTest` exercises the 500 and 503 answers.

## 3. Decisions to code and tests

The decisions of `input/decisions/decisions.json` that shape the build are mapped here. Decisions
that only name the build scope or the input set are grouped once.

| Decision | Code | Own tests |
|---|---|---|
| D101 (source precedence) | applied across the build; the specs and decisions win over the input | n/a |
| D102 (build scope) | `offboarding-be`, `offboarding-ui` | all tests |
| D104 / D119 (credentialId) | `domain/CredentialIdDerivation`, `client/AgentHttpClient` | `domain/CredentialIdDerivationTest`, `client/AddressCheckerTest` |
| D105 (Onboarding tier1Users) | `client/RestOnboardingClient`, `client/NeighbourModels` | `client/RestOnboardingClientTest` |
| D106, D108, D109, D110 (neighbour defaults) | `service/CheckService`, `client/RestCatalogueClient`, `client/AgentHttpClient` | `service/CheckServiceTest`, `client/RestCatalogueClientTest` |
| D111 (list columns) | `offboarding-ui/src/app/participants-list.ts` | UI scenarios |
| D112 (forced expiry) | `domain/WorkingDayExpiry` | `domain/WorkingDayExpiryTest` |
| D113 / D144 (refused counter) | `observability/Metrics`, `web/OperationResolver` | `observability/MetricsTest`, `web/OperationResolverTest` |
| D114 (CDM names) | `docs/data-model.md`, store schema | `store/JdbcOffboardingStoreIT` |
| D115 (glossary terms) | all prose and code identifiers | n/a |
| D120, D153, D161 (check order) | `web/BodySizeFilter`, `web/GlobalExceptionHandler`, `web/OperationResolver` | `web/GlobalExceptionHandlerTest`, `web/BodySizeFilterTest`, `web/OperationResolverTest` |
| D121 (nothing changed) | `service/OffboardingService`, `service/CheckService` | `service/OffboardingServiceTest` |
| D122 (zero clock skew) | `config/SecurityConfig` | `web/OffboardingControllerTest` |
| D123 (retention role) | `service/RetentionService`, `db/changelog` `purge_attempts` | `service/RetentionServiceTest` |
| D124, D158 (not applicable rules) | listed in `QUALITY.md` | n/a |
| D125, E122 (restore) | `store/JdbcOffboardingStoreIT` | `store/JdbcOffboardingStoreIT` |
| D126, D147 (circuit breaker) | `client/AgentCircuitBreaker` | `client/AgentCircuitBreakerTest` |
| D127 (correlation id) | `web/CorrelationFilter`, `observability/TraceContext` | `web/CorrelationFilterTest`, `observability/TraceContextTest` |
| D128 (scan threshold) | `SECURITY-SCAN.md` | n/a |
| D129 (UI stories in build) | `offboarding-ui` | UI scenarios |
| D130 (suspend then revoke) | `service/OffboardingService` | `service/OffboardingServiceTest` |
| D131, D132, D148 (participant read first) | `service/ForcedRequestService`, `service/OffboardingService` | `service/ForcedRequestServiceTest`, `service/OffboardingServiceTest` |
| D133 (retry rule) | `client/NeighbourHttpClient`, `client/AgentHttpClient` | `client/NeighbourHttpClientTest` |
| D134 (read-back) | `service/OffboardingService` | `service/OffboardingServiceTest` |
| D135 (credential binding) | `client/AgentHttpClient` | `client/AddressCheckerTest` |
| D136 (failed revocation) | `service/OffboardingService` | `service/OffboardingServiceTest` |
| D137 (Location header) | `web/OffboardingController`, `web/ForcedOffboardingController` | `web/OffboardingControllerTest`, `web/ForcedOffboardingControllerTest` |
| D138 (header cleanup) | `domain/EmailRenderer` | `domain/EmailRendererTest` |
| D139 (W3C trace) | `observability/TraceContext`, `observability/RequestContext` | `observability/TraceContextTest`, `observability/RequestContextTest` |
| D140 (scheduled job locks) | `service/*Service` under ShedLock (`config/SchedulingConfig`) | `service/ExpiryServiceTest`, `service/RecoveryServiceTest`, `service/OutboxRelayServiceTest`, `service/RetentionServiceTest` |
| D141 (data model) | `docs/data-model.md` | n/a |
| D142 (405 Allow) | `web/GlobalExceptionHandler` | `web/GlobalExceptionHandlerTest` |
| D143 (query handling) | `web/OperationResolver`, controllers | `web/OperationResolverTest` |
| D145 (first 20 agents) | `service/CheckService` | `service/CheckServiceTest` |
| D146 (expired derived on read) | `service/ForcedRequestService`, `domain/WorkingDayExpiry` | `service/ForcedRequestServiceTest`, `domain/WorkingDayExpiryTest` |
| D149, D150 (list reads and tokens) | `client/RestIdentityProviderClient`, `service/OffboardingService` | `client/RestIdentityProviderClientTest`, `service/OffboardingServiceTest` |
| D151 (organisation cut) | `domain/EmailRenderer` | `domain/EmailRendererTest` |
| D152 (parallel checks) | `service/CheckService` | `service/CheckServiceTest` |
| D154 (role from client) | `config/SecurityConfig` | `web/OffboardingControllerTest` |
| D155 (AsyncAPI artefact check) | `docs/asyncapi.yaml` | build gate |
| D156 (confirmation body) | `web/ForcedOffboardingController`, `dto/OffboardingResponse` | `web/ForcedOffboardingControllerTest` |
| D157 (provisional ops targets) | `docs/operations.md` | n/a |
| D159 (microsecond truncation) | `domain/DomainClock`, `store/JdbcOffboardingStore` | `domain/DomainClockTest`, `store/JdbcOffboardingStoreIT` |
| D160 (stack) | `offboarding-be/pom.xml`, `input/technology-stack.yaml` | n/a |
| E101 (Keycloak) | `docker-compose.yml`, `scripts/keycloak-setup.sh` | `smoke.sh` |
| E102 (neighbour stubs) | `scripts/gen-stubs.py`, `docker-compose.yml` | `smoke.sh` |
| E103, E112, E118 (agent stubs) | `docker-compose.yml`, `agents-tls`, `scripts/gen-stubs.py` | `smoke.sh` |
| E104 (PostgreSQL) | `db/changelog`, `init.sql`, `docker-compose.yml` | `store/JdbcOffboardingStoreIT` |
| E105 (Kafka) | `docker-compose.yml`, `service/OutboxRelayService` | `service/OutboxRelayServiceTest` |
| E106 (ports) | `application.yaml`, `docker-compose.yml` | `smoke.sh` |
| E107 (config defaults) | `config/OffboardingProperties` | `config/OffboardingPropertiesTest` |
| E108 (stop/start containers) | `stack.sh`, `smoke.sh` | recovery scenarios |
| E109 (Vue UI) | `offboarding-ui` | UI scenarios |
| E110 (HTTP client) | `client/NeighbourHttpClient`, `client/AgentHttpClient` | `client/NeighbourHttpClientTest` |
| E111 (short/long expiry clients) | `scripts/keycloak-setup.sh` | `smoke.sh` |
| E113, E116, E124 (stub state) | `scripts/gen-stubs.py` | `smoke.sh` |
| E114 (client-role user) | `scripts/keycloak-setup.sh` | `smoke.sh` |
| E115 (container names) | `docker-compose.yml`, `stack.sh` | `smoke.sh` |
| E117, E120 (test clock) | `web/TestClockEndpoint`, `domain/DomainClock` | `domain/DomainClockTest`, `web/OffboardingControllerTest` |
| E119 (nginx resolver) | `docker-compose.yml`, UI nginx config | `smoke.sh` |
| E121 (notice values) | `config/OffboardingProperties` | `domain/EmailRendererTest` |
| E123 (healthy in 60s) | `docker-compose.yml`, `stack.sh` | `smoke.sh` |
| E125 (real PostgreSQL IT) | `store/JdbcOffboardingStoreIT` | `store/JdbcOffboardingStoreIT` |
| Q101, Q102, Q105 (perf and load) | `docker-compose.yml` (1 vCPU, 1 GiB), `config/ExecutorConfig` | n/a (load is black-box) |
| Q103 (limits) | `config/OffboardingProperties`, `dto/*Create` validation | `dto/OffboardingCreateRequestTest`, `dto/ForcedOffboardingRequestCreateTest` |
| Q104, Q107 (availability, shutdown) | `docker-compose.yml` (stop_grace_period), `service/RecoveryService` | `service/RecoveryServiceTest` |
| Q106 (coverage gate) | `offboarding-be/pom.xml` (JaCoCo 0.80, PIT on domain) | all tests |
| Q108 (structured logs, metrics) | `resources/log4j2-*.xml`, `observability/*`, `config/MetricsConfig` | `observability/MetricsTest`, `observability/AttemptLogServiceTest` |

## 4. Requirements to stories

The requirements of step 1 are covered by the stories listed in step 3 (see
`input/specs/questions/step3-stories-README.md`). This build implements the stories of the
Offboarding service and the participant list UI; the requirements OB-R01 to OB-R13 and OB-R16 are
exercised through those stories. OB-R17 (connector enforcement, OFFB-31) is roll-out work and is
retired from this build by D117.
