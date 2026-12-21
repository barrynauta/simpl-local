# Glossary (final for the build): Contract Management

Step 30, 18 Dec 2026. Decided from the draft glossary of step 23b ([../validation/glossary.md](../validation/glossary.md)) and the decisions in [decisions.md](./decisions.md). Code, API documentation, tests and log messages use the term in the first column. Retired synonyms are not used in the build. All entries are provisional until the spec owners confirm them (D35).

API: `cm` = contract-manager-be, `ui` = contract-ui-be. "new" marks a field or operation added by the decisions (D36).

## Parties and roles

| Term | Definition | CDM class | API names | Retired synonyms |
|---|---|---|---|---|
| Consumer | The party that seeks access to a resource from a Provider. | external: Participant (Identity Provider), role CONSUMER; cm CDM Consumer (external) | cm `consumerId`; new `consumerName`; side value `CONSUMER` | Consumer end user, Consumer user, Consumer User (use "Consumer user" only for a person acting) |
| Provider | The party that offers the resource. | external: Participant, role PROVIDER; cm CDM Provider (external) | cm `providerId`; new `providerName`; side value `PROVIDER` | Provider user (only for a person acting) |
| counter-party | The other party of a usage contract, seen from the side that acts. | none (role in a lifecycle request) | new `requestedBy: COUNTERPARTY`; new operation `.../lifecycleMessages` | counter-Party, requesting Participant (use "requester"), Participant |
| side | Whether this instance holds the usage contract as Provider or as Consumer (D2). | owned: attribute of the usage contract | new `side`: PROVIDER, CONSUMER | none |
| CONTRACT_READ | The role that allows a user to read usage contracts and offers (D26). | none (Keycloak realm role) | token claim `realm_access.roles` | role authorising the management of usage contracts (read part) |
| CONTRACT_WRITE | The role that allows a user to read and to change usage contracts and offers, and to upload Contract Clause documents (D26). | none (Keycloak realm role) | token claim `realm_access.roles` | role authorising contract management, role authorising catalogue search and contract management (contract part), role authorising the management of usage contracts and consent (contract part) |

## The usage contract and its parts

| Term | Definition | CDM class | API names | Retired synonyms |
|---|---|---|---|---|
| usage contract | The business object between a Consumer and a Provider for one resource, from the first request this component sees until it ends; the aggregate root (D2). | CDM:contract-manager-be:ContractAgreement (to be renamed UsageContract) | new schema `UsageContract`, paths `/usageContracts`; connector-facing `ContractAgreementData` | contract agreement (outside connector-facing schemas), Usage Contract Agreement, contract |
| contract negotiation ID | The identity of the usage contract in every API of this component, and of its offer (D2). | ContractAgreement.contractNegotiationId | path `{contractNegotiationId}`, field `contractNegotiationId` | usage contract offer identifier, Contract negotiation ID (UI label only) |
| contract agreement ID | The connector's agreement reference, an attribute of the usage contract set at create (D2). | ContractAgreement.contractAgreementId | cm path `{contractAgreementId}`, field `contractAgreementId` | usage contract ID, contractId (adapter) |
| contract offer ID | The connector's offer reference, an attribute only (D2). | ContractAgreement.contractOfferId | cm `contractOfferId` | offerId (adapter) |
| contract definition | The connector's binding of an asset to its policies; connector term, external. | ContractDefinition (external, owner connector) | cm `contractDefinitionId` | none |
| resource description | The catalogue description of the resource the usage contract covers. `assetId` holds its id (D4). | external: ResourceDescription (Federated Catalogue); cm CDM Asset | new `resourceDescriptionId`, `resourceName`; connector-facing `assetId` | asset (outside connector-facing operations), resource definition, resource |
| usage contract offer | The offer the Provider creates for the Consumer's request, which the Consumer reviews, accepts or rejects (D9). | ContractOffer (owned by Contract Management, D3) | cm and ui `ContractOffer`, paths `/contractOffers` | contract offer presentation, Contract Offer data, HumanReadableContractData, Contract Offer |
| machine-readable usage contract offer | The JSON form of the usage contract offer sent to the connector after create (D12). | part of ContractOffer | payload of notification `OFFER_CREATED` | contract data, contractData |
| human-readable version | The HTML rendering of the usage contract offer the Consumer reads, limited to the allow list of D30. | ContractOffer.humanReadable | `humanReadable` | humanReadableData, human readable contract data |
| offer hash | Lowercase hex SHA-256 of the UTF-8 human-readable version (D17). | ContractOffer.hash | `hash`; in the usage contract VC `offerHash` | hashData |
| usage contract offer request | The Consumer's request for a usage contract offer for a resource. | none (connector) | none in this component | usage contract request, Contract Offer Request |
| contract negotiation | The connector process from the request to agreement or termination; external. | ContractNegotiation (external, owner connector) | `contractNegotiationId` | negotiation, contract establishment process |
| existence check | The Provider's check that the Consumer has no active usage contract for the resource (D11). | none | cm POST `/agreements/{contractNegotiationId}/search`, `activeContractFound` | duplicate-contract check, verify the existence of a usage contract |
| access policy | The rules of a resource description that decide whether a Consumer may request it; checked outside this component. | external (EDCPolicy, type ACCESS) | none | contract access policies |
| expiration date | The end of the usage contract's validity: validUntil of the Provider's usage contract VC (D17). | owned: attribute of the usage contract | new `expirationDate` | none |

