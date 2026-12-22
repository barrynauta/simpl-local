# API review (step 21b): dome-bridge

Reviews `specs/api/` against the project API rules and the Belgif REST guide, which the operator made authoritative for this API. Findings are in [`api-findings.json`](./api-findings.json).

Limits of this review: `ac-findings.json` (20b), `domain-findings.json` (23b) and `decisions/decisions.json` (30) did not exist when it ran. So overlap with 20b and 23b is not removed, and no D- ids are cited. Stories were read through `inventory/inventory.json`. Architecture files were not read.

## Summary

20 findings: 1 blocker, 13 major, 6 minor.

### Totals per rule

A finding with several rules counts once under each.

| Rule | Blocker | Major | Minor |
|---|---|---|---|
| API-24 | 0 | 1 | 0 |
| API-49 | 0 | 0 | 1 |
| API-50 | 0 | 0 | 1 |
| API-51 | 0 | 0 | 1 |
| BLG-addi-prop | 0 | 0 | 1 |
| BLG-cod-design | 0 | 0 | 1 |
| BLG-col-get | 0 | 0 | 1 |
| BLG-col-repres | 0 | 1 | 0 |
| BLG-doc-patch | 0 | 0 | 1 |
| BLG-err-problem | 0 | 0 | 1 |
| BLG-evo-object | 0 | 1 | 0 |
| BLG-hlth-res | 0 | 1 | 0 |
| BLG-id-design | 0 | 1 | 0 |
| BLG-id-name | 0 | 0 | 1 |
| BLG-lng-task | 0 | 0 | 1 |
| BLG-oas-comdef | 0 | 0 | 1 |
| BLG-oas-doc | 0 | 0 | 1 |
| BLG-oas-reuse | 0 | 0 | 1 |
| BLG-prb-defaul | 0 | 0 | 1 |
| BLG-prf-cach | 0 | 0 | 1 |
| BLG-req-valid | 0 | 0 | 1 |
| BLG-stat-codes | 0 | 1 | 1 |
| BLG-uri-format | 0 | 1 | 0 |
| MACH-05 | 0 | 0 | 1 |
| MACH-08 | 0 | 1 | 0 |
| MSV-09 | 0 | 1 | 0 |
| OWA-API1 | 0 | 1 | 0 |
| OWA-API10 | 0 | 1 | 0 |
| OWA-API2 | 0 | 1 | 0 |
| OWA-API3 | 0 | 0 | 1 |
| OWA-API4 | 0 | 1 | 0 |
| OWA-API5 | 1 | 0 | 0 |
| OWT-A01 | 1 | 0 | 0 |
| OWT-A05 | 0 | 3 | 0 |
| OWT-A07 | 0 | 0 | 1 |
| OWT-A10 | 0 | 4 | 0 |
| SEC-07 | 0 | 0 | 1 |

### The five findings with most impact

1. P-001 (blocker): callers and roles are not stated per operation, and the AI services account has no role name.
2. P-002: `credentialsSecretRef` lets the caller choose any secret name.
3. P-010: the two neighbour APIs have no base path, so client and stubs may not match the real services.
4. P-003: two responses are bare arrays, against a Belgif MUST rule. Cheapest to change before the build.
5. P-005: an `aiServiceId` with a slash cannot be read, aligned or withdrawn.

## Blockers and their questions

**P-001.** Which role or claim marks the Governance Authority AI services account, and may a Federation Manager call `getOffering`? Suggested: the AI services role for POST, PUT and DELETE; that role and FEDERATION_MANAGER for GET.

## Rules per API

Y met, P partly met, N not met, `-` not applicable. BR = dome-bridge, QMA = query mapper adapter delta, SM = schema manager delta.

