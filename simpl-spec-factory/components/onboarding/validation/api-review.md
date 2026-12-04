# API review (step 21b): onboarding

Fresh-agent review of the three OpenAPI files of onboarding-be at 6b7b9d1 (`applicationinfo-v1.yaml`, `onboarding-tier1-v2.yaml`, `onboarding-v1.yaml`) against the review rules, with triage of step 21a and the coverage gaps. Findings are in [api-findings.json](api-findings.json).

Inputs not found: `decisions/decisions.json` (step 30) and `validation/domain-findings.json` (step 23b) do not exist yet. I therefore refer only to F- ids of step 20b; no D- or decision ids appear, and no COV-02 item could be classed as decided in step 30.

## Summary

25 findings: 1 blocker, 13 major, 11 minor.

| Rule | Blocker | Major | Minor | Findings |
|---|---|---|---|---|
| OWA-API3 | 1 | 1 | 0 | P-001, P-004 |
| BLG-prop-req | 1 | 0 | 1 | P-001, P-024 |
| OWA-API1 | 1 | 0 | 0 | P-001 |
| OWA-API9 | 0 | 2 | 1 | P-009, P-010, P-024 |
| COV-01 | 0 | 2 | 0 | P-009, P-010 |
| OWT-A05 | 0 | 2 | 0 | P-004, P-005 |
| API-41 | 0 | 1 | 0 | P-008 |
| BLG-col-paging | 0 | 1 | 0 | P-003 |
| BLG-evo-deprec | 0 | 1 | 0 | P-014 |
| BLG-evo-object | 0 | 1 | 0 | P-003 |
| BLG-hlth-res | 0 | 1 | 0 | P-012 |
| BLG-oas-rdonly | 0 | 1 | 0 | P-004 |
| BLG-req-valid | 0 | 1 | 0 | P-004 |
| BLG-sch-oneof | 0 | 1 | 0 | P-005 |
| BLG-sec-req | 0 | 1 | 0 | P-007 |
| BLG-stat-codes | 0 | 1 | 0 | P-002 |
| BLG-trace-w3c | 0 | 1 | 0 | P-011 |
| BLG-ver-del | 0 | 1 | 0 | P-014 |
| MACH-05 | 0 | 1 | 0 | P-014 |
| MACH-08 | 0 | 1 | 0 | P-012 |
| MSV-09 | 0 | 1 | 0 | P-011 |
| OWA-API2 | 0 | 1 | 0 | P-008 |
| OWA-API4 | 0 | 1 | 0 | P-013 |
| OWA-API5 | 0 | 1 | 0 | P-006 |
| OWA-API8 | 0 | 1 | 0 | P-007 |
| OWT-A01 | 0 | 1 | 0 | P-006 |
| OWT-A02 | 0 | 1 | 0 | P-008 |
| OWT-A04 | 0 | 1 | 0 | P-007 |
| OWT-A10 | 0 | 1 | 0 | P-002 |
| BLG-oas-comp | 0 | 0 | 2 | P-022, P-024 |
| API-02 | 0 | 0 | 1 | P-024 |
| API-10 | 0 | 0 | 1 | P-020 |
| API-11 | 0 | 0 | 1 | P-015 |
| API-22 | 0 | 0 | 1 | P-021 |
| API-49 | 0 | 0 | 1 | P-023 |
| API-51 | 0 | 0 | 1 | P-019 |
| API-52 | 0 | 0 | 1 | P-019 |
| API-54 | 0 | 0 | 1 | P-019 |
| API-57 | 0 | 0 | 1 | P-018 |
| API-58 | 0 | 0 | 1 | P-016 |
| ARCH-05 | 0 | 0 | 1 | P-022 |
| ARCH-23 | 0 | 0 | 1 | P-023 |
| BLG-cod-design | 0 | 0 | 1 | P-025 |
| BLG-col-filter | 0 | 0 | 1 | P-016 |
| BLG-col-name | 0 | 0 | 1 | P-020 |
| BLG-col-repres | 0 | 0 | 1 | P-025 |
| BLG-doc-patch | 0 | 0 | 1 | P-015 |
| BLG-doc-refdata | 0 | 0 | 1 | P-025 |
| BLG-hyp-links | 0 | 0 | 1 | P-025 |
| BLG-id-name | 0 | 0 | 1 | P-019 |
| BLG-int-conlang | 0 | 0 | 1 | P-025 |
| BLG-int-negot | 0 | 0 | 1 | P-025 |
| BLG-meth-http | 0 | 0 | 1 | P-015 |
| BLG-multi-lang | 0 | 0 | 1 | P-025 |
| BLG-oas-comdef | 0 | 0 | 1 | P-025 |
| BLG-oas-descr | 0 | 0 | 1 | P-018 |
| BLG-oas-doc | 0 | 0 | 1 | P-023 |
| BLG-oas-enum | 0 | 0 | 1 | P-016 |
| BLG-oas-exampl | 0 | 0 | 1 | P-021 |
| BLG-oas-reuse | 0 | 0 | 1 | P-024 |
| BLG-oas-types | 0 | 0 | 1 | P-022 |
| BLG-prf-cach | 0 | 0 | 1 | P-025 |
| BLG-prf-embed | 0 | 0 | 1 | P-025 |
| BLG-qry-multi | 0 | 0 | 1 | P-016 |
| BLG-sens-dat | 0 | 0 | 1 | P-017 |
| BLG-trc-header | 0 | 0 | 1 | P-025 |