## Signing, validation and storage

| Term | Definition | CDM class | API names | Retired synonyms |
|---|---|---|---|---|
| signed usage contract offer | The Consumer's usage contract VC: the offer with the Consumer's signature only (D10). | external VC, linked to the usage contract | body of PUT `/verifications/{contractNegotiationId}` on the Provider side | Consumer signed contract offer data, signed offer, finalised usage contract (BP07.07) |
| signed usage contract | The Provider's usage contract VC that countersigns the signed usage contract offer: both signatures (D10). | external VC, linked to the usage contract | body of PUT `/verifications/...` on the Consumer side; GET `/agreements/{contractAgreementId}/file`; notification `USAGE_CONTRACT_SIGNED` | fully-signed usage contract, final contract signed by both parties, finalized contract |
| verifiable credential (VC) | A W3C verifiable credential (Data Model 2.0), issued by a VC Issuer and held in a wallet; external (D3, D17). Used in the build only as 'usage contract VC' when it records a signature. | external: VerifiableCredential (owner VC Issuer); wallet CDM Credential | cm `VerifiableCredential`, `VerifyCredentialRequest` | Credential (outside the wallet API), W3C Verifiable Credentials |
| usage contract VC | A W3C VC (Data Model 2.0) that records one party's signature of the usage contract (D17). | external: VerifiableCredential (owner VC Issuer) | cm `VerifiableCredential`, `VerifyCredentialRequest` | Signature VC, signature credential, Usage Contract VC |
| signing | The backend flow in which the VC Issuer issues a usage contract VC and the Signer Service signs it (D14, D18). | none | cm PATCH `/contractOffers/{id}/accept` (Consumer), POST `.../issue` (Provider) | countersign (use "Provider signing"), signing flow, approval |
| validation | The automatic check of a received usage contract VC: data, content, integrity, validity, trust, signature (D16, D17). | owned: part of the usage contract | cm PUT `/verifications/{contractNegotiationId}` | verify (kept only for the existence check and access policy), confirm |
| validation result | The stored outcome of a validation (D16). | owned | new `validation.result`: PENDING, SUCCESS, REJECTED, FAILED | successful, rejected or failed, IGNORED, PENDING_RETRY |
| rejection reason | The code that says why a validation did not succeed (D16). | owned | new `validation.rejectionReason` | free-text reasons |
| validity period | validFrom to validUntil of a usage contract VC, with 60 s tolerance (D17). | external VC attributes | `validFrom`, `validUntil` | allowed timeframe |
| trusted issuer | A credential issuer whose DID is in the configured trust list (D17). | none (configuration) | none | trust chain, credential or trust chain |
| wallet | The party's store for usage contract VCs; external (D19). | external: Wallet (owner wallet service) | none | digital wallet, wallet service, secure storage location (kept only in the three error messages) |

