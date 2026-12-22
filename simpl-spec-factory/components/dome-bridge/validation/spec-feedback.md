# Spec feedback: DOME Marketplace Bridge

Step 29 of SAIL, assembled on 22 Dec 2026 by `spec-factory/pipeline/build_feedback.py` (engine 65ac08a). For the owners of the stories, the API definitions, the CDMs and the business process. Every point cites the ids it is about and the question that needs an answer; the full evidence is in the linked files.

**What this is.** An automated reading of the published specifications, as a builder would read them, before anything is built. A finding says where two careful readers would build different things, or where a builder would have to guess. It is not a judgement on the people who wrote the specs: most points are normal for specifications written by several teams over time.

## In short

- **Input:** 16 stories with 217 live acceptance criteria, 24 API operations, 12 business process requirements, and the CDMs of each API.
- **Findings:** 74: **8 to decide before building**, 40 to confirm, 26 small.
- **Mechanical checks:** 10 hits on the acceptance criteria and 3 on the API and CDM names; the agents triaged them, and the real ones are part of the findings above.
- **Coverage:** 0 of 217 criteria link to no operation and no process requirement; 3 of 24 operations and 0 of 12 process requirements have no criterion.

## Decide first

The blockers. A builder or tester cannot proceed on these without a decision, and two builders would decide differently.

### Behaviour and interactions

**F-002** (AC-C05). The criterion needs a provider contact point in the answer, but no DOME contract in the input says where DOME gives it, and the contact object has no fields. A tester cannot seed it and a builder cannot read it.

- Where: DOME-6/AC1
- Question: In which DOME property, and with which field names, does a contact point arrive and leave the Bridge?
  - Option: Operator adds a stub-only property and field names (for example email) to the stub contract
  - Option: The contact point is left out of run 1 and the last clause of AC1 is an accepted gap

**F-003** (AC-C03). Nothing says whether a search returns offerings that DOME holds with lifecycleStatus retired. The Bridge itself retires offerings, and the seed data holds a retired one.

- Where: DOME-6
- Question: Does the Bridge leave retired offerings out of search results and totals?
  - Option: The Bridge excludes retired offerings
  - Option: The Bridge returns whatever DOME returns

**F-004** (AC-C05). The DOME publication schema cannot say that a field is required, and no input lists its fields or how they map to the DOME productOffering. A builder cannot write the mapping and a tester cannot know which description is valid or what DOME should receive.

- Where: DOME-15/AC3
- Question: What are the fields of the publication schema, how is required expressed, and which TMF620 property does each field fill?
  - Option: Add a required flag to DomeSchema and a field-to-property table (name, description, version, category, productSpecification)
  - Option: Every field listed in the schema is required, and fields map to TMF620 properties of the same name

### Error cases and testability

**F-001** (AC-C02). The query the Bridge sends to DOME is not defined: parameters, any-of or all-of across the four quick-search attributes, exact or partial and case-sensitive match, how filters combine with text, how a search field such as category maps to a DOME property, and how total and paging are computed. The number of calls per search also changes the call counts in AC4, AC6, AC16 and AC17.

- Where: DOME-6
- Question: Which DOME requests does one search send, with which query parameters and matching rule, and how are total, page and size derived from the answers?
  - Option: One request per quick-search attribute, results merged and paged in the Bridge (retry and circuit counts are then per request)
  - Option: One request with all attributes and a defined any-of syntax, paged by DOME (X-Total-Count)

**F-005** (AC-C02). The look-up by external reference needs a DOME attribute that is not named. The stub has no parameter for it, so no test can tell a found offering from a missing one.

- Where: DOME-15
- Question: Which attribute and query parameter does this build use, and in what value format (data space id and aiServiceId)?
  - Option: The operator names a stub-only attribute and filter, held as a deployment value
  - Option: The look-up criteria are an accepted gap for run 1

**F-006** (AC-C02). The content of the DOME credential secret is not defined (path in OpenBao, keys), and neither is how offering writes are authenticated when the environment has no token endpoint.

