# Domain review (step 23b): contract-management

18 Dec 2026. A fresh reviewer read the input set of 18 Dec 2026 (`specs/`), `sources.yaml`, the inventory and its review, the 23a checks, the 20b findings, the CDMs named in `sources.yaml` (own: contract-manager-be, contract-ui-be, contract-consumption-adapter-be; context: signer-service-be, wallet-service-be, issuer-service-be, consent-management-be), the CDM register and both rule files. Findings are in [`domain-findings.json`](./domain-findings.json) (D-001 to D-024), the draft glossary in [`glossary.md`](./glossary.md). 20b findings are referred to by id (F-nnn) and not repeated.

## Summary

The component has a clear core vocabulary in its business process and stories ("usage contract", "usage contract offer", Consumer, Provider), and the adapter and consent CDMs give good examples of ownership tables. The gaps sit where the stories meet the APIs: the usage contract has two unrelated status sets, the offer has a different status set in each source, and several words (TERMINATED, Pending, finalised) name more than one thing. The CDMs are short, not yet approved, and mostly silent on states.

24 findings: 7 blockers, 11 major, 6 minor.

| Rule | Blocker | Major | Minor | Total |
|---|---|---|---|---|
| DDD-01 one term per concept | 1 | 0 | 2 | 3 |
| DDD-02 one concept per term | 1 | 1 | 0 | 2 |
| DDD-03 glossary | 0 | 1 | 0 | 1 |
| DDD-04 same value sets | 2 | 0 | 0 | 2 |
| DDD-05 UI label mapping | 0 | 1 | 0 | 1 |
| DDD-06 API objects map to CDM | 1 | 0 | 1 | 2 |
| DDD-08 attributes map to CDM | 1 | 0 | 0 | 1 |
| DDD-09 one identity name | 0 | 1 | 0 | 1 |
| DDD-11 aggregate roots | 0 | 0 | 1 | 1 |
| DDD-12 lifecycle defined once | 1 | 0 | 0 | 1 |
| DDD-13 external concepts | 0 | 2 | 0 | 2 |
| DDD-14 own language at the boundary | 0 | 2 | 0 | 2 |
| DDD-15 context map | 0 | 0 | 1 | 1 |
| MSV-01 one owner per concept | 0 | 1 | 0 | 1 |
| DATA-06 associations, not attributes | 0 | 0 | 1 | 1 |
| DATA-07 status values in the CDM | 0 | 1 | 0 | 1 |
| DATA-29 CDM and API from one source | 0 | 1 | 0 | 1 |
| **Total** | **7** | **11** | **6** | **24** |

### The 5 findings with most impact

1. **D-001** (blocker, DDD-04). The usage contract has two status sets with no shared value: INITIATED to TERMINATED in the API, Pending, Active, Suspended, Revoked, Terminated in the UI stories, plus 'In progress' and 'Finalized'. Every lifecycle story, the overview and the statistics depend on the answer.
2. **D-005** (blocker, DDD-01). "Usage contract" in the stories includes the offer stage; ContractAgreement in the CDM starts at agreement. This decides what one row of the overview is.
3. **D-004** (blocker, DDD-04). The offer state set is different in each of five sources, and the Consumer's yes is APPROVED in one API and ACCEPTED in the other.
4. **D-002** (blocker, DDD-12). No state model with transitions exists; one revocation request has two names depending on the viewer, and nothing says what makes a Pending contract Active.
5. **D-003** (blocker, DDD-02). TERMINATED means three things (failed negotiation, timed-out offer, contract ended by the Provider), and the statistics count it without saying which.

## Blockers and their questions

