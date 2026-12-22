# Decisions: Contract Management

Step 30, 18 Dec 2026. Taken from the input set of 18 Dec 2026, the findings `F-nnn` ([ac-findings.json](../validation/ac-findings.json)) and `D-nnn` ([domain-findings.json](../validation/domain-findings.json)), the draft glossary, the CDMs (D37 to D57 and E9 were added later for the findings `P-nnn` of step 21b and `B-nnn` of step 22b, see 'Added after step 21 and step 22'), the project and engine rules and the reuse catalogue. The spec owners were not available: every decision is provisional until they confirm it. The full text of each decision is in [decisions.json](./decisions.json); the terms and state tables are in [glossary.md](./glossary.md).

## Source hierarchy

When sources disagree, the first in this list wins:

1. **These decisions.** They exist to settle the disagreements below.
2. **Live acceptance criteria, for behaviour**: what is stored, which state changes, which neighbour is called. Struck criteria are not requirements. Between two stories on the same behaviour, the more specific and more recent one wins (for example SIMPL-35660 over SIMPL-19927 on when the Consumer stores).
3. **The OpenAPI schema, for the wire format** of an operation that exists: path, method, field names, enum values, status codes. A schema wins over its own examples; the OpenAPI wins over flow.puml and cdm.puml.
4. **Technical notes and descriptions of the stories**, for how something is done when the criteria are silent.
5. **The CDMs**, for names and ownership of concepts (they are 'In review').
6. **The business process (BP07, BP10)**, for order and meaning of steps when nothing above says otherwise.
7. **Rules** (project `API-`, `SEC-`, ...; engine `DDD-`, `MSV-`, `OWT-`, `OWA-`, `NFR-`, `REUSE-`, `BLG-`): they decide where all sources are silent, together with 'simplest to build and test'.

Why: the criteria are what the owners approved as behaviour and what the tests check; the OpenAPI is what other components already call, so its wire format changes only where a decision says so (D36); the CDMs and the process are older and less precise for this component.

## Scope and domain model

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D1 | Scope of the build | Two backend services; UI criteria tested at the API (data plus availableActions); SIMPL-35994 is tests only; SIMPL-21924 only AC2. | provisional | F-019, F-022, F-023, F-054, F-055, F-028 |
| D2 | The usage contract: aggregate, identity and parts | Usage contract runs from request to end; aggregate root; identity contractNegotiationId; contractAgreementId and contractOfferId are attributes; each record has a side. | provisional | D-005, D-011, D-020 |
| D3 | Ownership of concepts between the two services and the neighbours | Contract Manager owns the usage contract and offer state; UI backend owns the presentation and the timer and changes its copy only after the Contract Manager. | provisional | D-008, D-009, D-010, D-023 |
| D4 | Connector language stays at the connector-facing operations | Connector terms stay on connector-facing operations; new operations use resourceDescriptionId (= assetId). | provisional | D-012, D-013 |
| D5 | Status model: one name per attribute and per state | Four status attributes: establishmentStatus, lifecycleStatus, processStatus, offerStatus; labels by mapping. | provisional | D-001, D-003, D-014, D-015, F-056 |
| D6 | Establishment transitions | Establishment transitions per side; REJECTED validation ends the negotiation; FAILED changes nothing. | provisional | D-002, F-014, F-004, F-051 |
| D7 | Lifecycle transitions after the agreement | Lifecycle actions and transitions; REACTIVATE also from Pending reactivation; TERMINATE from ACTIVE or SUSPENDED closes open requests. | provisional | D-002, F-041, F-042 |
| D8 | Offer decision names | Accept/ACCEPTED in the domain; APPROVED kept on the Contract Manager wire; flow.puml POST calls not built. | follows the specs | D-004, F-057 |
| D9 | Usage contract offer: names and fields on the wire | ContractOffer with schema names humanReadable, hash, status plus id and dates; contractData dropped. | follows the specs | D-006, D-007 |
| D10 | Signed artefacts and when each side stores what | Signed usage contract offer vs signed usage contract; three automatic wallet stores; struck AC5 not built. | provisional | D-017, F-008, F-011 |

