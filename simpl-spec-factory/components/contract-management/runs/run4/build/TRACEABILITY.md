# Traceability

Paths are relative to `backend/`. CM = `contract-manager/src/main/java/eu/simpl/contract/manager`, UI = `contract-ui/src/main/java/eu/simpl/contract/ui`, tests under the matching `src/test/java`. IT = integration test.

## Stories

| Story | Operation(s) | Code | Tests |
|---|---|---|---|
| SIMPL-19824 existing usage contract check | POST /agreements/{id}/search | CM service/EstablishmentService.search | EstablishmentFlowIT existenceCheck* |
| SIMPL-19829 Provider creates the offer | POST /credentials/agreements/{a}/definitions/{d}/create | EstablishmentService.create | EstablishmentFlowIT create* |
| SIMPL-21924 Consumer requests an offer via UI | POST /contractOffers/{id} (CM, then UI copy) | EstablishmentService.receiveOffer, UI OfferService.create | EstablishmentFlowIT offerReceipt*, ContractUiIT createListAndRead |
| SIMPL-32505 Consumer accepts via UI | UI PATCH /contractOffers/{id}/{ACCEPTED,REJECTED}; CM PATCH /contractOffers/{id}/{accept,reject} | UI OfferService.decide, CM OfferDecisionService | ContractUiIT decisions*, EstablishmentFlowIT accept*, reject* |
| SIMPL-21928, SIMPL-35660 Consumer signs | CM PATCH .../accept | OfferDecisionService.accept, client/SigningClient | EstablishmentFlowIT acceptSignsStoresAndCallsTheConnector |
| SIMPL-19927 Consumer stores in wallet | PATCH accept, PUT /verifications | SigningClient.store, ValidationService.storeConsumerCopy | EstablishmentFlowIT acceptFailure*, ValidationIT consumerWalletFailureIsFailed |
| SIMPL-19933 Provider validates the signed offer | PUT /verifications/{id} | ValidationService, domain/CredentialChecks | ValidationIT, CredentialChecksTest |
| SIMPL-19934 Provider signs | automatic after SUCCESS; POST .../issue | ProviderSigningService | ValidationIT providerValidatesSignsAndIsConfirmed, providerIssueEndpointSignsAfterSuccess |
| SIMPL-19938 Provider stores in wallet | as above | ProviderSigningService.sign | ValidationIT provider* |
| SIMPL-21948 Consumer validates the signed usage contract | PUT /verifications/{id} | ValidationService | ValidationIT consumerValidatesStoresAndFinalises |
| SIMPL-21966 notify Consumer of a bad signed offer | Kafka `notifications` | client/EmailNotifier | ValidationIT providerRejectsAWrongHashAndEmailsTheConsumer; live check (BUILD-LOG step 8) |
| SIMPL-30959 overview | GET /usageContracts | QueryService.list, persistence/UsageContractFilter | LifecycleAndQueryIT listFiltersAndPages |
| SIMPL-30960 details | GET /usageContracts/{id} | QueryService.details, service/Views | LifecycleAndQueryIT details* |
| SIMPL-31047 consent assertion | details `consentAssertion`, `UPDATE_CONSENT` | QueryService.consent, PartyClient.consentAssertion | LifecycleAndQueryIT detailsCarryTheConsentAssertionAndDegrade |
| SIMPL-31053, SIMPL-31076 revocation | POST .../actions, POST .../lifecycleMessages | LifecycleService, domain/LifecycleRules | LifecycleAndQueryIT consumerRevocationRoundTrip, counterpartyMessages*, LifecycleRulesTest |
| SIMPL-31115 suspend, SIMPL-31117 reactivate, SIMPL-31118 terminate | POST .../actions | LifecycleService | LifecycleAndQueryIT providerSuspendsReactivatesAndTerminates |
| SIMPL-31116 request reactivation | POST .../actions | LifecycleRules | LifecycleRulesTest |
| SIMPL-34633 statistics | GET /reporting/contractStatistics | QueryService.statistics | EstablishmentFlowIT statisticsCountEveryEstablishmentStatus |
| SIMPL-28846 Contract Clause documents | POST /contractClauseDocuments | ClauseDocumentService, MinioDocumentStore | LifecycleAndQueryIT clauseDocuments*, MinioDocumentStoreIT |
| SIMPL-35692 offer timeout | scheduler | UI service/OfferTimeoutJob | ContractUiIT timeoutJobTerminatesEveryExpiredOfferAndSkipsFailures |
| SIMPL-35994 federated establishment | trusted issuers list includes the federated issuer | CredentialChecks, `TRUSTED_ISSUERS` | ValidationIT rejectionsFollowTheCheckOrder |

