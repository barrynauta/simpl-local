# Contract Management: run 1 decisions compared with this run

Run 1: `spec-digest.md` (input frozen 29 Oct 2026), decisions run1 D1 to run1 D83. Three rows were revised in run 1.2 on 4 Nov 2026 (run1 D13, D65, D66); they are compared in their revised form, with a note where the original differs. Section 7 of the digest (C1 to C6, added 29 Oct 2026 after the build) is a later addition and is counted separately at the end.

This run: findings of step 20 (`validation/ac-findings.json`, F-001 to F-069) and step 23 (`validation/domain-findings.json`, D-001 to D-024), and the decisions of step 30a (`decisions/decisions.json`, 30a D1 to D36, E1 to E8, Q1 to Q7).

To keep the two numbering schemes apart, run 1 decisions are written `run1 Dn`, step 30a decisions `30a Dn`, and domain findings `D-0nn`.

Classes:

- `found`: a step 20 or 23 finding names the gap. The result says whether the 30a decision `agrees`, `differs`, or is an `accepted risk` (30a status "accepted risk").
- `decided only`: no finding names the gap, but a 30a decision settles it.
- `missed`: neither a finding nor a 30a decision covers it.
- `environment` or `scope`: a run 1 choice of test environment, stub design or build scope, not a spec gap. Left out of the counts.

One fact shapes the comparison. The input set of 18 Dec 2026 is not the one of 29 Oct. Seven stories run 1 relied on are not in this run's inventory: SIMPL-35440, 35526, 35584, 35677, 35858, 35863, 35888 (and 32509, 32511, 21963, 22690). New ones are in it, for example SIMPL-35994, and the lifecycle stories now name roles CONTRACT_READ and CONTRACT_WRITE. Several "differ" rows follow from that change, not from a different reading of the same text.

## Summary

| Measure | Count |
|---|---|
| Run 1 decisions (run1 D1 to D83) | 83 |
| of which `environment` | 15 |
| of which `scope` | 1 |
| Counted gaps | 67 |
| `found` | 57 (85 %) |
| `decided only` | 6 (9 %) |
| `missed` | 4 (6 %) |
| of the missed: source story not in this input set | 2 (run1 D5, D22) |
| Found: 30a agrees | 15 |
| Found: 30a differs | 32 |
| Found: 30a accepted risk | 10 |
| Found: open (no 30a decision) | 0 |
| Decided only: agrees / differs | 2 / 4 |
| Blockers and majors of this run | 81 (29 blockers, 52 majors) |
| of which match a run 1 decision | 66 |
| of which `new` | 15 (2 blockers, 13 majors) |

## Per decision