- Where: DOME-12
- Question: Which path and keys does the secret have, and what does the Bridge send to DOME on create and patch when no token endpoint is declared?
  - Option: Keys clientId and clientSecret; without a token endpoint the secret also holds a ready bearer token
  - Option: Keys clientId and clientSecret sent as HTTP Basic when there is no token endpoint

### Business process flow

**B-001** (FLOW). The hand-over between the Bridge and the Schema Manager for the two DOME schemas (BP-DOME.01 and BP-DOME.08) does not say who puts a schema into the Schema Manager. A builder cannot tell whether the Bridge registers its own schema there or only reads a schema that someone else loaded, nor where that schema comes from.

- Where: cross
- Question: When discovery is enabled or the publication connection is configured, does the Bridge register the schema in the Schema Manager or read one that is already there, and who supplies and updates its content?
  - Option: The Bridge ships the schema and registers it in the Schema Manager
  - Option: The Governance Authority loads the schema into the Schema Manager beforehand and the Bridge only reads it

### Other

**P-001** (OWT-A01, OWA-API5). The API does not say who may call each operation. It names a caller for listDomeEnvironments, searchDome, getSearchScopeStatus and publishOffering only, and it names no role or claim for the Governance Authority AI services. For getOffering no criterion says whether a Federation Manager may read, or only the AI services account. A builder has to invent the role check.

- Where: dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml)
- Question: Which role or claim marks the Governance Authority AI services account, and may a Federation Manager call getOffering?
  - Option: AI services role only for all four offering operations
  - Option: AI services role for POST, PUT and DELETE; AI services and FEDERATION_MANAGER for GET (suggested)

## Terms to agree

The draft glossary ([`glossary.md`](./glossary.md)) has 31 terms: 22 already used the same way everywhere, 9 where the draft proposes one term among synonyms, and 0 where the sources disagree on the meaning. One agreed term per concept, used the same way in the stories, the API and the CDM, removes a large part of the findings above.

## To confirm

The majors: the build can proceed on a sensible default, but the default should be confirmed.

