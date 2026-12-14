# TRACEABILITY

Stories, decisions and the code and own tests behind them. Paths of code are relative to offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/ unless they start with a folder of work/. Own tests are in offboarding-be/src/test/java/. UI criteria are mapped per criterion in offboarding-fe/UI-NOTES.md section 2.

## Stories

| Story | Title | Code | Own tests |
|---|---|---|---|
| OFFB-1 | [API] Governance Authority off-boards a participant whose checks all pass | service/OffboardingService.java, ChangeRunner.java | OffboardingApiIT.completesAnOffboardingAndRecordsIt |
| OFFB-2 | [API] Only the Governance Authority role IATTR_M may off-board a participant | config/SecurityConfig.java | OffboardingApiIT.refusesWithoutTokenThenWithoutRoleThenUnknownPathThenMethod, refusesWrongAudienceExpiredAndOtherIssuer |
| OFFB-3 | [API] Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority | service/OffboardingService.java (refuseClosedOrAuthority), ParticipantReader.java | OffboardingApiIT.refusesOffboardedAuthorityUnknownAndUnreachable |
| OFFB-4 | [API] Only one off-boarding attempt per participant runs at a time | store/JdbcLockStore.java, service/OffboardingService.java | OffboardingApiIT.refusesWhileTheParticipantIsLocked, recovery tests |
| OFFB-5 | [API] Offboarding service checks every agent of the participant for active contracts | service/CheckRunner.java, client/AgentContractClient.java | AgentContractClientTest (all), OffboardingApiIT.stopsWhenACheckFindsSomethingActive |
| OFFB-6 | [API] Offboarding service checks a provider for active resource descriptions | client/RestCatalogueClient.java, CheckRunner.java | OffboardingApiIT.completesAnOffboardingAndRecordsIt, noAgentsAndNoCredentialsIsNotApplicable |
| OFFB-7 | [API] A check that cannot be performed stops the off-boarding | domain/CheckEvaluator.java, AddressGuard.java, AgentContractClient.java | DomainRulesTest.checksDecideWhetherTheAttemptGoesOn, addressGuardChecksNamesAndRanges; AgentContractClientTest.neverCallsBadHostsOrBlockedAddresses |
| OFFB-8 | [API] Off-boarding stops and reports every failed check without changing anything | service/OffboardingService.java (STOPPED in one transaction) | OffboardingApiIT.stopsWhenACheckFindsSomethingActive |
| OFFB-9 | [API] An interrupted off-boarding can be repeated until the participant is Offboarded | service/OffboardingService.java (repeat skips passed checks), ChangeRunner.java | OffboardingApiIT.interruptsWhenARevocationFails |
| OFFB-10 | [API] Offboarding service disables the participant's Tier 1 accounts on the governance authority agent | service/ChangeRunner.java, client/RestOnboardingClient.java, RestUsersRolesClient.java | OffboardingApiIT.completesAnOffboardingAndRecordsIt |
| OFFB-11 | [API] Every off-boarding attempt is recorded and can be read back | store/JdbcAttemptStore.java, AttemptLogger.java, OffboardingController.java | OffboardingApiIT.completesAnOffboardingAndRecordsIt, recovery tests |
| OFFB-12 | [API] Offboarded participant is told by e-mail | domain/EmailRenderer.java, store/JdbcOutboxStore.java, job/RelayJob.java | DomainRulesTest.emailIsRenderedFromTheTexts; OffboardingApiIT.completesAnOffboardingAndRecordsIt; smoke.sh (SENT) |
| OFFB-13 | [API] Participant record carries a life-cycle status | stub: stack/stubs (Identity Provider) and IdP client | smoke.sh; stub state extension |
| OFFB-14 | [API] Offboarding service changes the participant status | client/RestIdentityProviderClient.java (setStatus, read-back) | OffboardingApiIT.completesAnOffboardingAndRecordsIt |
| OFFB-15 | [API] Identity Provider refuses new credentials for a participant that is not Active | neighbour story; stubbed (D102) | n/a |
| OFFB-16 | [API] Identity Provider records each agent of a participant with its Tier 2 FQDN | neighbour story; stubbed (D102), ParticipantParser.java | n/a |
| OFFB-17 | [API] Identity Provider fills in the agents of participants that already hold credentials | neighbour story; stubbed (D102) | n/a |
| OFFB-18 | [UI] Governance Authority starts the off-boarding of a participant from the participant list | offboarding-fe (see offboarding-fe/UI-NOTES.md section 2) | Jest tests in offboarding-fe |
| OFFB-19 | [UI] Governance Authority sees the result of an off-boarding attempt | offboarding-fe | Jest tests in offboarding-fe |
| OFFB-20 | [UI] Participant list shows the status of each participant | offboarding-fe | Jest tests in offboarding-fe |
| OFFB-21 | [API] Catalogue counts the active resource descriptions of a participant | neighbour story; Catalogue stub, RestCatalogueClient.java | n/a |
| OFFB-22 | [API] Catalogue refuses to publish or approve a resource description of a participant that is not Active | neighbour story; stubbed (D102) | n/a |
| OFFB-23 | [API] Contract Manager counts the active contracts of its agent | neighbour story; agents stub, AgentContractClient.java | AgentContractClientTest |
| OFFB-24 | [API] Only the governance authority may ask a Contract Manager for its active contracts | neighbour story; mTLS front agents-tls | smoke.sh |
| OFFB-25 | [API] Governance Authority requests a forced off-boarding when a check could not be performed | service/ForcedRequestService.java (create, list, cancel), domain/ForcedRequestExpiry.java | OffboardingApiIT.forcedRequestFlowWithFourEyes, forcedRequestCanBeCancelledAndExpires; DomainRulesTest.forcedRequestsExpireAfterThreeWorkingDays |
| OFFB-26 | [API] A second operator confirms a forced off-boarding, which then runs with result FORCED | service/OffboardingService.java (confirm) | OffboardingApiIT.forcedRequestFlowWithFourEyes |
| OFFB-27 | [UI] Governance Authority requests and confirms a forced off-boarding in the participant list | offboarding-fe | Jest tests in offboarding-fe |
| OFFB-28 | [API] Onboarding records the Tier 1 user ids it creates for a participant | neighbour story; Onboarding stub, RestOnboardingClient.java | n/a |
| OFFB-29 | [API] Users and Roles lets the Offboarding service disable accounts with a narrow scope | neighbour story; Users and Roles stub, RestUsersRolesClient.java | n/a |
| OFFB-30 | [Enabler] Every participant agent serves the active contract check behind its Tier 2 gateway | enabler; agents stub behind agents-tls | smoke.sh |
| OFFB-31 | [Enabler] Every connector refuses a participant that is not Active | enabler outside this component (connectors) | n/a |

