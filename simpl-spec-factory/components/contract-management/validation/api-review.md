# API review (step 21b): contract-management

Reviewed on 18 Dec 2026 against the input set of 18 Dec 2026: `contract-manager-be/openapi3-v1.yaml` (7aaafb7), `contract-ui-be/openapi3-v1.yaml` with `cdm.puml` and `flow.puml` (f5448c1), and `contract-consumption-adapter-be/openapi-contract-consumption-be-tier1-v1.yaml` (59c9225, context only). Read with the 21a checks, the 20b findings (F-), the 23b findings (D-) and the step 30 decisions (D1 to D36, E1 to E8, Q1 to Q7). Findings are in [`api-findings.json`](api-findings.json).

Step 30 already decides most of what the API lacks (D36 lists the changes to the published contracts). This review therefore adds what the decisions leave open or decide against a guideline.

## Summary

15 findings: **1 blocker, 10 major, 4 minor**.

| Rule (main) | Blocker | Major | Minor |
|---|---|---|---|
| COV-01, OWA-API9 | P-001 | P-004 | |
| MACH-05, BLG-evo-compat | | P-002 | |
| OWA-API5, OWT-A01 | | P-003 | |
| API-62, MSV-05 | | P-005 | |
| OWT-A02, OWA-API2 | | P-006 | |
| BLG-opbody-req | | P-007 | |
| BLG-evo-object, BLG-rep-struct | | P-008 | |
| OWT-A05 (date formats) | | P-009 | |
| MACH-10, BLG-hyp-links | | P-010 | |
| OWA-API7 and others (adapter) | | P-011 | |
| API-21, API-22 | | | P-012 |
| OWT-A05, API-57, BLG-oas-* | | | P-013 |
| SOA-09, API-11 | | | P-014 |
| BLG rules for the guideline owners | | | P-015 |

The 5 findings with most impact:

1. **P-001 (blocker)**: PUT /contractOffers/{id}/update must be built under D36(10), but nothing says what it does.
2. **P-002**: D36 breaks the connector and UI clients while both services stay on /v1 with no versioning decision.
3. **P-003**: every API key reaches every Contract Manager operation (E3), so the connector key can accept an offer for the Consumer.
4. **P-004**: POST /agreements/search has no story, no caller and no paging; most likely the billing side (BP10) is missing a story.
5. **P-005**: the Kafka producer of D20 has no AsyncAPI file (API-62 MUST), and the Kafka events in flow.puml are not retired.

## Blockers and their questions

| Id | Question | Options |
|---|---|---|
| P-001 | Is PUT /contractOffers/{contractNegotiationId}/update retired, or kept, and then who calls it, on which side, with which status transitions, and what does a 200 change? | Retire it (D3, D14, D15 cover every offer change, and the UI backend has no receiver); or keep it as an inbound connector call on the Consumer side with a transition table and a story. |

## Rule by rule

Columns are the three APIs: CM = contract-manager-be, UI = contract-ui-be, AD = contract-consumption-adapter-be (context only). "Decided" means the gap is open in the published file and closed by a step 30 decision that the build follows.

### Project review rules (with the Belgif rules that say the same)