| Rule | BR | QMA | SM | Evidence |
|---|---|---|---|---|
| API-01 | P | P | P | A component data model exists (`specs/architecture/CDM.md`, per RUN-JOURNAL.md); no model is mapped per API. Left to 23b |
| API-02, DATA-29 | P | P | P | Schemas are local; all files are `1.0.0-draft`; CDM mapping left to 23b |
| API-03, BLG-ctr-first, BLG-api-matur | Y | Y | Y | Contract written before the build; resources and HTTP methods (level 2) |
| API-10, BLG-col-name, API-28, API-30, BLG-api-scope | Y | Y | Y | Plural collections, singleton documents, action resources; one business scope |
| API-11, BLG-meth-http, BLG-col-get | P | Y | Y | Methods fit; search by POST is allowed for complex input; no list of offerings (P-020) |
| API-15, API-19, API-22, BLG-jsn-naming, BLG-uri-notat, BLG-path-param, BLG-oas-types, BLG-uri-extens, BLG-qry-multi, API-58, BLG-oas-enum, API-60 | Y | Y | Y | lowerCamelCase, UpperCamelCase schemas, realistic examples, enums; `scope` repeats and is singular |
| API-49, BLG-oas-doc | P | Y | Y | P-020 |
| API-50, API-51, BLG-id-name, API-54, BLG-cod-design | P | P | Y | P-017; no identifier schema types |
| API-55, BLG-id-choice, BLG-id-numer, BLG-child-ent | Y | - | - | Natural identifier `aiServiceId`; no numeric identifiers |
| BLG-id-design | N | - | - | P-005 |
| API-62, API-79, MSV-05 | - | - | - | No events in the stories (A-001 harmless) |
| ARCH-05 | P | Y | Y | Secret name of the store shows in the request (P-002) |
| ARCH-11, ARCH-23 | Y | P | P | Services described; neighbour files are deltas without servers (P-010) |
| DATA-27, MACH-03 | P | P | P | Contracts exist; health is not in the contract (P-009) |
| MACH-04, MACH-10 | Y | Y | Y | Data only; no private UI channel visible in the API |
| MACH-05, BLG-api-version | P | P | P | `/v1` and version present on BR; no servers on the deltas; no deprecation period |
| MACH-08, BLG-hlth-res | N | N | N | P-009 for BR; deltas cover additions only |
| MSV-09 | P | N | N | P-008 |
| SEC-07, OWT-A07 | P | P | P | P-018 |
| OWT-A01, OWA-API5 | N | P | P | P-001; deltas name no roles |
| OWA-API1 | P | - | - | One data space per agent; the object rule is not written; secret reference (P-002) |
| OWA-API2 | Y | N | N | BR: bearer on all, 401 declared; deltas: no 401 (P-011) |
| OWA-API3 | Y | Y | Y | Separate input schemas; unknown input not stated (P-015) |
| OWA-API4 | N | P | N | P-004; QMA limits page size |
| OWA-API6 | P | - | - | One record per AI service; no rate limit (P-004) |
| OWA-API7 | Y | - | - | No operation calls a URL given by a client; DOME URLs come from deployment |
| OWA-API8, OWT-A02, OWT-A04, BLG-sens-dat, BLG-err-sanit | P | P | P | https in the BR server URL; sensitive data in bodies; no DOME detail in problems; no origin or header rules |
| OWA-API9 | Y | Y | Y | All operations documented; QMA operations belong to out of scope neighbour stories |
| OWA-API10, OWT-A05 | P | P | P | P-002, P-007, P-014 |
| OWT-A10 | P | P | P | P-006, P-011, P-012, P-013 |
| OWT-A03, OWT-A06, OWT-A08, OWT-A09 | - | - | - | Pipeline, process, test and code matters; not judged from the API |
| BLG-uri-format, API-24 | Y | N | N | P-010 |
| BLG-oas-contra, BLG-oas-yaml, BLG-oas-descr, BLG-oas-tags, BLG-openapi-opid | Y | Y | Y | OpenAPI 3.0.3 YAML, tags on BR, unique operationId |
| BLG-opbody-req, BLG-sec-req, BLG-oas-defaul, BLG-prop-req, BLG-hdr-case | Y | Y | Y | `required: true` on all bodies; security at root; defaults valid |
| BLG-gen-header | Y | Y | Y | Only operation headers listed |
| BLG-doc-refdata | N | N | N | No `/doc` resource; minor, part of P-020 |
| BLG-oas-exampl, BLG-oas-comp | Y | P | P | Examples present; deltas repeat inline blocks |
| BLG-oas-reuse, BLG-oas-comdef | P | P | P | P-016, P-020 |
| BLG-addi-prop, BLG-req-valid | P | P | P | P-015 |
| BLG-oas-rdonly, BLG-dec-type, BLG-sch-discr, BLG-sch-oneof, BLG-qry-filter, BLG-col-filter, BLG-col-sort, BLG-res-repres, BLG-prf-embed, BLG-col-embed, BLG-multi-lang | - | - | - | No such construct, or not asked for |
| BLG-sch-allof | Y | - | - | `OnboardingRequest`, `deactivationFailure` |
| BLG-err-problem, BLG-prb-type | Y | P | P | `application/problem+json`, `urn:problem-type:simpl:<api>:<type>`; open object on deltas |
| BLG-prb-defaul | N | N | N | P-016 |
| BLG-stat-codes, BLG-cnt-negot | P | P | P | P-006, P-011, P-016, P-019 |
| BLG-int-conlang, BLG-int-negot | - | - | - | No translated content; DOME text is passed on as is |
| BLG-rep-struct | Y | Y | Y | JSON |
| BLG-evo-object | N | N | Y | P-003 |
| BLG-col-repres | N | N | - | P-003 |
| BLG-col-paging | Y | Y | - | `page`, `size`, `total` on search; environment list is small |
| BLG-jsn-null | Y | Y | Y | `nullable` only for merge patch |
| BLG-hyp-links | P | - | - | `href` to DOME; no links between own resources |
| BLG-prf-cach, BLG-prf-lstmod | P | - | - | P-019; no `Last-Modified` |
| BLG-cst-header, BLG-trc-header, BLG-trace-w3c | - | - | - | No custom header; API not exposed to third parties (P-008) |
| BLG-ctl-res, BLG-ctl-reific | Y | - | - | Actions are reified as nouns (`decision`, `withdrawal`, `searches`) |
| BLG-lng-task | P | - | - | State is on the resource; Location missing on two 202 answers (P-019) |
| BLG-doc-patch | P | - | - | P-019 |
| BLG-api-evol, BLG-evo-compat, BLG-evo-deprec, BLG-ver-del | Y | Y | Y | First version; deltas are marked compatible |
| BLG-async-* | - | - | - | No events |

