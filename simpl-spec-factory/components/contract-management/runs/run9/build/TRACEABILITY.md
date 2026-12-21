# Traceability: stories, decisions, code and tests

Each story has a table that maps every acceptance criterion (AC) to its code, its tests and a status. All paths are relative to `work/`. Classes are named without their package: `common/src/main/java/eu/simpl/contract/common/**`, `contract-manager/src/main/java/eu/simpl/contract/manager/**` and `contract-ui/src/main/java/eu/simpl/contract/ui/**`.
Test names are `Class.method`: ManagerFlowTest and DomainTest (contract-manager), ContractUiTest and ContractOfferTest (contract-ui), CommonWebTest, TextTest, SecurityTest and NeighbourClientTest (common). "smoke N" means step N of `smoke.sh`, run against the live stack. CM means Contract Manager, UIB means Contract UI backend.

Status values: Implemented, Partly, Not implemented, Superseded by Dxx, Docs (process or documentation, no code), Replaced (the decision is not an input).

## Stories and acceptance criteria

### SIMPL-19824: [API] API to verify existing usage contract

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 No existing contract: 200 ACK, async answer to the dedicated endpoint | AgreementController (POST /agreements/{id}/search), EstablishmentService, Outbox and TaskWorker (EXISTENCE_CHECK_COMPLETED, D13) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (activeContractFound false); smoke 1 | Implemented (the connector notification is not asserted in a test) |
| AC2 Active contract exists: 200 ACK, establishment stops | EstablishmentService (INITIATED to TERMINATED, D6, D11), UsageContractStore | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (activeContractFound true) | Implemented |
| AC3 Invalid parameters: 400 with details, logged | Requests, JsonFields, Patterns, ProblemResponder | ManagerFlowTest.createRefusesInvalidInputAndDuplicates (search without assetId); CommonWebTest.malformedJsonAndParametersAre400 | Implemented |
| AC4 Unauthorized: 401 | GateFilter, ApiKeyRegistry | CommonWebTest.missingOrWrongCredentialsAre401BeforeAnythingElse | Implemented |
| AC5 Invalid HTTP method: 405 | GateFilter, RouteTable (Allow header, D60, D63) | CommonWebTest.unknownPathIs404AndUndeclaredMethodIs405WithAllow | Implemented |
| AC6 Contract Manager API error: 500 | GlobalExceptionHandler, ProblemResponder (D27) | CommonWebTest.failuresBecomeProblemsWithoutInternalDetail | Implemented |

### SIMPL-19829: Provider creates the usage contract offer using Contract Manager API

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Successful creation: 201 | CredentialController (POST .../create), EstablishmentService, BodyRules (D12, D38); OFFER_CREATED via Outbox | ManagerFlowTest.createRefusesInvalidInputAndDuplicates (201, then 409); smoke 1 | Implemented |
| AC2 Validation error: 400 | BodyRules, JsonFields, HtmlAllowList, Sha256 (hash check, D38) | ManagerFlowTest.createRefusesInvalidInputAndDuplicates (unknown field, wrong hash, script, bad path id, empty body) | Implemented |
| AC3 Unauthorized: 401 | GateFilter, ApiKeyRegistry | CommonWebTest.missingOrWrongCredentialsAre401BeforeAnythingElse | Implemented |
| AC4 Method Not Allowed: 405 | GateFilter, RouteTable | CommonWebTest.unknownPathIs404AndUndeclaredMethodIs405WithAllow | Implemented |
| AC5 Unsupported Media Type: 415 | GateFilter (D29, D61) | CommonWebTest.acceptContentTypeAndSizeChecks | Implemented |
| AC6 System error: 500 | GlobalExceptionHandler, ProblemResponder (D27) | CommonWebTest.failuresBecomeProblemsWithoutInternalDetail | Implemented |

### SIMPL-19927: Consumer stores signed usage contract securely in digital wallet

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Fully-signed usage contract stored in the Consumer wallet | VerificationService and CredentialFlows (store after Consumer-side SUCCESS, D10 c, D19) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (Consumer side reaches FINALIZED); smoke 6 | Implemented |
| AC2 Wallet unavailable: "Secure storage location unavailable" | Details, StepFailure (D19, D64); result FAILED with TECHNICAL_VALIDATION_ERROR | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 covers wallet modes on accept only | Partly (Consumer-side post-validation wallet failure not tested) |
| AC3 Wallet full: "Secure storage location is full" | Details (507 mapping, D19) | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 (wallet FULL on accept) | Partly (same as AC2) |
| AC4 Wallet corrupted: "Secure storage location is corrupted" | Details (other errors, D19) | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 (wallet CORRUPTED on accept) | Partly (same as AC2) |

### SIMPL-19933: Provider Contract Manager validates the usage contract offer signed by the Consumer

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Successful async validation, result persisted and logged | VerificationService, CredentialChecks, UsageContractStore (D16, D17) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract; smoke 5 | Implemented |
| AC2 Invalid Consumer signature | VerificationService (Signer Service answer), RejectionReason.INVALID_CONSUMER_SIGNATURE | ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected | Implemented |
| AC3 Payload integrity mismatch | CredentialChecks (D17 check 3, offerHash), RejectionReason.PAYLOAD_INTEGRITY_MISMATCH | ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected; DomainTest.providerSideChecksInOrder | Implemented |
| AC4 Offer expired or not yet valid | CredentialChecks (60 s skew), RejectionReason.CONTRACT_VALIDITY_ISSUE | DomainTest.validityHasSixtySecondsOfSkew, DomainTest.providerSideChecksInOrder | Implemented |
| AC5 Consumer credential revoked or untrusted | VerificationService (TRUSTED_ISSUERS, VC Issuer status), RejectionReason.trustIssue | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed, ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected | Implemented |
| AC6 Schema or content failure | CredentialChecks, RejectionReason.SCHEMA_OR_CONTENT_VALIDATION_FAILURE | DomainTest.providerSideChecksInOrder | Implemented |
| AC7 Duplicate or replayed submission detected | VerificationService (409 DUPLICATE_OR_REPLAYED_SUBMISSION, D16) | No test found that sends a second PUT /verifications expecting 409 | Partly (code only) |
| AC8 Technical error: FAILED or pending | VerificationService, NeighbourClient (FAILED with TECHNICAL_VALIDATION_ERROR, D16, D41 VALIDATION_FAILED) | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 | Implemented |
| AC9 Missing contract offer data | CredentialChecks, RejectionReason.MISSING_CONTRACT_DATA | DomainTest.providerSideChecksInOrder | Implemented |
| AC10 Asynchronous validation model | CredentialController (200 with PENDING), TaskWorker, TaskType | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (200 then polling) | Implemented |