## Establishment flows

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D11 | Existence check (POST /agreements/{contractNegotiationId}/search) | Search needs consumerId and assetId; 200 carries activeContractFound; registers INITIATED; also notifies the connector. | provisional | F-001, F-002, F-004 |
| D12 | Creating the usage contract offer and receiving it on the Consumer side | Create requires four ids, answers 201 CREATED or 409; Consumer side receives the offer and creates the record after the UI backend. | provisional | F-005, F-006, F-007 |
| D13 | Calls to the connector | Connector calls: /signed/{id}/true\|false, plus one typed /notifications/{id} callback (path assumed). | accepted risk | F-001, F-005, F-052 |
| D14 | Consumer accepts or rejects the offer, and Consumer signing | Accept is synchronous (issue, sign, store, /signed/true) then FINALIZING; reject terminates; 404 and 409 rules. | provisional | F-024, F-036, F-046, F-049, F-050, F-059 |
| D15 | Offer timeout scheduler | Scheduler terminates CREATED offers with age >= timeout; Contract Manager reject first, then the copy. | provisional | F-051, F-052, F-053 |
| D16 | Validation: trigger, result values and read-back | PUT /verifications triggers async validation; results PENDING, SUCCESS, REJECTED, FAILED; duplicates get 409; read back on GET /usageContracts/{id}. | provisional | F-013, F-012, F-015, F-017, F-018 |
| D17 | Credential, proof, trust, hash and validity formats | VC DM 2.0, Data Integrity proof checked by the Signer Service, trusted issuer list, SHA-256 hex, 60 s skew, fixed check order. | accepted risk | F-016, F-065 |
| D18 | Provider signing (SIMPL-19934) | Provider signs automatically after SUCCESS; .../issue runs it synchronously and answers 201 FINALIZED; failure keeps FINALIZING. | provisional | F-020, F-021 |
| D19 | Wallet storage: oracle and failures | Wallet stub records are the oracle; .../file returns the VC; wallet failure fails the step with the story's messages. | provisional | F-009, F-010 |
| D20 | Notification after a failed validation (SIMPL-21966) | Only REJECTED notifies; email from a participant directory; EmailNotification on Kafka as CloudEvents. | accepted risk | F-025, F-026, F-027, F-028 |

## User-facing operations

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D21 | Overview and details of usage contracts | GET /usageContracts (filters, paging) and GET /usageContracts/{id} with availableActions. | accepted risk | F-033, F-035, F-036 |
| D22 | Lifecycle actions and the counter-party channel | POST /usageContracts/{id}/actions; counter-party first via lifecycleMessages; lifecycleStatus exposed to the connector. | accepted risk | F-039, F-043 |
| D23 | Contract consent assertion (SIMPL-31047) | Consent assertion read live from Consent Management on details; UPDATE_CONSENT with manageUrl. | accepted risk | F-037, F-038 |
| D24 | Usage contract statistics (SIMPL-34633) | GET /reporting/contractStatistics with a 'statistics' key scope; five establishment counts. | accepted risk | F-047, F-048 |
| D25 | Contract Clause document upload (SIMPL-28846) | POST /contractClauseDocuments: pdf, txt, docx up to 10 MiB; new documentId every time; SHA-256 metadata. | accepted risk | F-029, F-030, F-031, F-032 |

## Security, errors and limits

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D26 | Authentication, roles and whose usage contracts a user reaches | API key for services, Keycloak bearer token for users; CONTRACT_READ and CONTRACT_WRITE; all users of a participant see all. | provisional | F-068, F-040, F-058, F-034, F-032 |
| D27 | One error format and one status code per situation | RFC 9457 everywhere with urn:problem-type:simpl:...; 500 for all server and dependency failures; 409 for state; safe logging. | provisional | F-003, F-030, F-069 |
| D28 | Order of checks | Check order 401, 405, 406, 415, 413, 400, 403, 404, 409. (replaced by D60: the order of API-X01) | replaced | F-061 |
| D29 | Media types | JSON in and out; 406 and 415 on every operation (D58 replaced by D61: no Content-Type gives 415, invalid JSON 400). | follows the specs | F-064 |
| D30 | Content from the other party | HTML allow list refused (not cleaned) on receipt; reasons are plain text. | provisional | F-066 |
| D31 | Limits | Page 100, reason 1000, humanReadable 1 MiB, body 2 MiB, upload 10 MiB; rates at the gateway. | provisional | F-067 |
| D32 | Behaviour when a dependency is slow or down | 2 s / 5 s timeouts, circuit breaker; no retry inside a request; 3 retries after a commit. (refined by D59: a failure is any 5xx, a timeout or a connection failure) | provisional | F-062, F-027 |
| D33 | Commit points of the multi-step flows | Commit point per flow; no half-done change. | provisional | F-063 |

