# Retro diff: code against stories (contract-management)

By qwen4-200k, one call per story; code-only counted by the script. 14 conflict, 45 code-only, 109 story-only, 12 covered, 15 replaced.

A pointer list for step 20b, not findings yet: check each against the code and the story.

## conflict (14)

| Story | Retro | Behaviour | Difference |
|---|---|---|---|
| SIMPL-19927/AC1 | RETRO-8/AC1, RETRO-8/AC6, RETRO-8/AC7 | Store signed contract in digital wallet after signing | Code (RETRO-8/AC1) stores VC in wallet as part of the sign-contract flow (SignContractRequestConsumer calls storeInWallet after sign and issueVerifiableCredential), returns signed=true on success, and auto-creates a wallet if none exists (AC7); if wallet returns null credentialId a 500 'Storing Verifiable Credential in the Wallet error.' is thrown (AC6). Story says the Consumer explicitly initiates the store operation after validating the Provider's signature, with access restricted to authorized roles and the contract archived in machine-readable format (JSON-LD VC). |
| SIMPL-19934/AC1 | RETRO-8/AC1 | Signing process triggered by Provider Contract Manager produces final contract signed by both parties and returns status | Code (RETRO-8/AC1) says the sign-contract-request consumer saves agreement with status INITIATED, calls sign/issueVC/storeInWallet, then updates status to CREATED and sends response event with signed=true; story says the system returns HTTP 200 with status 'Finalized' and marks the contract negotiation state as 'Finalized'. |
| SIMPL-19934/AC2 | RETRO-8/AC2, RETRO-8/AC3 | System error during signing process returns error response | Code says a 400 error from the signer is caught and swallowed (signed=false, no HTTP error returned to caller) and non-400 errors trigger Kafka retry up to 10 attempts (no HTTP 500 returned); story says the system returns HTTP 500 with an error reference for any system error. |
| SIMPL-19938/AC1 | RETRO-8/AC1, RETRO-8/AC6, RETRO-8/AC7 | Storing signed contract in digital wallet after signing | Code (RETRO-8/AC1) stores VC in wallet via POST /{walletId}/credentials, updates agreement status to CREATED, and sends signed=true response event; if no wallet exists a new one is auto-created (RETRO-8/AC7). RETRO-8/AC6 throws 500 'Storing Verifiable Credential in the Wallet error.' only when credentialId is null/blank. Story says the contract must be retrievable via Contract Manager API and access restricted to authorized roles, which the code does not explicitly enforce as a separate check. |
| SIMPL-19938/AC2 | RETRO-8/AC6, RETRO-8/AC7 | Error handling when digital wallet is unavailable | Code (RETRO-8/AC7) auto-creates a new wallet when none exists (POST /v1/wallets), so 'wallet unavailable' is never surfaced as an error. RETRO-8/AC6 only throws 500 when credentialId is null/blank after a successful wallet call. Story says an error 'Secure storage location unavailable' is returned and the Provider is asked to specify an alternative location. |
| SIMPL-19938/AC5 | RETRO-8/AC2, RETRO-8/AC3, RETRO-18/AC1, RETRO-18/AC2 | Contract validation failure prevents storage and returns error | Code (RETRO-8/AC2) swallows sign failures (400) and sends signed=false without blocking storage flow; RETRO-8/AC3 retries non-400 errors. RETRO-18/AC1-AC2 handle VC verification separately (isValid=true/false) but do not gate the storage step on verification outcome. Story says validation failure must prevent storage and return an error, which the code does not enforce as a blocking precondition. |
| SIMPL-31118/AC2 | RETRO-1/AC3 | Provider terminates a usage contract with a justification and the status changes to Terminated | Code (RETRO-1/AC3) returns status=FINALIZING (intermediate async state) after PATCH, with no justification field in the request; story says the status changes directly to 'Terminated' and requires a justification to be provided |
| SIMPL-32505/AC3 | RETRO-23/AC4 | Consumer cannot accept an offer that is not in CREATED status (already accepted, active, rejected, suspended, or terminated) | Code (RETRO-23/AC4) only checks that the offer status is CREATED and returns 400 'ContractOffer should be CREATED status.' for any non-CREATED status; the story enumerates specific terminal/active states (accepted, active, rejected, suspended, terminated) as the guard condition, implying the UI hides the button rather than the backend rejecting, and does not mention the CREATED-only constraint explicitly. The story treats the accept action as a UI-level button visibility concern while the code enforces it as a backend 400 error on any non-CREATED status. |
| SIMPL-32511/AC1 | RETRO-7/AC1 | POST /credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create returns 201 with response body | Code says 201 CREATED with ContractResponseTO containing only contractAgreementId, contractDefinitionId, status=INITIATED; story says 201 with response body containing contractAgreementId, contractDefinitionId, status='Requested', contractNegotiationId, assetId, resourceDescriptionName, proverId, providerName, consumerId, consumerName, contractOfferId, usageContract (html), usageContractHash |
| SIMPL-35526/AC1 | RETRO-7/AC1, RETRO-10/AC1, RETRO-11/AC1 | POST /credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create returns 201 and triggers contract data creation flow | Code (RETRO-7/AC1) returns 201 CREATED with ContractResponseTO (status=INITIATED) and sends CreateContractDataRequestEvent to CREATE_CONTRACT_REQUEST topic; RETRO-10/AC1 fetches contract data from catalog using assetId+contractDefinitionId, renders HTML, and sends response to CREATE_CONTRACT_RESPONSE topic; RETRO-11/AC1 then calls EDC POST /contractData/{contractNegotiationId}. Story says: do NOT call EDC callback, call Contract UI backend (POST /contractOffers/{contractNegotiationId}) to store data, use selfDescriptionId instead of assetId+contractDefinitionId, collect user email and notify user, store contract data in CM DB. |
| SIMPL-35660/AC1 | RETRO-12/AC3, RETRO-8/AC1, RETRO-9/AC1 | Contract UI backend accepts contract offer triggering signing and EDC notification | Code says PATCH /contract/v1/contractOffer/{contractNegotiationId}/{operation} returning 200 OK with offerStatus=INITIATED (RETRO-12/AC3), story says POST /contractOffers/{contractNegotiationId}/{operation} returning 201 Created; code path is /contract/v1/contractOffer/..., story path is /contractOffers/... |
| SIMPL-35660/AC3 | RETRO-12/AC3, RETRO-9/AC1 | Contract UI backend rejects contract offer, contract not signed, EDC notified with false | Code says PATCH /contract/v1/contractOffer/{contractNegotiationId}/{operation} returning 200 OK with offerStatus=INITIATED (RETRO-12/AC3), story says POST /contractOffers/{contractNegotiationId}/{operation}; code path is /contract/v1/contractOffer/..., story path is /contractOffers/... |
| SIMPL-35677/AC1 | RETRO-17/AC1, RETRO-18/AC1, RETRO-19/AC1 | EDC sends verification request, VC is verified, EDC notified of result | Code says HTTP method is PUT and response is 200 OK with VerificationConfirmationResponseTO (status=INITIATED); story says HTTP method is POST and response is 202 Created. Code says EDC is notified via POST /isValid/{contractNegotiationId}/{isValid} with the verification event as body; story says EDC endpoint /isValid/{contractNegotiationId}/true is called (no body mentioned). |
| SIMPL-35692/AC1 | RETRO-24/AC1 | Scheduler terminates pending offers older than timeout and notifies Contract Manager | Code (RETRO-24/AC1) says the scheduler sends REJECTED to Contract Manager via PATCH /contract/v1/contractOffer/{contractNegotiationId}/REJECTED (which triggers EDC /contractOffer/{contractNegotiationId}/{status} per RETRO-14); story says the Contract Manager is informed via /contractOffers/{contractNegotiationId}/reject which calls EDC /signed/{contractNegotiationId}/false |