## Lifecycle

| Term | Definition | CDM class | API names | Retired synonyms |
|---|---|---|---|---|
| establishment status | The state of the usage contract while it is being established (D5, table below). | owned: usage contract attribute | new `establishmentStatus`; connector-facing `status` of ContractAgreementData and ConfirmationResponse | contract negotiation state, negotiation status |
| lifecycle status | The state of the usage contract as Consumer and Provider see it (D5, table below). | owned: usage contract attribute | new `lifecycleStatus` | status (of a usage contract) without qualifier, contract status |
| process status | The open request or decision on a usage contract, seen from this side (D5, D7). | owned | new `processStatus` | none |
| offer status | The state of the usage contract offer (D5, D8). | owned: ContractOffer.status | cm and ui `ContractOffer.status`; cm `ContractOfferStatusUpdate.status`; new `offerStatus` | Offer status 'Pending' |
| offer decision | The Consumer's accept or reject of the usage contract offer (D8, D14). | none | ui PATCH `{operation}` ACCEPTED, REJECTED; cm PATCH `{operation}` accept, reject; new availableActions ACCEPT_OFFER, REJECT_OFFER | approval, POST .../accept |
| offer timeout | The time after which an undecided offer is terminated (default P7D, from createdDate, age >= timeout) (D15). | none (configuration) | none | configured timeout |
| lifecycle action | A change a user asks for on an agreed usage contract (D7, D22). | owned: lifecycle request | new POST `/usageContracts/{id}/actions`, `action` | none |
| revocation request | A request by either party, with a reason, to end the usage contract; the counter-party accepts or rejects it. | owned: lifecycle request | `REQUEST_REVOCATION`, `ACCEPT_REVOCATION`, `REJECT_REVOCATION` | request the revocation |
| suspension | The Provider's temporary removal of access, with a reason. | owned | `SUSPEND`, lifecycleStatus `SUSPENDED` | none |
| reactivation request | The Consumer's request, with a reason, to reactivate a suspended usage contract. | owned | `REQUEST_REACTIVATION` | request the reactivation |
| reactivation | The Provider's return of a suspended usage contract to ACTIVE. | owned | `REACTIVATE` | reactivate |
| termination | The Provider's ending of an agreed usage contract, with a reason (lifecycleStatus TERMINATED with establishmentStatus FINALIZED). | owned | `TERMINATE` | terminate an offer (that is the offer timeout) |
| reason | Free text, 1 to 1000 characters, given with a lifecycle action. | owned | `reason`; new `lastRequest.reason`; cm `ContractOfferStatusUpdate.additionalInfo` is a different field (status note from the Provider side) | none |
| available actions | The actions the calling user may perform now on a usage contract (D21). | none (derived) | new `availableActions` | none |
| contract consent assertion | The consent assertion of type CONTRACT linked to a usage contract; external (D23). | external: ConsentAssertion (owner Consent Management) | new `consentAssertion` {consentAssertionId, status, manageUrl} | none |
| contract consent assertion status | The status of the contract consent assertion, read live from Consent Management: ACTIVE or WITHDRAWN (D23). | external: ConsentAssertion.Status | new `consentAssertion.status` | contract consent status |
| usage contract statistics | The number of usage contracts per establishment status (D24). | none | new GET `/reporting/contractStatistics`, `usageContractsByStatus` | aggregated usage contract data, contract statistics |

## Other objects

