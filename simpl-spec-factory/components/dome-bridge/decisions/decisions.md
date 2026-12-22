# Decisions (step 30a): dome-bridge

> Confirmed by Barry, 22 Dec 2026: "yes" to all 18 gate questions; all 51 decisions (D1 to D40, E1 to E6, Q1 to Q5) hold as written. D17, D30, D11, D36, D37 and D40 items 2 and 8 go to step 02 QUESTIONS.md as A20 to A22.

Written 22 Dec 2026 by a fresh agent with the 30a brief. **Every decision here was a proposal for the operator (Barry); he confirmed all of them on 22 Dec 2026.** The `status` field uses the brief's values (`follows the specs`, `provisional`, `accepted risk`); each decision also carries `kind` and `route` in `decisions.json` (who must answer, or which approved step it goes back to). No decision changes the meaning of an approved step: where a better rule would, the build default follows the approved step and the change is proposed back to that step's QUESTIONS.md.

Inputs read: the specs, inventory and validation files of this component, the stub contract, the project and engine rules, the reuse catalogue, RUN-JOURNAL.md, and (as the coordinator asked) the approved process files of steps 1 to 4: ARCHITECTURE.md, DECISIONS.md and the QUESTIONS.md answers. Nothing of earlier runs.

## Source hierarchy

1. Operator decisions for this run (RUN-JOURNAL.md, 22 Dec 2026) and the approved cross-step decisions (process DECISIONS.md D1 to D9 and the answered QUESTIONS.md rows of steps 1 to 4). When two of these disagree, the more recent one wins. Reason: they are the latest approved statements and they override the files they changed.
2. Acceptance criteria, for behaviour (what a test observes). Reason: the tests are built from them.
3. Step 2 architecture (state models 3.2 and 3.3, section 6 mechanisms, AD-01 to AD-12), for rules the criteria do not state. Reason: approved and more precise than the requirements.
4. The OpenAPI, for the wire format (paths, names, fields, status codes, problem types). Reason: the writers build and test the contract. Where a criterion and the OpenAPI disagree on behaviour, the criterion wins; on format, the OpenAPI wins.
5. Requirements (DOME-R) and the business process (BP-DOME), for intent and failure exits.
6. The DOME stub contract (operator input, not approved in steps 1 to 4): only for the DOME side of the stub, never for Bridge behaviour.
7. Project rules (Belgif authoritative for this API, D6 of the process) and engine rules fill what is left. A deviation names the rule.

One error format for the whole component: RFC 9457 problem details, `application/problem+json`, types `urn:problem-type:simpl:domeBridge:<name>` (AD-10).

## Decisions by theme

### Input scan

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D1 | Input scan hits | False positives: quoted detection examples in engine files. No action. | provisional (false positive) | I-001, I-002, I-003, I-004 |

### Security and secrets

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D2 | Roles per operation | FEDERATION_MANAGER for I1, I2, I5; QUERY_MAPPER_ADAPTER for search and search scope; dome-publisher for the four offering operations, getOffering included. Others 403; no or bad token 401. | follows the specs | P-001, F-009 |
| D3 | Token checks | Signature, issuer, expiry; roles in realm_access.roles; user = preferred_username; no audience. | provisional | F-022, P-018 |
| D4 | Credential secret content | OpenBao secret/dome-bridge/<name>, keys clientId, clientSecret; token endpoint: client credentials, bearer on writes; no token endpoint: key accessToken as bearer. | accepted risk (O5) | F-006 |
| D5 | Secret names | Pattern ^[a-z0-9][a-z0-9-]{0,62}$ else 400; fixed prefix; missing secret 422; the Federation Manager writes the secret outside the component; a replaced secret is not deleted. | provisional | F-021, P-002, B-006 |