## Decisions

| Decision | Where | Tests |
|---|---|---|
| D2, D5, D6 states and transitions | domain/UsageContract, EstablishmentService.changeStatus | UsageContractTest, EstablishmentFlowIT statusTerminates* |
| D7 lifecycle table | domain/LifecycleRules | LifecycleRulesTest (all rows) |
| D8, D9 names and offer fields | web/Inputs, service/Views | EstablishmentFlowIT |
| D10, D19 wallet storage and messages | SigningClient.store | EstablishmentFlowIT acceptFailureRecordsNothingAndNamesTheWalletProblem |
| D11 to D14, D38, D42 establishment and decisions | EstablishmentService, OfferDecisionService | EstablishmentFlowIT |
| D15 offer timeout | UI OfferTimeoutJob | ContractUiIT timeoutJob* |
| D16 to D18, D39, D40 validation, signing, confirmation | ValidationService, ProviderSigningService | ValidationIT |
| D20, D51 email message | EmailNotifier, `asyncapi.yaml` | ValidationIT, live Kafka check |
| D21 to D24 reads, lifecycle, consent, statistics | QueryService, LifecycleService | LifecycleAndQueryIT |
| D25 uploads | ClauseDocumentService | LifecycleAndQueryIT, MinioDocumentStoreIT |
| D26, D50 authentication, roles, API keys | common SecuritySupport, ApiKeyFilter, Caller | SecurityAndErrorsIT callersAreSeparated, ContractUiIT |
| D27, D28, D29 errors, order, media types | common ProblemWriter, GlobalExceptionHandler, MediaTypeInterceptor | SecurityAndErrorsIT errorOrderAndProblemShape, tools/fuzz.py |
| D30, D31 content rules, limits | common TextRules, JsonInput, Paging | CommonRulesTest, EstablishmentFlowIT createRefuses* |
| D32 timeouts and circuit breaker | common NeighbourFactory, Neighbour | ContractUiIT managerAnswersAreMapped |
| D33 commit points | OfferDecisionService, ClauseDocumentService | EstablishmentFlowIT acceptFailure*, LifecycleAndQueryIT clauseDocuments* |
| D36, D49, D57 published contracts | `api/openapi.yaml` of both services, docs/api-notes.md | SecurityAndErrorsIT healthAndContractsArePublic |
| D37 PUT .../update retired | no handler, 405 | SecurityAndErrorsIT |
| D41 establishment timeout | EstablishmentTimeoutJob | TimeoutJobIT |
| D43, D44 lifecycle convergence and senders | LifecycleService | LifecycleAndQueryIT counterpartyMessagesAreCheckedAndIdempotent |
| D46 billing search | ConnectorController /agreements/search | EstablishmentFlowIT billingSearch* |
| D47 parallel negotiations | ValidationService.evaluate | ValidationIT anExistingUsageContractRejectsTheSecond |
| D52 health, no CORS | common PublicController | SecurityAndErrorsIT, ContractUiIT publicEndpointsAndErrors |
| D53 body of .../issue | ConnectorController.issue | ValidationIT providerIssueEndpointSignsAfterSuccess |
| D54, D55, D56 wire details | Views, OfferService | EstablishmentFlowIT agreementReadsAndFile, ContractUiIT |
| E1 to E9 environment | docker-compose.yml, .env, stubs/, keycloak/ | smoke.sh |
| Q1 to Q7 | QUALITY.md | QUALITY.md |