| Term | Definition | CDM class | API names | Retired synonyms |
|---|---|---|---|---|
| Contract Clause document | A document a Provider uploads to be referenced from a resource description, stored on the Provider side (D25). | owned (to be added to the CDM) | new POST `/contractClauseDocuments` | uploaded document, uploaded file |
| document metadata | The data returned after an upload (D25). | owned | `documentId`, `documentName`, `mediaType`, `hash`, `hashAlgorithm`, `documentReference` | source reference |
| email notification | The message handed to the Notification Service after a REJECTED Provider-side validation (D20). | external (Notification Service) | Kafka `EmailNotification` | notification request, request/event |
| connector notification | A typed callback from the Contract Manager to the connector (D13). Types: EXISTENCE_CHECK_COMPLETED, OFFER_CREATED (with humanReadable and hash, D38), USAGE_CONTRACT_OFFER_SIGNED (Consumer's VC, D39), USAGE_CONTRACT_SIGNED (Provider's VC), USAGE_CONTRACT_CONFIRMED (D40), VALIDATION_FAILED (D41), NEGOTIATION_TERMINATED. | none | POST `{CONNECTOR_URL}/notifications/{contractNegotiationId}` | notify EDC |
| Consumer confirmation | The Consumer side's successful validation and storage of the signed usage contract, sent back as USAGE_CONTRACT_CONFIRMED and applied on the Provider side by PATCH .../status FINALIZED (D40). | none | PATCH `/agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status` FINALIZED | confirm (BP07.12) |
| establishment timeout | The time after which an establishment that does not progress is terminated by the Contract Manager (default P8D from lastUpdatedDate, D41). | none (configuration) | `ESTABLISHMENT_TIMEOUT`; reason `ESTABLISHMENT_TIMEOUT` | none |
| sender | The participant that sends an inbound lifecycle message; must be the counter-party of the record (D44). | none | new `senderId` | none |
| correlation id | The id that traces one flow across calls, messages and logs (E7). | none | header `X-Correlation-Id`, problem field `correlationId` | correlationId (as a word in prose) |

## Neighbour components

| Term | Definition | Retired synonyms |
|---|---|---|
| Contract Manager | The service contract-manager-be: owns the usage contract. | Contract backend, Contract Management (for the service), Provider or Consumer Contract Manager (say "Contract Manager on the Provider side") |
| Contract UI backend | The service contract-ui-be: offer presentation and timeout. | Contract-ui backend, UI / BFF |
| connector | The Eclipse EDC control plane on each side. | EDC, EDC connector, Provider Connector, Dataspace connector |
| VC Issuer | Issues usage contract VCs. | VC Issuer Service, credential issuing services |
| Signer Service | Signs usage contract VCs and verifies their proofs. | Digital Signature Service |
| wallet | Stores usage contract VCs. | digital wallet, wallet service |
| Notification Service | Sends the email. | SIMPL Notification Service |
| Consent Management | Holds consent assertions; its UI is where a Provider changes one. | consent manager |
| participant directory | Gives a participant's contact email (stub in this run, D20). | participant context |

## State tables

### Establishment status (`establishmentStatus`; connector-facing `status`)

| Value | Meaning | Provider side reached by | Consumer side reached by | Final |
|---|---|---|---|---|
| INITIATED | Request received, existence check done | existence check (D11) | not used | no |
| CREATED | Usage contract offer created or received | create (D12) | offer received (D12) | no |
| FINALIZING | Signing, validation or the Consumer confirmation in progress | signed usage contract offer received (D16); stays FINALIZING after Provider signing until the Consumer confirms (providerSignatureDate set, D40) | Consumer accept and signing (D14) | no |
| FINALIZED | Signed by both and confirmed | PATCH .../status FINALIZED after the Consumer confirmation, only with providerSignatureDate set (D40) | validation SUCCESS and wallet store (D16, D19), then USAGE_CONTRACT_CONFIRMED (D40) | yes |
| TERMINATED | Establishment ended without agreement | active contract found, validation REJECTED (also EXISTING_USAGE_CONTRACT, D47), PATCH .../status TERMINATED (Consumer reject, timeout or rejection of the signed usage contract, D40, D41), establishment timeout (D41) | reject, offer timeout, validation REJECTED, PATCH .../status TERMINATED, establishment timeout (D41) | yes |