Every acceptance criterion of an API story above is checked through the operation named in the Code column; the black-box suite owns the per-criterion scenarios. The criteria that cannot be checked black box (D118) are covered by own tests:

| Criterion (D118) | Own test |
|---|---|
| OFFB-3/AC10, OFFB-25/AC12, AC16, AC20, OFFB-26/AC13 (internal fault) | OffboardingApiIT.refusesOffboardedAuthorityUnknownAndUnreachable (503), ApiExceptionHandler mapping, store-down backend in smoke checks |
| OFFB-4/AC8, AC9 (lock lease, crash) | OffboardingApiIT.refusesWhileTheParticipantIsLocked, recoveryClosesAnOpenAttempt..., recoveryClosesAnAttemptOfAnActiveParticipantVoid |
| OFFB-11/AC11 (record never changes) | JdbcAttemptStore insert-only; grants in db.changelog-master.sql; OffboardingApiIT.completesAnOffboardingAndRecordsIt |
| OFFB-12/AC11 (outbox) | OffboardingApiIT.completesAnOffboardingAndRecordsIt (QUEUED while Kafka is down), smoke.sh (SENT) |
| OFFB-7/AC4, AC12, AC14 (host outside .example, private address) | AgentContractClientTest.neverCallsBadHostsOrBlockedAddresses, DomainRulesTest.addressGuardChecksNamesAndRanges |

## Decisions

