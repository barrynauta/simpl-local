# Traceability

Story acceptance criteria to code and tests. Paths: `CM` = `contract-manager/src/main/java/eu/simpl/contract/manager`, `UI` = `contract-ui/src/main/java/eu/simpl/contract/ui`, `C` = `common/src/main/java/eu/simpl/contract/common`. Tests: `EFT` = `it/EstablishmentFlowTest`, `VLT` = `it/ValidationLifecycleTest`, `QDT` = `it/QueryDocumentTest`, `JST` = `it/JobsAndStoreTest`, `DT` = `domain/DomainTest`, `UIT` = `ContractUiIntegrationTest`, `GFT` = common `GateFilterTest`, `SM` = `smoke.sh`.

Auth, 405, 406, 415, 413 and unknown-parameter ACs present in many stories are handled once by `C/security/GateFilter` (D28, D29, D50, D63) and tested in `GFT`, `QDT.publicEndpointsAndMetrics`, `UIT.createValidation`. Technical-error ACs are handled by `C/web/GlobalExceptionHandler` (D27) and tested in `JST.storeFailureInTheMiddleOfARunAnswers500AndRecovers`, `EFT.offerReceiptFailuresStoreNothing`, `UIT.publicEndpointsAndStoreFailure`.

| Story | AC | Decisions | Code | Tests |
|---|---|---|---|---|
| SIMPL-19824 existence check | AC1 no contract, AC2 active contract | D11 | `CM/web/ConnectorController.existenceCheck`, `CM/service/EstablishmentService.existenceCheck` | `EFT.existenceCheckRegistersInitiatedAndNotifiesTheConnector`, `EFT.existenceCheckFindsAnActiveUsageContractAndTerminates`, SM |
| | AC3 invalid params, AC4 unauthorised, AC5 method, AC6 error | D27 to D29, D36 | GateFilter, `C/json/JsonBody` | `EFT.existenceCheckValidation`, `GFT` |
| SIMPL-19829 create offer | AC1 to AC6 | D12, D30, D38 | `ConnectorController.create`, `EstablishmentService.create`, `C/text/HtmlPolicy` | `EFT.createSendsTheOfferAndRefusesDuplicates`, `EFT.createMovesAnInitiatedRecordAndValidatesItsBody` |
| SIMPL-21924 Provider requests via UI | AC1 to AC4 (backend part: existence check, active contract refusal) | D11 | as SIMPL-19824 | as SIMPL-19824 |
| SIMPL-35660 sign after UI approval | AC1, AC2 accept (positive, negative), AC3 reject | D8, D18, D42 | `CM/web/OfferDecisionController`, `EstablishmentService.decide` | `EFT.acceptSignsStoresAndCallsTheConnector`, `EFT.acceptFailureRecordsNothingAndAllowsARetry`, `EFT.rejectTerminatesAndRunningDecisionGives409` |
| SIMPL-21928 Consumer signs | AC1 to AC4 | D18 | `EstablishmentService.decide`, `CM/neighbour/Neighbours.issue/sign/store` | `EFT.acceptSignsStoresAndCallsTheConnector`, `EFT.acceptFailureRecordsNothingAndAllowsARetry` |
| SIMPL-19927 Consumer wallet | AC1 stored, AC2 unavailable, AC3 full, AC4 corrupted | D18, D19 | `Neighbours.store` | `EFT.acceptFailureRecordsNothingAndAllowsARetry` (503, 507, 500, 400, timeout) |
| SIMPL-32505 accept via UI | AC1, AC2 accept; AC3 not CREATED; AC4 technical error | D3, D8, D54 | `UI/OfferService.decide`, `UI/ContractManagerClient` | `UIT.decisionsGoThroughTheContractManager` |
| SIMPL-19933 Provider validates | AC1 async success, AC2 signature, AC3 integrity, AC4 validity, AC5 trust, AC6 schema, AC7 duplicate, AC8 technical, AC9 missing data, AC10 async model | D16, D17, D41, D47 | `CM/domain/CredentialChecks`, `CM/service/ValidationService`, `EstablishmentService.submitForValidation` | `DT.successAndCheckOrder`, `VLT.rejectionReasonsFollowTheCheckOrder`, `VLT.integrityMismatchRejectsTerminatesAndSendsTheEmail`, `VLT.technicalFailureKeepsTheRecordOpenForAResubmission`, `VLT.existingUsageContractIsRejectedOnTheProviderSide`, `EFT.verificationRules` (AC7 409) |
| SIMPL-19934 Provider signs | AC1 signature, AC2 error | D18, D40, D41 | `CM/service/SigningService`, `ConnectorController.issue` | `EFT.fullEstablishmentOnBothSides`, `EFT.manualIssueSignsWhenAutomaticSigningFailed` |
| SIMPL-19938 Provider wallet | AC1 to AC4 wallet answers, AC5 validation failure | D19 | `SigningService`, `Neighbours.store` | `EFT.fullEstablishmentOnBothSides`, `EFT.acceptFailureRecordsNothingAndAllowsARetry` (same wallet mapping) |
| SIMPL-21948 Consumer validates | AC1 to AC10 (Consumer-side names) | D16, D17 | `CredentialChecks` (Consumer branch), `ValidationService` | `DT.consumerSideChecks`, `VLT.consumerSideRejectionDoesNotEmail`, `EFT.fullEstablishmentOnBothSides` |
| SIMPL-35994 federated trust | AC1, AC2 trusted issuers; AC3 to AC12 as SIMPL-21948; AC13 trust removed | D17 (TRUSTED_ISSUERS list, credential status) | `CredentialChecks.trust` | `DT.successAndCheckOrder` (untrusted issuer, revoked status), `VLT.rejectionReasonsFollowTheCheckOrder` |
| SIMPL-21966 e-mail on failed validation | AC1 request sent, AC2 recipient resolved, AC3 not resolvable, AC4 accepted, AC5 rejected, AC6 delivery by NS | D20, D51 | `CM/jobs/EmailPublisher`, `CM/service/Outbox.email` | `VLT.integrityMismatchRejectsTerminatesAndSendsTheEmail` (Kafka record, CloudEvents headers) |
| SIMPL-35692 offer timeout | AC1 terminates old, AC2 keeps recent, AC3 keeps decided, AC4 visible | D15 | `UI/OfferTimeoutJob`, `UI/OfferStore.timedOut` | `UIT.offerTimeoutGivesEveryOfferATurn` |
| (D41) establishment timeout | | D41 | `CM/jobs/EstablishmentTimeoutJob` | `JST.establishmentTimeoutPagesThroughMoreThanOnePage` |
| SIMPL-30959 overview | AC1 list, AC2 empty, AC3 not authorised | D21, D45 | `CM/web/UsageContractController.list`, `CM/service/QueryService.list` | `QDT.listFiltersPagesAndHidesActionsFromReaders` |
| SIMPL-30960 details | AC1 | D21, D23 | `QueryService.details` | `QDT.detailsCarryTheLiveConsentAndDegradeWithoutIt`, `EFT.offerReceiptCallsTheUiBackendFirst` |
| SIMPL-31047 consent assertion | AC1 to AC4 | D23 | `QueryService.consent`, `CM/domain/AvailableActions` (UPDATE_CONSENT) | `QDT.detailsCarryTheLiveConsentAndDegradeWithoutIt`, `DT.availableActions` |
| SIMPL-31053 request revocation | AC1 to AC7 | D7, D22, D43, D44 | `CM/service/LifecycleService.act/receive`, `CM/domain/LifecycleRules` | `DT.actingTransitions`, `DT.receivingTransitions`, `DT.actingRefusals` |
| SIMPL-31076 respond to revocation | AC1 to AC9 | D7, D22 | as above | `DT.actingTransitions` (ACCEPT_REVOCATION, REJECT_REVOCATION), `DT.receivingTransitions` |
| SIMPL-31115 suspend | AC1 to AC7 | D7, D22 | `LifecycleService.act` | `VLT.lifecycleActionsOnBothSidesAndTheirMessages`, `VLT.inboundLifecycleMessages` |
| SIMPL-31116 request reactivation | AC1 to AC7 | D7 | `LifecycleService` | `VLT.inboundLifecycleMessages`, `DT.actingTransitions` |
| SIMPL-31117 reactivate | AC1 to AC6 | D7 | `LifecycleService` | `VLT.lifecycleActionsOnBothSidesAndTheirMessages`, `VLT.inboundLifecycleMessages` |
| SIMPL-31118 terminate | AC1 to AC7 (AC6 technical failure: counter-party unreachable keeps the state) | D7, D22 | `LifecycleService.act` | `VLT.lifecycleActionsOnBothSidesAndTheirMessages` |
| SIMPL-28846 clause documents | AC1 validated, AC2 stored and metadata, AC3 invalid, AC4 metadata failure, AC5 storage failure, AC6 no overwrite | D25 | `CM/service/DocumentService`, `CM/service/ObjectStorage`, `CM/store/DocumentStore` | `QDT.uploadsDocuments`, `ops/restore-check.sh` |
| SIMPL-34633 statistics | AC1 data, AC2 unauthenticated, AC3 unauthorised, AC4 error | D50 | `CM/web/ReportingController`, `QueryService.statistics` | `QDT.statistics` |

Cross-cutting decisions: outbox and retries (D32, D41) `CM/jobs/TaskWorker`, test `JST.everyTaskGetsATurnWhenMoreThanOneBatchKeepsFailing`; health (D52) `C/web/HealthController`; correlation and trace (Q7) `C/web/Correlation`, `common/WebTest`; problem details (D27) `C/web/ProblemWriter`.