API mapping: SIMPL-19934 "Finalized" = FINALIZED. SIMPL-34633 counts these values. Changed by D40: the Provider's signing (SIMPL-19934, POST .../issue) leaves FINALIZING; the Provider side is FINALIZED and ACTIVE only after the Consumer confirmation.

### Lifecycle status (`lifecycleStatus`)

| Value | UI label | Meaning | Reached by |
|---|---|---|---|
| PENDING | Pending | Being established | establishmentStatus INITIATED, CREATED or FINALIZING |
| ACTIVE | Active | Agreed and in force | establishmentStatus FINALIZED (Provider side: after the Consumer confirmation, D40); REJECT_REVOCATION; REACTIVATE |
| SUSPENDED | Suspended | Access removed for now by the Provider | SUSPEND |
| REVOKED | Revoked | Ended by an accepted revocation request | ACCEPT_REVOCATION |
| TERMINATED | Terminated | Ended: before agreement (establishmentStatus TERMINATED) or by the Provider (establishmentStatus FINALIZED) | establishmentStatus TERMINATED; TERMINATE |

Retired labels: "In progress" (SIMPL-21924) = PENDING.

### Process status (`processStatus`)

| Value | UI label | Meaning | Allowed with lifecycleStatus |
|---|---|---|---|
| NONE | Empty (blank cell) | No open request or decision | any |
| ACCEPTED | Accepted | The Consumer accepted the offer | PENDING (Consumer side) |
| REVOCATION_REQUESTED | Revocation requested | This side asked to revoke | ACTIVE |
| REVOCATION_PENDING | Pending revocation | The counter-party asked to revoke; this side must respond | ACTIVE |
| REACTIVATION_REQUESTED | Reactivation requested | The Consumer asked to reactivate (Consumer side) | SUSPENDED |
| REACTIVATION_PENDING | Pending reactivation | The Consumer asked to reactivate (Provider side) | SUSPENDED |

Labels are written with a capital first letter only ("Pending revocation"); SIMPL-30959's lower-case forms are the same values.

### Lifecycle actions (D7)

| Action | Who | From (lifecycle/process) | Acting side after | Counter-party after | Reason |
|---|---|---|---|---|---|
| REQUEST_REVOCATION | either | ACTIVE/NONE | ACTIVE/REVOCATION_REQUESTED | ACTIVE/REVOCATION_PENDING | required |
| ACCEPT_REVOCATION | side holding REVOCATION_PENDING | ACTIVE/REVOCATION_PENDING | REVOKED/NONE | REVOKED/NONE | optional |
| REJECT_REVOCATION | side holding REVOCATION_PENDING | ACTIVE/REVOCATION_PENDING | ACTIVE/NONE | ACTIVE/NONE | required |
| SUSPEND | Provider | ACTIVE/NONE | SUSPENDED/NONE | SUSPENDED/NONE | required |
| REQUEST_REACTIVATION | Consumer | SUSPENDED/NONE | SUSPENDED/REACTIVATION_REQUESTED | SUSPENDED/REACTIVATION_PENDING | required |
| REACTIVATE | Provider | SUSPENDED/NONE or SUSPENDED/REACTIVATION_PENDING | ACTIVE/NONE | ACTIVE/NONE | optional |
| TERMINATE | Provider | ACTIVE or SUSPENDED, any process status | TERMINATED/NONE | TERMINATED/NONE | required |

Anything else: 409. An inbound lifecycle message whose senderId is not the counter-party, or whose sender's role may not take the action, answers 403 (D44). Lifecycle changes are user-driven only in this release (D45). Offer actions in `availableActions`: ACCEPT_OFFER and REJECT_OFFER (Consumer, PENDING, offerStatus CREATED), performed through the UI backend PATCH. UPDATE_CONSENT: Provider, consent assertion present.

### Offer status

| State | Contract Manager (domain, new `offerStatus`) | cm wire enum (`ContractOffer.status`, `ContractOfferStatusUpdate.status`) | ui `ContractOffer.status` | UI label |
|---|---|---|---|---|
| created, awaiting decision | CREATED | CREATED | CREATED | Pending, process Empty |
| accepted by the Consumer | ACCEPTED | APPROVED | ACCEPTED | Pending, process Accepted |
| rejected by the Consumer | REJECTED | REJECTED | REJECTED | Terminated |
| timed out | REJECTED | REJECTED | TERMINATED | Terminated |