| Rule(s) | CM | UI | AD | Evidence |
|---|---|---|---|---|
| API-01, API-02, DATA-27, DATA-29 | Partly | Partly | Partly | CDMs are 'In review' and point to the former repositories; the UI has a second, stale cdm.puml. Decided by D34; already D-018, D-024. |
| API-03, BLG-ctr-first | Partly | Met | Not met | AD has springdoc artefacts (a property named 'additionalProperties', JsonNode). CM history not visible. P-011. |
| API-10, BLG-col-name | Met | Met | Met | agreements, credentials, verifications, contractOffers, contracts, transfers. |
| API-11, BLG-meth-http, BLG-doc-patch | Partly | Partly | Met | Search writes (D11), PUT triggers validation, PATCH with the action in the path and no body. P-014. |
| API-15 | Met | Met | Met | American spelling throughout. |
| API-19, BLG-jsn-naming | Partly | Met | Met | ContractOfferStatusUpdate.additionalInfo (A-006). P-001. |
| API-22, BLG-oas-exampl | Partly | Partly | Partly | Examples contradict schemas. P-012, P-010, P-011; field names decided in D9. |
| API-28, BLG-ctl-res, BLG-ctl-reific, BLG-api-matur | Partly | Partly | Met | /create, /issue, /update, {operation} are verbs in paths; kept by D4. P-014. |
| API-30 | Met | Met | Met | /agreements/{id}, /contractOffers/{id}, /contracts/{id}. |
| API-49, ARCH-23, BLG-oas-doc, BLG-oas-descr | Partly | Not met | Met | CM description is technical only; UI says 'UI for contract and billing module'. P-013. |
| API-50, API-55, BLG-id-name, BLG-id-choice | Partly | Partly | Partly | Identifier properties keep connector names (contractAgreementId) and '@id' (JSON-LD). Decided by D2, D4. |
| API-51, BLG-hyp-links | Not met | Partly | Not met | References are bare ids (providerId, consumerId, assetId); decided by D4. offerUrl undefined: P-010. |
| API-54 | Not applicable | Not applicable | Met | Only AD has id schemas (ContractNegotiationId, TransferProcessId). |
| API-58, BLG-oas-enum | Met | Met | Partly | AD: ContractNegotiation.state and TransferProcess.state are free strings; Policy.type example outside its enum. P-011. |
| API-60, BLG-prop-req, BLG-opbody-req | Not met | Met | Met | .../issue body 'required: false' (P-007); no required fields in ContractAgreementCreate and search bodies (decided D11, D12, D36). |
| API-62, API-63, MSV-05, BLG-async-contract | Not met | Not applicable | Not applicable | Kafka producer of D20 without AsyncAPI. P-005. |
| API-79 | Not met | Not applicable | Not applicable | Default topic 'notifications' has no owner namespace. P-005. |
| ARCH-05 | Partly | Partly | Partly | Health exposes database and disk details (P-006); AD exposes EDC internals (protocol, counterPartyAddress). |
| ARCH-11 | Partly | Partly | Met | The UI backend serves one UI; CM mixes connector and user operations (D21). No finding. |
| SEC-07, OWT-A07, BLG-sec-req | Not met | Not met | Partly | Only an API key in the files; OpenID Connect bearer decided by D26, D36(11), D36(12), E2. AD: http bearer JWT from the IAA gateway, not an openIdConnect scheme. |

### Engine rules (MACH, MSV, OWASP)

