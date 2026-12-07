# Traceability

Built stories (build profile scope). Paths are under `backend/src/main/java/eu/simpl/offboarding/` unless marked `ui/`. Tests are under `backend/src/test/java/` and `ui/tests/`.

| Story | Implemented in | Key decisions |
|---|---|---|
| OFFB-1 off-boarding with all checks passed | web/OffboardingController.offboardParticipant, service/OffboardingService, service/ChangeSteps, service/Recorder | D5, D130, D137, A25 |
| OFFB-2 only IATTR_M | config/SecurityConfig (realm or client role, issuer, audience, exp, zero skew) | E114, D122, E120 |
| OFFB-3 refused for unknown, offboarded or authority | service/OffboardingService.readParticipant and offboard (404, 409, 422 types in web/ProblemType) | A30 |
| OFFB-4 one attempt at a time | store/SupportStores.tryLock, jobs/Jobs.recoverOpen | AD-16, AD-24 |
| OFFB-5 every agent checked | service/ChecksRunner, clients/AgentClient, domain/CheckRules.selectAgents | A28, D119, D135, D126 |
| OFFB-6 provider resource descriptions | clients/CatalogueClient, ChecksRunner | A40 |
| OFFB-7 a check not possible stops | ChecksRunner deadlines, domain/HostPolicy, AgentClient refusal kinds | C7, AD-25, Q103 |
| OFFB-8 stop and report every failed check | domain/CheckRules, Recorder (STOPPED) | |
| OFFB-9 an interrupted attempt can be repeated | ChangeSteps (skips REVOKED, counts only own changes), Recorder (INTERRUPTED) | A25, E116, D133 |
| OFFB-10 disable Tier 1 accounts | clients/AccountClients | D105 |
| OFFB-11 every attempt recorded and readable | store/AttemptStore, getOffboarding, ErrorHandling (503 on store errors), V1__schema.sql grants | E104, D123 |
| OFFB-12 e-mail notice | domain/EmailRenderer, outbox in SupportStores, jobs/Jobs.publishQueued, AppConfig start check | AD-13, D140, E121 |
| OFFB-18 UI start the off-boarding | ui/src (participant list, dialog D1) | E109 |
| OFFB-19 UI result of an attempt | ui/src (result dialog D2, problem types) | D129 |
| OFFB-20 UI status in list | ui/src (list, statuses= filter) | |
| OFFB-25 forced request | service/ForcedRequestService.create, list, cancel; domain/ForcedRequestExpiry; jobs/Jobs.expire; management test clock | D112, D131, D132, A36, E117 |
| OFFB-26 confirm a forced request | ForcedRequestService.confirm, OffboardingService (result FORCED) | A39, A42 |
| OFFB-27 UI forced request | ui/src (forced request actions) | |

Cross-cutting: correlation id and traceparent (web/CorrelationFilter, observability/CallContext, D127, D139); 405 with Allow and strict query strings (web/RequestGateFilter, web/QueryStrings, D142, D143).

Not built (out of the profile scope): OFFB-13 to OFFB-17, OFFB-21 to OFFB-24, OFFB-28 to OFFB-31 (neighbour stories, stubbed).
