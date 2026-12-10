# Traceability

Stories in scope (build.yaml): OFFB-1 to OFFB-12, OFFB-18 to OFFB-20, OFFB-25 to OFFB-27. Neighbour stories (OFFB-13 to 17, 21 to 24, 28 to 31) are stubbed in `stack/stubs` and `stack/agents`.

| Story | Requirement | Main code (backend `eu.europa.ec.simpl.offboarding`, UI `offboarding-fe/src/app`) | Own tests |
|---|---|---|---|
| OFFB-1 off-board when all checks pass | OB-R01, R05 | web.OffboardingController, service.OffboardingService, ChangeRunner | ServiceFlowTest, ApiIntegrationTest, smoke.sh |
| OFFB-2 only IATTR_M | OB-R11 | config.SecurityConfig (hasRole, D154), web.ProblemWriter | SecurityIntegrationTest, ConfigTest, smoke.sh (403, 401) |
| OFFB-3 refusals (unknown, offboarded, authority, input) | OB-R06, R15 | service.ParticipantReader, web.RequestGuard, ApiExceptionHandler | WebUnitTest, ApiIntegrationTest |
| OFFB-4 one attempt at a time | OB-R07 | store.JdbcLocks, OffboardingService.underLock | StoreIntegrationTest, ServiceFlowTest |
| OFFB-5 every agent checked | OB-R02, R09 | service.CheckRunner, client.AgentClient, GuardedDnsResolver, domain.CredentialIdFunction, AddressPolicy | AgentClientTest, DomainTest |
| OFFB-6 provider resource descriptions | OB-R03, R14 | client.GaNeighboursClient, domain.ContractCheckEvaluator | NeighbourClientsTest, DomainTest |
| OFFB-7 check not performed stops | OB-R08 | service.CheckRunner, Retrier, Deadline; resilience4j breaker | ServiceStepsTest, AgentClientTest |
| OFFB-8 report every failed check | OB-R04 | domain.Checks, AttemptRecorder.stopped | ServiceStepsTest |
| OFFB-9 repeat an interrupted attempt | OB-R07 | OffboardingService (skip checks when OFFBOARDING), RecoveryService | RecoveryIntegrationTest, ServiceStepsTest |
| OFFB-10 disable Tier 1 accounts | OB-R05 | ChangeRunner (accounts), GaNeighboursClient (Onboarding, Users and Roles) | NeighbourClientsTest, ServiceFlowTest |
| OFFB-11 attempts recorded and readable | OB-R13 | store.JdbcAttempts, AttemptRecorder, observability.AttemptLog, GET attempt | StoreIntegrationTest, ObservabilityTest, ApiIntegrationTest |
| OFFB-12 e-mail | OB-R12 | domain.EmailRenderer, store.JdbcOutbox, jobs.OutboxRelay | JobsTest, DomainTest; live Kafka message checked |
| OFFB-18 UI start off-boarding | OB-R01 | offboard-dialog.component.ts, api.service.ts | Jest specs of the dialog |
| OFFB-19 UI result | OB-R04, R13 | offboard-dialog.component.ts (result states) | Jest specs |
| OFFB-20 UI participant list status | OB-R15 | participant-list.component.ts (status filter, REG-003) | Jest specs with axe |
| OFFB-25 forced request | OB-R16 | service.ForcedRequestService.create/list/cancel, domain.ExpiryCalculator, ForcedRequest, jobs (expiry) | ServiceStepsTest, DomainTest, StoreIntegrationTest |
| OFFB-26 confirm by a second operator | OB-R16 | ForcedRequestService.confirm (sameOperator, rerun checks, result FORCED) | ServiceFlowTest, ApiIntegrationTest |
| OFFB-27 UI forced request | OB-R16 | offboard-dialog.component.ts (D2), review dialog | Jest specs |

Cross-cutting decisions: D153 request order (web.RequestGuard, RequestGuardFilter), D122 zero skew, D123 retention (store.JdbcRetention, purge_attempts), D127 correlation and traceparent (web.CorrelationFilter, client.TraceHeaders), D146 derived EXPIRED, D159 microseconds (service.DomainClock), E117 test clock (web.TestClockController), E119 and E123 (smoke.sh).