A finding can cite several rules, so the column adds up to more than the number of findings.

The 5 findings with most impact:

1. **P-001** (blocker, OWA-API3, OWA-API1, BLG-prop-req): The create body lets the client send applicant data, a full ParticipantType object and a full OnboardingTemplate object, and none of the three is required.
1. **P-002** (major, BLG-stat-codes, OWT-A10): Thirteen operations that take an id in the path declare no 404, so the answer for an unknown template, rule, mime type or document is open (404, 400, 403 or 500).
1. **P-004** (major, OWA-API3, BLG-oas-rdonly, BLG-req-valid, OWT-A05): Request bodies are built with allOf from the full representation, so they accept fields the server owns.
1. **P-006** (major, OWA-API5, OWT-A01): Roles are stated per operation, which is good, but some sets do not fit together.
1. **P-007** (major, OWA-API8, OWT-A04, BLG-sec-req): The root security of each file lists schemes that no operation uses, because every operation overrides it.

Strong points: every operation has an operationId, a tag, a required request body where it has one, and an x-simpl-roles list; every error is an RFC 9457 problem with a urn:problem-type:simpl type; paths and properties are lowerCamelCase; 401 and 403 are declared on every protected operation.

## Blockers and their questions

**P-001** onboarding-tier1-v2.yaml: POST /onboardingRequests (CreateOnboardingRequest) (OWA-API3, OWA-API1, BLG-prop-req)

The create body lets the client send applicant data, a full ParticipantType object and a full OnboardingTemplate object, and none of the three is required. The caller is the token holder, so it is not stated whether the body applicant counts, which of participantType and onboardingProcedureTemplate binds, and which ParticipantType field (id or value) identifies the type. Two builders will key the request on different fields, and a tester cannot write the happy path.

Question: For POST /onboardingRequests: which field identifies the participant type (participantType.id, participantType.value, or onboardingProcedureTemplate.id), is it required, and are applicant name and e-mail taken from the token (body ignored or rejected) or from the body?

- Participant type by participantType.id, required; applicant from the token, body applicant rejected with 400
- Template by onboardingProcedureTemplate.id, required; applicant from the token, body applicant ignored
- Keep the body as is and document which fields are read

## Findings