| Id | Rule | Finding in one line | Question for the spec owners |
|---|---|---|---|
| D-001 | DDD-04 | Two unrelated status sets for the usage contract, no CDM values. | Is the state of a usage contract one attribute or two, and which values does ContractAgreementStatus hold? |
| D-002 | DDD-12 | Lifecycle transitions are defined nowhere; side-relative process status names; no Pending to Active trigger. | Where is the state model of the usage contract written down, and is 'Revocation requested' the same state as 'Pending revocation' seen from the other side? |
| D-003 | DDD-02 | TERMINATED and Pending each name several things. | Should a timed-out offer, a failed negotiation and a contract the Provider ended carry different values, and which one does the statistics value TERMINATED count? |
| D-004 | DDD-04 | Offer status differs in CDM, cdm.puml, both APIs and the ACs; APPROVED against ACCEPTED. | Which single value set does the usage contract offer have, and is the Consumer's yes ACCEPTED or APPROVED? |
| D-005 | DDD-01 | 'Usage contract' and ContractAgreement differ in scope. | Does 'usage contract' start at the request (and include the offer stage), or only at agreement, and what is its CDM class? |
| D-006 | DDD-06 | The offer has five names; ContractOffer (API) against HumanReadableContractData (CDM). | Is HumanReadableContractData the usage contract offer itself or a presentation of it, and which name do the CDM and the API share? |
| D-007 | DDD-08 | Offer fields named humanReadable and hash in the schema, humanReadableData and hashData in the examples and CDM. | Which field names does the offer carry on the wire, and what is contractData? |

## Rule by rule