### SIMPL-19934: Provider signs the received contract previously signed by the Consumer

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 VC Issuer and Signer Service produce the contract signed by both | ProviderSigningService, CredentialFlows, Subjects (D18 as changed by D40 and D66) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (providerSignatureDate), ManagerFlowTest.providerIssuesManually | Implemented |
| AC2 System error is logged with technical details | ProviderSigningService, TaskWorker (3 retries, D41, D64); D66 guard gives FAILED TECHNICAL_VALIDATION_ERROR | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 (signer FAIL_500, vc-issuer UNAVAILABLE) | Implemented |

### SIMPL-19938: Provider stores signed usage contract securely in digital wallet

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Contract stored in the Provider wallet | ProviderSigningService, CredentialFlows (D10 b, D19); GET /agreements/{id}/file in AgreementController | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (wallet stub called, /file 200) | Implemented |
| AC2 Wallet unavailable: error | Details, StepFailure (D19); retried by TaskWorker (D41) | No Provider-side wallet failure test | Partly (code only) |
| AC3 Wallet full: error | Details (507 mapping) | No Provider-side wallet failure test | Partly (code only) |
| AC4 Wallet corrupted: error | Details (other errors) | No Provider-side wallet failure test | Partly (code only) |

### SIMPL-21924: [UI] Consumer requests a contract offer for using a resource via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Button to request an offer in the catalogue | none (Catalogue UI) | none | Not implemented (no front end, D1; belongs to the Catalogue UI) |
| AC2 Positive result of the request | OfferController POST /contractOffers/{id} (Consumer record, lifecycle PENDING, D1, D12) | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 (offer receipt); smoke 2 | Implemented (read per D1) |
| AC3 Error for access policies | none (Catalogue UI and connector) | none | Not implemented (out of scope per D1) |
| AC4 Error: already an active usage contract | none in the UI; the existence check is AC2 of SIMPL-19824 | none | Not implemented (out of scope per D1) |

### SIMPL-21928: Consumer signs the usage contract offer received from a Provider

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Successful Consumer signing | DecisionService, CredentialFlows (issue, sign, wallet, /signed/true, D14, D33) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract; smoke 4 | Implemented |
| AC2 Signing uses the agreed backend services | CredentialFlows via Neighbours (VC Issuer, Signer Service, wallet stubs E6) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (connector /signed/true asserted) | Implemented |
| AC3 Unauthorized signing is rejected | GateFilter, ManagerRoutes (UI backend key only, D50); UiRoutes (CONTRACT_WRITE) | ContractUiTest.createListGetAndDecide (403 reader, 401 no token); smoke 3 | Implemented |
| AC4 Signing failure: not registered as successful | DecisionService (commit after /signed, D33), Details | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 (500 on vc-issuer, wallet failures) | Implemented |

### SIMPL-21948: Consumer validates the usage contract signed by the Provider

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Successful async validation | VerificationService (Consumer side), CredentialChecks (D16, D17, D40) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (FINALIZED); smoke 6 | Implemented |
| AC2 Invalid Provider signature | VerificationService, RejectionReason.INVALID_PROVIDER_SIGNATURE | DomainTest.consumerSideNeedsOwnOfferAndAgreement (checks); no Consumer-side API test | Partly (no flow test on the Consumer side) |
| AC3 Payload integrity mismatch | CredentialChecks (own offerHash, D48) | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC4 Expired or not yet valid | CredentialChecks | DomainTest.validityHasSixtySecondsOfSkew | Implemented |
| AC5 Provider credential revoked or untrusted | VerificationService, RejectionReason.PROVIDER_CREDENTIAL_TRUST_ISSUE | No Consumer-side test | Partly (code only) |
| AC6 Schema or content failure | CredentialChecks | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC7 Duplicate or replayed submission | VerificationService (409) | No test found | Partly (code only) |
| AC8 Technical error during validation | VerificationService, Details (wallet failure gives FAILED, D19) | No Consumer-side test | Partly (code only) |
| AC9 Missing contract data | CredentialChecks.MISSING_CONTRACT_DATA | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC10 Asynchronous validation model | CredentialController, TaskWorker | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |

### SIMPL-21966: Provider notifies Consumer about incorrectly signed usage contract offer

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Notification created after failed validation (REJECTED only, D20) | VerificationService, EmailNotifier (Kafka, CloudEvents binary headers) | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed (ce_id header) | Implemented |
| AC2 Recipient resolved from participant context | EmailNotifier (participant directory lookup, D20) | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed (stubbed participant email) | Implemented |
| AC3 Recipient cannot be resolved: ERROR log with correlationId | EmailNotifier | No test | Partly (code only) |
| AC4 Handoff recorded with correlationId | EmailNotifier (broker acknowledgement, INFO log) | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed (message on topic); log not asserted | Implemented |
| AC5 Notification Service fails: logged | EmailNotifier (producer retry up to 30 s, then ERROR) | No test | Partly (code only) |
| AC6 Delivery is done by the Notification Service | Design: CM only publishes to Kafka (asyncapi.yaml, D51) | Review only (D1, D20) | Docs |

### SIMPL-28846: Store uploaded Contract Clause documents and generate hash metadata

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Document validated (format, MIME type, size) | DocumentController, DocumentTypes (content sniffing), GateFilter (10 MiB, D25, D31) | ManagerFlowTest.documentsAreTypeCheckedAndStored; CommonWebTest.multipartChecks | Implemented |
| AC2 Stored with SHA-256 metadata returned | DocumentService, DocumentStore, MinioObjectStorage, Sha256 | ManagerFlowTest.documentsAreTypeCheckedAndStored (201, hashAlgorithm SHA-256) | Implemented |
| AC3 Invalid document rejected with clear error | DocumentTypes, DocumentController (415, 400, 413) | ManagerFlowTest.documentsAreTypeCheckedAndStored (mismatch 415, empty 400, no file part 400) | Implemented |
| AC4 Metadata generation failure: clear error | DocumentService (500, nothing kept, D33) | No dedicated metadata failure test | Partly (code only) |
| AC5 Storage failure: clear error | DocumentService, ObjectStorage | ManagerFlowTest.documentsAreTypeCheckedAndStored (storage down 500) | Implemented |
| AC6 Re-upload does not overwrite | DocumentService (new UUID per upload, D25) | Not asserted (no identical re-upload compared) | Partly (code only) |