## Data model and language

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D34 | Concepts without a CDM class, and the CDM status | New owned concepts listed; build follows decisions and glossary, not the 'In review' CDMs. | accepted risk | D-016, D-018, D-014, D-019 |
| D35 | Terms for parties, neighbours and objects | One term per concept from the final glossary. | follows the specs | D-021, D-022, F-060 |

## Contract changes

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D36 | Changes to the published contracts | All changes to both OpenAPI files in one list. | provisional | F-006, F-007, F-050, F-064, F-067, D-007 |

## Added after step 21 and step 22 (18 Dec 2026)

Steps 21b (API review, findings `P-nnn` in [api-findings.json](../validation/api-findings.json)) and 22b (business process review, findings `B-nnn` in [bp-findings.json](../validation/bp-findings.json)) ran after step 30. These decisions close their blockers and give their majors a default. The earlier decisions stand; where a new one changes an earlier one, the last column says so, and the writers read both together. P-011 needs no new decision: D22 already decides the refusal of consumption, so P-011 is added to the findings D22 closes and goes to the adapter owners as a question.

### Establishment hand-overs and failure paths (step 22)

| Id | Topic | Decision | Status | Closes | Changes |
|---|---|---|---|---|---|
| D38 | Who produces the human-readable terms and their hash | The Provider's connector renders them; create requires humanReadable and hash; OFFER_CREATED carries them; the Provider checks offerHash in validation. | provisional | B-001 | refines D12, D17, D36(2) |
| D39 | How the Consumer's signed usage contract offer reaches the Provider | New notification USAGE_CONTRACT_OFFER_SIGNED with the Consumer's VC after the accept commit; the Provider's connector puts it into PUT /verifications. | provisional | B-002 | refines D13, D14 |
| D40 | The Provider side becomes active only after the Consumer confirms | Provider signing ends in FINALIZING; Consumer SUCCESS sends USAGE_CONTRACT_CONFIRMED; PATCH .../status FINALIZED then makes the Provider FINALIZED and ACTIVE; Consumer REJECTED leads to PATCH .../status TERMINATED. | provisional | B-003, B-007 | overrides part of D18; refines D6, D13, D36(3) |
| D41 | Establishment that does not progress | FAILED notified as VALIDATION_FAILED; failed Provider signing retried 3 times; the connector terminates the Provider side after /signed/false; establishment timeout P8D in the Contract Manager. | provisional | B-004, B-005, B-006 | refines D13, D16, D18 |
| D42 | A running accept and a reject or timeout of the same offer | Internal marker with a version check; a concurrent accept or reject answers 409; first /signed call assumed final. | provisional | B-008 | refines D14 |
| D47 | Parallel negotiations for the same Consumer and resource | A seventh validation check before Provider signing: another active or signed usage contract gives REJECTED EXISTING_USAGE_CONTRACT. | provisional | B-013 | refines D16, D17 |
| D48 | The Consumer's original request | Decided flow stays; BP07.12 reads 'against the received offer'; only the connector key delivers offers. | provisional | B-014 | none |

### Lifecycle and billing (step 22)

| Id | Topic | Decision | Status | Closes | Changes |
|---|---|---|---|---|---|
| D43 | Lifecycle actions: the two parties converge | messageId is a UUID v5 over contractNegotiationId, action and record version, so a repeat converges. | provisional | B-009 | refines D22 |
| D44 | Inbound lifecycle messages: who may send them | Required senderId checked against the record's counter-party and the D7 actor; 403 otherwise; not authenticated in this run. | accepted risk | B-010 | refines D22 |
| D45 | Lifecycle after the agreement: process scope | User-driven only; no billing-triggered suspension; D7 and D22 stand in for BP11. | provisional | B-011 | none |
| D46 | Billing (BP10) and POST /agreements/search | Nothing new for BP10; billing reads GET /agreements/{id} and POST /agreements/search, now paged and limited to active usage contracts. | provisional | B-012, P-004 | none |

### API contract (step 21)