| Rule | Verdict | Evidence |
|---|---|---|
| DDD-01 one term per concept | not met | 'usage contract' against ContractAgreement (D-005); five names for the offer (D-006); actors (D-021); neighbours (D-022); see the synonyms column of the glossary. |
| DDD-02 one concept per term | not met | TERMINATED, Pending (D-003); 'finalised' (D-017); 'hash' for the offer hash and the Contract Clause document hash (glossary); 'status' for acknowledgements and business states (cm TransferConfirmationResponse 'Status of the process, in initiated state'). |
| DDD-03 glossary per component | not met | No glossary existed; drafted in `glossary.md`. 16 story concepts have no CDM class to map to (D-016). |
| DDD-04 same value sets | not met | D-001, D-004; 23a: 14 real DDD-04 hits. |
| DDD-05 UI label mapping | not met | 'Empty', case drift, no mapping for CREATED to Pending (D-015). |
| DDD-06 API objects map to CDM | partly met | cm ContractAgreementData and VerifiableCredential match; ui ContractOffer has no CDM class (D-006); adapter maps wire names to EDC classes well but exposes Template (D-024). |
| DDD-07 wrappers add no concepts | met | All 18 wrapper hits are recognisable wrappers (triage below). ContractOfferStatusUpdate.additionalInfo carries a reason, listed in the glossary. |
| DDD-08 attributes map to CDM | partly met | ContractAgreementData matches its CDM class attribute for attribute; ContractOffer fields (D-007); VerifiableCredential.type against credentialType (D-010). |
| DDD-09 one identity name | not met | contractAgreementId, contractNegotiationId, contractId, contractOfferId (D-011). |
| DDD-10 value objects have no id | partly met | The offer has no own id in the paths (it uses contractNegotiationId) yet a contractOfferId exists (D-011). No CDM marks value objects. |
| DDD-11 changes through the root | partly met | Offer created under /credentials/agreements/...; status changed through a definitions sub-resource (D-020). |
| DDD-12 lifecycle defined once | not met | No state model for the usage contract or the offer (D-002, D-001, D-004); transitions only in AC outcomes; lifecycle actions have no operation (F-039). |
| DDD-13 external concepts marked, not redefined | not met | Six external classes without owner, ContractOffer wrongly external (D-008); VerifiableCredential redefined (D-010). |
| DDD-14 own language at the boundary | not met | The Contract Manager API speaks connector terms (D-012); assetId for the resource description (D-013). |
| DDD-15 context map | not met | None for this component (D-023). The boundaries section below is a first draft. |
| MACH-02 only published APIs or events | partly met | Good: notifications go to the Notification Service topic, not a custom sender (SIMPL-21966); the document store is not exposed (SIMPL-28846); consent changes are made in the consent manager (SIMPL-31047/AC2). Open: where the overview gets resource, Consumer and Provider names (F-033) and how the consent status comes back (F-037). |
| MSV-01 one owner per concept | not met | Offer status in two services (D-009); offer marked external (D-008); VerifiableCredential (D-010). |
| MSV-02 own data store | met | 'contract UI database' (SIMPL-35692) and 'CM DB' (SIMPL-35660) are separate; the UI backend changes the Contract Manager through its API (/contractOffers/{contractNegotiationId}/reject). |
| MSV-03 state changes published as events | partly met | Kafka events in flow.puml and the EmailNotification topic (SIMPL-21966). Lifecycle changes are 'forwarded to the counter-Party' with no event contract (F-039); the scheduler and PUT .../update are synchronous calls (F-063). |
| API-01 CDM with every API | partly met | A CDM exists for each of the three APIs, but none for the statistics operation of SIMPL-34633 and the two own CDMs point to other repositories (D-018). |
| DATA-01 CDM exists | partly met | Exists for all three APIs; all 'In review', approved 'No' (D-018). |
| DATA-02 LDM exists | not met | No LDM in the input set (may exist upstream; out of scope of this step). |
| DATA-03 PDM exists | not met | No PDM in the input set. |
| DATA-04 business focus | partly met | ContractAgreement is a business class but keyed by connector ids (D-012, D-019). |
| DATA-05 no technical detail | partly met | 'contractAgreementId: UUID PK' (D-019); the adapter CDM leaves security fields out on purpose. |
| DATA-06 associations, not attributes | not met | Six id attributes repeat associations (D-019). The adapter CDM does it right. |
| DATA-07 status values listed | not met | No value set in either own CDM (D-014). |
| DATA-08 associations named with verbs | met | 'results in', 'governs', 'is accepted as', 'is covered by', 'provides', 'consumes', 'is signed by'. |
| DATA-09 meaningful nouns | partly met | HumanReadableContractData names a rendering, not a business noun (D-006). |
| DATA-10 business types | not met | UUID, String, DateTime in the Contract Manager CDM (D-019); VerifiableCredential uses Text and Date (met there). |
| DATA-11 no boolean flags | met | No booleans in the CDMs. |
| DATA-12 dates named after events | met | consumerSignatureDate, providerSignatureDate, issuanceDate. |
| DATA-13 multiplicities | met | Every association in the Contract Manager CDM has both ends. The UI CDM has no associations. |
| DATA-14 no API mechanics | met | No request or response classes in the CDMs. |
| DATA-15 no mix of technical and business | partly met | Connector ids and a database key next to business dates (D-019). |
| DATA-16 no duplicates | not met | Same as DATA-06 (D-019). |
| DATA-17 to DATA-25 LDM and PDM form | not assessable | No LDM or PDM in the input set. |
| DATA-26 domain change updates the CDM | not met | Offer status TERMINATED added to the API on 2 Dec 2026, in no CDM (D-018). |
| DATA-27 domain change updates the API | not met | Six lifecycle stories (17 Dec 2026) and SIMPL-34633 have no operation in the APIs (F-039, F-047). |
| DATA-28 domain change updates the docs | partly met | No BP11 for the lifecycle (specs/README.md 'No published business process for the lifecycle'). |
| DATA-29 one versioned source | not met | CDMs link to API definitions in other repositories; two CDMs for the UI backend (D-018). |

## Entities