### SIMPL-30959: A Consumer consults an overview of their usage contracts via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Overview with the listed fields, including contracts being established | UsageContractController GET /usageContracts, Views, UsageContractFilter, Paging (D21); UIB GET /contractOffers | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (list and filters); ContractUiTest.createListGetAndDecide; smoke 2 | Implemented (API only, no front end, D1) |
| AC2 No usage contract: empty table structure | Page (empty items, totalItems 0) | Not asserted | Partly (code only; the table itself is front end, D1) |
| AC3 Not authorised: cannot open | GateFilter, UiRoutes, ManagerRoutes (401, 403, D26) | ContractUiTest.createListGetAndDecide (no role 403); CommonWebTest.scopeAndRolesGive403; smoke 8 | Implemented |

### SIMPL-30960: A Consumer consults the details of a usage contract via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Details of the usage contract or offer | UsageContractController GET /usageContracts/{id}, Views, AvailableActions (D21); UIB GET /contractOffers/{id} | ManagerFlowTest.lifecycleActionsAndMessages (lastRequest), ManagerFlowTest.consentAssertionIsShown; ContractUiTest.createListGetAndDecide | Implemented (API only, D1) |

### SIMPL-31047: A Provider updates the contract consent assertion status via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Consent status shown in the details | ConsentLookup, UsageContractController (D23) | ManagerFlowTest.consentAssertionIsShown | Implemented |
| AC2 Redirect to the consent manager | Views (manageUrl), AvailableActions (UPDATE_CONSENT) | ManagerFlowTest.consentAssertionIsShown (assertion present); the redirect itself has no test | Partly (redirect is front end, D1) |
| AC3 Changed status shown | ConsentLookup (read live on every GET, D23) | ManagerFlowTest.consentAssertionIsShown | Implemented |
| AC4 No action when consent is not defined | AvailableActions (no UPDATE_CONSENT without an assertion) | DomainTest.availableActions | Implemented |

### SIMPL-31053: A Provider or Consumer requests the revocation of a usage contract via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to request revocation: action available | AvailableActions, LifecycleRules (D7, D21) | DomainTest.availableActions, DomainTest.whoMayTakeWhichAction | Implemented (API only, D1) |
| AC2 Non-active contract: action not offered | AvailableActions, LifecycleService (409, D7) | DomainTest.availableActions, DomainTest.actingSideTransitions | Implemented |
| AC3 Requests revocation with a reason | LifecycleService (counter-party first, then local commit, D22, D43) | DomainTest.actingSideTransitions; inbound REQUEST_REVOCATION in ManagerFlowTest.lifecycleActionsAndMessages | Implemented (outgoing REQUEST_REVOCATION not run through the API in a test) |
| AC4 Reason not provided | LifecycleRules, LifecycleService (400) | DomainTest.reasonRequired; ManagerFlowTest.lifecycleActionsAndMessages (missing or blank reason 400) | Implemented |
| AC5 Counter-party sees the request | UsageContractController POST .../lifecycleMessages, LifecycleService (REVOCATION_PENDING, D44) | ManagerFlowTest.lifecycleActionsAndMessages (REVOCATION_PENDING, lastRequest) | Implemented |
| AC6 Technical failure: error, state unchanged | LifecycleService, NeighbourClient (500, D27, D33) | ManagerFlowTest.lifecycleActionsAndMessages (counterparty FAIL_500 gives 500) | Implemented |
| AC7 No role: cannot manage | ManagerRoutes (CONTRACT_WRITE, D26) | CommonWebTest.scopeAndRolesGive403; smoke 8 | Implemented |

### SIMPL-31076: A Provider or Consumer responds to a revocation request via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to respond: accept and reject available | AvailableActions (D7, D21) | DomainTest.availableActions | Implemented (API only, D1) |
| AC2 Accepts the revocation | LifecycleService ACCEPT_REVOCATION (to REVOKED) | DomainTest.actingSideTransitions | Implemented (no API flow test) |
| AC3 Rejects the revocation with a reason | LifecycleService REJECT_REVOCATION | ManagerFlowTest.lifecycleActionsAndMessages | Implemented |
| AC4 Counter-party sees the acceptance | LifecycleService inbound message | DomainTest.receivingSideTransitions | Implemented (no API flow test) |
| AC5 Counter-party sees the rejection | LifecycleService inbound message | DomainTest.receivingSideTransitions | Implemented |
| AC6 Reject without a reason | LifecycleRules (reason required, D7) | DomainTest.reasonRequired | Implemented |
| AC7 Not in revocation state: cannot respond | LifecycleRules (409, D7) | DomainTest.whoMayTakeWhichAction | Implemented |
| AC8 Technical failure | LifecycleService (500, D27) | ManagerFlowTest.lifecycleActionsAndMessages (FAIL_500 on another action) | Implemented |
| AC9 No role | ManagerRoutes (403, D26) | CommonWebTest.scopeAndRolesGive403; smoke 8 | Implemented |

### SIMPL-31115: A Provider suspends a usage contract with a reason via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to suspend: action available | AvailableActions | DomainTest.availableActions | Implemented (API only, D1) |
| AC2 Suspends with a reason | LifecycleService SUSPEND | ManagerFlowTest.lifecycleActionsAndMessages (SUSPENDED, counter-party called) | Implemented |
| AC3 Consumer sees the suspension | LifecycleService inbound message | DomainTest.receivingSideTransitions | Implemented |
| AC4 No reason: refused | LifecycleRules | ManagerFlowTest.lifecycleActionsAndMessages (400) | Implemented |
| AC5 Not Active: refused | LifecycleRules (409) | DomainTest.whoMayTakeWhichAction | Implemented |
| AC6 Technical failure | LifecycleService (500) | ManagerFlowTest.lifecycleActionsAndMessages (FAIL_500 on TERMINATE) | Implemented |
| AC7 No role | ManagerRoutes (403) | CommonWebTest.scopeAndRolesGive403; smoke 8 | Implemented |