| Run 1 | Topic | Class | Findings | 30a | Result | Why |
|---|---|---|---|---|---|---|
| D1 | Same paths on two backends | found | D-009, F-057 | D3, D8, D12, D14 | agree | Both: UI backend PATCH calls CM PATCH, CM POST /contractOffers calls UI backend POST. |
| D2 | Which party a call runs at | found | F-050 | D2, D14 | differ | Run 1: own participant id in config, wrong side 400 wrongParty. 30a: side stored on the record by the creating call, wrong side 409. |
| D3 | No orchestrator, direct HTTP | found | D-022, F-057 | D8, D13, D35 | agree | Both drop the orchestrator and the flow.puml calls; CM calls the connector over HTTP. |
| D4 | Story path or method versus OpenAPI | found | F-057, F-020 | D8, D18 | agree | OpenAPI wins on method and code in both (PATCH 200; 201 for /issue). |
| D5 | GET /verifications/{nid}/vc | missed | none | none | | Source SIMPL-35440 is not in this input set. |
| D6 | Read model and lifecycle API | found | F-033, F-039 | D21, D22 | differ | Both add CM operations. Run 1: /contracts, reached only through the UI backend. 30a: /usageContracts, called by the user with a token on CM. |
| D7 | UI backend operations for the UI | found | F-033 | D21, D26 | differ | Run 1: UI backend proxies list, details and actions. 30a: no proxy; user-facing reads and actions live on CM. |
| D8 | GET /contractOffers object or list | decided only | none | D36 (13) | differ | Run 1: bare JSON array. 30a: paged object {items, page, size, totalItems}. |
| D9 | Offer field names | found | D-007 | D9 | differ | Run 1: responses use the example names (humanReadableData, hashData). 30a: schema names (humanReadable, hash), contractData dropped. |
| D10 | Offer status vocabularies | found | D-004, F-056, F-057 | D5, D8, D36 (10) | agree | Both: APPROVED on CM means accepted, UI backend adds TERMINATED, SIGNED on /update is 400. |
| D11 | Error format | found | F-030, F-064, F-069 | D27, D29 | differ | Both RFC 9457. Run 1: types validationFailure, argumentTypeMismatch, component types. 30a: generic types (badRequest, conflict) plus errors[] list. |
| D12 | Unknown id without documented 404 | found | F-050, F-021, F-046 | D14, D18, D36 | differ | Run 1: 400 validationFailure. 30a: adds 404 to those operations. |
| D13 | Health (revised run 1.2) | decided only | none | E1, D28 | differ | Run 1.2: API key required, 401 without. 30a: no credentials. Original run 1 (open health) matches 30a. |
| D14 | Correlation id | decided only | none | E7 | agree | Both: X-Correlation-Id, generated if absent, echoed, passed on. |
| D15 | Date-time format | decided only | none | D9 | differ | Run 1: local date-time without offset on documented responses. 30a: date-time in UTC. |
| D16 | Id formats | found | F-002, F-006 | D2, D11, D12 | differ | Same pattern ^[A-Za-z0-9:-]; run 1 max 100, 30a max 128; aid UUID in both. |
| D17 | Who starts the negotiation | scope | F-023 | D1 | | Both put BP07.01 and the catalogue part out. |
| D18 | One negotiation id for both parties | found | D-011, D-012 | D2, D4 | agree | Both key the usage contract by contractNegotiationId; neither maps DSP process ids. |
| D19 | Existence check | found | F-001, F-002, F-004 | D11 | differ | Run 1: open statuses count, result by /isPresent callback, Provider record REQUESTED. 30a: only FINALIZED and ACTIVE or SUSPENDED count, result in the 200 body plus notification, record INITIATED. |
| D20 | /create: which party | found | F-005, F-006, F-007 | D12 | differ | Run 1: Consumer only (SIMPL-35526). 30a: Provider side, 409 on repeat; offer reaches the Consumer through CM POST /contractOffers. 35526 is not in this input. |
| D21 | Human-readable offer and hash | found | F-065, D-007 | D9, D17 | agree | Both: lowercase hex SHA-256 over the UTF-8 HTML. |
| D22 | Consumer notified offer is ready | missed | none | none | | Source SIMPL-35526 is not in this input set. |
| D23 | Accept or reject | found | F-024, F-036, F-046, F-050, F-057 | D14 | differ | Run 1: 400 offerNotPending, accept returns before signing. 30a: 409, 404, accept signs synchronously. |
| D24 | Consumer signing | found | F-049, F-059, F-008 | D14, D33 | differ | Run 1: asynchronous, failure gives FAILED with reason. 30a: synchronous, failure gives 500 and nothing recorded. |
| D25 | Provider validate-and-sign trigger | found | F-020, F-021, F-013 | D16, D18 | differ | Run 1: /issue starts validation and signing, 201 INITIATED. 30a: PUT /verifications starts validation; /issue runs signing synchronously, 201 FINALIZED. |
| D26 | How the Provider gets the Consumer VC | found | F-013 | D16 | differ | Run 1: CM pulls it through /vcExchange. 30a: it arrives in the PUT /verifications body. |
| D27 | Validation checks and reason codes | found | F-012, F-015, F-016, F-065 | D16, D17 | differ | Same SIMPL-21948 codes. Order differs: run 1 checks signature and trust before payload; 30a checks payload and validity first, signature last. |
| D28 | Duplicates and technical errors | found | F-017, F-018 | D16 | differ | Run 1: duplicate gets the normal response, IGNORED in history. 30a: duplicate gets 409. Both allow a fresh trigger after FAILED. |
| D29 | Provider outcome after validation | found | F-014, F-020, F-021 | D18 | differ | Run 1: SIGNED, failures FAILED. 30a: FINALIZED, failure leaves FINALIZING. |
| D30 | Notification of incorrect signature | found | F-025, F-026, F-027 | D20 | accepted risk | Both: Provider REJECTED only, email from the directory. Run 1: no retry. 30a: retry 30 s, CloudEvents. |
| D31 | Consumer verification of Provider VC | found | F-013 | D16, D19 | agree | Both: VC in the PUT /verifications body, success stores it and completes the contract. |
| D32 | Finalisation at the Provider (PATCH status) | found | D-002, D-020 | D6 | differ | Run 1: FINALIZED moves SIGNED to ACTIVE. 30a: FINALIZED only confirms an already FINALIZED record. |
| D33 | CM POST /contractOffers and PUT /update | found | D-009, D-006 | D12, D36 (10) | differ | Run 1: POST replaces the presentation, PUT REJECTED gives FAILED. 30a: POST creates the Consumer record, PUT gains 404 and 409. |
| D34 | Agreement read operations | found | F-009 | D19, D22 | differ | Run 1: /file is seven text lines. 30a: /file is the VC JSON; ContractAgreementData gains lifecycleStatus. |
| D35 | Contract validity and expiry | found | F-016 | D17 | accepted risk | Run 1: validUntil = signing + P365D, no expiry transition. 30a: validUntil from the VC Issuer, 60 s skew, expirationDate stored. |
| D36 | Notifying both parties of the outcome | missed | none | none | | BP07 "both parties are notified" has no finding and no 30a rule. |
| D37 | State machine | found | D-001, D-002, D-003, F-014, F-041, F-042, F-056 | D5, D6, D7 | differ | Run 1: one 11-value enum. 30a: four attributes (establishment, lifecycle, process, offer status). |
| D38 | Business versus technical status | found | D-001, F-056 | D5 | differ | Run 1: technical status mapped from the business status. 30a: technical status is a stored attribute of its own. |
| D39 | Reasons and justifications | found | F-067, D-016 | D22, D31 | agree | Both: one reason field, required per action, 1 to 1000 characters. |
| D40 | Wrong party, state, role | found | F-040, F-034 | D26, D27 | agree | Both: 401, 403, 409. |
| D41 | Who answers a revocation | found | D-002, F-044 | D7 | agree | Both: only the party that did not request. |
| D42 | From which states the Provider terminates | found | F-042 | D7 | agree | Same set: active or suspended, with any open request. |
| D43 | Consent status | found | F-037, F-038 | D23 | accepted risk | Run 1: CM field with four values, set by PUT. 30a: read live from Consent Management, ACTIVE or WITHDRAWN. |
| D44 | Offer expiry | found | F-051, F-052, F-053 | D15 | differ | Both: CREATED only, CM first. Run 1: CM gives TERMINATED with OFFER_EXPIRED. 30a: CM records a plain reject. |
| D45 | Effect on resource access | found | F-043 | D22 | accepted risk | Run 1: status only. 30a: lifecycleStatus exposed for the connector to enforce. |
| D46 | Transport between parties | found | F-039 | D22 | accepted risk | Run 1: Kafka on a shared broker. 30a: HTTP to a counter-party stand-in, counter-party first. |
| D47 | Lifecycle message | found | F-039 | D22 | accepted risk | Both idempotent on messageId; run 1 Kafka payload, 30a HTTP payload. |
| D48 | Counterparty message that does not fit | decided only | none | D22 | differ | Run 1: no change, history entry. 30a: 409 or 404 to the sender. |
| D49 | Status event | missed | none | none | | 30a has no status event stream. |
| D50 | Ordering and delivery | decided only | none | D22, D32 | agree | Both deduplicate on messageId. |
| D51 | How tests observe events | environment | | | | |
| D52 | Trust services as one stub | environment | | E6 | | |
| D53 | VC format and proof | found | F-065, D-010 | D17 | accepted risk | Both VC 2.0. Run 1: eddsa-jcs-2022, did:key. 30a: Data Integrity proof checked by the Signer Service, did:web. |
| D54 | Test keys and DIDs | environment | | E5 | | |
| D55 | Credential subject | found | D-010, F-065 | D17 | accepted risk | Run 1: eleven fields. 30a: five fields plus contractAgreementId on the Provider VC. |
| D56 | Producing bad signatures in tests | environment | | | | |
| D57 | Wallet errors | found | F-010 | D19 | agree | Both: no alternative location, story messages, the step fails. |
| D58 | What each wallet holds | found | F-008, D-017 | D10 | differ | Run 1: each wallet holds both VCs. 30a: Provider stores only its own VC. |
| D59 | Signer and issuer failures | found | F-021, F-062 | D18 | differ | Run 1: FAILED with SIGNING_FAILED. 30a: 500, record stays FINALIZING. |
| D60 | Contract record fields | found | D-016, D-019, D-005 | D21, D34 | differ | Field sets overlap; status fields differ (see D37). |
| D61 | Audit trail | found | F-013, F-069 | D16, D27 | differ | Run 1: append-only history in the API. 30a: validation fields and log lines, no history. |
| D62 | Aggregated audit data | found | F-047, F-048 | D24 | accepted risk | Run 1: /audit/contractStatusCounts by business status. 30a: /reporting/contractStatistics by establishment status. |
| D63 | Clause upload | found | F-029, F-030, F-031, F-032 | D25 | accepted risk | Both: new id per upload, SHA-256. Run 1: 5 MiB, API key. 30a: 10 MiB, user token. |
| D64 | Traceable in logs | found | F-069 | D27 | differ | Run 1: review only. 30a: log line content defined, a log line is the duplicate oracle. |
| D65 | CM authentication (revised run 1.2) | found | F-068, F-040 | D26, E3 | differ | Run 1: API key only, never 403. 30a: user tokens on user operations, scoped key gives 403. |
| D66 | UI backend authentication (revised run 1.2) | found | F-068 | D26 | agree | Both: bearer token for user operations, API key for machine ones. |
| D67 | Identity provider | environment | | E2 | | |
| D68 | Roles per operation | found | F-058, F-040 | D26 | differ | Run 1: contract_manager, consent_manager. 30a: CONTRACT_READ, CONTRACT_WRITE (new in the input). |
| D69 | Token from the other party | found | F-068 | D26 | differ | Run 1: issuer and participant_id checks. 30a: one instance per participant, no ownership check. |
| D70 | Connector callback authentication | environment | | | | |
| D71 | Screens | found | F-033, F-035, F-019 | D1, D21 | differ | Run 1: builds the UI. 30a: no front end; filters and paging on the CM API. |
| D72 | UI test hooks | environment | | | | |
| D73 | Buttons for disallowed actions | found | F-040 | D1, D21 | agree | Both drive actions from an allowed-actions list. |
| D74 | User without the role | found | F-034 | D26 | agree | Both: access denied (403). |
| D75 | Rendering the offer HTML | found | F-066 | D30 | differ | Run 1: sanitise on display. 30a: allow list, refuse on receipt. |
| D76 to D83 | Topology, keys, stubs, timing, faults, test data, time rules, seed data | environment | | E1 to E6 | | |