| Business object | CDM class | Owned or external in the CDM | Right? | Identity and its names | States | Operations and ACs that change the state |
|---|---|---|---|---|---|---|
| Usage contract | CDM:contract-manager-be:ContractAgreement | owned | yes | contractAgreementId (cm paths and schemas); also found through contractNegotiationId (cm POST /agreements/{contractNegotiationId}/search, UI key), contractId (ad), the pair with contractDefinitionId in paths (D-011) | API: INITIATED, CREATED, FINALIZING, FINALIZED, TERMINATED; UI: Pending, Active, Suspended, Revoked, Terminated plus process status (D-001) | cm POST .../create (to CREATED? not stated); cm POST .../issue (signing starts; SIMPL-19934/AC1 expects 'Finalized'); cm PATCH /agreements/{contractAgreementId}/definitions/{contractDefinitionId}/status (FINALIZED or TERMINATED); ACs without operation: SIMPL-21924/AC2 ('In progress'), SIMPL-19933/AC1 and SIMPL-21948/AC1 ('according to the agreed lifecycle'), SIMPL-31053/AC3, 31076/AC2, AC3, 31115/AC2, 31116/AC2, 31117/AC2, 31118/AC2 |
| Usage contract offer | CDM:contract-manager-be:ContractOffer; CDM:contract-ui-be:HumanReadableContractData | external in cm (no owner), owned in ui | no: this component creates it and changes its status (D-008, D-009) | contractNegotiationId in every path; contractOfferId in ContractAgreementData (D-011) | cm: CREATED, APPROVED, REJECTED; ui: CREATED, ACCEPTED, REJECTED, TERMINATED; cdm.puml: CREATED, ACCEPTED, REJECTED; ACs: Pending, process status Accepted (D-004) | ui POST /contractOffers/{contractNegotiationId} (CREATED by default); ui PATCH /contractOffers/{contractNegotiationId}/{ACCEPTED or REJECTED}; cm PATCH /contractOffers/{contractNegotiationId}/{accept or reject}; cm PUT /contractOffers/{contractNegotiationId}/update; scheduler to TERMINATED; ACs SIMPL-32505/AC2, 35660/AC1, AC3, 35692/AC1, AC4 |
| Verifiable credential (usage contract VC) | CDM:contract-manager-be:VerifiableCredential | owned (not marked external) | no: the VC Issuer owns it (D-010) | `id` (uri) in the W3C schema; operations address it by contractNegotiationId or contractAgreementId | none in cm; issuer CDM CredentialStatusType ACTIVE, REVOKED, SUSPENDED | cm POST .../issue (create and sign, SIMPL-19934); cm PUT /verifications/{contractNegotiationId} (verify; no AC in the set) |
| Existence check result | none (projection of ContractAgreement) | n/a | yes, as a projection | contractAgreementId, contractDefinitionId | none | cm POST /agreements/{contractNegotiationId}/search (SIMPL-19824/AC1 to AC6); result meaning open (F-001) |
| Contract negotiation | CDM:contract-manager-be:ContractNegotiation; ad EDCContractNegotiation | external (cm, no owner); external, owner EDC Connector (ad) | yes; owner missing in cm | contractNegotiationId | adapter NegotiationState (INITIAL to TERMINATED); 'contract negotiation state Finalized' (SIMPL-19934/AC1) | owned by the connector; this component reports to it (EDC /signed/{contractNegotiationId}/true or false, SIMPL-35660) |
| Contract definition | CDM:contract-manager-be:ContractDefinition | external, no owner | yes; owner missing | contractDefinitionId | none | none |
| Resource description (asset) | CDM:contract-manager-be:Asset | external, no owner | yes, but named after the connector term (D-013) | assetId | none | none |
| Provider, Consumer | CDM:contract-manager-be:Provider, Consumer | external, no owner | partly: neighbours model Participant with a role | providerId, consumerId | none | none |
| Contract Clause document | none | n/a | missing (D-016) | documentId 'where available' (SIMPL-28846) | stored or not (no named states) | no operation in the set (F-029); SIMPL-28846/AC2 to AC6 |
| Lifecycle request (revocation, reactivation) | none | n/a | missing (D-016) | none | requested, accepted, rejected (from the ACs) | no operation (F-039); SIMPL-31053, 31076, 31116 |
| Validation result | none | n/a | missing (D-016) | none | see glossary value sets | no operation (F-013); SIMPL-19933, 21948 |

The adapter (context only) exposes Dataset, Policy, PolicyConstraint, ContractNegotiation, TransferProcess, DataAddressInfo and Template; its CDM marks all but ResourceAddressTemplate as external with an owner, which is correct for an adapter.

## Boundaries