### SIMPL-31116: A Consumer requests the reactivation of a suspended usage contract via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to request reactivation: action available | AvailableActions | DomainTest.availableActions | Implemented (API only, D1) |
| AC2 Requests reactivation with a reason | LifecycleService REQUEST_REACTIVATION | DomainTest.actingSideTransitions | Implemented (outgoing call not run through the API in a test) |
| AC3 Provider sees the request | LifecycleService inbound (REACTIVATION_PENDING) | ManagerFlowTest.lifecycleActionsAndMessages | Implemented |
| AC4 No reason | LifecycleRules | DomainTest.reasonRequired | Implemented |
| AC5 Not suspended: refused | LifecycleRules (409) | ManagerFlowTest.lifecycleActionsAndMessages (REQUEST_REACTIVATION on ACTIVE gives 409) | Implemented |
| AC6 Technical failure | LifecycleService (500) | ManagerFlowTest.lifecycleActionsAndMessages (FAIL_500 on another action) | Implemented |
| AC7 No role | ManagerRoutes (403) | CommonWebTest.scopeAndRolesGive403 | Implemented |

### SIMPL-31117: A Provider reactivates a suspended usage contract via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to reactivate: action available | AvailableActions | DomainTest.availableActions | Implemented (API only, D1) |
| AC2 Reactivates | LifecycleService REACTIVATE | ManagerFlowTest.lifecycleActionsAndMessages (ACTIVE again) | Implemented |
| AC3 Consumer sees the reactivation | LifecycleService inbound | DomainTest.receivingSideTransitions | Implemented |
| AC4 Not Suspended: refused | LifecycleRules (409) | DomainTest.whoMayTakeWhichAction | Implemented |
| AC5 Technical failure | LifecycleService (500) | ManagerFlowTest.lifecycleActionsAndMessages (FAIL_500 on another action) | Implemented |
| AC6 No role | ManagerRoutes (403) | CommonWebTest.scopeAndRolesGive403 | Implemented |

### SIMPL-31118: A Provider terminates a usage contract with a reason via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Wants to terminate: action available | AvailableActions | DomainTest.availableActions | Implemented (API only, D1) |
| AC2 Terminates with a reason | LifecycleService TERMINATE | ManagerFlowTest.lifecycleActionsAndMessages (TERMINATED) | Implemented |
| AC3 Consumer sees the termination | LifecycleService inbound | DomainTest.receivingSideTransitions | Implemented |
| AC4 No reason | LifecycleRules | DomainTest.reasonRequired | Implemented |
| AC5 Pending, Revoked or Terminated: refused | LifecycleRules (409) | ManagerFlowTest.lifecycleActionsAndMessages (second TERMINATE 409) | Implemented |
| AC6 Technical failure | LifecycleService (500, state unchanged) | ManagerFlowTest.lifecycleActionsAndMessages (FAIL_500 then retry) | Implemented |
| AC7 No role | ManagerRoutes (403) | CommonWebTest.scopeAndRolesGive403; smoke 8 | Implemented |

### SIMPL-32505: A Consumer accepts a usage contract offer via UI

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Accept button in the details page | UIB GET /contractOffers/{id} (status CREATED means accept is possible) | ContractUiTest.createListGetAndDecide | Partly (the button is front end, D1) |
| AC2 Accepted: process status Accepted, status Pending | UIB ContractOfferController PATCH .../ACCEPTED, OfferService; CM DecisionService (processStatus ACCEPTED) | ContractUiTest.createListGetAndDecide; ManagerFlowTest.providerAndConsumerEstablishAUsageContract; smoke 4 | Implemented |
| AC3 Cannot accept when not open or already accepted | OfferService (409 when not CREATED), DecisionService (409) | ContractUiTest.createListGetAndDecide (409 after accept); ManagerFlowTest.providerAndConsumerEstablishAUsageContract (second accept 409) | Implemented |
| AC4 Technical error: error, unchanged, can retry | OfferService (copy changes only after CM 200), DecisionService (D33, D42) | ContractUiTest.contractManagerAnswersAreMapped; ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 | Implemented |

### SIMPL-34633: [API] A Participant generates aggregated usage contract data for auditing

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Aggregated data per status | ReportingController, UsageContractStore (five establishment statuses, D24) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (200, FINALIZED counted) | Implemented |
| AC2 Unauthenticated: 401 | GateFilter, ApiKeyRegistry | CommonWebTest.missingOrWrongCredentialsAre401BeforeAnythingElse | Implemented |
| AC3 Unauthorised (no scope): 403 | ManagerRoutes, ApiKeyRegistry (scope statistics, E3) | CommonWebTest.scopeAndRolesGive403 (generic); no statistics-specific 403 test | Implemented |
| AC4 Internal error: 500 | GlobalExceptionHandler (D24, D27) | CommonWebTest.failuresBecomeProblemsWithoutInternalDetail (generic) | Implemented |

### SIMPL-35660: Contract Manager signs contract on consumer side

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Signs after approval from the UI backend | OfferController PATCH .../accept, DecisionService, CredentialFlows (D8, D13, D14) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract (/signed/true); ContractUiTest.createListGetAndDecide; smoke 4 | Implemented |
| AC2 Unauthorized | ManagerRoutes (UI backend key only, D50); UiRoutes (CONTRACT_WRITE) | ContractUiTest.createListGetAndDecide (401, 403); smoke 3 | Implemented |
| AC3 Consumer rejects the offer | DecisionService reject, /signed/false (D13) | ManagerFlowTest.consumerRejectsAnOffer; ContractUiTest.createListGetAndDecide | Implemented |