| Id | Severity | Rule | Target | Finding | See |
|---|---|---|---|---|---|
| P-001 | blocker | OWA-API3, OWA-API1, BLG-prop-req | onboarding-tier1-v2.yaml: POST /onboardingRequests (CreateOnboardingRequest) | The create body lets the client send applicant data, a full ParticipantType object and a full OnboardingTemplate object, and none of the three is required. | F-025, F-061, F-062, F-063 |
| P-002 | major | BLG-stat-codes, OWT-A10 | onboarding-v1.yaml: 13 operations with an id in the path | Thirteen operations that take an id in the path declare no 404, so the answer for an unknown template, rule, mime type or document is open (404, 400, 403 or 500). | F-001, F-028, F-038, F-042 |
| P-003 | major | BLG-evo-object, BLG-col-paging | onboarding-v1.yaml: 10 operations | Eight responses and two request bodies are bare JSON arrays. | F-069 |
| P-004 | major | OWA-API3, BLG-oas-rdonly, BLG-req-valid, OWT-A05 | onboarding-v1.yaml and onboarding-tier1-v2.yaml: request schemas | Request bodies are built with allOf from the full representation, so they accept fields the server owns. | F-025 |
| P-005 | major | OWT-A05, BLG-sch-oneof | onboarding-v1.yaml: OnboardingValidationRule.rules | The minimum of two child rules for a composite sits on the items schema, not on the array, so it constrains nothing. | F-050, F-023 |
| P-006 | major | OWA-API5, OWT-A01 | onboarding-v1.yaml: x-simpl-roles per operation | Roles are stated per operation, which is good, but some sets do not fit together. | F-031, F-041, F-022 |
| P-007 | major | OWA-API8, OWT-A04, BLG-sec-req | all three files: securitySchemes and root security | The root security of each file lists schemes that no operation uses, because every operation overrides it. | F-022 |
| P-008 | major | OWA-API2, OWT-A02, API-41 | applicationinfo-v1.yaml: GET /info/version | The version operation has no authentication and returns the git branch, commit id and build coordinates. | A-003, F-022 |
| P-009 | major | OWA-API9, COV-01 | onboarding-v1.yaml: PATCH /onboardingStatus/{onboardingStatusId}, GET /onboardingStatus | No story covers status labels. | A-006, A-005, F-033 |
| P-010 | major | OWA-API9, COV-01 | onboarding-v1.yaml: DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId} | No story covers the applicant deleting a document. | A-006, A-005, F-010, F-048 |
| P-011 | major | MSV-09, BLG-trace-w3c | all three files | No file states a correlation id. |  |
| P-012 | major | MACH-08, BLG-hlth-res | all three files | No contract has a health, liveness or readiness operation. |  |
| P-013 | major | OWA-API4 | onboarding-v1.yaml and onboarding-tier1-v2.yaml: arrays and limits | Beyond document size (F-016) and page size (F-023), no array in a request has a maximum, and no operation declares 413 or 429. | F-016, F-023 |
| P-014 | major | MACH-05, BLG-ver-del, BLG-evo-deprec | all three files: versions | The APIs carry versions (1.0.0, 2.2.2, 1.7.2) and a major in the path. | F-030, F-043 |
| P-015 | minor | API-11, BLG-doc-patch, BLG-meth-http | onboarding-v1.yaml: PATCH operations | The three PATCH operations follow three different styles. | F-011, F-012 |
| P-016 | minor | API-58, BLG-oas-enum, BLG-col-filter, BLG-qry-multi | onboarding-v1.yaml: GET /onboardingRequests filter and sort | The status filter is a free string, not the status enum, and takes one value only. | A-005, F-033 |
| P-017 | minor | BLG-sens-dat | onboarding-v1.yaml: GET /onboardingRequests | The applicant e-mail is a query parameter of the search, so it ends up in access logs and proxies.. |  |
| P-018 | minor | API-57, BLG-oas-descr | onboarding-v1.yaml | Eleven parameters have no description, mostly the request id of the state transitions.. | A-005 |
| P-019 | minor | API-52, API-51, API-54, BLG-id-name | onboarding-v1.yaml and onboarding-tier1-v2.yaml: identifiers | Path parameters carry the resource prefix even when a path has one id. | A-004 |
| P-020 | minor | API-10, BLG-col-name | onboarding-v1.yaml: /onboardingStatus | The status collection has a singular name, while every other collection is plural.. |  |
| P-021 | minor | API-22, BLG-oas-exampl | onboarding-v1.yaml and onboarding-tier1-v2.yaml: examples | Many examples use placeholders or values the schema forbids, and some examples do not match their schema. |  |
| P-022 | minor | ARCH-05, BLG-oas-comp, BLG-oas-types | onboarding-v1.yaml and applicationinfo-v1.yaml | Some framework details leak into the contract: a Java class name, the empty flag of a Spring page, and generator names for schemas. |  |
| P-023 | minor | API-49, ARCH-23, BLG-oas-doc | all three files: info and tags | The main API describes itself in technical terms only, and the tag descriptions repeat the tag names. |  |
| P-024 | minor | OWA-API9, BLG-oas-reuse, BLG-oas-comp, API-02, BLG-prop-req | onboarding-v1.yaml and onboarding-tier1-v2.yaml: schema reuse | Both files define the same business types separately, with differences, and none references a shared or CDM file. | F-025, F-043 |
| P-025 | minor | BLG-col-repres, BLG-prf-embed, BLG-hyp-links, BLG-int-conlang, BLG-int-negot, BLG-multi-lang, BLG-cod-design, BLG-trc-header, BLG-oas-comdef, BLG-doc-refdata, BLG-prf-cach | guidelines (owners of the project API rules) | Several Belgif rules are not met by these APIs, and the project rules either say nothing or follow another convention. |  |