| Id | Theme | Where | Finding | Question |
|---|---|---|---|---|
| F-010 | Behaviour and interactions | DOME-15 | The state after a successful look-up before a retry is not stated, nor whether the found offering is patched with the current description. After the last attempt a found offering gives FAILED, so two readings are natural. | When the look-up before a retry finds the offering, is the record PUBLISHED at once, or patched first and then PUBLISHED? |
| F-015 | Behaviour and interactions | cross | It is not stated whether versions restart at 1 when an onboarding or a discovery configuration is created again, or which old fields are cleared on a new onboarding request. | Does the version continue or restart, and which fields does a new request clear? |
| D-001 | One language for the domain | Offering: the word 'published' (DOME-14, DOME-R17, UI texts) | 'Published' means the state PUBLISHED in some places and 'live in DOME' in others. A live offering has a domeOfferingId and is not WITHDRAWN, so it can be FAILED. The deactivation texts and the problem type use 'published' for the live set, and also for records whose presence in DOME is unknown. | Which word names an offering that may exist in DOME, apart from the state PUBLISHED? |
| D-002 | One language for the domain | Offering, offering record, DOME offering | 'Offering' names both the record the Bridge keeps (CDM Offering, API Offering) and the object in DOME (CDM DomeOffering). Stories switch between 'offering', 'record' and 'DOME offering'. 'No offering exists' means no record, and 'DOME holds no offering' means no DOME object. | Do the spec owners accept 'offering record' for the Simpl-Open side and 'DOME offering' for the object in DOME? |
| D-003 | Entities, identities and states | Publication connection (CDM, putPublicationConnection) | The publication connection is a business object in the requirements, stories, UI and API path. The CDM has no class or attribute for it, and no attribute for the reference to the DOME credentials. Only secretRemovalRequired is there. | Is the publication connection its own CDM value object, or attributes of Onboarding? |
| D-004 | Boundaries with other components | CDM.md: owned and external classes | The CDM marks no class as owned or external. AiService, DomeOffering and DomeSchema are owned elsewhere (AI services or catalogue, DOME, Schema Manager) and are drawn like the Bridge's own classes. sources.yaml names no context CDM, so their shape cannot be compared. | Which classes are external, and who owns each? |
| F-007 | Error cases and testability | DOME-14 | Deactivation from APPROVED is allowed by the state model, and from REJECTED, WITHDRAWN, REQUESTED and CLARIFICATION_REQUESTED it is not listed, but no criterion covers any of these. | Does deactivation answer 202 from APPROVED and 409 invalidState from the other four states? |
| F-008 | Error cases and testability | DOME-17 | No criterion says whether the AI services may withdraw an offering while the onboarding is DEACTIVATING or not connected. A delete can then race with the withdrawals of the deactivation. | What does DELETE /offerings/{aiServiceId} answer while the onboarding is DEACTIVATING? |
| F-009 | Error cases and testability | DOME-15 | The roles that may read an offering are not stated, and there is no criterion for 401 or 403 on getOffering, or 401 on align and withdraw. | May the Federation Manager read an offering record, or only the dome-publisher account? |
| F-011 | Error cases and testability | DOME-16 | A patch or withdrawal for an offering that DOME no longer knows (404) has no criterion. By the technical error rules it is a rejection, so a withdrawal would end FAILED for good and a deactivation could never succeed. | What does the Bridge do when DOME answers 404 to a patch or a retire? |
| F-012 | Error cases and testability | DOME-14 | Several asynchronous outcomes say 'later' without a bound, so a test has no point at which it fails. | Which time bound applies to these outcomes? |
| F-013 | Error cases and testability | DOME-6/AC5 | It is not stated whether a search call that gets a 5xx, 408 or 429, or cannot connect, is retried, or which of 502 and 503 a connection error or a DOME 4xx gives. The circuit criteria depend on the number of attempts. | Which DOME outcomes are retried in a search, and which status and problem type does each give? |
| F-014 | Error cases and testability | DOME-4 | The answer to a PUT with If-Match while no configuration exists is not defined, and an update to an undeclared environment has no criterion. | What does PUT with If-Match answer when nothing is stored, and does an update check the environment like the create? |
| F-016 | Error cases and testability | DOME-2 | The audit entry has no field names or result values as a format, and no entry is defined for an asynchronous operation refused at the request (for example publish with 409), for a repeated POST answered 200, or for calls refused with 401 or 403. | What are the log field names and values, and are refused and denied calls audited? |
| P-010 | API guidelines and coverage | query-mapper-adapter delta; schema-manager delta | The two neighbour files declare no servers, so the base path and version of the adapter and of the Schema Manager are unknown. The Bridge client and the stubs are built from these files and may not match the real services. | What base path do the two neighbour APIs have? |
| B-002 | Business process flow | BP-DOME.12 | The process names the failure exit 'offering unknown in DOME', but no criterion says what happens when DOME no longer holds an offering that the Bridge records, on a change, a withdrawal or a deactivation. | When DOME answers that it does not know the offering, what state does the record get, and does a change create the offering again? |
| B-003 | Business process flow | BP-DOME.10 | A deactivation cannot finish while any withdrawal keeps failing: the onboarding returns to CONNECTED every time. No exit is given for the case where DOME has ended the membership, refuses the credentials for good or refuses the withdrawal for good. | How can the Federation Manager close an onboarding when DOME will not accept the withdrawals, and what happens to the offering records and the credential secret then? |
| B-005 | Business process flow | BP-DOME.10 | The state table allows a deactivation from Approved, but no criterion covers it, and no criterion says what a deactivation answers in the other not-connected states. This is also the only way out of an approval entered by mistake. | Is a deactivation accepted in state APPROVED, and is it refused with invalidState in REQUESTED, CLARIFICATION_REQUESTED, REJECTED and WITHDRAWN? |
| B-006 | Business process flow | BP-DOME.08 | The configuration step takes a reference to a secret, but the process does not say which party creates that secret in the secret store, or how the Federation Manager does so. Replaced secrets have the same open point. | Who puts the DOME credentials into the secret store, with what name rule, and is a replaced secret removed? |
| B-007 | Business process flow | BP-DOME.06 | The hand-over of the onboarding request to DOME is by hand, but no criterion says what Simpl-Open gives the Federation Manager to send. The withdrawal and the correction have a prepared content, the request itself does not. | What exactly does the prepared onboarding request contain, in which form, and can it be read again later? |
| B-008 | Business process flow | cross | Some offering orders have no defined answer for the state they meet: a withdrawal ordered while the onboarding is DEACTIVATING (the deactivation is withdrawing the same offerings), and a change ordered on a FAILED, PUBLISHING or WITHDRAWING record. | Is a withdrawal accepted during a deactivation, and does a change on FAILED, PUBLISHING or WITHDRAWING answer 409 invalidState? |
| F-017 | Other | cross | The order of checks when several errors combine is not stated: token, role, media type, body, resource exists, If-Match present, version, state, environment or schema, and, for publish, onboarding state against mapping and existing record. | In which order are the checks made? |
| F-018 | Other | cross | Behaviour is not defined when PostgreSQL, OpenBao (in the connect request and at deactivation) or the identity provider keys are down or slow, and no timeout is given for the Schema Manager or the token endpoint. | For each of these, what is the timeout, is there a retry, and what does the caller see? |
| F-019 | Other | cross | Nothing says how data from DOME is checked and made safe: offering text, links and contact points returned to the Consumer, DOME rejection reasons stored in failureReason, and a DOME answer that is invalid or very large. | Which checks apply (link scheme, markup, length, invalid records), and what does a search answer when DOME sends an unreadable body? |
| F-020 | Other | cross | Some limits are missing: request body size, description object size, number and length of documentRefs, filters, DOME response size, page number, aiServiceVersion length behaviour, allowed characters of aiServiceId (it is a path segment) and request rate. | Which limits apply and what is answered when one is hit? |
| F-021 | Other | cross | The secret reference is a name given by the client that the Bridge then reads and later deletes, and no rule limits which secrets it may name. | Which names and which OpenBao path are allowed, and what answers a name outside them? |
| F-022 | Other | cross | Token checks are stated as 'authenticated with a role' only: issuer, audience, expiry, the claim that carries the role and the claim used as user in the audit entry are open. | Which token claims does the Bridge check and read, and do invalid and expired tokens answer 401 unauthorized? |
| P-002 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | credentialsSecretRef is a free string that picks which secret the Bridge reads from OpenBao and sends to the DOME token endpoint. No pattern, length limit or allowed prefix is stated. A caller could name another secret of the same store. A name with path characters could also reach another path. | Which secret names may a caller give? |
| P-003 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml); query-mapper-adapter delta | Two operations return a bare JSON array, which the Belgif guide (authoritative for this API) forbids. The Bridge collections also do not use the items and href shape of the guide: listDomeEnvironments has no items, searchDome returns offerings. A later change of shape would break clients. | Change the two responses to an object with items before the build? |
| P-004 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | Only some inputs have limits, and no answer is defined when a size or rate limit is hit. Builders will choose different limits. | What are the maximum request size and the limits on filters, documentRefs and description, and what is answered above them? |
| P-005 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | aiServiceId is a path segment with only a maximum length. An identifier with a slash, such as a URL or some URN forms, can be published by POST but not read, aligned or withdrawn on most servers. An empty string is also allowed by the schema. | Which characters may an AI service identifier hold? |
| P-006 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | searchDome needs the DOME search schema to build the query and unsupportedCriteria, but the contract defines no answer when that schema is not in memory and the Schema Manager cannot give it. Publish and align define 502 schemaNotLoaded for the same case. | What does searchDome answer when the search schema cannot be loaded? |
| P-007 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | The contract makes name and href required on a search result and passes on description, providerContacts and properties as DOME gives them. It does not say what happens when a DOME offering lacks a required value, or has a link that is not https, or very large text. One builder will drop the item, another will answer 502. failureReason also carries DOME text with no length limit or cleaning rule. | What does the Bridge do with a DOME offering that does not fit DomeOfferingSummary? |
| P-008 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml); query-mapper-adapter delta; schema-manager delta | Errors carry correlationId and the logs are expected to hold it, but no API names the request header that brings it in or passes it to the Schema Manager and the adapter. Builders will pick different headers. | Which header carries the correlation id? |
| P-009 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | No health operation is described. Builders will choose between a platform actuator path and GET /health under the API base, and deployment probes depend on it. | Where are liveness and readiness served? |
| P-011 | Other | schema-manager delta; query-mapper-adapter delta | The neighbour files do not describe the failure answers the Bridge and the stubs need. No 401 or 403 anywhere. The Schema Manager read has no answer for a type that was never loaded. The load does not say what a repeat of the same type and version returns. | What do the Schema Manager operations answer for no token, unknown schema and a repeated load? |
| P-012 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | Some state and header cases have no defined answer. Withdraw of an offering while the onboarding is DEACTIVATING is not stated. PUT discoveryConfiguration with If-Match when nothing is stored is not stated. The order of checks is not stated when a request has two faults, for example a stale If-Match in a wrong state. | Which answer for these three cases? |
| P-013 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | A new onboarding request after WITHDRAWN, REJECTED or DEACTIVATED does not say whether version starts again at 1 or goes on. If it starts again, an If-Match read from the old onboarding can match the new one and change it. | Does the version continue across a new request? |
| P-014 | Other | dome-bridge (specs/api/dome-bridge/dome-bridge-v1.yaml) | An empty merge patch is valid by the schema. One builder refuses it, another stores an empty pending change, which then blocks further changes until a profile decision is recorded. | What does PATCH with no changed value answer? |
| B-004 | Other | BP-DOME.10 | Takeover after a stopped replica is defined for publish, align and withdraw, but not for the deactivation itself. If the replica that runs a deactivation stops, the onboarding could stay DEACTIVATING with no way to restart it. | Who finishes a deactivation whose replica stopped, and by when? |