### SIMPL-35692: Contract UI backend terminates unsigned contract offers after X days

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Terminates offers older than the timeout | OfferTimeoutJob (ShedLock), OfferService (CM reject first, D15) | ContractUiTest.offersTimeOut; ContractOfferTest.timedOutAtOrAfterTheTimeoutWhenStillCreated | Implemented |
| AC2 Does not terminate recent offers | ContractOffer (age check) | ContractOfferTest.timedOutAtOrAfterTheTimeoutWhenStillCreated | Implemented |
| AC3 Does not terminate finalised contracts | ContractOffer (only status CREATED) | ContractOfferTest.timedOutAtOrAfterTheTimeoutWhenStillCreated | Implemented |
| AC4 Terminated offer visible to the Consumer | UIB GET /contractOffers/{id} | ContractUiTest.offersTimeOut (status TERMINATED) | Implemented |

### SIMPL-35994: A Consumer establishes a usage contract with a Provider [Extension federation]

| AC | Code | Tests | Status |
|---|---|---|---|
| AC1 Dialog with a link to the Contract Manager UI | none | none | Not implemented (no front end, D1; Catalogue UI) |
| AC2 Policies not met: negotiation fails | none | none | Not implemented (connector and Catalogue UI, D1) |
| AC3 Successful async validation | As SIMPL-21948 AC1 (Provider issuer in TRUSTED_ISSUERS, E5) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| AC4 Invalid Provider signature | As SIMPL-21948 AC2 | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Partly (as SIMPL-21948 AC2) |
| AC5 Payload integrity mismatch | As SIMPL-21948 AC3 | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC6 Expired or not yet valid | As SIMPL-21948 AC4 | DomainTest.validityHasSixtySecondsOfSkew | Implemented |
| AC7 Provider credential revoked or untrusted | As SIMPL-21948 AC5 | No Consumer-side test | Partly (code only) |
| AC8 Schema or content failure | As SIMPL-21948 AC6 | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC9 Duplicate or replayed submission | As SIMPL-21948 AC7 | No test found | Partly (code only) |
| AC10 Technical error | As SIMPL-21948 AC8 | No Consumer-side test | Partly (code only) |
| AC11 Missing contract data | As SIMPL-21948 AC9 | DomainTest.consumerSideNeedsOwnOfferAndAgreement | Implemented |
| AC12 Asynchronous validation model | As SIMPL-21948 AC10 | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| AC13 Trust removal: gateway 502 | none (Tier 2 gateway) | none | Not implemented (gateway, out of scope per D1) |

## Decisions