## Missed

| Run 1 | Topic | Why the validators may have missed it |
|---|---|---|
| D5 | GET /verifications/{nid}/vc | Its only source, SIMPL-35440, is not in this input set. No gap to find. |
| D22 | Email to the Consumer that an offer is ready | Its source, SIMPL-35526, is not in this input set. SIMPL-21966 (in the set) covers only the failed-validation email, which was found (F-025). |
| D36 | Both parties notified of the outcome | The sentence is in BP07, not in an acceptance criterion. Step 20 checks criteria; BP07 outcomes are not checked against the stories. |
| D49 | Status event per transition | No spec asks for it; run 1 added it for observability of the two-party test. The validators report spec gaps, not test-harness needs. |

## New in this run (blockers and majors with no run 1 decision)

| Finding | Severity | Topic | 30a |
|---|---|---|---|
| D-005 | blocker | "Usage contract" versus ContractAgreement: does the contract include the offer stage | D2 |
| D-006 | blocker | The offer has five names; is HumanReadableContractData the offer | D9 |
| F-011 | major | Struck SIMPL-19938/AC5: is a failed integrity check before storage still built | D10 |
| F-019 | major | Validation and signing "via UI and API" against backend-only stories | D1 |
| F-054 | major | SIMPL-35994 (new story): does it add build requirements | D1 |
| F-055 | major | Trust removal between data spaces: effect on contracts, 502 code | D1 |
| F-061 | major | Order of checks when errors combine | D28 |
| F-062 | major | Timeout and retry policy per dependency | D32 |
| F-063 | major | Commit point of each multi-step flow | D33 |
| D-008 | major | Owner of the CDM classes marked external, offer included | D3 |
| D-010 | major | Owner of the VerifiableCredential class across three CDMs | D3 |
| D-013 | major | Resource description versus assetId | D4 |
| D-014 | major | CDMs list no status values | D34 |
| D-016 | major | Story concepts without a CDM class | D34 |
| D-018 | major | CDMs "In review" and pointing to former repositories | D34 |

Nine of the fifteen come from the domain check (CDM and naming) and from cross-cutting checks (error order, timeouts, commit points), which run 1 did not run. Three come from stories that are new in this input (F-054, F-055) or a criterion that is now struck (F-011).

## Section 7 clarifications (later addition, not counted)

| Run 1 | Topic | This run |
|---|---|---|
| C1 | A duplicate keeps the last real validation result | 30a D16: a duplicate gets 409 and changes nothing. Same effect on the stored result. |
| C2 | Credential ids in details | Not covered. |
| C3 | CONNECTOR_CALLBACK history entries | Not covered; 30a has no history. |
| C4 | Trigger attribution for connector-caused transitions | Not covered; 30a has no trigger field. |
| C5 | Status shown after accept | F-049; 30a D14: accept returns after signing, status FINALIZING. |
| C6 | Overview column labels | D-015; 30a D5 puts the label mapping in the glossary; no UI is built (30a D1). |
