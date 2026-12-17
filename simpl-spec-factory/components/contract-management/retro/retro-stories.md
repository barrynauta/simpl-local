# Retro stories: what the code does (contract-management)

Read back from the code by qwen4-200k, without the stories (128 files). `spec-factory/pipeline/retro_docs.py` (engine 9bb2c5a). Every criterion names its code; check it there before you trust it.

## RETRO-1: [API] Update Contract Agreement Status

- Actor: Authenticated participant
- Goal: I want to finalize or terminate a contract agreement so that its lifecycle progresses
- Endpoints: PATCH /contract/v1/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status

*AC1 - Unrecognized status value* (`ContractAgreementController.updateContractAgreementStatus`)\
**Given** A valid contractAgreementId and contractDefinitionId\
**When** PATCH with statusUpdateRequestTO.status that is not a valid ContractAgreementStatusType enum name\
**Then** 400 BadArgumentException 'Status not recognized.'

*AC2 - Disallowed status value* (`ContractAgreementController.updateContractAgreementStatus`)\
**Given** A valid contractAgreementId and contractDefinitionId\
**When** PATCH with status that parses to a ContractAgreementStatusType other than FINALIZED or TERMINATED\
**Then** 400 BadArgumentException 'Status is not allowed.'

*AC3 - Valid status update sends Kafka event* (`ContractAgreementService.sendStatusUpdateRequest`)\
**Given** A valid contractAgreementId and contractDefinitionId\
**When** PATCH with status FINALIZED or TERMINATED\
**Then** 200 OK with ContractResponseTO containing contractAgreementId, contractDefinitionId, status=FINALIZING; a StatusUpdateRequestEvent is sent to the STATUS_UPDATE Kafka topic

*AC4 - Kafka consumer applies status update - agreement found* (`ContractAgreementService.updateContractStatus`)\
**Given** A ContractAgreement exists in DB with matching contractDefinitionId and status not FINALIZED/TERMINATED\
**When** StatusUpdateConsumer receives StatusUpdateRequestEvent\
**Then** ContractAgreement status is updated in DB; if FINALIZED a file is stored and BP07_09 SUCCESS is logged; if TERMINATED BP07_06 SUCCESS is logged

*AC5 - Kafka consumer applies status update - agreement not found* (`ContractAgreementService.updateContractStatus`)\
**Given** No ContractAgreement exists for the given contractAgreementId\
**When** StatusUpdateConsumer receives StatusUpdateRequestEvent\
**Then** RecordNotFoundException thrown; BP07_09 or BP07_06 FAILURE logged depending on status

*AC6 - Kafka consumer applies status update - contractDefinitionId mismatch* (`ContractAgreementService.validateContractAgreement`)\
**Given** A ContractAgreement exists but its contractDefinitionId differs from the event's\
**When** StatusUpdateConsumer receives StatusUpdateRequestEvent\
**Then** 400 BadArgumentException 'ContractDefinitionId is not the same'

*AC7 - Kafka consumer applies status update - already finalized/terminated* (`ContractAgreementService.validateContractAgreement`)\
**Given** A ContractAgreement exists with status FINALIZED or TERMINATED\
**When** StatusUpdateConsumer receives StatusUpdateRequestEvent\
**Then** 400 BadArgumentException 'Contract already finalized'

## RETRO-2: [API] Get Contract Agreement

- Actor: Authenticated participant
- Goal: I want to retrieve a contract agreement's details by its ID
- Endpoints: GET /contract/v1/agreements/{contractAgreementId}

*AC1 - Agreement found* (`ContractAgreementService.getContractAgreement`)\
**Given** A ContractAgreement exists in DB for the given contractAgreementId\
**When** GET /contract/v1/agreements/{contractAgreementId}\
**Then** 200 OK with ContractAgreementTO (contractAgreementId, contractDefinitionId, consumerSignatureDate, providerSignatureDate, status, contractNegotiationId, assetId, providerId, consumerId, contractOfferId)

*AC2 - Agreement not found* (`ContractAgreementService.getContractAgreement`)\
**Given** No ContractAgreement exists for the given contractAgreementId\
**When** GET /contract/v1/agreements/{contractAgreementId}\
**Then** RecordNotFoundException (404) 'ContractAgreement' with contractAgreementId

## RETRO-3: [API] Get Contract Agreement File