## code-only (45)

| Story | Retro | Behaviour | Difference |
|---|---|---|---|
|  | RETRO-1/AC1 | [API] Update Contract Agreement Status: Unrecognized status value (ContractAgreementController.updateContractAgreementStatus) |  |
|  | RETRO-1/AC2 | [API] Update Contract Agreement Status: Disallowed status value (ContractAgreementController.updateContractAgreementStatus) |  |
|  | RETRO-1/AC4 | [API] Update Contract Agreement Status: Kafka consumer applies status update - agreement found (ContractAgreementService.updateContractStatus) |  |
|  | RETRO-1/AC5 | [API] Update Contract Agreement Status: Kafka consumer applies status update - agreement not found (ContractAgreementService.updateContractStatus) |  |
|  | RETRO-1/AC6 | [API] Update Contract Agreement Status: Kafka consumer applies status update - contractDefinitionId mismatch (ContractAgreementService.validateContractAgreement) |  |
|  | RETRO-1/AC7 | [API] Update Contract Agreement Status: Kafka consumer applies status update - already finalized/terminated (ContractAgreementService.validateContractAgreement) |  |
|  | RETRO-2/AC2 | [API] Get Contract Agreement: Agreement not found (ContractAgreementService.getContractAgreement) |  |
|  | RETRO-3/AC1 | [API] Get Contract Agreement File: File retrieved for finalized agreement (ContractAgreementService.getContractAgreementFile) |  |
|  | RETRO-3/AC2 | [API] Get Contract Agreement File: Agreement not finalized (ContractAgreementService.getContractAgreementFile) |  |
|  | RETRO-3/AC3 | [API] Get Contract Agreement File: Agreement not found (ContractAgreementService.getContractAgreementFile) |  |
|  | RETRO-4/AC1 | [API] Search Active Contract: All search parameters null/blank (ContractAgreementController.isActiveContractPresent) |  |
|  | RETRO-4/AC2 | [API] Search Active Contract: Valid search sends Kafka event (ContractAgreementService.sendIsActiveContractRequest) |  |
|  | RETRO-4/AC3 | [API] Search Active Contract: Kafka consumer checks active contract presence (ContractSearchRequestConsumer.listen) |  |
|  | RETRO-5/AC1 | [API] Issue Verifiable Credential (deprecated): Issue VC sends Kafka event (ContractAgreementService.issueVerifiableCredential) |  |
|  | RETRO-6/AC1 | [API] Issue Verifiable Credential (new): Issue VC sends Kafka event (ContractAgreementService.issueVerifiableCredential) |  |
|  | RETRO-10/AC2 | [Kafka] Create Contract Data Request Processing: Contract DID not found in catalog (ContractDataService.createContractDataResponse) |  |
|  | RETRO-10/AC3 | [Kafka] Create Contract Data Request Processing: HTML rendering fails (ContractDataService.createContractDataResponse) |  |
|  | RETRO-12/AC1 | [API] Update Contract Offer Status: Unrecognized operation (ContractOfferController.updateContractOfferStatus) |  |
|  | RETRO-12/AC2 | [API] Update Contract Offer Status: Disallowed operation (ContractOfferController.updateContractOfferStatus) |  |
|  | RETRO-13/AC1 | [API] Create Contract Offer: Missing mandatory fields (ContractOfferController.createContractOffer) |  |
|  | RETRO-13/AC2 | [API] Create Contract Offer: Valid contract offer creation sends Kafka event (ContractOfferService.createContractOfferRequest) |  |
|  | RETRO-14/AC1 | [Kafka] Contract Offer Status Update - Notify EDC: Notify EDC of offer status update (ContractOfferStatusChangeRequestConsumer.listen) |  |
|  | RETRO-15/AC1 | [Kafka] Create Contract Offer Data Request Processing: Offer created successfully (CreateContractOfferDataRequestConsumer.listen) |  |
|  | RETRO-15/AC2 | [Kafka] Create Contract Offer Data Request Processing: Contract-UI-Backend returns null or blank offerUrl (ContractOfferDataService.invokeContractUiBackend) |  |
|  | RETRO-16/AC1 | [Kafka] Create Contract Offer Data Response - Notify EDC: Notify EDC of contract offer creation (CreateContractOfferDataResponseConsumer.listen) |  |
|  | RETRO-18/AC3 | [Kafka] Verification Request Processing: Business validation - credential parse error (VerificationService.getBusinessValidation) |  |
|  | RETRO-18/AC4 | [Kafka] Verification Request Processing: Business validation - claims mismatch (ContractAgreementTO.validate) |  |
|  | RETRO-21/AC2 | [API] Get Contract Offer by Negotiation ID (Contract-UI): Offer not found (ContractOfferController.getContractOffer) |  |
|  | RETRO-21/AC3 | [API] Get Contract Offer by Negotiation ID (Contract-UI): Invalid contractNegotiationId pattern (ContractOfferController.getContractOffer) |  |
|  | RETRO-22/AC1 | [API] Create Contract Offer (Contract-UI): Duplicate negotiation ID (ContractOfferController.createContractOffer) |  |
|  | RETRO-22/AC2 | [API] Create Contract Offer (Contract-UI): Successful creation (ContractOfferController.createContractOffer) |  |
|  | RETRO-22/AC3 | [API] Create Contract Offer (Contract-UI): Missing mandatory fields in request body (ContractOfferController.createContractOffer) |  |
|  | RETRO-23/AC1 | [API] Update Contract Offer Status (Contract-UI): Unrecognized operation (ContractOfferController.updateContractOfferStatus) |  |
|  | RETRO-23/AC2 | [API] Update Contract Offer Status (Contract-UI): Disallowed operation (ContractOfferController.updateContractOfferStatus) |  |
|  | RETRO-23/AC3 | [API] Update Contract Offer Status (Contract-UI): Offer not found (ContractOfferController.updateContractOfferStatus) |  |
|  | RETRO-23/AC6 | [API] Update Contract Offer Status (Contract-UI): Concurrent modification - offer no longer CREATED (ContractOfferService.updateContractOfferAndSyncToContract) |  |
|  | RETRO-23/AC7 | [API] Update Contract Offer Status (Contract-UI): Contract Manager call fails after DB update (ContractOfferService.sendStatusToContract) |  |
|  | RETRO-24/AC3 | [Scheduled] Terminate Timed-Out Contract Offers: Offer termination failed - rejection not sent (ContractOfferTerminationJob.terminate) |  |
|  | RETRO-24/AC4 | [Scheduled] Terminate Timed-Out Contract Offers: Offer termination failed - DB update error (ContractOfferTerminationJob.terminate) |  |
|  | RETRO-24/AC5 | [Scheduled] Terminate Timed-Out Contract Offers: Revert fails after rejection not sent (ContractOfferTerminationJob.revert) |  |
|  | RETRO-25/AC1 | [Kafka] Message Deserialization and Validation: Message is blank or too long (MessageMapper.initialMessageCheck) |  |
|  | RETRO-25/AC2 | [Kafka] Message Deserialization and Validation: Message JSON too deeply nested (MessageMapper.treeDepthCheck) |  |
|  | RETRO-25/AC3 | [Kafka] Message Deserialization and Validation: Message fails bean validation (MessageMapper.validate) |  |
|  | RETRO-25/AC4 | [Kafka] Message Deserialization and Validation: Message deserialization fails (MessageMapper.createEvent) |  |
|  | RETRO-26/AC1 | [API] Health Endpoints: Health endpoints are unauthenticated (WebBeanConfig.webSecurityCustomizer) |  |