## Rule by rule

One row per rule (or per group of rules that say the same, project rule first). Columns give the verdict per API: **info** = applicationinfo-v1, **tier1** = onboarding-tier1-v2, **mgmt** = onboarding-v1. Rules with check `tool` are covered by step 21a and not repeated here.

| Rule | Level | info | tier1 | mgmt | Evidence | Finding |
|---|---|---|---|---|---|---|
| API-01, DATA-29 | MUST | n/a | met | met | sources.yaml names the CDM onboarding-be-6b7b9d1.md at the API commit 6b7b9d1, same repository. Content not checked here (step 23). |  |
| API-02, BLG-oas-reuse | SHOULD | n/a | not met | not met | All schemas are local; none references a CDM or shared file; types are duplicated across the two files. | P-024 |
| API-03, BLG-ctr-first | SHOULD | met | met | met | Files are committed source with generator hints (x-derived-property, x-microcks-refs), which points to contract-first code generation. |  |
| API-10, BLG-col-name | SHOULD | met | met | partly | /onboardingStatus is a singular collection name. | P-020 |
| API-11, BLG-meth-http | SHOULD | met | met | partly | PATCH with query data, PATCH on a collection. | P-015 |
| API-15 | SHOULD | met | met | met | Property names use organization; British spelling only in description text (onboarding-tier1-v2.yaml lines 34-35). |  |
| API-19, BLG-jsn-naming | SHOULD | met | met | met | Names carry business meaning (contactEmail, rejectionCause, expirationTimeframe). |  |
| API-22, BLG-oas-exampl | SHOULD | met | partly | partly | Placeholder and enum-violating examples. | P-021 |
| API-28 | SHOULD | met | met | met | Documents, collections and controllers (submit, approve, reject, requestRevision, evaluateFaultRules) are distinguishable. |  |
| API-30 | SHOULD | n/a | met | met | Details at /resources/{id}. |  |
| API-49, ARCH-23, BLG-oas-doc | SHOULD | not met | met | not met | Technical info.description in two files. | P-023 |
| API-50 | SHOULD | n/a | met | met | Own identifier is id everywhere. |  |
| API-51 | SHOULD | n/a | partly | partly | participantId, credentialId named after the target id. | P-019 |
| API-54 | SHOULD | n/a | not met | not met | No identifier schema types. | P-019 |
| API-55, BLG-id-choice | SHOULD | n/a | n/a | n/a | No standardised business identifier applies. |  |
| API-58, BLG-oas-enum | SHOULD | n/a | n/a | not met | filter.status free string; enums are used for schema properties. | P-016 |
| API-60 | SHOULD | met | met | met | All path parameters and label have required: true. |  |
| API-62, API-79, MSV-05 | MUST/SHOULD | n/a | n/a | n/a | No Kafka use in the input set (no story or OpenAPI mentions events). Becomes applicable if the e-mail channel of F-055 and F-018 is decided to be Kafka. |  |
| ARCH-05 | SHOULD | partly | met | partly | Git internals, Java class name, Spring page flag. | P-008, P-022 |
| ARCH-11 | SHOULD | n/a | met | met | Operations are generic over participant types and templates. |  |
| DATA-27 | MUST | n/a | n/a | n/a | Process rule over merge requests; no history in the input set. |  |
| SEC-07 | SHOULD | n/a | met | met | oauth2 authorizationCode against the Tier 1 Keycloak realm URLs. |  |
| MACH-03 | MUST | met | met | met | Every operation of the component is in an OpenAPI file. |  |
| MACH-04 | MUST | met | met | met | UI helper operations (GET /user, GET /user/onboardingData) are part of the published contract; no hidden channel visible. |  |
| MACH-05, BLG-ver-del, BLG-evo-deprec | MUST | partly | partly | partly | Versioned and published; no stated availability of old majors; no deprecated flags. | P-014 |
| MACH-08, BLG-hlth-res | MUST | not met | not met | not met | No health operation. | P-012 |
| MACH-10 | MUST | met | met | met | Responses carry data only; labels are data. |  |
| MSV-09, BLG-trace-w3c | MUST | not met | not met | not met | No correlation id stated. | P-011 |
| OWT-A01, OWA-API5 | MUST | not met | partly | partly | Role per operation via x-simpl-roles; inconsistent sets; object ownership open (F-028). | P-006, P-008 |
| OWT-A02 | MUST | not met | met | met | Unauthenticated /info/version with build internals; problem examples are sanitised. | P-008 |
| OWT-A03, OWT-A06, OWT-A08, OWT-A09, OWA-API10 | MUST/SHOULD | n/a | n/a | n/a | Pipeline, process and code rules; nothing to check in an API file. See F-018, F-024, F-026 for the stories. |  |
| OWT-A04, OWA-API8, BLG-sec-req | MUST/SHOULD | partly | partly | partly | https servers; dead root security; non-standard mTLS scheme; no CORS or headers stated. | P-007 |
| OWT-A05 | MUST | met | partly | partly | maxLength on 34 of 96 strings (v1), 27 of 68 (tier1); uuid formats; no maxItems; writable server fields; misplaced minItems. | P-004, P-005, P-013 |
| OWT-A07 | MUST | n/a | partly | partly | No credentials in URLs; token validation not stated (F-022); personal data in a query string. | P-017 |
| OWT-A10 | MUST | partly | partly | partly | Undefined outcomes for unknown ids; two-system failures open (F-019). | P-002 |
| OWA-API1 | MUST | n/a | partly | partly | Ownership rule for applicant requests open (F-028); body applicant vs token open. | P-001 |
| OWA-API2, API-41 | MUST | not met | met | partly | /info/version and /participantTypes unauthenticated; 401 declared elsewhere. | P-008 |
| OWA-API3, BLG-oas-rdonly, BLG-req-valid | MUST | n/a | not met | partly | Create body accepts identity and template objects; server-owned fields writable. | P-001, P-004 |
| OWA-API4 | MUST | n/a | not met | not met | No maxItems, no 413 or 429; sizes open (F-016, F-023). | P-013 |
| OWA-API6 | SHOULD | n/a | partly | partly | No cap on requests per applicant (F-023). |  |
| OWA-API7 | MUST | n/a | n/a | partly | validationUri has format uri only; no allow list (F-017). |  |
| OWA-API9 | MUST | met | met | partly | Two operations without a story; orphan legacy schemas. | P-009, P-010, P-024 |
| BLG-api-scope | SHOULD | met | met | met | Three APIs: application info, Tier 1 applicant entry, onboarding management. |  |
| BLG-uri-format, BLG-uri-notat, BLG-uri-extens, BLG-path-param | SHOULD | met | met | met | lowerCamelCase segments, major in path, no extensions (21a API-06, API-07, API-24 no hits). |  |
| BLG-api-matur | MUST | met | met | met | Level 2: resources, methods and status codes; level 3 not reached (no links). |  |
| BLG-oas-contra, BLG-oas-yaml | SHOULD | met | met | met | OpenAPI 3.0.1 in YAML. |  |
| BLG-oas-descr | MUST | met | met | partly | Eleven parameters without description. | P-018 |
| BLG-oas-tags | SHOULD | met | met | met | Tags group the operations. |  |
| BLG-openapi-opid | MUST | met | met | met | operationId present and unique (some generic: search, submit). |  |
| BLG-opbody-req | MUST | n/a | met | met | Every requestBody has required: true. |  |
| BLG-gen-header | SHOULD | met | met | met | No general headers listed per operation. |  |
| BLG-oas-defaul | MUST | n/a | n/a | met | Defaults on page, size and sort. |  |
| BLG-oas-comp, BLG-oas-types | SHOULD | met | partly | partly | Duplicate response components; generator schema names. | P-022, P-024 |
| BLG-addi-prop | SHOULD | met | met | met | additionalProperties not used. |  |
| BLG-prop-req | MUST | met | partly | partly | Create body requires neither participant type nor template; legacy schema requires a missing property. | P-001, P-024 |
| BLG-dec-type | SHOULD | n/a | n/a | n/a | No decimals. |  |
| BLG-sch-allof, BLG-sch-discr | SHOULD | n/a | met | met | allOf for request and response variants; discriminator on ruleType. |  |
| BLG-sch-oneof | SHOULD | n/a | n/a | partly | oneOf with discriminator is fine; minItems misplaced inside items. | P-005 |
| BLG-err-problem, BLG-prb-defaul | SHOULD | partly | met | met | application/problem+json on all 4xx and 5xx with shared responses; /info/version has no error responses. |  |
| BLG-prb-type | SHOULD | n/a | met | partly | urn:problem-type:simpl:* in responses; Problem schema example uses a URL. | P-021 |
| BLG-err-sanit | MUST | partly | met | met | Problem examples are generic; /info/version reveals build internals. | P-008 |
| BLG-async-cespec, BLG-async-ctxt, BLG-async-svctype, BLG-async-prbl, BLG-async-size, BLG-async-contract, BLG-async-generic, BLG-async-order | MUST/SHOULD | n/a | n/a | n/a | No asynchronous messages in the input set. |  |
| BLG-stat-codes | SHOULD | met | met | partly | 404 missing on 13 id operations; transitions in F-001; 204 for not found in F-038. | P-002 |
| BLG-cnt-negot | SHOULD | met | partly | partly | No 406 or 415 declared; raised in F-021. |  |
| BLG-int-conlang, BLG-int-negot, BLG-multi-lang | MUST/SHOULD | n/a | n/a | not met | Labels in one language, no language headers. | P-025 |
| BLG-rep-struct | MUST | met | met | met | application/json for structured data. |  |
| BLG-evo-object | MUST | met | met | not met | Ten bare arrays. | P-003 |
| BLG-jsn-null | SHOULD | met | met | met | No nullable properties declared. |  |
| BLG-hyp-links, BLG-col-repres, BLG-prf-embed | MUST/SHOULD | n/a | not met | not met | No href links, no embedded object; nested objects are inline. | P-025 |
| BLG-prf-cach, BLG-prf-lstmod | SHOULD | n/a | n/a | not met | No cache headers for reference data (participant types, mime types, eIDAS attributes). | P-025 |
| BLG-hdr-case, BLG-cst-header | MUST/SHOULD | n/a | n/a | n/a | No custom headers; header case is a code concern. |  |
| BLG-col-get, BLG-col-sort | SHOULD/MAY | n/a | n/a | met | GET /onboardingRequests searches; sort offered. |  |
| BLG-col-embed | MUST | n/a | n/a | met | Search returns full items. |  |
| BLG-col-filter, BLG-qry-filter, BLG-qry-multi | SHOULD | n/a | n/a | partly | Filter exploded and undescribed; status single and free text. | P-016 |
| BLG-col-paging | MUST | n/a | n/a | partly | Paged: requests, mime types. Unpaged: supported mime types, templates, identity attributes (F-069). | P-003 |
| BLG-ctl-res, BLG-ctl-reific | SHOULD | n/a | n/a | met | Controller verbs under POST for the state transitions; reification not needed for a state machine. |  |
| BLG-child-ent | SHOULD | n/a | met | met | Documents, comments, rules as sub-resources of their aggregate. |  |
| BLG-id-design, BLG-id-numer | SHOULD | n/a | met | met | String uuid identifiers; no numerical codes. |  |
| BLG-cod-design | SHOULD | n/a | not met | not met | Codes in UPPER_SNAKE. | P-025 |
| BLG-id-name | SHOULD | n/a | met | partly | Prefixed single path ids. | P-019 |
| BLG-res-repres | SHOULD | n/a | n/a | n/a | No select parameter offered. |  |
| BLG-doc-patch | SHOULD | n/a | n/a | partly | application/json PATCH without merge semantics. | P-015 |
| BLG-lng-task | MUST | n/a | n/a | met | Rule evaluation is tracked on the request (status EVALUATING, Document.ruleExecutions). |  |
| BLG-sens-dat | SHOULD | n/a | n/a | not met | E-mail in the query string. | P-017 |
| BLG-trc-header | SHOULD | n/a | n/a | n/a | Belgian header; project uses traceparent (API-75). | P-025 |
| BLG-oas-comdef, BLG-doc-refdata | SHOULD | n/a | n/a | n/a | Belgian common definitions and doc resource not adopted by the project. | P-025 |
| BLG-api-evol, BLG-api-version | SHOULD | met | met | met | Minor versions evolve within a major; major.minor.patch. |  |
| BLG-evo-compat | MUST | n/a | n/a | n/a | Needs history across commits; one commit in the input set. |  |