| Id | Topic | Where |
|---|---|---|
| D101 | Source hierarchy; the decisions of steps 1 to 5 stand as written | applied in the design; see docs/architecture.md |
| D102 | Scope of the build: what is built, what is a stub | stack/ (stubs for neighbours) |
| D103 | A neighbour's state is observed through the stub's request journal | stub journals (WireMock admin) |
| D104 | credentialId of an agent's server certificate | domain/CredentialIdFunction.java; DomainRulesTest.credentialIdIsBase58OfTheSha256Multihash |
| D105 | Onboarding getParticipantTier1Users: the answer the stub gives | client/RestOnboardingClient.java |
| D106 | O3: the Catalogue counts by issuer | applied in the design; see docs/architecture.md |
| D107 | O4: negotiations are read through the EDC Connector Adapter | applied in the design; see docs/architecture.md |
| D108 | O5: an agent without the active contract check | applied in the design; see docs/architecture.md |
| D109 | C1: an active negotiation is any state other than FINALIZED or TERMINATED | applied in the design; see docs/architecture.md |
| D110 | C2: an expired agreement is not counted | applied in the design; see docs/architecture.md |
| D111 | U1: participant list layout as the design assumes | applied in the design; see docs/architecture.md |
| D112 | 3 working days: Monday to Friday in the time zone of the governance authority agent | domain/ForcedRequestExpiry.java; DomainRulesTest.forcedRequestsExpireAfterThreeWorkingDays |
| D113 | Refused calls are counted for the alert | web/ProblemWriter.java, OffboardingMetrics.java; OffboardingApiIT management test |
| D114 | The conceptual model of section 7 holds the domain names | applied in the design; see docs/architecture.md |
| D115 | Glossary terms for the build | applied in the design; see docs/architecture.md |
| E101 | Identity provider: Keycloak, realm simpl, with token exchange | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E102 | Stubs of the governance authority side: WireMock | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E103 | Participant agents: network, host names, certificates | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E104 | Store: PostgreSQL | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E105 | Messaging: Kafka; the Notification Service is not run | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E106 | Ports and base paths | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E107 | Configuration and test durations | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E108 | Fault injection and test controls | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E109 | UI: a standalone app in place of the Identity Provider frontend | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E110 | Reuse choices for the remaining capabilities | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| Q101 | Response time (performance efficiency) | QUALITY.md |
| Q102 | Throughput | QUALITY.md |
| Q103 | Limits and bounded resources (NFR-04, NFR-05) | QUALITY.md |
| Q104 | Availability, recovery and backup (NFR-06) | QUALITY.md |
| Q105 | Design load and scaling (NFR-12) | QUALITY.md |
| Q106 | Maintainability (NFR-09) | QUALITY.md |
| Q107 | Recoverability of jobs and shutdown (NFR-07) | QUALITY.md |
| Q108 | Observability (NFR-08) | QUALITY.md |
| D116 | Answers to factory run 1 are in the specs and win over earlier decisions | applied throughout |
| D117 | Scope of run 2: the new story OFFB-31 and the new criteria of stubbed stories are not buil | scope noted in DEVIATIONS.md |
| D118 | Criteria not verifiable black box (A34, A35) | see the D118 table below |
| D119 | credentialId within the published 64 characters (O8 assumed) | same as D104 |
| E111 | Test tokens: short lifespan, other audience, other issuer (O9) | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E112 | Agent hosts: one per participant, own certificate, a default host (A33, A34, A41) | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E113 | Identity Provider stub keeps the participant status (C32) | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| D120 | Body checks: 415 before 400, and no body is 400 | web/RequestGateFilter.java; OffboardingApiIT.refusesMediaTypeSizeAcceptAndInput |
| D121 | Reads allowed before the confirm, Accept and same-operator checks | services do only GET before refusing; OffboardingApiIT |
| E114 | Test user with IATTR_M as a client role only | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E115 | PostgreSQL container name in the build profile | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E116 | Identity Provider stub keeps credential state | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E117 | Test clock for the forced-request expiry | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| D122 | No clock skew on token expiry | config/SecurityConfig.java (JwtTimestampValidator ZERO); OffboardingApiIT.refusesWrongAudienceExpiredAndOtherIssuer |
| D123 | Audit retention through a separate purge role | db.changelog-master.sql purge_attempts, store/RetentionStore.java; OffboardingApiIT.jobsSurviveFailures |
| E118 | Participants network range is configurable | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| D124 | Stack-only build: rules in scope and documents to ship | QUALITY.md, docs/ |
| D125 | Restore and shutdown are tested by the suite | docs/operations.md; tests by the suite |
| D126 | What the per-agent circuit breaker counts | domain/CircuitBreaker.java, AgentContractClient.java; AgentContractClientTest |
| D127 | Correlation id end to end | web/CorrelationFilter.java, client/CallContext.java, RelayJob.java; OffboardingApiIT.echoesAValidCorrelationId... |
| D128 | Third-party test image findings | SECURITY-SCAN.md |
| D129 | The UI counts in the build verdict | offboarding-fe |
| D130 | All suspensions before the first revocation | service/ChangeRunner.java; OffboardingApiIT.completesAnOffboardingAndRecordsIt |
| D131 | The forced-request list needs the Identity Provider | service/ForcedRequestService.java (reads P first) |
| D132 | Order of status and lock checks per operation | service/OffboardingService.java, service/ForcedRequestService.java; OffboardingApiIT lock and state tests |
| D133 | Retry for neighbour writes and reads | client/RetryPolicy.java; AgentContractClientTest retries |
| D134 | How a failed read-back after the mark is set up | service/OffboardingService.java.markOffboarding |
| D135 | Agent certificate matches any VALID agent credential of P | client/AgentContractClient.java (serverCredentialId); AgentContractClientTest.refusesAnAgentWhose... |
| D136 | Failed credential read before a revocation | service/ChangeRunner.java (revokeOne) |
| D137 | Location header is a path | web/OffboardingController.java; OffboardingApiIT (Location) |
| D138 | Header injection: only line breaks are removed | domain/TextSanitizer.java; DomainRulesTest.placeholdersAreCleanedAndCut |
| D139 | Trace context, log fields and metric names | CorrelationFilter.java, log4j2-offboarding-template.json, MetricsConfig.java; OffboardingApiIT management test |
| D140 | Every job runs under a lock; notices carry an event id | job/OffboardingJobs.java (ShedLock), RelayJob.java (eventId) |
| D141 | Data models are delivered, never "not applicable" | docs/data-model.md |
| D142 | 405 for every method a path does not declare | web/RequestGateFilter.java (Allow); OffboardingApiIT (DELETE, TRACE) |
| D143 | Unknown and malformed query parameters | web/RequestGateFilter.java.parseQuery; OffboardingApiIT (states=FOO, unknown parameter ignored) |
| E119 | Proxies re-resolve their upstreams | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E120 | The test clock does not drive token validation | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E121 | Notice configuration of the stack follows OFFB-12/AC10 | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| D144 | One refused-call counter | same as D113 |
| D145 | Agent order for the 20-agent limit | service/CheckRunner.java (first 20 in list order) |
| D146 | A passed expiresAt shows EXPIRED at once | domain/ForcedRequest.effectiveState; DomainRulesTest.statusOrderAndRequestExpiry |
| D147 | Breaker opens after 5 consecutive failures | same as D126; DomainRulesTest.breakerOpens... |
| D148 | An OFFBOARDED participant always answers 409 | service/OffboardingService.java.refuseClosedOrAuthority; OffboardingApiIT.refusesOffboarded... |
| D149 | Credential lists: VALID once, then SUSPENDED | service/ChangeRunner.java (VALID once, then SUSPENDED) |
| D150 | One exchanged token for all credential lists | service/OffboardingService.java (memoised exchange) and CheckRunner |
| D151 | The 255 cut is defence in depth, not a suite case | domain/TextSanitizer.java (255 cut) |
| D152 | Every check runs and shows its own outcome | service/CheckRunner.java (parallel, own outcome each) |
| D153 | Order of 401, 403, 404, 405, 415 and 400 | web/RequestGateFilter.java, SecurityConfig.java; OffboardingApiIT refusal tests |
| D154 | E114 stands: IATTR_M as a client role of offboarding-be is accepted | SecurityConfig.roles (client role); stack realm user operator-clientrole |
| D155 | Two criteria without a suite scenario | docs/asyncapi.yaml |
| D156 | A confirmation answers the attempt as the schema declares | web/OffboardingController.confirm; OffboardingApiIT.forcedRequestFlowWithFourEyes |
| D157 | Provisional availability, RTO and RPO | docs/operations.md |
| D158 | More platform rules not applicable; CDM style | QUALITY.md, docs/data-model.md |
| D159 | Timestamps have microsecond precision | config/DomainClock.java (micros) |
| D160 | The technology stack is the project's, from upstream participant management | offboarding-be/pom.xml (simpl-parent 3.3.0); REUSE.md |
| E122 | Backup and restore run as the schema owner | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E123 | Restart time and lock scenarios | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| E124 | Stub credential state is per test participant | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
| D161 | A request whose parameters cannot be read because of its Content-Type | web/GatedRequest.java; OffboardingApiIT (bad;;type) |
| E125 | A real PostgreSQL for the build's own tests | stack/ (docker-compose.yml, stack.sh, smoke.sh) |