"Pending offer" (SIMPL-35692) = ui CREATED. "Finalised" offer (SIMPL-35692/AC3) = ui ACCEPTED (never timed out). flow.puml POST .../accept and .../reject are retired.

### Offer decision

| Decision | ui PATCH `{operation}` | cm PATCH `{operation}` | connector call |
|---|---|---|---|
| accept | ACCEPTED | accept | POST /signed/{contractNegotiationId}/true |
| reject | REJECTED | reject | POST /signed/{contractNegotiationId}/false |

The ui PATCH answers 200 with {contractNegotiationId, status} (D54). While an accept chain runs, a second accept or reject of the same offer answers 409 (D42).

### Validation result and rejection reason (D16, D17)

| Result | Meaning | Reasons | Effect |
|---|---|---|---|
| PENDING | Validation running | none | none |
| SUCCESS | All checks passed | none | Provider: signing (D18), stays FINALIZING until the Consumer confirms (D40); Consumer: wallet store, FINALIZED, USAGE_CONTRACT_CONFIRMED (D40) |
| REJECTED | A business check failed | MISSING_CONTRACT_DATA, SCHEMA_OR_CONTENT_VALIDATION_FAILURE, PAYLOAD_INTEGRITY_MISMATCH (Provider side also offerHash, D38), CONTRACT_VALIDITY_ISSUE, CONSUMER_CREDENTIAL_TRUST_ISSUE / PROVIDER_CREDENTIAL_TRUST_ISSUE, INVALID_CONSUMER_SIGNATURE / INVALID_PROVIDER_SIGNATURE, EXISTING_USAGE_CONTRACT (Provider side only, D47) (first failing check, in this order) | establishmentStatus TERMINATED; NEGOTIATION_TERMINATED to the connector; Provider side: email notification; Consumer side: the Provider's connector then terminates the Provider side (D40) |
| FAILED | A technical error (dependency, wallet store on the Consumer side) | TECHNICAL_VALIDATION_ERROR | VALIDATION_FAILED to the connector (D41); the caller may submit again; the establishment timeout ends it (D41) |

The CONSUMER_ names apply on the Provider side (SIMPL-19933), the PROVIDER_ names on the Consumer side (SIMPL-21948). A duplicate or replayed submission is refused with 409 and logged as DUPLICATE_OR_REPLAYED_SUBMISSION; it is not stored as a result. Retired: IGNORED, PENDING_RETRY, "rejected or failed".

### Values owned by neighbours

| Value set | Owner | Values | Use here |
|---|---|---|---|
| ConsentAssertion.Status | Consent Management | ACTIVE, WITHDRAWN | `consentAssertion.status` |
| credential status | VC Issuer | ACTIVE, REVOKED, SUSPENDED | trust check: only ACTIVE passes. A suspended or revoked usage contract does not change its VC. |
| ValidationStatus | Signer Service | VALID, INVALID, INDETERMINATE | VALID passes, INVALID gives INVALID_*_SIGNATURE, INDETERMINATE gives FAILED |
| NegotiationState | connector | INITIAL to TERMINATED | not used; the connector-facing `status` uses the establishment status values |

## Totals

| Group | Terms |
|---|---|
| Parties and roles | 6 |
| Usage contract and parts | 16 |
| Signing, validation and storage | 11 |
| Lifecycle | 18 |
| Other objects | 8 |
| Neighbour components | 9 |
| total | 68 |

Updated after steps 21 and 22 (18 Dec 2026): terms verifiable credential (VC), contract consent assertion status, Consumer confirmation, establishment timeout and sender added; the establishment status, validation result and offer decision tables follow D40, D41, D42, D47 and D54.

All 38 terms that the draft marked `proposed` or `open` have a decided term here; the 15 `agreed` terms are kept.