## Coverage

| Check | Operation or place | Class | Note |
|---|---|---|---|
| COV-01 | QMA `GET /searchScopes` | internal plumbing, fine | Neighbour change, built as a stub; its stories (DOME-7 to DOME-9) are out of scope by `sources.yaml` |
| COV-01 | QMA `GET /selfDescriptions` | internal plumbing, fine | Same |
| COV-01 | QMA `POST /selfDescriptions/advancedSearch` | internal plumbing, fine | Same |
| COV-02 | 36 places, DOME-1 to DOME-6 and DOME-10 to DOME-19 | parser artefact, no gap | Stories write `/domeBridge/v1/...`; the base is in `servers`. `inventory/links.json` links the named operations |

No story is missing for a Bridge operation and no operation needs retiring.

## Triage of 21a

10 findings in 57 places: 2 real, 8 harmless.

| A- id | Verdict | Reason or finding |
|---|---|---|
| A-001 | harmless | The component publishes no events in its stories |
| A-002 | harmless | `ETag` is the registered HTTP name (RFC 9110); header names are case-insensitive |
| A-003, A-006, A-009 | harmless | `1.0.0-draft` has major, minor and patch; drop the suffix on approval |
| A-004 | harmless | Belgif asks for the resource type as prefix, which `aiServiceId` gives |
| A-005, A-008 | real | P-010 |
| A-007 | harmless | See coverage |
| A-010 | harmless | Parser artefact |

## For the guideline owners and the engine

- API-52 (prefix only when a path has several identifiers) differs from BLG-id-name (always prefix with the resource type). Belgif applies here.
- `check_api.py` could accept a pre-release suffix (API-31), skip `ETag` (API-23) and strip the server base path before COV-02.