The 26 minor findings (wording, numbering, duplicates) are in [`ac-findings.json`](./ac-findings.json) and [`domain-findings.json`](./domain-findings.json).

## Coverage

From the links between criteria, operations and process requirements (step 12b, [`../inventory/inventory-review.md`](../inventory/inventory-review.md)). A gap is not always wrong, but each one is a place where the specs do not say how the parts connect.

- Operations with no criterion (3): `query-mapper-adapter:GET /searchScopes`, `query-mapper-adapter:GET /selfDescriptions`, `query-mapper-adapter:POST /selfDescriptions/advancedSearch`
- Process requirements with no criterion (0): none
- Criteria with no operation and no process requirement: 0, listed in the review.

## The data models (CDMs)

| API | CDM | Register status | Approved | Branch |
|---|---|---|---|---|

See [`cdm/README.md`](../../../cdm/README.md) for the state of the CDM register as a whole.

## How this was made

| Step | What | File |
|---|---|---|
| 12 | every story, criterion, operation and process requirement with a stable id, and the links between them | [`../inventory/`](../inventory/inventory.md) |
| 20a, 20b | the acceptance criteria: structure and wording (script), then completeness, testability, ambiguity, consistency and correctness (agent) | [`ac-checks.md`](./ac-checks.md), [`ac-review.md`](./ac-review.md) |
| 21a, 21b | the API definitions against the API, security and OWASP rules, and the coverage between operations and stories | [`api-checks.md`](./api-checks.md), [`api-review.md`](./api-review.md) |
| 22a, 22b | the business process as a flow: coverage, order against the decided states, hand-overs between parties, failure paths | [`bp-checks.md`](./bp-checks.md), [`bp-review.md`](./bp-review.md) |
| 23a, 23b | the domain language: API against CDM against the stories, by the `DDD-` and CDM rules; the draft glossary | [`domain-checks.md`](./domain-checks.md), [`domain-review.md`](./domain-review.md) |

The agents worked only from the published specs and each other's output, not from code or earlier builds. Their findings were not checked one by one by a person; treat each as a well-argued question, not a verdict.