| Id | Topic (short) | Code | Tests | Status |
|---|---|---|---|---|
| D1 | Scope: two backend services, no front end | docker-compose.yml (contract-manager, contract-ui) | smoke.sh | Implemented |
| D2 | Usage contract aggregate and identity | UsageContract, Side, Patterns | DomainTest.usageContractState | Implemented |
| D3 | Ownership between services | UsageContract (CM); ContractOffer, OfferService, V1__contract_offer.sql (UIB) | ContractUiTest.createListGetAndDecide | Implemented |
| D4 | Connector names at connector operations | Requests, AgreementController, CredentialController, openapi.yaml | ManagerFlowTest.createRefusesInvalidInputAndDuplicates | Implemented |
| D5 | Status model, four attributes | EstablishmentStatus, LifecycleStatus, OfferStatus, ProcessStatus, Views | DomainTest.enumsHelpers | Implemented |
| D6 | Establishment transitions | EstablishmentService, EstablishmentStatus | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, ManagerFlowTest.providerTerminatesBeforeFinalisation | Implemented |
| D7 | Lifecycle transitions (anything else 409) | LifecycleRules, LifecycleAction, LifecycleService | DomainTest.whoMayTakeWhichAction, DomainTest.actingSideTransitions, DomainTest.receivingSideTransitions, DomainTest.allowedListsAndOtherSide; ManagerFlowTest.lifecycleActionsAndMessages | Implemented |
| D8 | Offer decision names (accept, ACCEPTED) | OfferController, ContractOffer, OfferStatus | ContractOfferTest.decisionsMapToManagerOperations | Implemented |
| D9 | Usage contract offer wire fields | ContractOfferController, OfferService, ContractOffer, openapi.yaml | ContractUiTest.createListGetAndDecide, ContractUiTest.createValidation | Implemented |
| D10 | Signed artefacts and wallet storage points | CredentialFlows, DecisionService, ProviderSigningService, VerificationService | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| D11 | Existence check | AgreementController, EstablishmentService, Requests, UsageContractStore | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, ManagerFlowTest.createRefusesInvalidInputAndDuplicates; smoke 1 | Implemented |
| D12 | Create offer, receive on Consumer side | CredentialController, OfferController, EstablishmentService, BodyRules; UIB OfferService | ManagerFlowTest.createRefusesInvalidInputAndDuplicates, ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500; smoke 1, 2 | Implemented |
| D13 | Calls to the connector (/signed, notifications) | CredentialFlows, Outbox, TaskWorker, TaskType | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, ManagerFlowTest.consumerRejectsAnOffer | Implemented |
| D14 | Consumer accept or reject, Consumer signing | DecisionService, CredentialFlows, OfferController; UIB ContractOfferController, OfferService | ManagerFlowTest.consumerRejectsAnOffer, ContractUiTest.createListGetAndDecide, ContractUiTest.contractManagerAnswersAreMapped; smoke 3, 4 | Implemented |
| D15 | Offer timeout scheduler (UIB) | OfferTimeoutJob, OfferService, ContractOffer | ContractUiTest.offersTimeOut, ContractOfferTest.timedOutAtOrAfterTheTimeoutWhenStillCreated | Implemented |
| D16 | Validation trigger, results, read-back | VerificationService, CredentialController, ValidationResult, RejectionReason | ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected, ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500; smoke 5, 6 | Implemented (duplicate 409 untested) |
| D17 | Credential, proof, trust, hash, validity checks | CredentialChecks, Subjects, Sha256, VerificationService (check 3 kept: REJECTED PAYLOAD_INTEGRITY_MISMATCH) | DomainTest.providerSideChecksInOrder, DomainTest.validityHasSixtySecondsOfSkew, DomainTest.consumerSideNeedsOwnOfferAndAgreement; TextTest.sha256Hex | Implemented |
| D18 | Provider signing | ProviderSigningService, CredentialFlows, CredentialController (.../issue) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, ManagerFlowTest.providerIssuesManually | Implemented |
| D19 | Wallet storage and failure messages | Details, StepFailure, CredentialFlows, AgreementController (/file) | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 | Implemented |
| D20 | Email after REJECTED validation | EmailNotifier, VerificationService, asyncapi.yaml | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed | Implemented (lookup and publish failures untested) |
| D21 | Overview and details | UsageContractController, Views, AvailableActions, UsageContractFilter, Paging, Page | ManagerFlowTest.providerAndConsumerEstablishAUsageContract, DomainTest.availableActions | Implemented |
| D22 | Lifecycle actions and counter-party channel | LifecycleService, MessageStore, UsageContractController | ManagerFlowTest.lifecycleActionsAndMessages | Implemented |
| D23 | Contract consent assertion | ConsentLookup, UsageContractController, AvailableActions | ManagerFlowTest.consentAssertionIsShown | Implemented |
| D24 | Usage contract statistics | ReportingController, UsageContractStore | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| D25 | Contract Clause document upload | DocumentController, DocumentService, DocumentTypes, DocumentStore, MinioObjectStorage | ManagerFlowTest.documentsAreTypeCheckedAndStored | Implemented |
| D26 | Authentication and roles | Caller, JwtTokenAuthenticator, ApiKeyRegistry, ManagerRoutes, UiRoutes, keycloak/simpl-realm.json | SecurityTest.validTokenGivesRoles, SecurityTest.callerRoles, CommonWebTest.scopeAndRolesGive403; smoke 3, 8 | Implemented |
| D27 | One error format; dependency failures answer 500 | ProblemResponder, ProblemType, GlobalExceptionHandler, ApiException, FieldProblem | CommonWebTest.failuresBecomeProblemsWithoutInternalDetail, ContractUiTest.contractManagerAnswersAreMapped | Implemented |
| D28 | Order of checks (old) | none | none | Replaced, not implemented (by D60) |
| D29 | Media types, 406 and 415 | GateFilter, Route | CommonWebTest.acceptContentTypeAndSizeChecks | Implemented |
| D30 | Allow list for content from the other party | HtmlAllowList, PlainText, BodyRules, JsonFields | TextTest.htmlAllowList, TextTest.plainTextAllowsOnlyLineBreaks; ManagerFlowTest.createRefusesInvalidInputAndDuplicates; ContractUiTest.createValidation | Implemented |
| D31 | Limits (page, reason, body sizes) | LimitedBodyRequest, Paging, BodyRules, PayloadTooLargeException | CommonWebTest.acceptContentTypeAndSizeChecks, ContractUiTest.createListGetAndDecide | Implemented |
| D32 | Timeouts, breaker, retries | NeighbourClient, NeighbourClientFactory, TaskWorker | NeighbourClientTest.breakerOpensAfterHalfOfTenCallsFailAndKindsAreSeparate, ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 | Implemented |
| D33 | Commit points of multi-step flows | DecisionService, DocumentService, EstablishmentService, Outbox | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500, ManagerFlowTest.documentsAreTypeCheckedAndStored | Implemented |
| D34 | Concepts without a CDM class | UsageContract, V1__usage_contract.sql | DomainTest.usageContractState | Implemented |
| D35 | Glossary terms in code and docs | Names across code and openapi.yaml | Review | Docs |
| D36 | Changes to the published contracts | PathIds, Patterns, JsonFields, openapi.yaml (both services) | CommonWebTest.malformedJsonAndParametersAre400, TextTest.patterns | Implemented |
| D37 | PUT .../update retired (405) | ManagerRoutes (no route), GateFilter | ManagerFlowTest.updateOperationIsNotBuilt | Implemented |
| D38 | humanReadable and hash from the connector | BodyRules, CredentialController, EstablishmentService, Requests | ManagerFlowTest.createRefusesInvalidInputAndDuplicates | Implemented |
| D39 | USAGE_CONTRACT_OFFER_SIGNED to the connector | DecisionService, Outbox | smoke 5 (stub-made VC stands in for the connector) | Implemented (notification not asserted in a test) |
| D40 | Provider active only after Consumer confirms | ProviderSigningService, AgreementController (PATCH .../status), EstablishmentService | ManagerFlowTest.providerAndConsumerEstablishAUsageContract; smoke 7 | Implemented |
| D41 | Failed validation, failed signing, establishment timeout | VerificationService (VALIDATION_FAILED), ProviderSigningService, TaskWorker, EstablishmentTimeoutJob (Provider records, Consumer records in FINALIZING) | ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500, ManagerFlowTest.establishmentTimesOut | Implemented |
| D42 | Running accept versus reject or timeout | DecisionService, UsageContract (decisionStartedAt), ConcurrentChangeException | No test | Implemented (untested) |
| D43 | Convergence: name-based messageId | LifecycleService.messageId (UUID v5) | ManagerFlowTest.lifecycleActionsAndMessages repeats after FAIL_500 but does not compare messageIds | Partly (the decided convergence test is missing) |
| D44 | Inbound lifecycle messages: sender check (403) | LifecycleService, LifecycleRules, UsageContractController | ManagerFlowTest.lifecycleActionsAndMessages (intruder 403, wrong role 403) | Implemented |
| D45 | Lifecycle stays user-driven | No automatic triggers built | none | Docs |
| D46 | Billing read via POST /agreements/search | AgreementController, EstablishmentService, UsageContractStore, Paging | ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| D47 | Second active contract refused (EXISTING_USAGE_CONTRACT) | VerificationService, UsageContractStore, RejectionReason | No test | Implemented (untested) |
| D48 | Consumer's original request | ManagerRoutes (offer delivery by connector key only, D50) | CommonWebTest.scopeAndRolesGive403 (generic) | Implemented |
| D49 | Versioning: info.version 2.0.0 | openapi.yaml (both), asyncapi.yaml | ManagerFlowTest.servesOpenApiMetricsAndHealth, ContractUiTest.openApiMetricsAndHealth (served file) | Implemented |
| D50 | API keys limited to their operations | ManagerRoutes, UiRoutes, ApiKeyRegistry | ManagerFlowTest.servesOpenApiMetricsAndHealth (PLAIN 403), ContractUiTest.createValidation (MONITORING 403), ContractUiTest.openApiMetricsAndHealth | Implemented |
| D51 | AsyncAPI for the email notification | asyncapi.yaml, EmailNotifier | ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed | Implemented |
| D52 | Health without credentials, no CORS | HealthForwardFilter, openapi.yaml (security: []) | CommonWebTest.healthIsOpenAndOtherMethodsAre405, ManagerFlowTest.servesOpenApiMetricsAndHealth, ContractUiTest.openApiMetricsAndHealth | Implemented |
| D53 | Optional body of POST .../issue | CredentialController, BodyRules | ManagerFlowTest.createRefusesInvalidInputAndDuplicates, ManagerFlowTest.providerIssuesManually | Implemented |
| D54 | JSON object bodies, text/plain /file | ContractOfferController, AgreementController | ContractUiTest.createListGetAndDecide, ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Implemented |
| D55 | RFC 3339 UTC date-times | Views | ManagerFlowTest.lifecycleActionsAndMessages (bad occurredAt 400) | Implemented |
| D56 | offerUrl of the UI backend | OfferService, ContractOfferController | ContractUiTest.createListGetAndDecide (via create helper) | Implemented |
| D57 | More published-contract changes | openapi.yaml (both), PathIds | ManagerFlowTest.servesOpenApiMetricsAndHealth | Implemented |
| D58 | Body without Content-Type (old) | none | none | Replaced, not implemented (by D61) |
| D59 | What the breaker counts as failure | NeighbourClient, NeighbourException | NeighbourClientTest.failuresAreClassified, NeighbourClientTest.classifyWalksTheCauseChain | Implemented |
| D60 | Order of checks (API-X01) | GateFilter, Route, RouteTable | CommonWebTest.missingOrWrongCredentialsAre401BeforeAnythingElse, CommonWebTest.scopeAndRolesGive403, CommonWebTest.unknownPathIs404AndUndeclaredMethodIs405WithAllow, CommonWebTest.mostSpecificTemplateWins | Implemented |
| D61 | No Content-Type 415, bad JSON 400 | GateFilter, JsonFields | CommonWebTest.acceptContentTypeAndSizeChecks, CommonWebTest.malformedJsonAndParametersAre400 | Implemented |
| D62 | Breaker open 5 s in test profile | application.yml, docker-compose.yml (CIRCUIT_BREAKER_OPEN_SECONDS) | NeighbourClientTest.breakerOpensAfterHalfOfTenCallsFailAndKindsAreSeparate | Implemented |
| D63 | Path with no live operation answers 405 | GateFilter | CommonWebTest.unknownPathIs404AndUndeclaredMethodIs405WithAllow | Implemented |
| D64 | Two breakers per neighbour, answer while open | CallKind, NeighbourClient, NeighbourClientFactory, ProviderSigningService, TaskWorker, Details | NeighbourClientTest.breakerOpensAfterHalfOfTenCallsFailAndKindsAreSeparate | Implemented |
| D65 | Own counter-party key, startup check | ManagerConfiguration.checkCounterpartyKey, LifecycleService, ApiKeyRegistry | CounterpartyKeyTest.refusesMissingOrReusedKeys, SecurityTest.apiKeyRegistry | Implemented |
| D66 | What the Provider signs | ProviderSigningService (guard: FAILED TECHNICAL_VALIDATION_ERROR), Subjects | ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected (other consumerId case, result only checked as not PENDING) | Implemented |
| D67 | Participant ids with dots | Patterns, BodyRules | TextTest.patterns | Implemented |
| E1 | Ports and base paths | ManagerSettings, ContractManagerApplication, ContractUiApplication, HealthForwardFilter, docker-compose.yml | smoke.sh | Implemented |
| E2 | Keycloak realm and roles | JwtTokenAuthenticator, keycloak/simpl-realm.json | SecurityTest.validTokenGivesRoles, SecurityTest.invalidTokensAreRefused; smoke 3 | Implemented |
| E3 | API keys | ApiKeyRegistry, docker-compose.yml | SecurityTest.apiKeyRegistry | Implemented |
| E4 | Stores and broker | V1__usage_contract.sql, V1__contract_offer.sql, ObjectStorage, MinioObjectStorage, docker-compose.yml | ManagerFlowTest (Testcontainers Kafka), smoke.sh | Implemented |
| E5 | Short test values | ManagerSettings, application.yml, docker-compose.yml | ContractUiTest.offersTimeOut, ManagerFlowTest.establishmentTimesOut | Implemented |
| E6 | Stateful stubs | stubs/stubs.py, Neighbours | ManagerFlowTest (stub control and __calls), smoke.sh | Implemented |
| E7 | Correlation id | CorrelationIdFilter | CommonWebTest.correlationIdIsEchoedWhenValidAndReplacedWhenNot | Implemented |
| E8 | Reuse record | docker-compose.yml; README.md (to be written) | none | Docs |
| E9 | Added environment values | ManagerSettings, docker-compose.yml | ContractUiTest.createListGetAndDecide (offerUrl), ManagerFlowTest.lifecycleActionsAndMessages (senderId) | Implemented |
| Q1 | Response time targets | none | No load test | Not implemented (not measured; see QUALITY.md) |
| Q2 | Throughput 20 rps | none | No load test | Not implemented (not measured; see QUALITY.md) |
| Q3 | Limits enforced, container limits | D31 code; docker-compose.yml resource limits | CommonWebTest.acceptContentTypeAndSizeChecks | Implemented |
| Q4 | Availability, recovery, backup | MinioObjectStorage (bucket versioning) | none | Partly (no backup, WAL archiving or restore test; deployment concern) |
| Q5 | Design load and horizontal scaling | Stateless services, ShedLock on both scheduled jobs | No scaling test | Partly |
| Q6 | Coverage, mutation, formatting | pom.xml (jacoco, pitest, spotless) | Build plugins; line coverage 88.1 % / 96.7 % / 94.7 %, PIT 99 % / 100 % (QUALITY.md) | Partly (coverage, mutation and formatting met; no static analyser or complexity tool run) |
| Q7 | Observability | CorrelationIdFilter, ManagerMetrics, /actuator/prometheus, CommonWebConfiguration (ObservationRegistry on the neighbour clients: traceparent) | ManagerFlowTest.servesOpenApiMetricsAndHealth, ManagerFlowTest.providerAndConsumerEstablishAUsageContract (traceparent at the stub), ContractUiTest.openApiMetricsAndHealth, CommonWebTest.correlationIdIsEchoedWhenValidAndReplacedWhenNot | Implemented |