- Actor: Authenticated participant
- Goal: I want to download the text file of a finalized contract agreement
- Endpoints: GET /contract/v1/agreements/{contractAgreementId}/file

*AC1 - File retrieved for finalized agreement* (`ContractAgreementService.getContractAgreementFile`)\
**Given** A ContractAgreement exists with status FINALIZED and its file exists on disk\
**When** GET /contract/v1/agreements/{contractAgreementId}/file\
**Then** 200 OK with text/plain body containing the file content

*AC2 - Agreement not finalized* (`ContractAgreementService.getContractAgreementFile`)\
**Given** A ContractAgreement exists but its status is not FINALIZED\
**When** GET /contract/v1/agreements/{contractAgreementId}/file\
**Then** RecordNotFoundException (404) 'ContractAgreementFile'

*AC3 - Agreement not found* (`ContractAgreementService.getContractAgreementFile`)\
**Given** No ContractAgreement exists for the given contractAgreementId\
**When** GET /contract/v1/agreements/{contractAgreementId}/file\
**Then** RecordNotFoundException (404) 'ContractAgreement'

## RETRO-4: [API] Search Active Contract

- Actor: Authenticated participant
- Goal: I want to check whether an active contract exists matching certain search criteria
- Endpoints: POST /contract/v1/agreements/{contractNegotiationId}/search

*AC1 - All search parameters null/blank* (`ContractAgreementController.isActiveContractPresent`)\
**Given** A valid contractNegotiationId\
**When** POST with ContractSearchTO where all fields are null or blank\
**Then** 400 BadArgumentException 'At least one search parameter must be provided correctly.'

*AC2 - Valid search sends Kafka event* (`ContractAgreementService.sendIsActiveContractRequest`)\
**Given** A valid contractNegotiationId and at least one non-blank search parameter\
**When** POST /contract/v1/agreements/{contractNegotiationId}/search\
**Then** 200 OK with ContractSearchConfirmationTO (contractAgreementId, contractSearchTO); a ContractSearchRequestEvent is sent to SEARCH_ACTIVE_CONTRACT_REQUEST topic

*AC3 - Kafka consumer checks active contract presence* (`ContractSearchRequestConsumer.listen`)\
**Given** A ContractSearchRequestEvent is received\
**When** ContractSearchRequestConsumer processes the event\
**Then** Queries DB for non-TERMINATED agreements matching the search criteria; sends ContractSearchResponseEvent to SEARCH_ACTIVE_CONTRACT_RESPONSE topic with isPresent boolean

*AC4 - Kafka consumer notifies EDC of search result* (`ContractSearchResponseConsumer.listen`)\
**Given** A ContractSearchResponseEvent is received\
**When** ContractSearchResponseConsumer processes the event\
**Then** Calls EDC POST /isPresent/{contractNegotiationId}/{isPresent}

## RETRO-5: [API] Issue Verifiable Credential (deprecated)

- Actor: Authenticated participant
- Goal: I want to issue a verifiable credential for a contract agreement (deprecated endpoint)
- Endpoints: POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}

*AC1 - Issue VC sends Kafka event* (`ContractAgreementService.issueVerifiableCredential`)\
**Given** A valid contractAgreementId, contractDefinitionId, and ContractAgreementCreateTO with non-null contractNegotiationId\
**When** POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}\
**Then** 200 OK with ContractResponseTO (contractAgreementId, contractDefinitionId, status=INITIATED); a ContractAgreementRequestEvent is sent to SIGN_CONTRACT_REQUEST topic

## RETRO-6: [API] Issue Verifiable Credential (new)

- Actor: Authenticated participant
- Goal: I want to issue a verifiable credential for a contract agreement
- Endpoints: POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue

*AC1 - Issue VC sends Kafka event* (`ContractAgreementService.issueVerifiableCredential`)\
**Given** A valid contractAgreementId, contractDefinitionId, and ContractAgreementCreateTO with non-null contractNegotiationId\
**When** POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/issue\
**Then** 201 CREATED with ContractResponseTO (contractAgreementId, contractDefinitionId, status=INITIATED); a ContractAgreementRequestEvent is sent to SIGN_CONTRACT_REQUEST topic

## RETRO-7: [API] Create Contract Data

- Actor: Authenticated participant
- Goal: I want to create contract data for a contract agreement
- Endpoints: POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create