Verdict cells: 108 met, 47 partly, 27 not met, 82 n/a (over 88 rows and 3 APIs).

Review rules not met for at least one API: API-02, BLG-oas-reuse, API-49, ARCH-23, BLG-oas-doc, API-54, API-58, BLG-oas-enum, MACH-08, BLG-hlth-res, MSV-09, BLG-trace-w3c, OWT-A01, OWA-API5, OWT-A02, OWA-API2, API-41, OWA-API3, BLG-oas-rdonly, BLG-req-valid, OWA-API4, BLG-int-conlang, BLG-int-negot, BLG-multi-lang, BLG-evo-object, BLG-hyp-links, BLG-col-repres, BLG-prf-embed, BLG-prf-cach, BLG-prf-lstmod, BLG-cod-design, BLG-sens-dat.

## Coverage

### COV-01: operations no criterion covers (A-006)

| Operation | Class | Reason | Finding |
|---|---|---|---|
| GET /info/version | plumbing (fine) | Build information for operators; security handled separately. | P-008 |
| GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}/validationRules/{validationRuleId} | plumbing (fine) | Read companion of the rule set covered by SIMPL-6364, SIMPL-8499, SIMPL-10510; same role T2IAA_M. Missing 404 is in P-002. | P-002 |
| PATCH /onboardingStatus/{onboardingStatusId} | story missing | Changes labels every user sees; no story says who, when or with which limits. | P-009 |
| GET /onboardingStatus | story missing | Goes with the label story; also the source of the UI filter values (F-033). | P-009 |
| DELETE /onboardingRequests/{onboardingRequestId}/documents/{documentId} | story missing | Changes the evaluated content of a request; status rules unknown. | P-010 |
| GET /mimeTypes/supported | plumbing (fine) | Feeds the mime type picker of SIMPL-4747 and SIMPL-4649. SOA-09 overlap judged harmless (A-007). | none |