## story-only (109)

| Story | Retro | Behaviour | Difference |
|---|---|---|---|
| SIMPL-19927/AC2 |  | Wallet unavailable - error message and request for alternative location |  |
| SIMPL-19927/AC3 |  | Wallet full - error message and request for alternative location |  |
| SIMPL-19927/AC4 |  | Wallet corrupted - error message and request for alternative location |  |
| SIMPL-19933/AC1 |  | Successful asynchronous validation of Consumer signed contract offer with persisted result and updated negotiation status |  |
| SIMPL-19933/AC2 |  | Validation failure when Consumer digital signature is invalid |  |
| SIMPL-19933/AC3 |  | Validation failure when signed payload does not match expected contract offer content |  |
| SIMPL-19933/AC4 |  | Validation failure when contract offer is outside its validity period |  |
| SIMPL-19933/AC5 |  | Validation failure when Consumer credential is revoked, invalid, or untrusted |  |
| SIMPL-19933/AC6 |  | Validation failure when required fields are missing or content does not match expected structure |  |
| SIMPL-19933/AC7 |  | Duplicate or replayed submission of the same signed contract offer is detected and not re-processed |  |
| SIMPL-19933/AC8 |  | Technical error during asynchronous validation marks result as failed or pending |  |
| SIMPL-19933/AC9 |  | Validation failure when required contract offer data is missing |  |
| SIMPL-19933/AC10 |  | Asynchronous validation model: result not returned synchronously, verified via persisted state and logs |  |
| SIMPL-19938/AC3 |  | Error handling when digital wallet is full |  |
| SIMPL-19938/AC4 |  | Error handling when digital wallet is corrupted |  |
| SIMPL-21924/AC1 |  | Consumer clicks a button in the catalogue UI to request a usage contract offer |  |
| SIMPL-21924/AC2 |  | Successful contract offer request: validation passes, link to contract manager shown, negotiation status set to 'In progress' without polling |  |
| SIMPL-21924/AC3 |  | Access-policy validation failure: catalogue UI displays error message about access policies |  |
| SIMPL-21924/AC4 |  | Active contract already exists: catalogue UI displays error message that user already has an active usage contract |  |
| SIMPL-21928/AC3 |  | Unauthenticated or unauthorized user signing request is rejected and offer not marked signed |  |
| SIMPL-21948/AC1 |  | Successful asynchronous validation of Provider-signed contract: signature valid, payload matches, identity valid, within validity period; result persisted, contract status updated, traceable in logs. |  |
| SIMPL-21948/AC2 |  | Invalid Provider signature detected during async validation; result marked rejected/failed with reason INVALID_PROVIDER_SIGNATURE. |  |
| SIMPL-21948/AC3 |  | Payload integrity mismatch detected; result marked rejected/failed with reason PAYLOAD_INTEGRITY_MISMATCH. |  |
| SIMPL-21948/AC4 |  | Contract expired or not yet valid; result marked rejected/failed with reason CONTRACT_VALIDITY_ISSUE. |  |
| SIMPL-21948/AC5 |  | Provider credential revoked or untrusted; result marked rejected/failed with reason PROVIDER_CREDENTIAL_TRUST_ISSUE. |  |
| SIMPL-21948/AC6 |  | Schema or content validation failure; result marked rejected/failed with reason SCHEMA_OR_CONTENT_VALIDATION_FAILURE. |  |
| SIMPL-21948/AC7 |  | Duplicate or replayed submission detected; no new successful validation created; reason DUPLICATE_OR_REPLAYED_SUBMISSION. |  |
| SIMPL-21948/AC8 |  | Technical error during async validation; result marked failed/pending-retry with reason TECHNICAL_VALIDATION_ERROR. |  |
| SIMPL-21948/AC9 |  | Missing contract data during validation; result marked rejected/failed with reason MISSING_CONTRACT_DATA. |  |
| SIMPL-21948/AC10 |  | Asynchronous validation model: final result not returned synchronously; verified through persisted state, logs, or contract details. |  |
| SIMPL-21963/AC1 |  | Consumer-signed offer is available to Provider after signing step completes |  |
| SIMPL-21963/AC2 |  | Provider can continue validation of Consumer signature after signed offer is available |  |
| SIMPL-21963/AC3 |  | Provider-side validation/signing cannot continue successfully if Consumer signing is missing or unconfirmed |  |
| SIMPL-21963/AC4 |  | Delivery of Consumer-signed offer is traceable via IDs, correlationId, logs or persisted state |  |
| SIMPL-21966/AC1 |  | Notification request created and sent to Notification Service via Kafka after failed signed contract validation |  |
| SIMPL-21966/AC2 |  | Consumer recipient resolved from contract negotiation / participant context for notification |  |
| SIMPL-21966/AC3 |  | Failure logged with correlationId when Consumer recipient cannot be resolved; no invalid notification sent |  |
| SIMPL-21966/AC4 |  | Successful handoff to Notification Service recorded with correlationId |  |
| SIMPL-21966/AC5 |  | Notification Service rejection/failure logged with correlationId and error info; retry per integration contract |  |
| SIMPL-21966/AC6 |  | Email delivery handled entirely by Notification Service; Contract Management has no custom email sender |  |
| SIMPL-28846/AC1 |  | Uploaded document is validated against supported format, MIME type and file size rules |  |
| SIMPL-28846/AC2 |  | Valid document is stored, hash calculated, metadata generated and returned to caller |  |
| SIMPL-28846/AC3 |  | Invalid document is rejected with clear validation error and not stored |  |
| SIMPL-28846/AC4 |  | Metadata generation failure returns error and does not treat upload as successful |  |
| SIMPL-28846/AC5 |  | Storage failure returns error and does not treat upload as successful |  |
| SIMPL-28846/AC6 |  | Re-uploaded document does not overwrite an existing stored document |  |
| SIMPL-30959/AC1 |  | Consumer views overview of usage contracts with negotiation ID, resource description ID, resource name, provider name, status; can filter and click to view details or accept/reject offers with status 'Requested' |  |
| SIMPL-30959/AC2 |  | Empty overview table returned when no usage contracts exist, with column structure (negotiation ID, resource description ID, resource name, provider name, status) |  |
| SIMPL-30959/AC3 |  | Unauthenticated or unauthorized user cannot open the contract manager UI |  |
| SIMPL-30960/AC1 |  | Consumer retrieves usage contract/offer details via UI showing negotiation ID, resource description ID, resource name, provider name, status, and human-readable contract content |  |
| SIMPL-31047/AC1 |  | Provider can choose an action to update contract consent status from the contract manager UI |  |
| SIMPL-31047/AC2 |  | Provider is redirected to the consent manager to perform the consent status change |  |
| SIMPL-31047/AC3 |  | Provider observes the updated contract consent status in the contract manager UI after change in consent manager |  |
| SIMPL-31047/AC4 |  | Action to update contract consent status is not available when no contract consent is defined on the usage contract |  |
| SIMPL-31053/AC1 |  | Requesting participant can choose a revocation action on an active usage contract and provide a reason via UI |  |
| SIMPL-31053/AC2 |  | Requesting participant submits revocation request with reason; contract status changes to 'Revocation requested' |  |
| SIMPL-31053/AC3 |  | Responding participant observes the usage contract status changed to 'Revocation requested' in their UI |  |
| SIMPL-31076/AC1 |  | Responding participant sees actions for a usage contract in 'Revocation requested' status in the contract manager UI |  |
| SIMPL-31076/AC2 |  | Responding participant accepts the revocation request and the usage contract status changes to 'Revoked' |  |
| SIMPL-31076/AC3 |  | Responding participant denies the revocation request with a justification and the usage contract status changes back to 'Active' |  |
| SIMPL-31076/AC4 (Accept case) |  | Requesting participant observes the usage contract status changed to 'Revoked' after the responding participant accepted |  |
| SIMPL-31076/AC4 (Reject case) |  | Requesting participant observes the usage contract status changed to 'Active' after the responding participant rejected |  |
| SIMPL-31115/AC1 |  | Provider can choose a 'suspend' action on an active usage contract in the UI |  |
| SIMPL-31115/AC2 |  | Provider suspends a usage contract with a reason; status changes to 'Suspended' |  |
| SIMPL-31115/AC3 |  | Consumer observes the usage contract status changed to 'Suspended' in their UI |  |
| SIMPL-31116/AC1 |  | Consumer sees reactivation action for a suspended usage contract in the UI |  |
| SIMPL-31116/AC2 |  | Consumer requests reactivation of a suspended usage contract with justification; status changes to 'Reactivation requested' |  |
| SIMPL-31116/AC3 |  | Provider observes that the usage contract status has changed to 'Reactivation requested' in the UI |  |
| SIMPL-31117/AC1 |  | Provider sees reactivation action for usage contracts in 'Suspended' or 'Reactivation requested' status in the contract manager UI |  |
| SIMPL-31117/AC2 |  | Provider reactivates a suspended usage contract and status changes to 'Active' in the UI |  |
| SIMPL-31117/AC3 |  | Consumer observes the reactivated usage contract status as 'Active' in the contract manager UI |  |
| SIMPL-31118/AC1 |  | Provider selects a non-revoked/non-terminated usage contract in the UI and sees a terminate action available |  |
| SIMPL-32509/AC1 |  | POST /resourceDescriptions/{resourceDescriptionId}/validateExistenceContract returns 200 with resourceDescriptionId, ConsumerId, Exists |  |
| SIMPL-32509/AC2 |  | POST /resourceDescriptions/{resourceDescriptionId}/validateExistenceContract returns 404 when resourceDescriptionId not found |  |
| SIMPL-32509/AC4 |  | POST /resourceDescriptions/{resourceDescriptionId}/validateExistenceContract returns error (400/406/415/500) on failure |  |
| SIMPL-32509/AC5 |  | POST /resourceDescriptions/{resourceDescriptionId}/validateExistenceContract returns 401 for unauthenticated request |  |
| SIMPL-32509/AC6 |  | POST /resourceDescriptions/{resourceDescriptionId}/validateExistenceContract returns 403 for unauthorised role |  |
| SIMPL-32511/AC2 |  | 403 Forbidden when assetId is not owned by the Provider |  |
| SIMPL-32511/AC3 |  | 404 Not Found when assetId does not exist |  |
| SIMPL-34633/AC1 |  | Contract manager produces aggregated usage contract audit data (counts per status) and exposes it via an endpoint for the logging & monitoring component |  |
| SIMPL-35440/AC1 |  | GET /verifications/{contractNegotiationId}/vc returns 200 OK with VC in body when contract is signed and VC is in wallet |  |
| SIMPL-35440/AC2 |  | GET /verifications/{contractNegotiationId}/vc returns 404 Not Found when contract is not yet signed and VC is not in wallet |  |
| SIMPL-35440/AC3 |  | GET /verifications/{contractNegotiationId}/vc returns 401 Unauthorized when EDC connector is not authenticated |  |
| SIMPL-35526/AC2 |  | Unauthenticated POST to /create endpoint returns 401 Unauthorized |  |
| SIMPL-35584/AC1 |  | POST /credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/validateAndIssue returns 201 Created, validates consumer VC, and signs the contract on the provider side |  |
| SIMPL-35584/AC2 |  | Unauthenticated call to POST .../validateAndIssue returns 401 Unauthorized |  |
| SIMPL-35584/AC3 |  | Call to POST .../validateAndIssue on the consumer side returns 400 Bad Request |  |
| SIMPL-35660/AC2 |  | Unauthenticated request to accept/reject endpoint returns 401 Unauthorized |  |
| SIMPL-35677/AC2 |  | Unauthenticated EDC receives 401 Unauthorized when calling verification endpoint |  |
| SIMPL-35677/AC4 |  | Calling verification endpoint on the provider side returns 400 Bad Request |  |
| SIMPL-35858/AC2 |  | 401 Unauthorized when caller is not authenticated on the /isPresent endpoint |  |
| SIMPL-35863/AC2 |  | Unauthenticated caller receives 401 Unauthorized on POST /isValid/{contractNegotiationId}/{isValid} |  |
| SIMPL-35888/AC1 |  | GET /vcExchange/{contractNegotiationId}/request returns 200 OK with VC retrieved from other participant's EDC |  |
| SIMPL-35888/AC2 |  | GET /vcExchange/{contractNegotiationId}/request returns 401 Unauthorized when caller is not authenticated |  |
| SIMPL-35889/API specification available and complies with API Guidelines |  | API specification must be available and comply with API Guidelines |  |
| SIMPL-35889/Compliance verified using ITB |  | Compliance verified using the ITB for rules with test cases |  |
| SIMPL-35889/Rules without ITB test case verified manually |  | Rules without ITB test cases verified manually |  |
| SIMPL-35889/Visual overview of resources and relationships |  | A visual overview of resources and their relationships is available |  |
| SIMPL-35889/All resources appear on diagram |  | All resources in the API spec appear on the diagram |  |
| SIMPL-35889/Mocks and stubs can be generated automatically |  | Spec enables automatic generation of mock servers and client stubs |  |
| SIMPL-35889/Spec enables mock server and client stub generation via tools like Microcks |  | Spec enables generation of mock servers and client stubs using tools such as Microcks |  |
| SIMPL-35889/Example payloads included for requests and responses |  | Example payloads are included for requests and responses to support meaningful mocks |  |
| SIMPL-35889/Accessible, versioned and traceable artifact |  | The API spec is accessible, versioned, and traceable |  |
| SIMPL-35889/API spec published in GitLab |  | The API spec is published in a GitLab repository |  |
| SIMPL-35889/API spec stored in YAML format |  | The API spec is stored in YAML format |  |
| SIMPL-35889/Versioning follows API Guidelines standards |  | Versioning follows API Guidelines versioning standards |  |
| SIMPL-35889/Ready for collaboration and automation |  | The API spec supports early collaboration and automation |  |
| SIMPL-35889/Spec supports early collaboration via mocks or contract sharing |  | The API spec supports early collaboration across frontend/backend through mocks or contract sharing |  |
| SIMPL-35889/Compatible with CI/CD pipelines |  | The API spec is compatible with CI/CD pipelines |  |