*AC1 - Create contract data sends Kafka event* (`ContractAgreementService.createContractData`)\
**Given** A valid contractAgreementId, contractDefinitionId, and ContractAgreementCreateTO with non-null contractNegotiationId\
**When** POST /contract/v1/credentials/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/create\
**Then** 201 CREATED with ContractResponseTO (contractAgreementId, contractDefinitionId, status=INITIATED); a CreateContractDataRequestEvent is sent to CREATE_CONTRACT_REQUEST topic

## RETRO-8: [Kafka] Sign Contract Request Processing

- Actor: System (Kafka)
- Goal: I want to sign a contract, issue a VC, and store it in the wallet when a sign-contract-request event arrives
- Endpoints: 

*AC1 - Successful sign, issue VC, and store in wallet* (`SignContractRequestConsumer.listen`)\
**Given** A ContractAgreementRequestEvent is received on the sign-contract-request topic\
**When** SignContractRequestConsumer processes the event\
**Then** ContractAgreement is saved with status INITIATED; signContractService.sign() is called (POST to signer /v1/documents/sign); issueVerifiableCredential() is called (POST to vc-issuer /v1/credentials/issue); storeInWallet() is called (POST to wallet /{walletId}/credentials); contract agreement status updated to CREATED with signature date; response event sent to SIGN_CONTRACT_RESPONSE with signed=true

*AC2 - Sign fails with BAD_REQUEST* (`SignContractRequestConsumer.listen`)\
**Given** A ContractAgreementRequestEvent is received\
**When** signContractService.sign() throws ResponseStatusSingleException with statusCode 400\
**Then** Exception is caught and swallowed; response event sent to SIGN_CONTRACT_RESPONSE with signed=false

*AC3 - Sign fails with non-BAD_REQUEST* (`SignContractRequestConsumer.listen`)\
**Given** A ContractAgreementRequestEvent is received\
**When** signContractService.sign() throws ResponseStatusSingleException with statusCode != 400\
**Then** Exception is re-thrown, triggering Kafka retry (up to 10 attempts)

*AC4 - Sign service call - document not signed* (`SignContractService.sign`)\
**Given** Signer service returns null or blank signedDocument\
**When** SignContractService.sign() is called\
**Then** ResponseStatusSingleException(500, 'Document NOT signed.') is thrown

*AC5 - VC issuance - proof missing* (`SignContractService.issueVerifiableCredential`)\
**Given** VC issuer returns null or blank proofValue\
**When** SignContractService.issueVerifiableCredential() is called\
**Then** ResponseStatusSingleException(500, 'Issue Verifiable Credential error.') is thrown

*AC6 - Wallet store - credential ID missing* (`SignContractService.storeInWallet`)\
**Given** Wallet service returns null or null credentialId\
**When** SignContractService.storeInWallet() is called\
**Then** ResponseStatusSingleException(500, 'Storing Verifiable Credential in the Wallet error.') is thrown

*AC7 - Wallet creation when no wallet exists* (`SignContractService.getWalletID`)\
**Given** No wallets exist in the wallet repository\
**When** SignContractService.storeInWallet() needs a walletId\
**Then** A new wallet is created via POST to wallet service /v1/wallets; the wallet is saved to DB; the new walletId is used

## RETRO-9: [Kafka] Sign Contract Response - Notify EDC

- Actor: System (Kafka)
- Goal: I want to notify the EDC connector that a contract has been signed
- Endpoints: 

*AC1 - Notify EDC of contract signature* (`SignContractResponseConsumer.listen`)\
**Given** A ContractAgreementResponseEvent is received on the sign-contract-response topic\
**When** SignContractResponseConsumer processes the event\
**Then** Calls EDC POST /signed/{contractNegotiationId}/{signed} with the verifiable credential as body

## RETRO-10: [Kafka] Create Contract Data Request Processing

- Actor: System (Kafka)
- Goal: I want to create contract data by fetching it from the catalog and rendering it
- Endpoints: 

*AC1 - Contract data successfully created* (`CreateContractDataRequestConsumer.listen`)\
**Given** A CreateContractDataRequestEvent is received on the create-contract-request topic\
**When** CreateContractDataRequestConsumer processes the event\
**Then** Gets token from catalog, finds contract DID, fetches contract data, renders HTML, calculates SHA-256 hash; sends CreateContractDataResponseEvent to CREATE_CONTRACT_RESPONSE topic with errorCode=0