Classes: 3 plumbing, 3 story missing, 0 retire.

### COV-02: operations stories name that no OpenAPI file has (A-008)

All 30 are legacy or mistyped paths of operations that exist under another path or method. F-011 already asks whether the OpenAPI binds for every path; once that is decided, each maps to the operation in the last column. None is new; none is decided in step 30 (no decisions file yet).

| Story | Named operation | Maps to | Covered by |
|---|---|---|---|
| SIMPL-5115 | GET /mime-type | GET /mimeTypes | F-011, F-042 |
| SIMPL-5115 | POST /mime-type | POST /mimeTypes | F-011, F-042 |
| SIMPL-5115 | GET /mime-type/{id} | GET /mimeTypes/{mimeTypeId} | F-011, F-042 |
| SIMPL-5115 | PUT /mime-type/{id} | PUT /mimeTypes/{mimeTypeId} | F-011, F-042 |
| SIMPL-5115 | DELETE /mime-type/{id} | DELETE /mimeTypes/{mimeTypeId} | F-011, F-042 |
| SIMPL-5123 | POST /onboarding-request | POST /onboardingRequests (tier1, authenticated) | F-043 |
| SIMPL-5152 | PATCH /onboarding-request/{id}/comment | POST .../comments | F-011 |
| SIMPL-5190 | POST /onboarding-request/{id}/document | POST .../documents | F-011, F-013 |
| SIMPL-5193 | POST /onboarding-request/{id}/document | PATCH .../documents | F-011, F-012 |
| SIMPL-5236 | GET /onboarding-request | GET /onboardingRequests | F-011 (question), F-044 |
| SIMPL-5236 | POST /onboarding-request | POST /onboardingRequests (tier1) | F-011 (question), F-044 |
| SIMPL-5236 | GET /onboarding-request/{id} | GET /onboardingRequests/{onboardingRequestId} | F-011 (question), F-044 |
| SIMPL-5236 | PATCH /onboarding-request/{id} | PATCH /onboardingRequests/{onboardingRequestId} | F-011 (question), F-044 |
| SIMPL-5236 | DELETE /onboarding-request/{id} | DELETE /onboardingRequests/{onboardingRequestId} | F-011 (question), F-044 |
| SIMPL-5504 | POST /onboarding-request/{id}/approve | POST .../approve | F-011 (question), F-001 |
| SIMPL-5505 | POST /onboarding-request/{id}/reject | POST .../reject | F-011 (question), F-001 |
| SIMPL-5693 | GET /onboarding-request | GET /onboardingRequests | F-011 (question), F-040 |
| SIMPL-5693 | PATCH /onboarding-request/{id} | PATCH /onboardingRequests/{onboardingRequestId} | F-011 (question), F-040 |
| SIMPL-6270 | POST /onboarding-request/{id}/request-revision | POST .../requestRevision | F-011 |
| SIMPL-6275 | POST /onboarding-request/{id}/submit | POST .../submit | F-011 (question), F-030 |
| SIMPL-8410 | GET /onboarding-template/{participantType} | GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | F-011 |
| SIMPL-8410 | PUT /onboarding-template/{participantType} | POST /onboardingProcedureTemplates | F-011 |
| SIMPL-9745 | GET /onboardingTemplates/{participantTypeId} | GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | F-011 |
| SIMPL-9745 | POST /onboardingTemplates/{participantTypeId} | POST /onboardingProcedureTemplates | F-011 |
| SIMPL-9745 | PUT /onboardingTemplates/participantTypeId | PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | F-011 |
| SIMPL-9745 | POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId} | F-011 |
| SIMPL-22405 | PATCH /onboardingRequests/{onboardingRequestId}/expirationTimeframe | PATCH /onboardingRequests/{onboardingRequestId} (summary 'Set Expiration Timeframe and Credential Id') | F-011 (question), F-007 |
| SIMPL-22686 | GET /onboardingRequest/{onboardingRequestsId} | GET /onboardingRequests/{onboardingRequestId} | F-011 (question) |
| SIMPL-24286 | GET /onboardingTemplates | GET /onboardingProcedureTemplates | F-011 |
| SIMPL-31472 | GET /tier1/onboardingRequests/{onboardingRequestId} | GET /onboardingRequests/{onboardingRequestId} (management API) | F-011 |