### Search

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D6 | DOME query | One GET per attempt; text in q, the attributes it matches in qFields (the deployment's quick-search attributes, DOME-R09; default all four; stub: any-of, case-insensitive, contains); attribute names are equality filters only, reference fields as <field>.name; AND between q and the filters; offset and limit; total from X-Total-Count. Amended 22 Dec 2026 (Barry: yes); qFields added the same day for DOME-R09. | accepted risk (DOME matching rule) | F-001, D-009 |
| D7 | Retired offerings | Returned as DOME returns them; no filtering. | provisional | F-003 |
| D8 | Contact points | Stub-only providerContacts array, copied unchanged (A18 holds). | accepted risk (A18) | F-002 |
| D9 | Search retries | Retry once on timeout, connection error, 408, 429, 5xx; then 503 for no answer or open circuit, 502 for an HTTP error. | provisional | F-013 |
| D10 | Data from DOME | Drop items without id or name; href built by the Bridge; plain text; 502 for an unreadable or over 5 MB answer; failureReason cut at 500 characters. | provisional | F-019, P-007 |
| D11 | Search schema missing | 502 schemaNotLoaded on searchDome. | provisional | P-006 |

### Schemas and neighbours

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D12 | Who loads the schemas | The Bridge ships both schemas and loads them; reads on start and when missing; version check every 5 minutes. | follows the specs | B-001 |
| D13 | Neighbour contracts | Schema Manager base URL is a deployment value; stub answers 401, 404, 200 on repeat; any other answer is schemaNotLoaded. | accepted risk (S2, C1) | P-010, P-011 |
| D14 | Publication schema | Every listed field required (422 mappingFailed); same-name mapping to TMF620; version = aiServiceVersion. | accepted risk (S2) | F-004 |

### Offerings

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D15 | External reference | Deployment value attribute simplExternalReference, value <dataSpaceId>:<aiServiceId>; retired does not count as found. | accepted risk (O6) | F-005 |
| D16 | Found before retry | PUBLISHED with the found id, no write. | provisional | F-010 |
| D17 | DOME 404 | A rejection: FAILED, 'offering unknown in DOME (404)'; deactivation stops. | follows the specs; change proposed to step 02 | F-011, B-002 |
| D21 | Orders by state | Table 3.3 by record state; DELETE during DEACTIVATING follows the table; PUT on FAILED, PUBLISHING, WITHDRAWING, WITHDRAWN 409. | follows the specs | F-008, B-008 |
| D22 | Time bounds | Sum of delays plus one lease (twice the delays with a look-up); per offering for a deactivation. | follows the specs | F-012 |
| D28 | aiServiceId characters | ^[A-Za-z0-9._~-]{1,200}$ else 400. | provisional | P-005 |

### Onboarding and deactivation

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D18 | Forced deactivation | None; stays CONNECTED with deactivationFailure. | follows the specs; change proposed to step 01 | B-003 |
| D19 | Deactivation takeover | Work item with a lease; another replica takes over. | follows the specs | B-004 |
| D20 | Deactivation per state | 202 from CONNECTED and APPROVED; 409 from the other states; 404 without onboarding. | follows the specs | F-007, B-005 |
| D24 | Versions | Discovery configuration restarts at 1; onboarding version only goes up; a new request clears decision, failure, connection and profile change fields. | provisional | F-015, P-013 |
| D29 | Empty profile patch | 400; minProperties 1. | provisional | P-014, F-025 |
| D33 | Prepared onboarding request | The stored profile, readable with GET /onboarding. | provisional (O4 later) | B-007 |

### API behaviour, limits and operations

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D23 | Order of checks | 401, 403, 413, 415, 400, 404, 428, 412, 409, 422, 502 or 503; idempotent 200 for publish first; If-Match with nothing stored 412; update checks the environment. | provisional | F-017, F-014, P-012 |
| D25 | Audit entries | JSON fields user, time, action, target, result, correlationId; every changing call, refused ones included. | provisional | F-016 |
| D26 | Own dependencies down | 5 second timeouts; 500 internalError for PostgreSQL and OpenBao; 502 for the Schema Manager; 503 for the token endpoint; failed secret delete sets secretRemovalRequired. | provisional | F-018 |
| D27 | Limits | 1 MB body (413), filters 20, documentRefs 20, description 100 properties and 64 KB, string lengths; no rate limit. | provisional | F-020, P-004, B-010 |
| D30 | Collection answers | listDomeEnvironments answers {items: [...]} (Belgif, D6). | provisional (fix at source proposed) | P-003 |
| D31 | Correlation id | W3C traceparent, passed on. | provisional | P-008, F-024 |
| D32 | Health | Actuator liveness and readiness on the management port, no token. | follows the specs | P-009 |
| D38 | Content negotiation | 406 and 415 as problems; unknown properties ignored. | provisional | F-023, P-015, P-016 |
| D39 | Smaller points | Versions not ordered; domeReference stored and returned; id in DomeOfferingSummary = domeOfferingId; 'rejects' and 'refuses'; caller named GA AI services; CDM names for correction and withdrawal proposed. | provisional | F-026, F-027, D-008, D-010, D-005, D-013 |
| D40 | Contract changes | The list of every place where the contract becomes stricter or wider (for the writers and the step 70 fuzzing). | provisional | none (brief step 8) |

### Terms and data model

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D34 | Live offering | 'live offering' for a record with a domeOfferingId not WITHDRAWN; 'published' only for the state. | provisional | D-001 |
| D35 | Offering record, DOME offering | Two terms, never 'offering' alone where ambiguous. | provisional | D-002 |
| D36 | Publication connection | Value object of the onboarding in the build; CDM change proposed to step 02. | provisional | D-003 |
| D37 | Owned and external classes | Only Bridge-owned data is stored; marking in the CDM proposed to step 02. | provisional | D-004 |

## Environment choices

| Id | Topic | Choice |
|---|---|---|
| E1 | Identity provider | Keycloak realm simpl, roles FEDERATION_MANAGER, QUERY_MAPPER_ADAPTER, dome-publisher; users fm1, qma1, publisher1, norole1; clients dome-tests and dome-tests-short (5 second tokens). |
| E2 | Store and secret store | PostgreSQL 16 database domebridge (Liquibase); OpenBao dev mode, KV v2 mount secret, Bridge policy on dome-bridge/*, names starting with protected- not deletable. |
| E3 | Stubs with state | DOME stub keeps offerings in memory (D6, D8, D15, token endpoint), with reset, seed, fault injection and a request journal; Schema Manager stub keeps loaded schemas. No Query Mapper Adapter. |
| E4 | Deployment values and ports | build.yaml values (delays 2, 4, 8 s, lease 15 s, timeout 5 s, circuit 5 and 30 s); plus dataSpace.id energy-ds, dome.externalReference.attribute simplExternalReference, secret prefix dome-bridge/. Ports 8690 to 8699 as build.yaml. |
| E5 | Test order | Clean stack; 'no onboarding' scenarios first; stubs reset per scenario; state set through the API. |
| E6 | Reuse | Keycloak, OpenBao, PostgreSQL, simpl-http-client from the catalogue; Resilience4j through Camel; Spring Security resource server; Spring ProblemDetail. Nothing built that the catalogue offers; no messaging needed. |

Short times for black-box tests: tokens of 5 seconds (dome-tests-short), retry delays 2, 4, 8 seconds and a lease of 15 seconds, circuit open 30 seconds. Stubs that keep state: DOME and Schema Manager (E3).

## Added after the input refreeze (22 Dec 2026): proposals, not yet confirmed

The changed criteria and OpenAPI (A20 to A22) were read against D1 to D40, E1 to E6 and Q1 to Q5. The other changes are already settled: D11, D23, D27, D29, D30, D31, D38 and D40. The confirmation at the top of this file does not cover the rows below.

| Id | Topic | Decision | Status | Closes |
|---|---|---|---|---|
| D41 | 404 on a retire | WITHDRAWN, no retry, also in a deactivation; 404 on a patch stays FAILED. Refines D17 (A20). | follows the specs | F-011, B-002 |
| D42 | Order of the 406 check | 401, 403, 413, 415, 406, then 400; before any work, 204 operations included. Refines D23 and D38. | provisional | none (DOME-2/AC13) |
| E7 | Schema not in memory in tests | Reset the Schema Manager stub, then restart only the Bridge (stack.sh schema-forget); no test endpoint. | provisional (environment) | none (DOME-6/AC27, DOME-16/AC6) |

## Quality targets

| Id | Characteristic | Measure and target | Condition | Source |
|---|---|---|---|---|
| Q1 | Response time, throughput | Bridge answers searchDome within 10.5 s when DOME does not answer; p95 searchDome below 500 ms, other operations below 300 ms; at least 20 searches/s, errors below 1 percent | DOME stub at most 100 ms, 10 concurrent callers, 2 minutes | DOME-R25, V8; rest provisional |
| Q2 | Limits, resource use | Limits of D27 and D10 answered with defined errors; bounded queries; Bridge container 512 MB, 1 CPU | any load | NFR-04, NFR-05 |
| Q3 | Availability, recovery | Available when the GA agent is; ready within 60 s; 99.5 percent per month, recovery time 30 min, recovery point 24 h; restore of the domebridge database tested in step 70 | production | DOME-R26; rest provisional |
| Q4 | Design load, scaling | One data space; 20 searches/s; 1000 offering records; 10 orders/min; 2 replicas, state only in PostgreSQL | production | DOME-R24; numbers provisional |
| Q5 | Maintainability | Line coverage at least 80 percent; mutation score at least 60 percent on the core; no HIGH static analysis finding; complexity at most 15 per method | build | build.yaml, NFR-09 |

## Questions for Barry and the other owners (by impact)

1. **DOME initiative, matching rule (D6):** how does DOME combine query parameters? The stub assumes any-of in one request. If real DOME needs one request per attribute, DOME-6 call counts change (back to step 03).
2. **DOME initiative, O6 (D15):** the external reference attribute and the data space identifier. The build uses simplExternalReference as a deployment value.
3. **DOME initiative, O5 (D4):** token interface and credential form. The build assumes clientId and clientSecret, plus accessToken where no token endpoint exists.
4. **Schema team, S2 (D14, D13):** is every listed field required, or does DomeSchema get a required flag and a mapping table; base path and failure answers of the schema operations.
5. **DOME initiative, A18 (D8), and Barry for the stub contract:** where DOME gives provider contact points; add the stub-only providerContacts property to the stub contract.
6. **Barry (D7):** may a Consumer see retired DOME offerings? If not, a new rule for step 01.
7. **Back to step 02 (D17):** should a 404 on a retire count as withdrawn?
8. **Back to step 01 (D18):** a forced deactivation when DOME ends the membership or refuses for good.
9. **Barry (D2):** may the Federation Manager read offering records (would change step 2 section 6)?
10. **Back to step 02, CDM (D36, D37, D39):** PublicationConnection value object; owner marks on AiService, DomeOffering, DomeSchema, DomeEnvironment; CDM names OnboardingCorrection and OnboardingWithdrawal.
11. **Step 02 OpenAPI carries (D30, D11, D40):** listDomeEnvironments as an object with items; 502 schemaNotLoaded on searchDome; the limits and patterns.
12. **Barry, defaults to confirm:** check order (D23), versions (D24), audit format (D25), dependency failures (D26), limits (D27), aiServiceId pattern (D28), empty patch (D29), traceparent (D31), unknown properties ignored (D38), the prepared onboarding request (D33, DOME O4 later), wording 'live offering' in DOME-R17 and the UI text (D34, back to steps 01 and 04), quality targets Q1 to Q5.
13. **Barry, input scan (D1):** confirm I-001 to I-004 as false positives.
14. **Barry, proposals after the refreeze (D41, D42, E7):** D41 replaces the retire part of D17 (question 7 is answered by A20); 406 before any work; a Bridge restart as test setup.

## Addendum confirmed

Barry, 22 Dec 2026: "yes" to D41, D42, E7 and the new E8 (DOME-6 AC21: restart the Bridge with other quick-search values) and E9 (tests use only the four quick-search names; no refusal rule).