*AC2 - Contract DID not found in catalog* (`ContractDataService.createContractDataResponse`)\
**Given** A CreateContractDataRequestEvent is received\
**When** CatalogConnector.getContractDid() returns null\
**Then** Response has errorCode=404 and errorMessage 'Contract data not found for definitionId: ..., assetId: ...'

*AC3 - HTML rendering fails* (`ContractDataService.createContractDataResponse`)\
**Given** Contract data is fetched successfully\
**When** ContractHtmlRenderer.render() throws JsonProcessingException\
**Then** Response has errorCode=500 and errorMessage 'Exception in human readable format generation: ...'

## RETRO-11: [Kafka] Create Contract Data Response - Notify EDC

- Actor: System (Kafka)
- Goal: I want to notify the EDC connector that contract data has been created
- Endpoints: 

*AC1 - Notify EDC of contract data* (`CreateContractDataResponseConsumer.listen`)\
**Given** A CreateContractDataResponseEvent is received on the create-contract-response topic\
**When** CreateContractDataResponseConsumer processes the event\
**Then** Calls EDC POST /contractData/{contractNegotiationId} with responseData as body

## RETRO-12: [API] Update Contract Offer Status

- Actor: Authenticated participant
- Goal: I want to accept or reject a contract offer
- Endpoints: PATCH /contract/v1/contractOffer/{contractNegotiationId}/{operation}

*AC1 - Unrecognized operation* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A valid contractNegotiationId\
**When** PATCH with operation that is not a valid ContractOfferStatusType\
**Then** 400 BadArgumentException 'Status not recognized.'

*AC2 - Disallowed operation* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A valid contractNegotiationId\
**When** PATCH with operation that resolves to a status other than ACCEPTED or REJECTED\
**Then** 400 BadArgumentException 'Requested status should be ACCEPTED or REJECTED.'

*AC3 - Valid status update sends Kafka event* (`ContractOfferService.sendStatusUpdateRequest`)\
**Given** A valid contractNegotiationId and operation ACCEPTED or REJECTED\
**When** PATCH /contract/v1/contractOffer/{contractNegotiationId}/{operation}\
**Then** 200 OK with CreateContractOfferResponseTO (contractNegotiationId, offerStatus=INITIATED); a ContractOfferStatusUpdateEvent is sent to CONTRACT_OFFER_STATUS_UPDATE topic

## RETRO-13: [API] Create Contract Offer

- Actor: Authenticated participant
- Goal: I want to create a contract offer with human-readable and hash data
- Endpoints: POST /contract/v1/contractOffer/{contractNegotiationId}

*AC1 - Missing mandatory fields* (`ContractOfferController.createContractOffer`)\
**Given** A valid contractNegotiationId\
**When** POST with CreateContractOfferRequestTO where humanReadableData or hashData is null\
**Then** 400 BadArgumentException 'All input data is mandatory.'

*AC2 - Valid contract offer creation sends Kafka event* (`ContractOfferService.createContractOfferRequest`)\
**Given** A valid contractNegotiationId with non-null humanReadableData and hashData\
**When** POST /contract/v1/contractOffer/{contractNegotiationId}\
**Then** 200 OK with CreateContractOfferResponseTO (contractNegotiationId, offerStatus=INITIATED); a CreateContractOfferDataRequestEvent is sent to CREATE_CONTRACT_OFFER_REQUEST topic

## RETRO-14: [Kafka] Contract Offer Status Update - Notify EDC

- Actor: System (Kafka)
- Goal: I want to notify the EDC connector of a contract offer status change
- Endpoints: 

*AC1 - Notify EDC of offer status update* (`ContractOfferStatusChangeRequestConsumer.listen`)\
**Given** A ContractOfferStatusUpdateEvent is received on the contract-offer-status-update topic\
**When** ContractOfferStatusChangeRequestConsumer processes the event\
**Then** Calls EDC POST /contractOffer/{contractNegotiationId}/{status}

## RETRO-15: [Kafka] Create Contract Offer Data Request Processing

- Actor: System (Kafka)
- Goal: I want to create contract offer data by invoking the Contract-UI-Backend
- Endpoints: 

*AC1 - Offer created successfully* (`CreateContractOfferDataRequestConsumer.listen`)\
**Given** A CreateContractOfferDataRequestEvent is received on the create-contract-offer-request topic\
**When** CreateContractOfferDataRequestConsumer processes the event\
**Then** Calls Contract-UI-Backend POST /contractUiBackend/v1/contractOffer/{contractNegotiationId}; if response offerStatus is 'CREATED' sends response with offerStatus=CREATED; otherwise sends with offerStatus=FAILED and error details; result sent to CREATE_CONTRACT_OFFER_RESPONSE topic