| Id | Topic | Decision | Status | Closes | Changes |
|---|---|---|---|---|---|
| D37 | PUT /contractOffers/{contractNegotiationId}/update is retired | Not built; a PUT on the path answers 405. | provisional | P-001 | overrides D36(10) |
| D49 | Versioning of the changed contracts | Keep /v1, info.version 2.0.0, clients change in the same release; recorded deviation from MACH-05. | provisional | P-002 | none |
| D50 | API keys limited to their caller's operations | Per-key allow list (connector, UI backend, monitoring, plain); 403 otherwise. | provisional | P-003 | refines E3 |
| D51 | AsyncAPI for the notification message | asyncapi.yaml for the D20 message; flow.puml Kafka events retired. | provisional | P-005 | none |
| D52 | Health without credentials and details; no CORS | /health public, status and groups only; no CORS headers. | provisional | P-006 | none |
| D53 | Body of POST .../issue | Optional; validated when present, never used for signing. | follows the specs | P-007 | refines D18 |
| D54 | JSON object bodies and a JSON media type | PATCH 200 is {contractNegotiationId, status}; GET .../file answers application/json (text/plain on request). | provisional | P-008 | overrides part of D14, D19, D29, D36(16) |
| D55 | Date and time fields | RFC 3339 date-time in UTC with Z everywhere. | provisional | P-009 | refines D9 |
| D56 | offerUrl of the UI backend | CONTRACT_UI_FRONTEND_URL + '/contractOffers/' + id; 201 body is {offerUrl}. | provisional | P-010 | none |
| D57 | Changes to the published contracts, added after steps 21 and 22 | All contract changes of D37 to D56 in one list, next to D36. | provisional | P-012, P-013 | adds to D36 |
| D58 | A request body without a Content-Type header | Replaced by D61 the same day (read as JSON, 400). | replaced | R-001 | was a refinement of D29 |
| D59 | What the circuit breaker counts as a failure | Every 5xx answer, timeouts and connection failures; never a 4xx. Barry, 19 Dec 2026, after run 4. | approved | R-002 | refines D32 |
| D60 | Order of checks aligned with API-X01 | 401, 403, 404 path, 405, 406, 415, 413, 400, 404 object, 428/412, 409; 403 now before 405 to 400. Barry, 19 Dec 2026. | approved | none | replaces the order of D28 |
| D61 | No Content-Type or invalid JSON (replaces D58) | No Content-Type: 415 (D29, Belgif); application/json that is not valid JSON: 400. The build already does this; the two run 4 scenarios are test bugs. Barry, 19 Dec 2026. | approved | R-001 | confirms D29, replaces D58 |
| D62 | Breaker open time in the test profile | 5 s in the test profile (below OFFER_TIMEOUT PT20S); a recovery scenario waits 6 s. Barry, 19 Dec 2026. | approved | R-003 | refines E5 |
| D63 | Path without a live operation | Answers 405 (with Allow) to every authenticated caller, not 403; 403 is for a missing role on an operation that exists. Barry, 19 Dec 2026. | approved | R-004 | refines D60 |
| D64 | Circuit breaker (API-X05) | Separate breakers for requests and background calls; a try refused by an open breaker is not a retry, all 3 tries within ESTABLISHMENT_TIMEOUT; while open the caller gets 500 with the 'unavailable' detail. Barry, 19 Dec 2026. | approved | R-007 | refines D32, D41, D19 |
| D65 | Counter-party credential (SEC-X01, SIMPL-S01) | Own COUNTERPARTY_API_KEY; no start when missing or equal to an inbound key; no fallback. Barry, 19 Dec 2026. | approved | R-008 | refines D22, D44, D50 |
| D66 | What the Provider signs (SEC-X02, SIMPL-S02) | credentialSubject from its own record, only the D17 fields; a difference with the Consumer's values fails validation. Barry, 19 Dec 2026. | approved | R-009 | refines D17, D18 |
| D67 | Participant ids with dots (SIMPL-S03) | Participant id patterns become ^[A-Za-z0-9:.%_-]{1,256}$. Barry, 19 Dec 2026. | approved | R-010 | refines D36 |
| D68 | Offer timeout stops after a definite refusal | The scheduler retries only no answer, timeout, open breaker or 5xx; 404, or 409 again after 60 seconds (D42), ends the retries; the copy stays CREATED, with an internal reason and one ERROR line for a person. Barry, 22 Dec 2026. | approved | R-011 | refines D15 |

Minors without a decision: P-014 (connector-facing path shapes kept by D4), P-015 (Belgif rules for the guideline owners), B-015 to B-019 (process text, numbering, links and stories outside BP07; owner questions only).

## Environment choices