Classes: 30 already a 20b finding (F-011 for all, with F-043, F-012, F-013, F-042, F-044, F-001, F-040, F-030, F-007 for the details), 0 decided in step 30, 0 new. 'F-011 (question)' means the story is not in the target list of F-011 but its question covers it. My reconstruction of the 30 places comes from inventory.json (stories' method_paths) and matches the 21a count.

## Triage of 21a

| Id | Rule | Places | Verdict | Reason | Finding |
|---|---|---|---|---|---|
| A-001 | API-63 | 1 | harmless | No Kafka use in the stories or OpenAPI files, so no AsyncAPI file is due (API-62 not applicable). Revisit if the e-mail channel (F-055, F-018) is decided to be Kafka. | none |
| A-002 | API-20 | 2 | harmless | Document.documentTemplate names the related resource type (API-51 wants exactly that); Reject.rejectionCause keeps the name the same property has in OnboardingRequest, which helps clients. | none |
| A-003 | API-41 | 2 | real | GET /info/version: new, P-008. GET /participantTypes: real but already F-022. | P-008 |
| A-004 | API-52 | 14 | real | Prefixed single path ids; not breaking to rename. | P-019 |
| A-005 | API-57 | 11 | real | Missing parameter descriptions. | P-018 (also P-009, P-010, P-016) |
| A-006 | COV-01 | 6 | real | 3 story missing, 3 plumbing (see Coverage). | P-009, P-010 |
| A-007 | SOA-09 | 1 | harmless | mimeTypeId is format uuid, so the literal segment supported can never be a valid id; Spring and most routers prefer the literal path. | none |
| A-008 | COV-02 | 30 | real | All already covered by F-011 and related 20b findings. | none new |

In numbers: 8 findings, 5 real (63 places), 3 harmless (4 places). Of the real places, 1 of A-003 and all 30 of A-008 were already raised by 20b.

## Notes

- sources.yaml says 'All 45 operations'; the three files hold 46 (1 + 3 + 42), as inventory.json also counts. All 46 were reviewed.
- Choices made where the brief left room: the rule table shows the three APIs as three columns of one table rather than three tables; Belgif rules the project rules do not cover and that conflict with Simpl practice are grouped into one guideline-owner finding (P-025) instead of one finding per API; P-001 is a blocker because no 20b finding covers which create field binds.