*AC2 - Contract-UI-Backend returns null or blank offerUrl* (`ContractOfferDataService.invokeContractUiBackend`)\
**Given** A CreateContractOfferDataRequestEvent is received\
**When** ContractOfferDataService.invokeContractUiBackend() gets null response or blank offerUrl\
**Then** ResponseStatusSingleException(500, 'Error in getting response from Contract-UI-Backend.') is thrown

## RETRO-16: [Kafka] Create Contract Offer Data Response - Notify EDC

- Actor: System (Kafka)
- Goal: I want to notify the EDC connector that a contract offer has been created
- Endpoints: 

*AC1 - Notify EDC of contract offer creation* (`CreateContractOfferDataResponseConsumer.listen`)\
**Given** A CreateContractOfferDataResponseEvent is received on the create-contract-offer-response topic\
**When** CreateContractOfferDataResponseConsumer processes the event\
**Then** Calls EDC POST /contractOffer/{contractNegotiationId} with responseData as body

## RETRO-17: [API] Verify Verifiable Credential

- Actor: Authenticated participant
- Goal: I want to verify a verifiable credential associated with a contract negotiation
- Endpoints: PUT /contract/v1/verifications/{contractNegotiationId}

*AC1 - Verification request sends Kafka event* (`VerificationService.sendVerificationRequest`)\
**Given** A valid contractNegotiationId and a VerifiableCredential body\
**When** PUT /contract/v1/verifications/{contractNegotiationId}\
**Then** 200 OK with VerificationConfirmationResponseTO (contractNegotiationId, status=INITIATED); a VerificationRequestEvent is sent to VERIFICATION_REQUEST topic

## RETRO-18: [Kafka] Verification Request Processing

- Actor: System (Kafka)
- Goal: I want to verify a verifiable credential's technical and business validity
- Endpoints: 

*AC1 - Verification succeeds* (`VerificationService.verify`)\
**Given** A VerificationRequestEvent is received on the verification-request topic\
**When** VerificationRequestConsumer processes the event\
**Then** Calls vc-issuer verify endpoint; performs business validation against stored contract agreement; if both valid, sends VerificationResponseEvent to VERIFICATION_RESPONSE topic with isValid=true; no DB record stored

*AC2 - Verification fails - record stored* (`VerificationService.verify`)\
**Given** A VerificationRequestEvent is received\
**When** Either technical or business validation fails\
**Then** A ContractVerification entity is stored in DB with technical and business validation details; VerificationResponseEvent sent with isValid=false and correlationId set

*AC3 - Business validation - credential parse error* (`VerificationService.getBusinessValidation`)\
**Given** A VerificationRequestEvent is received\
**When** The verifiable credential JSON cannot be parsed to extract credentialSubject\
**Then** BusinessValidationTO has isValid=false and errors list contains 'Failed to parse verifiable credential subject'

*AC4 - Business validation - claims mismatch* (`ContractAgreementTO.validate`)\
**Given** A stored ContractAgreement exists for the contractAgreementId in the credential subject\
**When** Credential subject fields do not match the stored agreement\
**Then** BusinessValidationTO has isValid=false with mismatch errors for each differing field

## RETRO-19: [Kafka] Verification Response - Notify EDC

- Actor: System (Kafka)
- Goal: I want to notify the EDC connector of the VC verification result
- Endpoints: 

*AC1 - Notify EDC of verification result* (`VerificationResponseConsumer.listen`)\
**Given** A VerificationResponseEvent is received on the verification-response topic\
**When** VerificationResponseConsumer processes the event\
**Then** Calls EDC POST /isValid/{contractNegotiationId}/{isValid} with the verification event as body

## RETRO-20: [API] List All Contract Offers (Contract-UI)

- Actor: Authenticated participant
- Goal: I want to retrieve a paginated list of all contract offers
- Endpoints: GET /contractUiBackend/v1/contractOffer/contractOffers

*AC1 - Paginated list returned* (`ContractOfferController.getAllContractOffer`)\
**Given** Contract offers exist in the database\
**When** GET /contractUiBackend/v1/contractOffer/contractOffers with optional page/size/sort params (default sort: lastUpdatedDate DESC)\
**Then** 200 OK with Page<ContractOfferDetailsResponseDTO>

