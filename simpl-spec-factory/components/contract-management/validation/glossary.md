# Glossary (draft): Contract Management

Step 23b, 18 Dec 2026. Drafted from the input set of 18 Dec 2026 (`specs/`), the CDM snapshot in `cdm/` and the 23a checks. This is a proposal: the spec owners choose the terms. Findings `D-nnn` are in [`domain-findings.json`](./domain-findings.json), findings `F-nnn` in [`ac-findings.json`](./ac-findings.json).

How a term was proposed: the term the business process (BP07, BP10) and the stories use most, then the CDM, then the API. Status: `agreed` when all sources already use one term, `proposed` when a term was chosen among synonyms, `open` when the sources disagree on the meaning.

CDM ids: `CDM:<file>:<Class>[.<attribute>]`. "none" means no CDM class or attribute exists. API: `cm` = contract-manager-be, `ui` = contract-ui-be, `ad` = contract-consumption-adapter-be (context only).

## Terms

### Parties and roles

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| Consumer | The party that seeks access to a resource from a Provider (BP07 Overview). | CDM:contract-manager-be:Consumer (external, no owner); Participant with PartyRole CONSUMER in the adapter and consent CDMs | cm `consumerId` (ContractAgreementCreate, ContractAgreementData, ContractSearchItem, search body) | nearly all stories; BP7.1, 7.4, 7.5, 7.8 | Consumer end user (SIMPL-21924, SIMPL-32505), Consumer user (SIMPL-19824, SIMPL-21928), Consumer User (SIMPL-35660) | proposed (D-021) |
| Provider | The Infrastructure, Application or Data Provider that offers the resource (BP07 Actors). | CDM:contract-manager-be:Provider (external, no owner); Participant with PartyRole PROVIDER | cm `providerId` | nearly all stories; BP7.2, 7.3, 7.6, 7.7 | Provider user (SIMPL-28846) | proposed (D-021) |
| counter-party | The other party of a usage contract, who receives a lifecycle request or action. | none | none | SIMPL-31053/AC3, AC5; SIMPL-31076/AC2 to AC5 | counter-Party (SIMPL-31053, 31076), requesting Participant (SIMPL-31076/AC2), Participant (SIMPL-34633) | proposed (D-021) |
| role authorising the management of usage contracts | The user role that allows reading or changing usage contracts in the contract manager UI. | none | none (one API key, no scopes) | SIMPL-30959, 30960, 31047, 31053 to 31118 (CONTRACT_READ, CONTRACT_WRITE) | role authorising catalogue search and contract management (SIMPL-21924), role authorising contract management (SIMPL-32505), role authorising the management of usage contracts and consent (SIMPL-31047) | proposed (see F-058, F-040) |