## Test inventory

Every test method cited above, with what it covers.

| Test | Covers |
|---|---|
| ManagerFlowTest.providerAndConsumerEstablishAUsageContract | Main flow on both sides: existence check, validation, signing, accept, Consumer validation, Provider confirmation, /agreements reads, billing search, statistics, overview filters |
| ManagerFlowTest.createRefusesInvalidInputAndDuplicates | Create validation, 409 duplicates, status PATCH errors, PUT /verifications errors, .../issue errors |
| ManagerFlowTest.providerTerminatesBeforeFinalisation | Provider-side TERMINATED before finalisation |
| ManagerFlowTest.untrustedIssuerIsRejectedAndTheConsumerIsEmailed | REJECTED for an untrusted issuer, email on Kafka with CloudEvents headers |
| ManagerFlowTest.invalidSignatureRevokedStatusAndWrongHashAreRejected | Invalid signature, revoked credential, wrong offerHash, different consumerId |
| ManagerFlowTest.neighbourFailuresGiveFailedValidationOr500 | FAILED validation on neighbour failure, 500 on accept for VC Issuer and wallet failures, offer receipt and UIB failures |
| ManagerFlowTest.consumerRejectsAnOffer | Reject, 409 on repeat, 400 unknown decision, 404, /signed/false |
| ManagerFlowTest.providerIssuesManually | .../issue after automatic signing gives 409 |
| ManagerFlowTest.lifecycleActionsAndMessages | Actions, reasons, 409, inbound messages, sender check 403, counter-party failure 500 |
| ManagerFlowTest.consentAssertionIsShown | Consent assertion in details, consent service failure |
| ManagerFlowTest.documentsAreTypeCheckedAndStored | Upload types, mismatch, empty, storage failure, no file part |
| ManagerFlowTest.establishmentTimesOut | EstablishmentTimeoutJob on both sides |
| ManagerFlowTest.servesOpenApiMetricsAndHealth | OpenAPI, Prometheus, health, key scope |
| DomainTest (12 methods) | Lifecycle rules, reasons, transitions, available actions, record state, check order, validity skew, Consumer-side checks |
| ContractUiTest.createListGetAndDecide | UIB create, list, get, accept, reject, roles, offerUrl |
| ContractUiTest.contractManagerAnswersAreMapped | CM 404, 409, 400 and 500 mapped by the UIB |
| ContractUiTest.createValidation | UIB create validation, key scope, 405 |
| ContractUiTest.offersTimeOut | OfferTimeoutJob, failure leaves the offer CREATED |
| ContractUiTest.openApiMetricsAndHealth | UIB OpenAPI, metrics scope, health |
| ContractOfferTest (2 methods) | Timeout rule, decision mapping |
| CommonWebTest (10 methods) | Gate order (D60), 401, 403, 404, 405, 406, 413, 415, 400, multipart, problem bodies, correlation id |
| TextTest (7 methods) | JSON field checks, plain text, HTML allow list, SHA-256, patterns |
| SecurityTest (4 methods) | JWT roles, invalid tokens, caller roles, API key registry |
| NeighbourClientTest (4 methods) | Answers, failure classes (D59), breaker and separate kinds (D64) |

