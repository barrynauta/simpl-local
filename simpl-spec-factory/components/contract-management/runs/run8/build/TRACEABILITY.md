# Traceability

Paths are relative to `contract-manager/src/main/java/eu/simpl/contract/manager/` (CM), `contract-ui/src/main/java/eu/simpl/contract/ui/` (UI) and `common/src/main/java/eu/simpl/contract/common/` (common). Tests: `CM-IT` = `contract-manager/src/test/java/eu/simpl/contract/manager/it/`, `CM-UT` = `.../manager/domain/`, `UI-IT` = `contract-ui/src/test/java/eu/simpl/contract/ui/it/ContractUiIT`, `smoke` = `smoke.sh`.

## Stories

| Story | ACs | Code | Tests |
|---|---|---|---|
| SIMPL-19824 API to verify existing usage contract | 6 | CM api/AgreementController (existenceCheck, search), service/EstablishmentService.existenceCheck, store/UsageContractRepository.findActive, searchActiveProvider | CM-IT EstablishmentIT.fullEstablishmentOnBothSides (activeContractFound, search), GateIT; smoke step 1 |
| SIMPL-19829 Provider creates the usage contract offer | 6 | CM api/CredentialController.create, service/EstablishmentService.create, CreateCommand, common/ContentRules, Hashes | EstablishmentIT.createRulesAndConflicts, fullEstablishmentOnBothSides; smoke |
| SIMPL-19927 Consumer stores signed usage contract in wallet | 4 | CM service/CredentialSteps.storeInWallet, ValidationService (Consumer SUCCESS path) | EstablishmentIT.fullEstablishmentOnBothSides (wallet calls), signingFailuresKeepTheOfferOpen (FULL, CORRUPTED, UNAVAILABLE texts) |
| SIMPL-19933 Provider validates the signed offer | 10 | CM api/VerificationController, service/ValidationService, domain/CredentialChecks | CM-UT CredentialChecksTest (all checks), EstablishmentIT (SUCCESS, INVALID signature, REVOKED status, untrusted issuer, FAILED on neighbour error, 409 duplicate) |
| SIMPL-19934 Provider signs the received contract | 2 | CM service/ProviderSigningService, CredentialSteps.issueAndSign, CredentialController.issue | EstablishmentIT.fullEstablishmentOnBothSides (providerSignatureDate), issueSignsOnceAndAnswersFinalizing |
| SIMPL-19938 Provider stores signed usage contract in wallet | 4 | CM service/ProviderSigningService, CredentialSteps.storeInWallet | EstablishmentIT.fullEstablishmentOnBothSides |
| SIMPL-21924 Consumer requests a contract offer via UI | 4 | CM api/OfferController.receive, EstablishmentService.receiveOffer; UI api/OfferController.create, service/OfferService.create | EstablishmentIT (offer receipt, UI stand-in calls, UI down 500), UI-IT presentListShowAndAccept, inputChecks; smoke |
| SIMPL-21928 Consumer signs the offer | 0 | CM service/OfferDecisionService.accept, CredentialSteps | EstablishmentIT.fullEstablishmentOnBothSides, signingFailuresKeepTheOfferOpen; smoke |
| SIMPL-21948 Consumer validates the usage contract signed by the Provider | 0 | CM service/ValidationService (Consumer side), CredentialChecks (agreement id, own offerHash) | EstablishmentIT.fullEstablishmentOnBothSides; CredentialChecksTest.integrityMismatch |
| SIMPL-21966 Provider notifies Consumer about incorrectly signed offer | 0 | CM service/EmailNotifier, Notifications, asyncapi.yaml | EstablishmentIT.providerRejectsAnInvalidSignatureAndSendsAnEmail (reads the Kafka topic, checks CloudEvents headers) |
| SIMPL-28846 Store uploaded Contract Clauses documents and hash metadata | 0 | CM api/DocumentController, service/DocumentService, store/DocumentRepository | DocumentIT (pdf, txt, docx, refusals, 413, storage down 500) |
| SIMPL-30959 Consumer consults an overview of usage contracts | 3 | CM api/UsageContractController.list, store/ListFilter, UsageContractRepository.list | LifecycleIT.listingFiltersAndPages, GateIT (page, size, filters) |
| SIMPL-30960 Consumer consults the details of a usage contract | 1 | CM api/UsageContractController.details, api/Views | LifecycleIT (availableActions, lastRequest), EstablishmentIT |
| SIMPL-31047 Provider updates the contract consent assertion | 4 | CM service/ConsentReader, Views (UPDATE_CONSENT, manageUrl) | LifecycleIT.consentAssertionIsReadLive |
| SIMPL-31053 Request revocation | 0 | CM service/LifecycleService.act, domain/LifecycleRules | LifecycleRulesTest.revocationRoundTrip, LifecycleIT.revocationRequestedByTheConsumerAndAcceptedByTheProvider |
| SIMPL-31076 Respond to a revocation request | 0 | CM service/LifecycleService.receive and act | LifecycleRulesTest, LifecycleIT (ACCEPT_REVOCATION message) |
| SIMPL-31115 Provider suspends with a reason | 0 | LifecycleRules (SUSPEND), LifecycleService | LifecycleIT.providerSuspendsAndReactivatesAfterARequest, messageValidation |
| SIMPL-31116 Consumer requests reactivation | 0 | LifecycleRules (REQUEST_REACTIVATION) | LifecycleRulesTest.suspensionAndReactivation, LifecycleIT |
| SIMPL-31117 Provider reactivates | 0 | LifecycleRules (REACTIVATE) | LifecycleRulesTest, LifecycleIT |
| SIMPL-31118 Provider terminates with a reason | 0 | LifecycleRules (TERMINATE) | LifecycleRulesTest.terminationOnlyFromOpenStates, LifecycleIT |
| SIMPL-32505 Consumer accepts a usage contract offer via UI | 4 | UI service/OfferService.decide; CM OfferDecisionService | UI-IT presentListShowAndAccept, rejectAndManagerAnswers, slowManagerTimesOut; smoke (cm-writer accepts, cm-reader 403) |
| SIMPL-34633 Aggregated usage contract data | 0 | CM api/ReportingController, UsageContractRepository.countByEstablishment | LifecycleIT.statistics, GateIT (key scope 403), StoreDownIT |
| SIMPL-35660 Contract Manager signs on consumer side | 3 | CM OfferDecisionService, CredentialSteps | EstablishmentIT.fullEstablishmentOnBothSides, signingFailuresKeepTheOfferOpen, JobsIT.slowNeighbourTimesOut |
| SIMPL-35692 UI backend terminates unsigned offers after X days | 4 | UI service/OfferTimeoutJob, store/OfferRepository.timeoutCandidates, domain/ContractOffer.timedOut | UI-IT offerTimeoutEndsEveryDueOffer (130 offers, 404/409 settle, 500 keeps), ContractOfferTest |
| SIMPL-35994 Establishment with a Provider (federation extension) | 0 | Same establishment flow; TRUSTED_ISSUERS includes the federated issuer | EstablishmentIT (trusted and untrusted issuers) |