## covered (12)

| Story | Retro | Behaviour | Difference |
|---|---|---|---|
| SIMPL-21928/AC1 | RETRO-8/AC1, RETRO-9/AC1 | Consumer signing process completes: agreement saved with INITIATED, sign() called, VC issued, stored in wallet, status updated to CREATED, response event sent with signed=true, EDC notified |  |
| SIMPL-21928/AC2 | RETRO-8/AC1, RETRO-8/AC4, RETRO-8/AC5, RETRO-8/AC6, RETRO-8/AC7 | Signing uses backend services (signer, vc-issuer, wallet), result persisted, traceable via contractNegotiationId, not marked signed unless flow completes |  |
| SIMPL-21928/AC4 | RETRO-8/AC2, RETRO-8/AC3, RETRO-8/AC4, RETRO-8/AC5, RETRO-8/AC6 | Signing failure handled: 400 swallowed with signed=false, non-400 retried, errors thrown for null/blank responses, failure traceable via logs |  |
| SIMPL-31118/AC3 | RETRO-2/AC1 | Consumer retrieves usage contracts and observes the status has changed to Terminated |  |
| SIMPL-32505/AC1 | RETRO-21/AC1, RETRO-20/AC1 | Consumer retrieves a usage contract offer via UI and sees an accept button |  |
| SIMPL-32505/AC2 | RETRO-23/AC5 | Consumer clicks accept on a usage contract offer and sees updated status 'Accepted' in the contract manager |  |
| SIMPL-35677/AC3 | RETRO-18/AC2, RETRO-19/AC1 | When VC fails technical or business validation, EDC is notified with isValid=false |  |
| SIMPL-35692/AC2 | RETRO-24/AC1 | Scheduler does not terminate offers created less than the timeout ago |  |
| SIMPL-35692/AC3 | RETRO-24/AC2 | Scheduler does not change offers that are no longer in CREATED/Pending status |  |
| SIMPL-35692/AC4 | RETRO-20/AC1, RETRO-21/AC1 | Terminated offer is visible with status TERMINATED via the list or get-by-negotiation-ID endpoints |  |
| SIMPL-35858/AC1 | RETRO-4/AC4 | POST /isPresent/{contractNegotiationId}/{isPresent} called with isPresent boolean to notify EDC of active contract existence |  |
| SIMPL-35863/AC1 | RETRO-19/AC1 | POST /isValid/{contractNegotiationId}/{isValid} notifies EDC of VC verification result |  |