| Concept | Owner (CDM in the snapshot) | Used here as | Same class in both CDMs? | Own term or neighbour's term in this API (DDD-14) |
|---|---|---|---|---|
| Contract negotiation, contract definition, connector agreement, offer reference | Connector (EDC), via adapter CDM EDCContractNegotiation, EDCContractDefinition, EDCContractAgreement | cm path keys and schema fields | No: cm calls them ContractNegotiation and ContractDefinition without owner; the adapter prefixes them with EDC and says the connector agreement is not the business ContractAgreement | Neighbour's terms throughout the cm API (D-012) |
| Asset, dataset | Connector (adapter Dataset.assetId); business object is ResourceDescription (Federated Catalogue, per consent CDM) | cm `assetId`; CDM Asset | No: Asset (cm), Dataset (adapter), ResourceDescription (consent) | Neighbour's term; stories say resource description (D-013) |
| Party | Identity Provider: Participant (consent and adapter CDMs), PartyRole CONSUMER, PROVIDER (adapter) | cm Provider, Consumer classes; providerId, consumerId | No: roles as classes in cm | Own role words, fine for the API |
| Verifiable credential | VC Issuer: VerifiableCredential, Issuer, CredentialSubject, Proof | cm VerifiableCredential (redefined) | No: attribute names differ (D-010) | W3C terms, acceptable as a standard format |
| Credential in a wallet | Wallet: Wallet, Credential, Presentation | stories 'digital wallet' | not referenced in the cm CDM | no wallet term in the API |
| Signature | Signer Service: Signature, Document, SigningKey, Validation | stories only | not referenced | no signer term in the API |
| Contract consent assertion | Consent Management: ConsentAssertion (type CONTRACT, Status ACTIVE, WITHDRAWN), which references 'Contract Manager ContractAgreement' | SIMPL-31047 only | Consistent: the consent CDM points to the Contract Manager's ContractAgreement as external. The consent CDM also notes 'The usage of consent assertions in Contract Manager ... has not been implemented yet.' | no consent term in the API |
| Notification | Notification Service (no CDM in the set): EmailNotification | SIMPL-21966 only | n/a | no term in the API (Kafka message) |
| Catalogue | Federated Catalogue: ResourceDescription | SIMPL-21924 (Catalogue UI), SIMPL-35994 (federated catalogue) | n/a | n/a |
| Logging and monitoring | BP12B / Logging & Monitoring component | SIMPL-34633 consumer of the statistics | n/a | n/a |
| Roles | Users and Roles: User, roles CONTRACT_READ, CONTRACT_WRITE | the lifecycle stories | n/a | no role term in the APIs (one API key, F-068) |

Two observations for step 30:

- The words Active, Suspended and Revoked are both the usage contract status (UI stories) and the VC status (issuer CredentialStatusType). Whether a lifecycle action on a usage contract also changes its VC is not stated anywhere. It is recorded in the glossary, not as a finding, because no spec makes a claim either way.
- Within the component, the Contract Manager and the Contract UI backend form two services with their own data. The offer is the concept they share, and its ownership is the main boundary question inside the component (D-009).

## 23a triage in numbers

81 hits: 29 real, 52 harmless.

| Rule | Hits | Real | Harmless | Main reasons for harmless |
|---|---|---|---|---|
| DATA-01 | 3 | 3 | 0 | |
| DDD-01 | 4 | 2 | 2 | VerifiableCredential is used as 'VC' and 'Verifiable Credentials'; the adapter is context only |
| DDD-04 | 20 | 14 | 6 | acknowledgement statuses (4); SIMPL-34633/AC1 lists the values as clause items the script does not read (2) |
| DDD-06 | 18 | 6 | 12 | adapter wire names mapped to EDC classes, id wrappers, technical types; two cm read projections |
| DDD-07 | 18 | 0 | 18 | recognisable request, response, acknowledgement and error wrappers |
| DDD-08 | 18 | 4 | 14 | W3C envelope fields of an external credential (9); adapter security fields left out on purpose (4); association shown instead of attribute (1) |
| **Total** | **81** | **29** | **52** | |