| Rule(s) | CM | UI | AD | Evidence |
|---|---|---|---|---|
| MACH-03 | Partly | Met | Met | Six new operations (D21, D22, D24, D25) are not in the file; decided by D36(11). |
| MACH-04 | Met | Met | Not applicable | User-facing operations are public with a bearer token (D26); no private UI channel. |
| MACH-05, BLG-evo-compat, BLG-api-version, BLG-ver-del, BLG-api-evol | Not met | Not met | Partly | Breaking D36 changes stay on /v1. P-002. AD version '1.0' has major and minor. |
| MACH-08, BLG-hlth-res | Met | Met | Not met | GET /health with liveness and readiness groups in CM and UI; none in AD (P-011). Security of health: P-006. |
| MACH-10 | Met | Partly | Not met | UI offerUrl may point to a front end page (P-010); AD returns UI layout from GET .../uiSchema (P-011). |
| MSV-09, BLG-trace-w3c | Not met | Not met | Not met | No correlation header in any file; decided by E7, D27, D36 for CM and UI. |
| OWT-A01, OWA-API1, OWA-API5 | Partly | Partly | Not met | Roles and ownership decided by D26; API keys not scoped per operation (P-003). AD states no role per operation. |
| OWT-A02, OWA-API8, BLG-err-sanit | Partly | Partly | Partly | Health details public, no CORS rule (P-006); 500 detail decided by D27. |
| OWT-A04 | Met | Met | Partly | https servers; TLS terminated in front (E1); secrets from OpenBao (E3). AD returns a Kafka accessToken in a response body, by design. |
| OWT-A05, BLG-req-valid | Partly | Partly | Not met | Patterns, limits and unknown-field refusal decided by D30, D31, D36; contractDefinitionId path has no pattern (P-013); dates without format (P-009); AD dataDestination is a free JsonNode. |
| OWT-A10, BLG-stat-codes | Partly | Partly | Not met | Outcomes decided by D6, D12, D14, D33, except PUT .../update (P-001). AD: five operations with only 200 (P-011). |
| OWA-API2 | Partly | Partly | Partly | 401 everywhere in CM and UI, but health is not exempt in the files (P-006); AD lacks 401 on five operations. |
| OWA-API3, BLG-oas-rdonly | Partly | Partly | Met | ContractOffer.status settable in requests (refused unless CREATED, D36(8)); createdDate and lastUpdatedDate not readOnly (P-013). |
| OWA-API4, BLG-col-paging | Not met | Met | Partly | POST /agreements/search unbounded (P-004); UI paging decided by D36(13); AD catalogue result unbounded. |
| OWA-API6 | Partly | Not applicable | Not applicable | One offer per contractNegotiationId (D31); call rates at the gateways. |
| OWA-API7 | Met | Not applicable | Not met | CM calls only configured URLs (D13, E6). AD calls the client's providerEndpoint (P-011). |
| OWA-API9 | Not met | Met | Partly | Two CM operations without a requirement (P-001, P-004). AD has no story (context only). |

### Other Belgif rules

| Rule(s) | CM | UI | AD | Evidence |
|---|---|---|---|---|
| BLG-api-scope | Partly | Met | Met | CM serves connector, UI backend and users (D21, D22). No finding. |
| BLG-uri-format, BLG-uri-notat | Met | Partly | Met | UI base segment 'contract-ui' (A-012), fixed by E1. |
| BLG-oas-contra, BLG-oas-yaml | Met | Met | Met | OpenAPI 3.0.x in YAML. |
| BLG-oas-tags | Met | Partly | Met | Undeclared tags in UI (P-013). |
| BLG-openapi-opid | Partly | Met | Met | Unique, but '#' in CM operationIds (P-013). |
| BLG-gen-header, BLG-hdr-case | Met | Met | Met | No general headers listed; X-Api-Key and x-api-key are the same header (D26). |
| BLG-oas-defaul | Met | Met | Met | Only Problem.type has a default. |
| BLG-path-param | Met | Met | Met | lowerCamelCase. |
| BLG-oas-comp, BLG-oas-reuse, BLG-prb-defaul | Not met | Not met | Partly | Problem responses repeated per operation; ContractOffer defined twice (P-013). AD has six identical problem schemas. |
| BLG-oas-types | Met | Met | Met | UpperCamelCase schema names. |
| BLG-addi-prop | Partly | Met | Not met | VerifiableCredential open by W3C design (kept by D36); AD 'additionalProperties' as a property (P-011). |
| BLG-sch-allof, BLG-sch-oneof, BLG-sch-discr | Met | Not applicable | Partly | AD: discriminator on a writeOnly property, oneOf with one member. |
| BLG-err-problem, BLG-prb-type | Partly | Partly | Partly | problem+json used; types missing or inconsistent; decided by D27. |
| BLG-async-cespec, BLG-async-ctxt, BLG-async-svctype, BLG-async-prbl, BLG-async-size, BLG-async-generic, BLG-async-order | Partly | Not applicable | Not applicable | CloudEvents 1.0.2 decided in D20, but no contract file (P-005). |
| BLG-cnt-negot | Partly | Partly | Partly | Decided by D29. |
| BLG-int-conlang, BLG-int-negot, BLG-multi-lang | Not applicable | Not applicable | Not applicable | No localised text. |
| BLG-rep-struct | Partly | Met | Met | GET .../file returns JSON as text/plain (P-008). |
| BLG-evo-object | Met | Not met | Not met | UI PATCH bare string (P-008); AD templates list (P-011). |
| BLG-jsn-null | Met | Partly | Met | contractData null in UI examples, dropped by D9; D21 leaves empty fields out. |
| BLG-prf-embed, BLG-col-embed, BLG-col-repres | Partly | Partly | Partly | Items without links (P-015, for the guideline owners). |
| BLG-prf-cach, BLG-prf-lstmod | Not applicable | Not applicable | Not applicable | No caching is specified; nothing repeatedly read at a rate that needs it (Q1). |
| BLG-cst-header, BLG-trc-header | Not met | Not met | Not met | X-Api-Key, X-Correlation-Id (P-015). |
| BLG-col-get, BLG-qry-filter, BLG-qry-multi, BLG-col-sort, BLG-col-filter | Partly | Met | Partly | POST /agreements/search instead of GET (P-004); filters of D21 on GET. |
| BLG-child-ent, BLG-res-repres, BLG-dec-type, BLG-id-numer, BLG-evo-deprec | Not applicable | Not applicable | Not applicable | No case in these APIs. |
| BLG-id-design, BLG-cod-design | Partly | Partly | Partly | String ids; UPPER_CASE codes (P-015). |
| BLG-lng-task | Partly | Not applicable | Partly | Validation runs asynchronously with the result read on the usage contract (D16), not on a task resource. Acceptable. |
| BLG-uri-extens, BLG-sens-dat | Met | Met | Met | No file extensions; no secrets in paths or queries. |
| BLG-doc-refdata, BLG-oas-comdef | Not met | Not met | Not met | No /doc resource; Belgian common types (P-015). |