## Decisions (selection with direct code anchors)

| Decision | Code | Tests |
|---|---|---|
| D5, D6, D7, D40 statuses and transitions | CM domain/UsageContract, LifecycleRules, EstablishmentService.changeStatus | UsageContractTest, LifecycleRulesTest, EstablishmentIT |
| D11, D12, D38, D56 existence check, create, offer URL | AgreementController, CredentialController, UI OfferService | EstablishmentIT, UI-IT |
| D13, D41 notifications, retries, establishment timeout | service/Notifications, TaskWorker, EstablishmentTimeoutJob | JobsIT (230 stale records, retries, deadline) |
| D15 offer timeout | UI OfferTimeoutJob | UI-IT offerTimeoutEndsEveryDueOffer |
| D16, D17, D47, D66 verification and checks | VerificationController, ValidationService, CredentialChecks, ProviderSigningService | CredentialChecksTest, EstablishmentIT |
| D19 wallet texts | CredentialSteps | EstablishmentIT.signingFailuresKeepTheOfferOpen |
| D20, D51 email on Kafka | EmailNotifier, asyncapi.yaml | EstablishmentIT (Kafka consumer) |
| D21, D46 list, details, agreement search | UsageContractController, Views, AgreementController | LifecycleIT, EstablishmentIT |
| D22, D43, D44, D65 lifecycle messages | LifecycleService, LifecycleMessageRepository, config/CounterpartyKey | LifecycleIT |
| D23 consent | ConsentReader | LifecycleIT |
| D24 statistics | ReportingController | LifecycleIT, GateIT |
| D25 upload | DocumentService | DocumentIT |
| D26, D50, D52, D60, D63 credentials and error order | common/GateFilter, Route, ApiKeys, Caller | GateIT, UI-IT.inputChecks |
| D27 problems, 500 for store and dependencies | common/ProblemWriter, GlobalExceptionHandler, ProblemErrorController | StoreFailureIT, StoreDownIT, UI-IT.storeFailure |
| D29, D61 406 and 415 | GateFilter | GateIT |
| D30, D31 content rules and limits | common/ContentRules, JsonBody, LimitedInputStream | GateIT, LifecycleIT.messageValidation, EstablishmentIT.createRulesAndConflicts |
| D32, D59, D64 timeouts and breakers | common/Neighbour, CircuitBreakers, CommonConfiguration | JobsIT.slowNeighbourTimesOut, breakerOpensAfterRepeatedFailures, UI-IT.slowManagerTimesOut |
| D37 no PUT update | ManagerConfiguration routes | GateIT (405) |
| D42 decision marker | OfferDecisionService | EstablishmentIT |
| D49 version 2.0.0 | openapi.yaml files | GateIT, UI-IT.publicEndpoints |
| D54, D55 JSON answers, UTC dates | api/Views, common/Times | EstablishmentIT (file as JSON or text) |
| D67 id patterns | common/Patterns | GateIT (long id 400) |
| E7 correlation id | common/CorrelationIdFilter | GateIT.credentials |
| Q1 to Q7 | see QUALITY.md | |