Real hits feed these findings: D-001 (1), D-002 (4), D-004 (5), D-005 (1), D-006 (3), D-007 (2), D-008 (1), D-010 (1), D-014 (4), D-018 (5), D-024 (2).

### Every hit

The "stories" rows are, in order: 'Pending revocation', 'Pending', 'Revocation requested', 'Reactivation requested', 'Pending reactivation'.

| # | Where | Rule | 23a detail | Verdict | Finding or reason |
|---|---|---|---|---|---|
| 1 | `contract-manager-be` | DATA-01 | the CDM is not approved for delivery (register: In review, approved No) | real | D-018 |
| 2 | `contract-manager-be` | DDD-06 | the CDM points to an API definition in another repository | real | D-018 |
| 3 | `contract-manager-be#ContractSearchConfirmation` | DDD-06 | API schema with no CDM class of the same name | harmless | read projection of ContractAgreement (ids only); adds no concept. Its result meaning is F-001 |
| 4 | `contract-manager-be#ContractSearchItem` | DDD-06 | API schema with no CDM class of the same name | harmless | read projection of ContractAgreement (ids only); adds no concept. Its result meaning is F-001 |
| 5 | `contract-manager-be#ConfirmationResponse` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | response wrapper; its status field is the agreement status, judged in D-001 |
| 6 | `contract-manager-be#ContractOfferStatusUpdate` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request wrapper for the offer status; additionalInfo is the reason of the change (glossary: reason) |
| 7 | `contract-manager-be#ContractSearchResponse` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | list wrapper of ContractSearchItem |
| 8 | `contract-manager-be#StatusUpdate` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request wrapper for the agreement status (values judged in D-014) |
| 9 | `contract-manager-be#TransferConfirmationResponse` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | acknowledgement wrapper |
| 10 | `contract-manager-be#VerificationConfirmationResponse` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | acknowledgement wrapper |
| 11 | `contract-manager-be#VerifyCredentialRequest` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request wrapper around VerifiableCredential |
| 12 | `contract-manager-be#ContractOffer.humanReadable` | DDD-08 | property has no attribute in CDM class ContractOffer | real | D-007 |
| 13 | `contract-manager-be#ContractOffer.hash` | DDD-08 | property has no attribute in CDM class ContractOffer | real | D-007 |
| 14 | `contract-manager-be#ContractOffer.status` | DDD-08 | property has no attribute in CDM class ContractOffer | real | D-008 |
| 15 | `contract-manager-be#VerifiableCredential.@context` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 16 | `contract-manager-be#VerifiableCredential.id` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 17 | `contract-manager-be#VerifiableCredential.type` | DDD-08 | property has no attribute in CDM class VerifiableCredential | real | D-010 |
| 18 | `contract-manager-be#VerifiableCredential.name` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 19 | `contract-manager-be#VerifiableCredential.description` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 20 | `contract-manager-be#VerifiableCredential.credentialSchema` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 21 | `contract-manager-be#VerifiableCredential.refreshService` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 22 | `contract-manager-be#VerifiableCredential.termsOfUse` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 23 | `contract-manager-be#VerifiableCredential.evidence` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 24 | `contract-manager-be#VerifiableCredential.proof` | DDD-08 | property has no attribute in CDM class VerifiableCredential | harmless | W3C envelope field of a credential the VC Issuer owns; once the class is external (D-010) it need not be modelled here |
| 25 | `contract-manager-be#ConfirmationResponse.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-014 |
| 26 | `contract-manager-be#ConfirmationResponse.status` | DDD-04 | status values the ACs never use | harmless | SIMPL-34633/AC1 lists all five values as items of one clause; the script does not read clause items |
| 27 | `contract-manager-be#ContractOffer.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-004 |
| 28 | `contract-manager-be#ContractOffer.status` | DDD-04 | status values the ACs never use | real | D-004 |
| 29 | `contract-manager-be#VerificationConfirmationResponse.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | harmless | acknowledgement of a request ("in initiated state"), not a state of a business object |
| 30 | `contract-manager-be#VerificationConfirmationResponse.status` | DDD-04 | status values the ACs never use | harmless | acknowledgement of a request ("in initiated state"), not a state of a business object |
| 31 | `contract-manager-be#TransferConfirmationResponse.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | harmless | acknowledgement of a request ("in initiated state"), not a state of a business object |
| 32 | `contract-manager-be#TransferConfirmationResponse.status` | DDD-04 | status values the ACs never use | harmless | acknowledgement of a request ("in initiated state"), not a state of a business object |
| 33 | `contract-manager-be#ContractOfferStatusUpdate.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-004 |
| 34 | `contract-manager-be#ContractOfferStatusUpdate.status` | DDD-04 | status values the ACs never use | real | D-004 |
| 35 | `contract-manager-be#ContractAgreementData.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-014 |
| 36 | `contract-manager-be#ContractAgreementData.status` | DDD-04 | status values the ACs never use | harmless | SIMPL-34633/AC1 lists all five values as items of one clause; the script does not read clause items |
| 37 | `contract-manager-be#StatusUpdate.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-014 |
| 38 | `contract-manager-be.md#ContractAgreement` | DDD-01 | CDM class whose name never appears in the stories or the business process | real | D-005 |
| 39 | `contract-manager-be.md#VerifiableCredential` | DDD-01 | CDM class whose name never appears in the stories or the business process | harmless | the term is used: "W3C Verifiable Credentials" (SIMPL-19927), "Verifiable Credential (VC)" (BP07 dynamic view), "VC" in 6 stories; the script matches the exact singular phrase |
| 40 | `contract-ui-be` | DATA-01 | the CDM is not approved for delivery (register: In review, approved No) | real | D-018 |
| 41 | `contract-ui-be` | DDD-06 | the CDM points to an API definition in another repository | real | D-018 |
| 42 | `contract-ui-be#ContractOffer` | DDD-06 | API schema with no CDM class of the same name | real | D-006 |
| 43 | `contract-ui-be#ContractOfferResponse` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | response wrapper holding a link (offerUrl) |
| 44 | `contract-ui-be.md#HumanReadableContractData` | DDD-06 | CDM class (not external) that no API schema exposes | real | D-006 |
| 45 | `contract-ui-be#ContractOffer.status` | DDD-04 | enum values not in a CDM value set (the CDM has no value sets) | real | D-014 |
| 46 | `contract-ui-be#ContractOffer.status` | DDD-04 | status values the ACs never use | real | D-004 |
| 47 | `contract-ui-be.md#HumanReadableContractData` | DDD-01 | CDM class whose name never appears in the stories or the business process | real | D-006 |
| 48 | `contract-consumption-adapter-be` | DATA-01 | the CDM is not approved for delivery (register: In review, approved No) | real | D-018 |
| 49 | `contract-consumption-adapter-be#ContractNegotiation` | DDD-06 | API schema with no CDM class of the same name | harmless | the CDM maps the wire name to its EDC-prefixed class ("wire: ContractNegotiation") |
| 50 | `contract-consumption-adapter-be#ContractNegotiationId` | DDD-06 | API schema with no CDM class of the same name | harmless | identifier wrapper |
| 51 | `contract-consumption-adapter-be#DataAddressProperties` | DDD-06 | API schema with no CDM class of the same name | harmless | technical or error detail type, no business concept |
| 52 | `contract-consumption-adapter-be#InputObject` | DDD-06 | API schema with no CDM class of the same name | harmless | technical or error detail type, no business concept |
| 53 | `contract-consumption-adapter-be#InputValidationIssue` | DDD-06 | API schema with no CDM class of the same name | harmless | technical or error detail type, no business concept |
| 54 | `contract-consumption-adapter-be#JsonNode` | DDD-06 | API schema with no CDM class of the same name | harmless | technical or error detail type, no business concept |
| 55 | `contract-consumption-adapter-be#Policy` | DDD-06 | API schema with no CDM class of the same name | harmless | the CDM maps the wire name to its EDC-prefixed class ("wire: Policy") |
| 56 | `contract-consumption-adapter-be#PolicyConstraint` | DDD-06 | API schema with no CDM class of the same name | harmless | the CDM maps the wire name to its EDC-prefixed class ("wire: PolicyConstraint") |
| 57 | `contract-consumption-adapter-be#Template` | DDD-06 | API schema with no CDM class of the same name | real | D-024 |
| 58 | `contract-consumption-adapter-be#TransferProcess` | DDD-06 | API schema with no CDM class of the same name | harmless | the CDM maps the wire name to its EDC-prefixed class ("wire: TransferProcess") |
| 59 | `contract-consumption-adapter-be#TransferProcessId` | DDD-06 | API schema with no CDM class of the same name | harmless | identifier wrapper |
| 60 | `contract-consumption-adapter-be#BadRequestProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 61 | `contract-consumption-adapter-be#CatalogSearchResult` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request or result wrapper |
| 62 | `contract-consumption-adapter-be#ConflictProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 63 | `contract-consumption-adapter-be#ContractNegotiationRequest` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request or result wrapper |
| 64 | `contract-consumption-adapter-be#DataAddressInfo` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | the CDM maps the wire name to its EDC-prefixed class ("wire: DataAddressInfo") |
| 65 | `contract-consumption-adapter-be#ForbiddenProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 66 | `contract-consumption-adapter-be#InternalServerErrorProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 67 | `contract-consumption-adapter-be#NotFoundProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 68 | `contract-consumption-adapter-be#TransferRequest` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | request or result wrapper |
| 69 | `contract-consumption-adapter-be#UnauthorizedProblem` | DDD-07 | schema looks like a wrapper and has no CDM class; check that it adds no business concept | harmless | error wrapper (problem details) |
| 70 | `contract-consumption-adapter-be.md#ResourceAddressTemplate` | DDD-06 | CDM class (not external) that no API schema exposes | real | D-024 |
| 71 | `contract-consumption-adapter-be#Dataset.policy` | DDD-08 | property has no attribute in CDM class Dataset | harmless | the CDM shows it as the association hasPolicy (DATA-06), stated under the diagram |
| 72 | `contract-consumption-adapter-be#KafkaBrokerProperties.accessToken` | DDD-08 | property has no attribute in CDM class KafkaBrokerProperties | harmless | security field left out of the CDM on purpose (CDM section 3, DATA-05) |
| 73 | `contract-consumption-adapter-be#KafkaBrokerProperties.securityProtocol` | DDD-08 | property has no attribute in CDM class KafkaBrokerProperties | harmless | security field left out of the CDM on purpose (CDM section 3, DATA-05) |
| 74 | `contract-consumption-adapter-be#KafkaBrokerProperties.saslMechanism` | DDD-08 | property has no attribute in CDM class KafkaBrokerProperties | harmless | security field left out of the CDM on purpose (CDM section 3, DATA-05) |
| 75 | `contract-consumption-adapter-be#KafkaBrokerProperties.accessTokenExpiresIn` | DDD-08 | property has no attribute in CDM class KafkaBrokerProperties | harmless | security field left out of the CDM on purpose (CDM section 3, DATA-05) |
| 76 | `contract-consumption-adapter-be.md#ResourceAddressTemplate` | DDD-01 | CDM class whose name never appears in the stories or the business process | harmless | context-only API; no story of this component describes it (sources.yaml context_only) |
| 77 | `stories` | DDD-04 | status quoted in 15 AC clause(s) with no API enum value or CDM value | real | D-002 |
| 78 | `stories` | DDD-04 | status quoted in 11 AC clause(s) with no API enum value or CDM value | real | D-001 |
| 79 | `stories` | DDD-04 | status quoted in 1 AC clause(s) with no API enum value or CDM value | real | D-002 |
| 80 | `stories` | DDD-04 | status quoted in 1 AC clause(s) with no API enum value or CDM value | real | D-002 |
| 81 | `stories` | DDD-04 | status quoted in 1 AC clause(s) with no API enum value or CDM value | real | D-002 |