## Coverage

| 21a | Operation | Class | Outcome |
|---|---|---|---|
| A-010 COV-01 | contract-manager-be GET /agreements/{contractAgreementId}/file | Internal plumbing (fine) | D19 makes it the oracle for 'retrievable via Contract Manager API' (SIMPL-19938); the 12b link was missed. Media type point in P-008. |
| A-010 COV-01 | contract-manager-be POST /agreements/search | Story missing | Most likely the billing side (BP10). P-004. |
| A-010 COV-01 | contract-manager-be PUT /contractOffers/{contractNegotiationId}/update | Should not be there (retire), unless a story defines it | No effect defined, no receiver in the UI backend. P-001 (blocker). |
| A-015 COV-02 | GET /reporting/contractStatistics (SIMPL-34633) | Already covered | F-047 and decision D24. No new finding. |

Coverage classes: 1 story missing, 1 retire, 1 internal plumbing; 1 COV-02 already covered.

## 21a triage

15 hits: **10 real, 5 harmless**.

| 21a | Verdict | Where it went, or why harmless |
|---|---|---|
| A-001 API-63 | Real | P-005 |
| A-002 API-13 adapter '@id' | Harmless | JSON-LD keyword returned by the EDC management API; the standard fixes the name. |
| A-003 API-20 Policy.policyConstraints | Real | P-011 (adapter owners) |
| A-004 API-52 adapter path parameters | Real | P-011 (adapter owners) |
| A-005 API-13 VerifiableCredential.@context | Harmless | Required by the W3C VC data model (D17). |
| A-006 API-18 additionalInfo | Real | P-001 |
| A-007 API-21 request examples | Real | P-012, P-004 |
| A-008 API-52 contract-manager-be path parameters | Harmless | Connector-facing names kept on purpose as the translation layer (D4); renaming breaks the connector. |
| A-009 API-57 'operation' parameter | Real | P-013 |
| A-010 COV-01 | Real | P-001, P-004; the file operation is plumbing |
| A-011 SOA-09 | Real | P-014 |
| A-012 API-26 'contract-ui' | Harmless | Base path fixed by E1; a rename breaks the Contract Manager as client for no gain. |
| A-013 API-52 contract-ui-be contractNegotiationId | Harmless | D2 makes contractNegotiationId the identity name in every API of the component. |
| A-014 API-57 'operation' parameter | Real | P-013 |
| A-015 COV-02 | Real | Already F-047 and D24; no new finding |