| Id | Topic | Choice |
|---|---|---|
| E1 | Services, ports and base paths | Contract Manager on port 8085, base path /contract/v1; Contract UI backend on port 8086, base path /contract-ui/v1 (the published server URLs). In the test environment both run over plain HTTP inside the container network; TLS is terminated in front of them in a real deployment (API-25). Health: GET /health (liveness and readiness groups) without credentials. Configuration only through environment variables (MACH-07, NFR-11). |
| E2 | Identity provider (reuse: Keycloak) | Keycloak, realm 'simpl', client 'contract-manager-ui' (public client, direct access grants enabled for the tests, audience mapper adding 'contract-manager'). Realm roles CONTRACT_READ and CONTRACT_WRITE, read from realm_access.roles. Test users (passwords from environment variables): 'cm-writer' with CONTRACT_READ and CONTRACT_WRITE, 'cm-reader' with CONTRACT_READ, 'cm-norole' with no role. Access token lifespan for this client: 60 seconds, so a test can see an expired token rejected with 401. Both services validate tokens against the realm's issuer and JWKS. |
| E3 | API keys | Header X-Api-Key. Contract Manager accepts CM_API_KEY_CONNECTOR (used by tests as the connector and the counter-party), CM_API_KEY_UI_BACKEND (used by the UI backend), CM_API_KEY_MONITORING (scope 'statistics') and CM_API_KEY_PLAIN (no scope); only the statistics operation checks the scope. The UI backend accepts UI_API_KEY (used by the Contract Manager) on POST /contractOffers. Test values are fixed strings in the test environment file; in production they come from OpenBao. |
| E4 | Stores and broker (reuse) | PostgreSQL, one database per service ('contract_manager', 'contract_ui'), schema managed by migrations in each service (MSV-02). MinIO bucket 'contract-clause-documents' for uploaded documents. Kafka (single broker in the test environment) for the notification topic; tests read the topic to check SIMPL-21966. The scheduler lock lives in the UI backend database. |
| E5 | Short times and fixed values for black-box tests | Test profile values: OFFER_TIMEOUT=PT20S and the scheduler every 5 seconds (production P7D and '0 0 1 * * *'); access token lifespan 60 s (E2); clock skew for VC validity 60 s; outgoing read timeout 5 s and stub TIMEOUT mode sleeping 10 s; circuit breaker open time 30 s (5 s since D62); notification retries 1 s, 2 s, 4 s. TRUSTED_ISSUERS='did:web:issuer.provider.test,did:web:issuer.consumer.test,did:web:issuer.federated.test'. Tests poll asynchronous results every 500 ms for up to 10 s. |
| E6 | Stubs for external services (all keep state) | One stub service per neighbour, each keeping state in memory until reset, each with control endpoints: GET /__calls (recorded requests with path, headers and body), DELETE /__calls, POST /__control {mode: OK, FAIL_500, UNAVAILABLE (503), FULL (507), CORRUPTED (500 with body), TIMEOUT}. Connector: POST /signed/{id}/{true\|false}, POST /notifications/{id}. VC Issuer: POST /credentials (issues a VC with id, issuer from its configured DID, validFrom now, validUntil now plus 365 days), GET /credentials/status?id= (ACTIVE unless set), POST /__credentialStatus {id, status}. Signer Service: POST /signatures (adds a proof), POST /signatures/validation (answers VALID unless set), POST /__validationResult {credentialId or '*', result: VALID\|INVALID\|INDETERMINATE}. Wallet: POST /credentials (stores; 201), GET /credentials (lists stored). Counter-party: POST /usageContracts/{id}/lifecycleMessages (records, answers 200). Consent Management: GET /consentAssertions?contractNegotiationId=&type=CONTRACT, POST /__consentAssertions {contractNegotiationId, consentAssertionId, status} to create or change one, so 'status as read again' can be tested. Participant directory: GET /participants/{id} (answers {email} when set), POST /__participants {id, email}. Base URLs are environment variables: CONNECTOR_URL, VC_ISSUER_URL, SIGNER_URL, WALLET_URL, COUNTERPARTY_URL, CONSENT_URL, CONSENT_UI_URL, PARTICIPANT_DIRECTORY_URL. |
| E7 | Correlation id and logs | Request header X-Correlation-Id is taken when present (1 to 64 characters of [A-Za-z0-9-]) or generated as a UUID; it is returned in the response header, put in every problem body, passed on every outgoing call and Kafka message, and written in every log line. Logs are JSON lines to stdout. |
| E8 | Reuse record | Reused products: Keycloak (identity), Spring Cloud Gateway (Tier 1 and Tier 2 authorisation and rate limits in deployment, not in the test environment), OpenBao (secrets in deployment), PostgreSQL, Kafka, MinIO, EDC through the connector stub (the real connector is called through its published endpoints), simpl-http-client for outgoing agent-to-agent calls, the Simpl-Open patterns (saga, circuit breaker, retry, graceful degradation, scheduler with a lock). Reused services through stubs: VC Issuer, Signer Service, wallet, Notification Service (Kafka), Consent Management. Built here: only the two services' business logic; no own identity, crypto, storage, broker or email code. The front end, when built later, uses participant-fe-components. |
| E9 | Environment values added after steps 21 and 22 | CONTRACT_UI_FRONTEND_URL (test http://frontend.test, D56); PARTICIPANT_ID (test did:web:participant.self.test; the counter-party stub sends did:web:participant.counterparty.test, D44); ESTABLISHMENT_TIMEOUT PT30S and its scheduler every 5 seconds in tests (production P8D, '0 0 2 * * *', D41); accept marker age 60 s (D42); Provider signing retries 1 s, 2 s, 4 s (D41). The connector stub records the new notification types; tests drive the Provider-side PATCH .../status and PUT /verifications themselves. |

## Quality targets

The project gives no NFR targets for this component; all targets are provisional and sized for one participant agent (Q5).

| Id | Characteristic | Measure, target and condition |
|---|---|---|
| Q1 | Performance: response time | 95th percentile response time, measured at the service with stubs answering within 50 ms: GET /usageContracts/{id}, GET /contractOffers/{id}, GET /agreements/{id}: below 300 ms; list operations with size 20 over 10,000 stored usage contracts: below 500 ms; connector-facing writes (search, create, verifications, offer receipt): below 500 ms; PATCH accept (five dependency calls): below 2 s. Condition: 50 concurrent users, the design load of Q5, test environment on one node. |
| Q2 | Performance: throughput | Sustain 20 requests per second of mixed traffic (70% reads, 30% writes) for 10 minutes with an error rate below 1% and the targets of Q1 met, on one replica of each service with 1 CPU and 1 GiB memory. |
| Q3 | Capacity: limits | The limits of D31 are enforced and answered with the defined error (400 or 413), never with a crash or a timeout: page size 100, reason 1000 characters, humanReadable 1 MiB, JSON body 2 MiB, upload 10 MiB. Each container has CPU and memory limits; thread pools, connection pools (10 per service) and in-memory queues are bounded. |
| Q4 | Reliability: availability, recovery and backup | Availability 99.5% per month for each service (health readiness UP). Recovery time objective 4 hours, recovery point objective 1 hour. PostgreSQL: daily full backup plus continuous WAL archiving; MinIO: bucket versioning plus a daily copy. The restore is tested in step 70: restore a backup into an empty database and read back a usage contract and a document's metadata. Graceful shutdown within 30 s: in-flight requests finish, nothing is left half written. |
| Q5 | Capacity: design load and scaling | Design load per participant agent: 10,000 usage contracts, 500 new negotiations a day, 50 concurrent UI users, 20 requests per second peak. Both services are stateless and scale horizontally by adding replicas; state lives in PostgreSQL, MinIO and Kafka only; the timeout scheduler runs on one replica at a time through a database lock; no in-memory session. |
| Q6 | Maintainability | Own line coverage at least 80% per service; mutation score at least 60% (PIT) on the domain packages; static analysis without HIGH findings; cyclomatic complexity at most 10 per method and methods of at most 50 lines; formatting per CODE-01 (Spotless, Palantir). |
| Q7 | Observability | Every request and message carries the correlation id (E7); metrics for request rate, errors and duration per operation are exposed in Prometheus format at /actuator/prometheus; trace context (traceparent) is passed to every outgoing call. |

## Questions for the owners, by impact

Highest impact first: a wrong guess here changes the data model, an interface to another component, or many tests.

1. **D5 Status model: one name per attribute and per state** (provisional): Confirm the two status attributes and their value sets, and add them to both CDMs.
2. **D2 The usage contract: aggregate, identity and parts** (provisional): Confirm that a usage contract starts with the request and that contractNegotiationId is its identity, with contractAgreementId as the connector's agreement reference.
3. **D22 Lifecycle actions and the counter-party channel** (accepted risk): Which channel carries lifecycle actions between the two parties, and which component refuses consumption of a suspended or terminated usage contract?
4. **D13 Calls to the connector** (accepted risk): Give the real 'notify EDC' endpoint, its payloads and its error behaviour, so the stub path and body can be replaced.
5. **D16 Validation: trigger, result values and read-back** (provisional): Is PUT /verifications the trigger on both sides? Should a technical error be retried automatically, and should a duplicate be stored as REJECTED instead of refused?
6. **D17 Credential, proof, trust, hash and validity formats** (accepted risk): Name the VC data model version, proof type, DID methods, trust anchors and revocation source, and confirm SHA-256 for the offer hash.
7. **D26 Authentication, roles and whose usage contracts a user reaches** (provisional): Confirm the two role names, CONTRACT_WRITE including read, and that all users of a participant see all its usage contracts.
8. **D21 Overview and details of usage contracts** (accepted risk): Where do resource name, Consumer name and Provider name come from in production (the connector, the catalogue, the identity provider)?
9. **D20 Notification after a failed validation (SIMPL-21966)** (accepted risk): Where does the Provider side get the Consumer's email address, and what are the topic name and the EmailNotification schema (SIMPL-29268)?
10. **D25 Contract Clause document upload (SIMPL-28846)** (accepted risk): Give the upload API definition: path, accepted types, maximum size and errors. Should identical content reuse the stored object?
11. **D23 Contract consent assertion (SIMPL-31047)** (accepted risk): Which Consent Management operation links a consent assertion to a usage contract, and what is the redirect URL?
12. **D24 Usage contract statistics (SIMPL-34633)** (accepted risk): Add the SIMPL-35765 definition to the input set; should lifecycle statuses be counted too?
13. **D14 Consumer accepts or rejects the offer, and Consumer signing** (provisional): Is the Consumer signing chain synchronous as decided? Is a user interface for rejecting an offer wanted (no story covers it)?
14. **D1 Scope of the build** (provisional): Is a contract manager front end expected in this build, or is the API that serves it enough for now? Does trust removal (SIMPL-35994/AC13) have any effect on existing usage contracts?
15. **D7 Lifecycle transitions after the agreement** (provisional): May the Provider reject a reactivation request? Should termination close an open request as decided here?
16. **D11 Existence check (POST /agreements/{contractNegotiationId}/search)** (provisional): Which connector endpoint and payload receive the existence check result? Which statuses count as an active usage contract?
17. **D12 Creating the usage contract offer and receiving it on the Consumer side** (provisional): Which fields form the machine-readable usage contract offer, and which connector endpoint receives it?
18. **D18 Provider signing (SIMPL-19934)** (provisional): Confirm 201 and the synchronous FINALIZED answer of .../issue, and that it serves as the retry for a failed automatic signing.
19. **D19 Wallet storage: oracle and failures** (provisional): Is a fall-back storage location wanted at all? Which wallet responses mean 'full' and 'corrupted'?
20. **D6 Establishment transitions** (provisional): Confirm the establishment transitions table, in particular that a REJECTED validation ends the negotiation.
21. **D10 Signed artefacts and when each side stores what** (provisional): Confirm that the Consumer stores both its own VC and the countersigned VC, and that BP07.07 means the signed usage contract offer.
22. **D3 Ownership of concepts between the two services and the neighbours** (provisional): Confirm the Contract Manager as owner of the offer state, with the UI backend as presentation and timer.
23. **D36 Changes to the published contracts** (provisional): Accept these changes into the published OpenAPI files of both services (one minor version up, with the new operations).
24. **D34 Concepts without a CDM class, and the CDM status** (accepted risk): Will the two CDMs be updated with these classes and value sets, moved next to the APIs and approved?
25. **D27 One error format and one status code per situation** (provisional): Is 500 the wanted code when a dependency is down, or should it be 503?
26. **D15 Offer timeout scheduler** (provisional): Confirm that accepted offers are never timed out and that an offer exactly at the timeout is terminated.
27. **D9 Usage contract offer: names and fields on the wire** (follows the specs): Fix the examples and the UI CDM to the schema names, and confirm that contractData can be dropped.
28. **D8 Offer decision names** (follows the specs): Rename APPROVED to ACCEPTED in contract-manager-be at the next major version?
29. **D4 Connector language stays at the connector-facing operations** (provisional): Confirm that assetId always holds the resource description id.
30. **D30 Content from the other party** (provisional): Confirm the allowed HTML elements of the human-readable version.
31. **D31 Limits** (provisional): Confirm the limits, and which gateway rate limit applies to offer requests.
32. **D32 Behaviour when a dependency is slow or down** (provisional): Confirm the timeouts and the retry policy per dependency.
33. **D33 Commit points of the multi-step flows** (provisional): Is an orphan VC in the wallet after a failed accept acceptable?
34. **D28 Order of checks** (replaced by D60; question closed): Confirm the order, in particular 400 before 403.
35. **D35 Terms for parties, neighbours and objects** (follows the specs): Align the story headings (SIMPL-21924 'A Provider requests' is a Consumer action).

### Added after step 21 and step 22 (18 Dec 2026), by impact

These change hand-overs between the two parties or the published contracts, so they rank with the top of the list above.

36. **D40 The Provider side becomes active only after the Consumer confirms** (provisional): Confirm this, and name the connector message that carries USAGE_CONTRACT_CONFIRMED (SIMPL-35863 is not in the set).
37. **D38 Who produces the human-readable terms and their hash** (provisional): Who renders the terms in production? Add humanReadable and hash to ContractAgreementCreate.
38. **D39 How the Consumer's signed usage contract offer reaches the Provider** (provisional): Which connector message carries it (SIMPL-35440, SIMPL-35888 are not in the set)?
39. **D41 Establishment that does not progress** (provisional): Confirm the establishment timeout (P8D), that the connector calls PATCH .../status TERMINATED on the Provider side after /signed/false, and who resubmits a FAILED validation.
40. **D44 Inbound lifecycle messages** (accepted risk): How does the Tier 2 channel authenticate the sending participant?
41. **D46 Billing (BP10) and POST /agreements/search** (provisional): Who calls POST /agreements/search, and does billing need an event on lifecycle changes? Add the billing story.
42. **D50 API keys limited to their caller's operations** (provisional): State the caller of each operation in the OpenAPI.
43. **D49 Versioning** (provisional): Is 2.0.0 on /v1 without a parallel old contract acceptable?
44. **D42 Accept and timeout of the same offer** (provisional): Is /signed/{id}/true idempotent at the connector, and is the first call final?
45. **D47 Parallel negotiations** (provisional): Should an open negotiation block a new one instead of the check before signing?
46. **D37 PUT .../update retired** (provisional): Remove it from contract-manager-be, or add the story that defines it.
47. **D22, for the adapter owners (P-011)** (accepted risk): State the refusal of consumption for a usage contract that is not ACTIVE on POST /transfers (status code and problem type), and restrict the providerEndpoint targets.
48. **D45 Lifecycle scope** (provisional): Will BP11 be published, and may billing trigger SUSPEND?
49. **D43 Lifecycle convergence** (provisional): Is a user repeat the way to converge, or should the Contract Manager reconcile on its own?
50. **D51 AsyncAPI** (provisional): Notification Service owner: confirm the topic name and the EmailNotification schema (SIMPL-29268).
51. **D54, D55, D56, D52 Wire details** (provisional): Change the PATCH 200 schema to an object, add application/json to GET .../file, format date-time on every date field, describe offerUrl as the front end page, add 'security: []' to /health.
52. **D48 The Consumer's original request** (provisional): Reword BP07.12 to 'against the received offer', or say which component records the request.
53. **Process owner, minors B-015 to B-019**: add a step 'Consumer stores the signed usage contract' after BP07.12, the timeout outcome and the notification step after BP07.08; align the dynamic view with the BP07 order; publish a mapping from steps to detailed requirements; say whether Contract Clause documents become part of the offer. Step 12b should run again on the current input set (B-018).
54. **D57 Contract changes** (provisional): Accept these changes into the published OpenAPI files together with D36.

## Totals

- Decisions D: 57 (5 follow the specs, 42 provisional, 10 accepted risk).
- D1 to D36: 4 follow the specs, 23 provisional, 9 accepted risk. D37 to D57: 1 follows the specs (D53), 19 provisional, 1 accepted risk (D44).
- Environment choices E: 9. Quality targets Q: 7.
- All blockers of steps 20, 21, 22 and 23 (33) and all their majors are closed or given a default; minors F-028, F-053, D-019, D-020, D-021, D-022, D-023, F-060, P-012 and P-013 are covered where a decision touched them.