## RETRO-21: [API] Get Contract Offer by Negotiation ID (Contract-UI)

- Actor: Authenticated participant
- Goal: I want to retrieve a specific contract offer by its negotiation ID
- Endpoints: GET /contractUiBackend/v1/contractOffer/{contractNegotiationId}

*AC1 - Offer found* (`ContractOfferController.getContractOffer`)\
**Given** A ContractOfferDetails exists for the given contractNegotiationId\
**When** GET /contractUiBackend/v1/contractOffer/{contractNegotiationId}\
**Then** 200 OK with ContractOfferDetailsResponseDTO

*AC2 - Offer not found* (`ContractOfferController.getContractOffer`)\
**Given** No ContractOfferDetails exists for the given contractNegotiationId\
**When** GET /contractUiBackend/v1/contractOffer/{contractNegotiationId}\
**Then** NoSuchElementException thrown (results in error response)

*AC3 - Invalid contractNegotiationId pattern* (`ContractOfferController.getContractOffer`)\
**Given** A contractNegotiationId that does not match [\w:-]+\
**When** GET /contractUiBackend/v1/contractOffer/{contractNegotiationId}\
**Then** 400 Bad Request (HandlerMethodValidationException)

## RETRO-22: [API] Create Contract Offer (Contract-UI)

- Actor: Authenticated participant
- Goal: I want to create a new contract offer with human-readable data, contract data, and hash
- Endpoints: POST /contractUiBackend/v1/contractOffer/{contractNegotiationId}

*AC1 - Duplicate negotiation ID* (`ContractOfferController.createContractOffer`)\
**Given** A ContractOfferDetails already exists for the given contractNegotiationId\
**When** POST /contractUiBackend/v1/contractOffer/{contractNegotiationId}\
**Then** 400 BadArgumentException 'ContractNegotiationId is present for existing ContractOffer.'

*AC2 - Successful creation* (`ContractOfferController.createContractOffer`)\
**Given** No ContractOfferDetails exists for the given contractNegotiationId\
**When** POST with valid CreateContractOfferRequestDTO (humanReadableData not blank, hashData not blank, contractData optional)\
**Then** 200 OK with CreateContractOfferResponseTO (offerUrl, offerStatus=CREATED); ContractOfferDetails saved with status CREATED and timestamps set to current UTC time

*AC3 - Missing mandatory fields in request body* (`ContractOfferController.createContractOffer`)\
**Given** A valid contractNegotiationId\
**When** POST with humanReadableData or hashData blank/null\
**Then** 400 validation error

## RETRO-23: [API] Update Contract Offer Status (Contract-UI)

- Actor: Authenticated participant
- Goal: I want to accept or reject a contract offer and have the decision synced to the Contract Manager
- Endpoints: PATCH /contractUiBackend/v1/contractOffer/{contractNegotiationId}/{operation}

*AC1 - Unrecognized operation* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A valid contractNegotiationId\
**When** PATCH with operation not matching any ContractOfferStatusType\
**Then** 400 BadArgumentException 'Status not recognized.'

*AC2 - Disallowed operation* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A valid contractNegotiationId\
**When** PATCH with operation resolving to a status other than ACCEPTED or REJECTED\
**Then** 400 BadArgumentException 'Requested status should be ACCEPTED or REJECTED.'

*AC3 - Offer not found* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A valid contractNegotiationId with operation ACCEPTED or REJECTED\
**When** No ContractOfferDetails exists for the contractNegotiationId\
**Then** 400 BadArgumentException 'ContractOffer not found for this ContractNegotiationId.'

*AC4 - Offer not in CREATED status* (`ContractOfferController.updateContractOfferStatus`)\
**Given** A ContractOfferDetails exists but its status is not CREATED\
**When** PATCH with operation ACCEPTED or REJECTED\
**Then** 400 BadArgumentException 'ContractOffer should be CREATED status.'

*AC5 - Successful status update with sync* (`ContractOfferService.updateContractOfferAndSyncToContract`)\
**Given** A ContractOfferDetails exists with status CREATED\
**When** PATCH with operation ACCEPTED or REJECTED\
**Then** DB status updated via optimistic lock (updateStatusIfCurrent); PATCH sent to Contract Manager /contract/v1/contractOffer/{contractNegotiationId}/{operation}; 200 OK with updated ContractOfferDetailsResponseDTO