### The usage contract and its parts

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| usage contract | A legally binding contract between Consumer and Provider that defines rights, limits and obligations for using a resource (BP07 Overview). | CDM:contract-manager-be:ContractAgreement | cm ContractAgreementData, ConfirmationResponse, ContractSearchConfirmation, ContractSearchItem; paths `/agreements/...` | most stories; BP07, BP10 | contract agreement (CDM, cm, SIMPL-21928 Why, BP07 dynamic view), Usage Contract Agreement (BP07 dynamic view), contract (many ACs) | open (D-005: the stories include the offer stage, the CDM does not) |
| usage contract ID | The identity of a usage contract. | CDM:contract-manager-be:ContractAgreement.contractAgreementId | cm path `{contractAgreementId}`, `contractAgreementId` in 5 schemas; ad `TransferRequest.contractId` | none | contractId (ad), Contract negotiation ID used as the row key (SIMPL-30959/AC1) | open (D-011) |
| usage contract offer | The offer a Provider creates and provides to a Consumer for a requested resource, which the Consumer reviews, accepts or rejects, and signs (BP7.3 to BP7.5). | CDM:contract-manager-be:ContractOffer (external); CDM:contract-ui-be:HumanReadableContractData | cm ContractOffer, ContractOfferStatusUpdate; ui ContractOffer, ContractOfferResponse; paths `/contractOffers/...` | SIMPL-19829, 21924, 21928, 30959, 30960, 32505, 35660, 35692; BP7.1 to BP7.6 | contract offer (cm, ui, SIMPL-19933, 35660, 35692), contract offer presentation (cm, ui operation names), Contract Offer data (ui response), human readable contract data (ui CDM), Contract Offer (BP07 dynamic view) | proposed (D-006) |
| human-readable version | The rendering of the usage contract offer that the Consumer reads (resource description properties, policies, contract clauses), in HTML. | CDM:contract-ui-be:HumanReadableContractData.humanReadableData | cm and ui `ContractOffer.humanReadable` | SIMPL-30960/AC1 | humanReadable (schemas), humanReadableData (ui examples, CDM), human-readable contract offer (SIMPL-21966 Out of scope) | proposed (D-007) |
| offer hash | The hash calculated over the human-readable version. | none | cm and ui `ContractOffer.hash` | none | hashData (ui examples) | proposed (D-007). Not the same as the document hash of a Contract Clause document. |
| machine-readable usage contract offer | The usage contract offer in JSON format, created by the Provider's Contract Manager (SIMPL-19829/AC1). | CDM:contract-ui-be:HumanReadableContractData.contractData (meaning not stated) | ui examples `contractData: null`; no schema field | SIMPL-19829/AC1, AC2 | contract data (SIMPL-35660 'Get contract data stored in CM DB'), contractData | open (D-007) |
| usage contract offer request | The Consumer's request for a usage contract offer for a selected resource (BP7.1.1). | none (ad: EDCContractNegotiation starts it) | ad ContractNegotiationRequest; cm ContractAgreementCreate (create operation) | SIMPL-19824, 19829, 21924/AC2; BP7.1.1, BP7.2 | usage contract request (SIMPL-19824, 19829, BP07.01), Contract Offer Request (BP07 dynamic view) | proposed |
| contract negotiation | The connector process that starts with the offer request and ends in an agreement or a termination (BP07 dynamic view). | CDM:contract-manager-be:ContractNegotiation (external, no owner); CDM:contract-consumption-adapter-be:EDCContractNegotiation (owner: EDC Connector) | cm and ui path `{contractNegotiationId}`; ad ContractNegotiation, ContractNegotiationId | SIMPL-19824/AC6, 19933, 19934, 21924, 21966, 35994 | negotiation (SIMPL-21924), contract establishment process (SIMPL-19824, 19829, 21966) | proposed |
| contract negotiation ID | The identity of a contract negotiation, also used to address the usage contract offer. | CDM:contract-manager-be:ContractAgreement.contractNegotiationId | cm and ui path `{contractNegotiationId}`; `contractNegotiationId` in cm TransferConfirmationResponse, VerificationConfirmationResponse, ContractAgreementData, ContractAgreementCreate; ad ContractNegotiationId | SIMPL-30959/AC1, 30960/AC1, 21928/AC2, 35660, 35692 | usage contract offer identifier (SIMPL-21928/AC2), Contract negotiation ID (UI) | proposed (D-011) |
| contract offer ID | An offer reference stored with the usage contract. | CDM:contract-manager-be:ContractAgreement.contractOfferId | cm `contractOfferId` (ContractAgreementCreate, ContractAgreementData); ad `Dataset.offerId` | none | offerId (ad) | open (D-011: same offer as the contract negotiation ID or the connector's offer?) |
| contract definition | The connector's binding of an asset to an access policy and a contract policy (adapter CDM). | CDM:contract-manager-be:ContractDefinition (external); CDM:contract-consumption-adapter-be:EDCContractDefinition | cm path `{contractDefinitionId}`, `contractDefinitionId` in 4 schemas; ad ContractNegotiationRequest.contractDefinitionId | none | none | agreed (connector term, D-012) |
| resource description | The description of a resource published in the data space catalogue, with its access policies (BP07 Prerequisites, BP7.2). | CDM:contract-manager-be:Asset (external); ResourceDescription (Federated Catalogue, consent CDM) | cm `assetId` ('Contract asset Id'); ad `Dataset.assetId` | SIMPL-19824, 19829, 30959/AC1, 30960/AC1, 21924; BP07 | asset (cm, CDM), resource (SIMPL-21924), resource definition (SIMPL-35994/AC1) | proposed (D-013) |
| access policy | The rules in a resource description that decide whether a Consumer may access the resource (BP7.2.1). | CDM:contract-consumption-adapter-be:EDCPolicy (type ACCESS) | ad Policy (type ACCESS, USAGE) | SIMPL-19824/AC1, 21924/AC2, AC3, 35994/AC2; BP07.02 | contract access policies (SIMPL-21924) | proposed |
| existence check | The Provider's check whether the Consumer already has an active usage contract for the resource (BP7.2.2). | none | cm POST /agreements/{contractNegotiationId}/search, ContractSearchConfirmation; POST /agreements/search, ContractSearchResponse | SIMPL-19824/AC1 to AC6; BP07.03 | duplicate-contract check (SIMPL-19829/AC1), verify the existence of a usage contract (SIMPL-19824) | proposed (see F-001) |

### Signing, validation and storage

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| signed usage contract offer | The usage contract offer after the Consumer has signed it (BP7.5, BP7.6). | none | none | SIMPL-19933, 21966; BP7.5.2, BP7.6.1 | usage contract offer signed by the Consumer (SIMPL-19933), Consumer signed contract offer data (SIMPL-19933), signed offer (BP7.5.2) | proposed (D-017) |
| signed usage contract | The usage contract after both Consumer and Provider have signed it (BP7.7, BP7.8). | none (ContractAgreement with both signature dates) | cm ContractAgreementData.consumerSignatureDate, providerSignatureDate; GET /agreements/{contractAgreementId}/file | SIMPL-19927, 19934, 19938, 21948, 35994; BP7.7.2, BP7.7.3, BP7.8.1 | fully-signed usage contract (SIMPL-19927, 19938), final contract signed by both parties (SIMPL-19934/AC1), finalized contract (SIMPL-19934), finalised usage contract (BP07.07 with a different meaning, BP07.10) | open (D-017) |
| signing process | The backend flow that signs the offer (Consumer) or countersigns it (Provider) using the VC Issuer and the Signer Service. | none | cm POST .../issue ('Start the process of signing contract'); cm PATCH /contractOffers/{contractNegotiationId}/accept | SIMPL-19934, 21928, 35660 | countersign (SIMPL-19934), signing flow (SIMPL-21928) | agreed (order of steps differs, F-059) |
| validation | The automatic check of a signed usage contract offer (by the Provider) or signed usage contract (by the Consumer): signature, payload, credential, validity period. | none | none (no operation returns a validation result, F-013) | SIMPL-19933, 21948, 35994/AC3 to AC12; BP7.6.1, BP7.8.1 | verify (BP7.6 'verify if the usage contract offer is signed'), confirm (BP07.12 'Confirm usage contract') | proposed. "Verify" is kept for the access policy and existence checks (BP7.2) and for credential verification (cm PUT /verifications). |
| validation result | The persisted outcome of a validation. | none | none | SIMPL-19933/AC1 to AC10, 21948/AC1 to AC10, 35994 | successful, rejected or failed, pending (ACs); SUCCESS, REJECTED / FAILED, REJECTED / IGNORED, FAILED / PENDING_RETRY (SIMPL-21948 table) | proposed (values open, F-015, D-016) |
| rejection reason | The code that says why a validation failed. | none | none | SIMPL-19933/AC2 to AC6, AC9; SIMPL-21948/AC2 to AC6, AC9 | codes only in the SIMPL-21948 table (INVALID_PROVIDER_SIGNATURE and others) | agreed (codes for the Provider side open, F-012) |
| validity period | The time frame within which an offer or contract is valid. | CDM:contract-manager-be:VerifiableCredential.validFrom, validUntil (on the credential only) | none on the usage contract | SIMPL-19933/AC4, 21948/AC4, 35994/AC6 | allowed timeframe (same ACs); expiration date (SIMPL-30959/AC1) | open (is the expiration date the end of the validity period? F-016) |
| verifiable credential (VC) | A W3C verifiable credential, issued by a VC Issuer and held in a wallet. | CDM:contract-manager-be:VerifiableCredential (not marked external); CDM:issuer-service-be:VerifiableCredential (owner); CDM:wallet-service-be:Credential | cm VerifiableCredential, VerifyCredentialRequest | SIMPL-19927, 19934, 21928, 35660 | VC (6 stories), Credential (wallet CDM), W3C Verifiable Credentials (SIMPL-19927) | proposed (D-010) |
| usage contract VC | The VC that records a party's signature of a usage contract (BP07 dynamic view step 4). | as verifiable credential | cm POST .../issue (operationId CreateVerifiableCredential) | SIMPL-19934, 21928/AC2, 35660 | Signature VC (SIMPL-19934), signature credential (SIMPL-21928/AC2), Usage Contract VC (BP07 dynamic view) | proposed |
| digital wallet | The party's secure store for signed usage contracts and their VCs (SIMPL-19927, BP07 dynamic view). | CDM:wallet-service-be:Wallet (external to this component; not referenced in the Contract Manager CDM) | none | SIMPL-19927/AC1 to AC4, 19938/AC1 to AC4, 35660 | wallet service (SIMPL-35660), Wallet (BP07 dynamic view), secure storage location (SIMPL-19927 messages) | proposed (D-022) |

### Lifecycle

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| status (of a usage contract) | The lifecycle state shown in the contract manager UI. | CDM:contract-manager-be:ContractAgreement.status (ContractAgreementStatus, no values) | cm ContractAgreementData.status, ConfirmationResponse.status (other values) | SIMPL-30959, 30960, 31053 to 31118, 32505 | contract status (SIMPL-21948), contract negotiation state or status (SIMPL-19933, 19934) | open (D-001) |
| process status | The pending request or decision on a usage contract, shown next to its status. | none | none | SIMPL-30959, 30960, 31053 to 31117, 32505 | none (case varies: 'pending revocation' and 'Pending revocation') | agreed (term); values open (D-002, D-015) |
| offer status | The state of a usage contract offer. | CDM:contract-ui-be:HumanReadableContractData.status (no values) | cm ContractOffer.status, ContractOfferStatusUpdate.status; ui ContractOffer.status | SIMPL-32505, 35692 | Offer status (cm), status 'Pending' (SIMPL-32505) | open (D-004) |
| offer decision | The Consumer's accept or reject of a usage contract offer. | none | cm path `{operation}` [accept, reject]; ui path `{operation}` [ACCEPTED, REJECTED] | SIMPL-30960 user story, 32505, 35660/AC1, AC3; BP7.4.2 | approval (SIMPL-35660 AC titles), decision (SIMPL-35660 References), POST .../accept and .../reject (flow.puml) | proposed (D-004, F-057) |
| offer timeout | The time after which an undecided offer is closed (default 7 days, counted from the creation date). | none | ui ContractOffer.status description 'offer timeout (default 7 days)' | SIMPL-35692/AC1 to AC3 | configured timeout (SIMPL-35692) | agreed |
| revocation request | A request by either party to end a usage contract, with a reason, which the counter-party accepts or rejects. | none | none | SIMPL-31053/AC1 to AC7, 31076/AC1 to AC9 | request the revocation (SIMPL-31053) | agreed (no API, F-039) |
| revocation | The end of a usage contract after an accepted revocation request (status Revoked). | none (issuer CredentialStatusType REVOKED is a credential state) | none | SIMPL-31076/AC2, AC4 | none | agreed |
| suspension | The Provider's temporary removal of access under a usage contract, with a reason (status Suspended). | none (issuer CredentialStatusType SUSPENDED is a credential state) | none | SIMPL-31115/AC1 to AC7; BP10.05 | none | agreed |
| reactivation request | The Consumer's request, with a reason, to reactivate a suspended usage contract. | none | none | SIMPL-31116/AC1 to AC7 | request the reactivation (SIMPL-31116) | agreed |
| reactivation | The Provider's return of a suspended usage contract to Active. | none | none | SIMPL-31117/AC1 to AC6 | reactivate (SIMPL-31117) | agreed |
| termination | The Provider's ending of a usage contract when its termination conditions are met, with a reason (status Terminated). | none | none (cm StatusUpdate TERMINATED has another meaning, D-003) | SIMPL-31118/AC1 to AC7 | terminate an offer (SIMPL-35692, other meaning) | open (D-003) |
| reason | Free text a party gives for a revocation request, a rejection of it, a suspension, a reactivation request or a termination. | none | cm ContractOfferStatusUpdate.additionalInfo ('Additional info about status change') may be the same for offers | SIMPL-31053/AC3, AC4; 31076/AC3, AC6; 31115/AC2, AC4; 31116/AC2, AC4; 31118/AC2, AC4 | additionalInfo (cm) | proposed |
| contract consent assertion status | The status of the consent assertion of type CONTRACT linked to a usage contract. | external: ConsentAssertion.Status [ACTIVE, WITHDRAWN] (consent CDM, owner Consent Management) | none | SIMPL-31047/AC1 to AC4 | contract consent status (SIMPL-31047/AC1 to AC4) | proposed |
| usage contract statistics | The number of usage contracts per status, exposed for the Logging & Monitoring component. | none | none (GET /reporting/contractStatistics is not in the set, F-047) | SIMPL-34633/AC1 to AC4 | aggregated usage contract data (title), aggregated usage contract statistics (user story), contract statistics (AC2 to AC4) | proposed |

### Other objects

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| Contract Clause document | A document a Provider uploads to be referenced from a resource description, stored on the Provider side. | none | none (no upload operation, F-029) | SIMPL-28846/AC1 to AC6 | uploaded document, uploaded file (SIMPL-28846 'refer to the same physical artefact'), contract clauses (SIMPL-30960/AC1, BP10) | agreed |
| document metadata | The data returned after an upload: documentId, documentName, mediaType, hash, hashAlgorithm, document reference. | none | none | SIMPL-28846/AC2, AC4, AC5 | document reference / source reference (SIMPL-28846) | agreed |
| notification request | The message Contract Management hands to the Notification Service to email the Consumer about a failed validation. | none (Notification Service, no CDM in the set) | none (EmailNotification on a Kafka topic, SIMPL-21966) | SIMPL-21966/AC1 to AC6 | request/event (SIMPL-21966 Expected flow), EmailNotification message (Technical Notes) | proposed |
| correlationId | The id that traces one flow across logs and messages. | none | ad TransferProcess.correlationId (another flow) | SIMPL-21966/AC1, AC3 to AC5 | none | agreed |

### Neighbour components (names only)

| Term | Definition | CDM class | API schema(s) and field(s) | Stories and ACs | Synonyms found (where) | Status |
|---|---|---|---|---|---|---|
| Contract Manager | The backend that manages the contract lifecycle, offer templates and agreement persistence (BP07 dynamic view). | n/a | cm | most stories | Contract backend (flow.puml), Provider or Consumer Contract Manager (SIMPL-19933, 21948), Contract Management (SIMPL-21966) | proposed (D-022) |
| Contract UI backend | The backend of the contract manager UI that holds the offer presentation and the Consumer's decision. | n/a | ui | SIMPL-35660, 35692 | Contract-ui backend (flow.puml), UI / BFF (SIMPL-21928) | proposed (D-022) |
| connector | The component that runs the contract negotiation control plane on both sides (BP07 dynamic view). | owner of EDC classes in the adapter CDM | ad; cm info 'Dataspace connector' | SIMPL-19824, 19829, 35660, 35692 | EDC, EDC connector, EDC Connector, Provider Connector, Dataspace connector | proposed (D-022) |
| VC Issuer | The service that issues verifiable credentials (BP07 dynamic view). | CDM:issuer-service-be:Issuer | none | SIMPL-19934, 35660 | VC Issuer Service, VC issuer (SIMPL-19934), credential issuing services (SIMPL-21928) | proposed (D-022) |
| Signer Service | The service that signs the usage contract VC (BP07 dynamic view). | CDM:signer-service-be:Signer, Signature | none | SIMPL-19934, 35660 | Digital Signature Service (SIMPL-19934) | proposed (D-022, F-059) |
| Notification Service | The SIMPL service that sends email notifications. | none in the set | none | SIMPL-21966 | SIMPL Notification Service | agreed |
| consent manager | The component where a Provider changes a contract consent assertion. | consent-management-be CDM | none | SIMPL-31047/AC2, AC3 | consent manager UI (SIMPL-31047/AC3) | agreed |

## Value sets

Columns: the value in the CDM, in each API enum, in the ACs (with ids) and as the UI label. "none" means the source has no value for this state. Proposed values are not given: they depend on D-001, D-003 and D-004.

### Usage contract: status

| State (working name) | CDM (ContractAgreementStatus) | cm ContractAgreementData.status, ConfirmationResponse.status | cm StatusUpdate.status | ACs | UI label |
|---|---|---|---|---|---|
| request received, negotiation started | none | INITIATED | none | SIMPL-34633/AC1 (INITIATED) | none |
| offer created | none | CREATED | none | SIMPL-34633/AC1 (CREATED); SIMPL-21924/AC2 'In progress' (meaning not stated) | Pending (SIMPL-30959/AC1, SIMPL-32505/AC1) |
| signing in progress | none | FINALIZING | none | SIMPL-34633/AC1 (FINALIZING) | none |
| signed by both | none | FINALIZED | FINALIZED | SIMPL-19934/AC1 'Finalized'; SIMPL-34633/AC1 | Active? (not stated, D-001) |
| active | none | none | none | SIMPL-31053/AC1, 31115/AC1, 31117/AC2, 31076/AC3, AC5 | Active |
| suspended | none | none | none | SIMPL-31115/AC2, AC3; 31116; 31117 | Suspended |
| revoked | none | none | none | SIMPL-31076/AC2, AC4; 31118/AC1 | Revoked |
| terminated by the Provider | none | none | none | SIMPL-31118/AC2, AC3 | Terminated |
| negotiation ended without agreement | none | TERMINATED | TERMINATED | SIMPL-34633/AC1 (TERMINATED, meaning not stated) | none (D-003) |

### Usage contract: process status

All values come from the UI stories; no CDM attribute or API field exists (D-002, D-016).

| State | CDM | API | ACs | UI label |
|---|---|---|---|---|
| no open request | none | none | SIMPL-31053/AC1, 31115/AC1, 31116/AC1, 31117/AC1, 32505/AC4 | Empty |
| offer accepted by the Consumer | none | cm ContractOffer.status APPROVED; ui ContractOffer.status ACCEPTED | SIMPL-32505/AC2 | Accepted |
| revocation requested, seen by the requester | none | none | SIMPL-31053/AC3 | Revocation requested |
| revocation requested, seen by the counter-party | none | none | SIMPL-31053/AC5; 31076/AC1 to AC3, AC6 to AC9 | Pending revocation (SIMPL-30959: 'pending revocation') |
| reactivation requested, seen by the Consumer | none | none | SIMPL-31116/AC2 | Reactivation requested |
| reactivation requested, seen by the Provider | none | none | SIMPL-31116/AC3 | Pending reactivation (SIMPL-30959: 'pending reactivation') |

### Usage contract offer: offer status

| State | CDM (cm: ContractOffer external, no values; ui: HumanReadableContractData.status, no values) | cdm.puml (next to ui API) | cm ContractOffer.status, ContractOfferStatusUpdate.status | ui ContractOffer.status | ACs | UI label |
|---|---|---|---|---|---|---|
| created, awaiting decision | none | CREATED (default) | CREATED | CREATED | SIMPL-35692/AC1, AC2 ('pending contract offer') | Pending, process status Empty (SIMPL-32505/AC1) |
| accepted by the Consumer | none | ACCEPTED | APPROVED | ACCEPTED | SIMPL-32505/AC2; SIMPL-35660/AC1 (accept) | Pending, process status Accepted |
| rejected by the Consumer | none | REJECTED | REJECTED | REJECTED | SIMPL-35660/AC3 (reject) | none (no UI story, F-036) |
| closed after the offer timeout | none | none | none | TERMINATED | SIMPL-35692/AC1, AC4 | Terminated (SIMPL-35692/AC4) |
| finalised | none | none | none | none | SIMPL-35692/AC3 ('already finalised') | none (F-051) |

### Usage contract offer: offer decision

| Decision | CDM | cm `{operation}` | ui `{operation}` | flow.puml | ACs | UI label |
|---|---|---|---|---|---|---|
| accept | none | accept | ACCEPTED | POST .../accept | SIMPL-35660/AC1; SIMPL-32505/AC1, AC2 | button to accept |
| reject | none | reject | REJECTED | POST .../reject | SIMPL-35660/AC3; SIMPL-35692 Technical Description (.../reject) | none |

### Validation result and rejection reason

| Value | CDM | API | ACs | SIMPL-21948 table | UI label |
|---|---|---|---|---|---|
| successful | none | none | SIMPL-19933/AC1, 21948/AC1, 35994/AC3 | SUCCESS | none |
| rejected or failed | none | none | SIMPL-19933/AC2 to AC6, AC9; 21948/AC2 to AC6, AC9 | REJECTED / FAILED | none |
| duplicate ignored | none | none | SIMPL-19933/AC7, 21948/AC7 ('not processed as a new successful validation') | REJECTED / IGNORED | none |
| technical error | none | none | SIMPL-19933/AC8, 21948/AC8 ('failed or remains pending') | FAILED / PENDING_RETRY | none |

Rejection reasons (SIMPL-21948 only; SIMPL-19933 gives words, not codes): INVALID_PROVIDER_SIGNATURE, PAYLOAD_INTEGRITY_MISMATCH, CONTRACT_VALIDITY_ISSUE, PROVIDER_CREDENTIAL_TRUST_ISSUE, SCHEMA_OR_CONTENT_VALIDATION_FAILURE, DUPLICATE_OR_REPLAYED_SUBMISSION, TECHNICAL_VALIDATION_ERROR, MISSING_CONTRACT_DATA. No CDM or API value.

### Values owned by neighbours (for reference)

| Value set | Owner (CDM) | Values | Used by this component |
|---|---|---|---|
| ConsentAssertion.Status | consent-management-be | ACTIVE, WITHDRAWN | shown as the contract consent assertion status (SIMPL-31047) |
| CredentialStatusType | issuer-service-be | ACTIVE, REVOKED, SUSPENDED | not referenced; same words as the usage contract status. Whether a revoked or suspended usage contract also revokes or suspends its VC is not stated. |
| NegotiationState | contract-consumption-adapter-be (EDC) | INITIAL, REQUESTED, OFFERED, ACCEPTED, AGREED, VERIFIED, FINALIZED, TERMINATED | the cm agreement status shares FINALIZED and TERMINATED (D-012) |
| ValidationStatus | signer-service-be | VALID, INVALID, INDETERMINATE | not referenced |

## Totals

| Status | Terms |
|---|---|
| agreed | 15 |
| proposed | 29 |
| open | 9 |
| total | 53 |