| smoke.sh step | What it checks |
|---|---|
| 1 | Existence check 200 and offer creation 201 (D11, D12, D38) |
| 2 | Offer received on the Consumer side; UIB lists it |
| 3 | Reader cannot accept (403); no token gives 401 |
| 4 | Writer accepts: issue, sign, wallet, /signed/true (D14) |
| 5 | Provider validation of the Consumer's signed offer starts (D39) |
| 6 | Consumer validation and finalisation (D16, D19, D40) |
| 7 | Provider confirmation PATCH .../status FINALIZED (D40) |
| 8 | Reader lifecycle action 403; overview without token 401 |

## Known gaps

- SIMPL-21924 AC1, AC3, AC4: Catalogue UI and connector behaviour, not built (D1).
- SIMPL-35994 AC1, AC2, AC13: Catalogue UI, connector and Tier 2 gateway behaviour, not built (D1).
- SIMPL-31047 AC2 and SIMPL-32505 AC1: the redirect and the button are front end (D1); only the data (manageUrl, offer status) is served.
- SIMPL-30959 AC2: the empty result is not asserted in a test; the table is front end.
- SIMPL-19933 AC7, SIMPL-21948 AC7, SIMPL-35994 AC9: the 409 on a duplicate PUT /verifications is coded but no test sends a duplicate.
- SIMPL-21948 AC2, AC5, AC8 (and SIMPL-35994 AC4, AC7, AC10): Consumer-side REJECTED and FAILED results have no flow test; only domain checks are tested.
- SIMPL-19927 AC2 to AC4: Consumer-side wallet failure after validation is not tested (wallet modes are tested on accept only).
- SIMPL-19938 AC2 to AC4: Provider-side wallet failure is coded but not tested.
- SIMPL-21966 AC3 and AC5: recipient lookup failure and Kafka publish failure are coded (logged) but not tested.
- SIMPL-21966 AC6: design constraint checked by review only.
- SIMPL-28846 AC4 and AC6: metadata failure and the "new document per upload" rule are coded but not tested.
- SIMPL-31053 AC3, SIMPL-31076 AC2, SIMPL-31116 AC2: outgoing REQUEST_REVOCATION, ACCEPT_REVOCATION and REQUEST_REACTIVATION are covered by DomainTest only, not by an API flow test.
- D39: the USAGE_CONTRACT_OFFER_SIGNED notification is not asserted in a test; smoke 5 simulates its arrival.
- D42: the decisionStartedAt marker for a running accept has no test.
- D43: the decided test (same messageId sent twice after a failed local commit) is missing.
- D47: EXISTING_USAGE_CONTRACT rejection has no test.
- D66: the guard result is only checked as "not PENDING", not as FAILED TECHNICAL_VALIDATION_ERROR.
- Q1, Q2: no performance or load test in this build.
- Q4: backup, WAL archiving and restore are not built (deployment).
- Q5: horizontal scaling is not tested.
- Q6: no static analyser or complexity tool was run (coverage, mutation and formatting are met, QUALITY.md).
- D28 and D58: replaced by D60 and D61, not implemented by design.