*AC6 - Concurrent modification - offer no longer CREATED* (`ContractOfferService.updateContractOfferAndSyncToContract`)\
**Given** A ContractOfferDetails existed as CREATED but was concurrently changed\
**When** updateStatusIfCurrent returns 0\
**Then** 409 CONFLICT 'ContractOffer is no longer CREATED.'

*AC7 - Contract Manager call fails after DB update* (`ContractOfferService.sendStatusToContract`)\
**Given** DB status was successfully updated\
**When** PATCH to Contract Manager fails (exception or null response)\
**Then** 500 'Status Updated but NOT sent to contract.' (DB update is NOT rolled back)

## RETRO-24: [Scheduled] Terminate Timed-Out Contract Offers

- Actor: System (scheduler)
- Goal: I want to automatically terminate contract offers that have been pending (CREATED) longer than the configured timeout
- Endpoints: 

*AC1 - Offer terminated successfully* (`ContractOfferTerminationJob.terminate`)\
**Given** A ContractOfferDetails with status CREATED and createdDate older than (now - timeout)\
**When** Scheduled job runs (cron configurable via contract-offer.termination.cron, default '0 0 1 * * *')\
**Then** Status updated to TERMINATED via optimistic lock; REJECTED sent to Contract Manager; outcome counted as TERMINATED

*AC2 - Offer skipped - no longer CREATED* (`ContractOfferTerminationJob.terminate`)\
**Given** An offer was found by the query but its status changed before the update\
**When** updateStatusIfCurrent returns 0\
**Then** Outcome counted as SKIPPED; no Contract Manager call made

*AC3 - Offer termination failed - rejection not sent* (`ContractOfferTerminationJob.terminate`)\
**Given** Status was updated to TERMINATED in DB\
**When** sendStatusToContract throws RuntimeException\
**Then** Status reverted back to CREATED (so next run retries); outcome counted as FAILED

*AC4 - Offer termination failed - DB update error* (`ContractOfferTerminationJob.terminate`)\
**Given** An offer was found by the query\
**When** updateStatusIfCurrent throws RuntimeException\
**Then** Outcome counted as FAILED; no Contract Manager call made

*AC5 - Revert fails after rejection not sent* (`ContractOfferTerminationJob.revert`)\
**Given** Status was TERMINATED and rejection failed\
**When** Revert updateStatusIfCurrent also throws RuntimeException\
**Then** Offer stays TERMINATED; error logged

## RETRO-25: [Kafka] Message Deserialization and Validation

- Actor: System (Kafka)
- Goal: I want incoming Kafka messages to be validated for size, depth, and bean constraints before processing
- Endpoints: 

*AC1 - Message is blank or too long* (`MessageMapper.initialMessageCheck`)\
**Given** A Kafka message arrives\
**When** Message is blank or exceeds 10000 characters\
**Then** ResponseStatusSingleException(400, 'Message JSON is empty or too long') thrown, triggering retry/DLT

*AC2 - Message JSON too deeply nested* (`MessageMapper.treeDepthCheck`)\
**Given** A Kafka message passes the size check\
**When** JSON tree depth exceeds 5\
**Then** ResponseStatusSingleException(400, 'Message JSON too deeply nested') thrown

*AC3 - Message fails bean validation* (`MessageMapper.validate`)\
**Given** A Kafka message passes size and depth checks and deserializes successfully\
**When** Bean validation constraints are violated\
**Then** ValidationException thrown with message 'Message validation failed: ...'

*AC4 - Message deserialization fails* (`MessageMapper.createEvent`)\
**Given** A Kafka message passes size and depth checks\
**When** Jackson cannot parse the message into the target class\
**Then** ResponseStatusSingleException(500, 'Failed to deserialize JSON message') thrown

## RETRO-26: [API] Health Endpoints

- Actor: Any (unauthenticated)
- Goal: I want to check the health and readiness of the services
- Endpoints: GET /contract/v1/health, GET /contract/v1/health/liveness, GET /contract/v1/health/readiness, GET /contractUiBackend/v1/health, GET /contractUiBackend/v1/health/liveness, GET /contractUiBackend/v1/health/readiness

*AC1 - Health endpoints are unauthenticated* (`WebBeanConfig.webSecurityCustomizer`)\
**Given** No authentication token provided\
**When** GET any health endpoint\
**Then** 200 OK with health details (show-details=always, show-components=always); security is ignored for these paths