## replaced (15)

| Story | Retro | Behaviour | Difference |
|---|---|---|---|
| SIMPL-19824/AC1 | RETRO-4/AC1, RETRO-4/AC2, RETRO-4/AC3, RETRO-4/AC4 | No existing contract found – 200 ACK, async search, EDC notified of absence |  |
| SIMPL-19824/AC2 | RETRO-4/AC1, RETRO-4/AC2, RETRO-4/AC3, RETRO-4/AC4 | Active contract exists – 200 ACK, async search, EDC notified of presence |  |
| SIMPL-19824/AC3 | RETRO-4/AC1 | Invalid request parameters – 400 Bad Request with validation errors |  |
| SIMPL-19824/AC4 |  | Unauthorized – 401 with invalid/expired/missing API key |  |
| SIMPL-19824/AC5 |  | Invalid HTTP method – 405 Method Not Allowed |  |
| SIMPL-19824/AC6 |  | Contract Manager API error – 500 Internal Server Error |  |
| SIMPL-19829/AC1 | RETRO-7/AC1 | Successful creation of usage contract offer returns 201 with ACK |  |
| SIMPL-19829/AC2 |  | Validation error returns 400 with detailed error message |  |
| SIMPL-19829/AC3 |  | Unauthorized request returns 401 |  |
| SIMPL-19829/AC4 |  | Unsupported HTTP method returns 405 |  |
| SIMPL-19829/AC5 |  | Unsupported Content-Type returns 415 |  |
| SIMPL-19829/AC6 |  | System error returns 500 |  |
| SIMPL-22690/AC1 - Successful usage contract offer review |  | Consumer reviews and accepts usage contract offer via UI |  |
| SIMPL-22690/AC1 - Successful usage contract offer acceptance |  | Accept decision submitted through Contract UI Backend forwarded to Contract Backend |  |
| SIMPL-22690/AC2 - Usage contract offer unavailable |  | Error response returned when acceptance process fails; negotiation remains active |  |
