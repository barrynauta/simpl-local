# Decisions versus spec and upstream (55 decisions, Schema Manager)

Method: each decision text in decisions.json was read in full, then checked against the specs (stories, the OpenAPI refreshed to upstream commit cdfb297 with common-components.yaml, BP02C) and the upstream code on the main branch (backend, frontend and the gateway and Keycloak chart values). Only read-only file reads were used; no network calls, no changes to decisions.json. The owner's rules were applied strictly: (1) replicate upstream, no new features; (2) spec first, an upstream difference to a clear spec is an upstream bug; (3) latest information wins (stories to 2026-10-27, OpenAPI 2026-11-16). Stories SIMPL-32497 and SIMPL-32797 are out of scope.

## Summary

| Class | Count | Meaning |
|---|---|---|
| A | 34 | spec gap, upstream decides |
| B | 11 | spec clear, build follows the spec |
| C | 4 | owners must fix a spec document |
| D | 4 | still open, a person must decide |
| DROP | 2 | feature upstream does not have, no story asks for it |
| total | 55 | 49 decisions need a changed text (change_needed in the JSON), 6 stay as they are |

A (confirmed, text unchanged): D3, D5, D34, D40.

Class D ids: D12, D23, D42, D51.
DROP ids: D46, D50.

Class C ids: D1, D13, D36, D49. Class B ids: D4, D7, D8, D9, D11, D22, D28, D30, D37, D44, D47. D18 is also A (confirmed) but needs one small text change (SIMPL-32497 is out of scope).

## Path abbreviations

- BE = ~/src/gitlab/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/src/main/java/eu/europa/ec/simpl/
- BERES = ~/src/gitlab/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/src/main/resources/
- FE = ~/src/gitlab/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-fe/src/
- GW = ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/app-values/ (tier1-gateway/values.yaml, tier2-gateway/values-routes-authority.yaml)
- SPECS = ~/src/wt-schema-manager/simpl-spec-factory/components/schema-manager/specs/
- OAS = ~/src/wt-schema-manager/simpl-spec-factory/components/schema-manager/specs/api/schema_openapi.yaml
- CC = ~/src/wt-schema-manager/simpl-spec-factory/components/schema-manager/specs/api/common/common-components.yaml
- SDK = ~/.m2/repository/eu/europa/ec/simpl/simpl-semantic-validation-sdk (binary jar only, older build 1.0.1-SNAPSHOT.45; the backend pom uses 1.0.2-SNAPSHOT.61)

## Upstream bugs found (spec clear, upstream differs)

1. PATCH /schemas/{name} accepts status PUBLISHED, and the UI offers Publish.
   - Spec: OAS/schema_openapi.yaml:231 and :2252 ('Only REVOKED is supported'), newer than the publish stories (D9)
   - Code: BE/dto/SchemaStatusUpdateRequest.java:17-19, BE/service/SchemaServiceImpl.java:411-415 and :474-485, FE/components/views/SchemaList/SchemaListTable.vue:238-262
2. 400 problem type is urn:problem-type:belgif:badRequest, the OpenAPI says urn:problem-type:simpl:badRequest.
   - Spec: OAS/schema_openapi.yaml:120,297,432,625 and CC/common-components.yaml:22 (D22)
   - Code: BE/exception/handler/GlobalExceptionHandler.java:61, :122, :191, :341
3. Detail prefixes of validation errors differ: 'Syntax error: ' (lowercase), semantic detail 'Schema semantic validation failed', mandatory-property detail is raw VERROR codes.
   - Spec: SPECS/stories/SIMPL-14795.md:35, SIMPL-24172.md:54, SIMPL-14797.md:55, SIMPL-24174.md:56, SIMPL-14796.md:37, SIMPL-24173.md:37 (D22)
   - Code: BE/exception/handler/GlobalExceptionHandler.java:245-246, BE/service/SchemaSemanticValidator.java:61-62, BE/service/shacl/ShaclValidationService.java:253-258
4. 404 type for PATCH, POST versions and webhook DELETE is urn:problem-type:iana:notFound ('Not Found'); the OpenAPI shows urn:problem-type:simpl:notFound ('Resource Not Found').
   - Spec: OAS/schema_openapi.yaml:305, :509, :1727-1738 and :1815-1825 (D47)
   - Code: BE/exception/handler/GlobalExceptionHandler.java:372-388, BE/service/SchemaServiceImpl.java:146 and :497, BE/service/WebhookService.java:71
5. 409 and 415 use iana problem types; the OpenAPI shows simpl:conflict and simpl:unsupportedMediaType.
   - Spec: CC/common-components.yaml:42,51 and OAS/schema_openapi.yaml:218 (D22, D47)
   - Code: BE/exception/handler/GlobalExceptionHandler.java:354-370 and :472-488
6. GET /schemas items have latestVersion, created and modified but no version and no changelog.
   - Spec: OAS/schema_openapi.yaml:2042-2108 (items carry version and changelog), SPECS/stories/SIMPL-32258.md (D30)
   - Code: BE/service/SchemaCategory.java, BE/response/GetSchemaListResponse.java
7. Unhandled runtime errors give no problem+json 500 body; only Fuseki transport failures do.
   - Spec: OAS/schema_openapi.yaml:150,225,333,455,550,671 (InternalServerErrorResponse on every operation) (D37)
   - Code: BE/exception/handler/GlobalExceptionHandler.java:228-241 (only handler), BE/service/SchemaServiceImpl.java:329
8. POST versions answers status PUBLISHED even when the schema is REVOKED.
   - Spec: OAS/schema_openapi.yaml:2229-2240 region (status of the schema), SPECS/stories/SIMPL-32807.md:24 (D11, D12)
   - Code: BE/service/SchemaServiceImpl.java:220
9. Webhook Tier 2 route requires an identity attribute; the story says no attribute check.
   - Spec: SPECS/stories/SIMPL-24175.md:45 (D28)
   - Code: GW/tier2-gateway/values-routes-authority.yaml:46-52
10. Location header for a SEARCH schema has no schemaType, so the URI addresses the RESOURCE schema of that name (gap, spec asks for the URI of the new version).
   - Spec: SPECS/stories/SIMPL-32807.md:15 (D15)
   - Code: BE/util/LocationUriBuilder.java:25-31
11. Webhook target URLs are not restricted (SSRF risk). No spec asks for a check; raise as a finding.
   - Spec: (textbook practice, OWASP-11; no story) (D46)
   - Code: BE/service/WebhookService.java:103-121, BE/service/HttpEventService.java:152-172

## Findings that cut across several decisions

1. Upstream has no authentication or authorisation in the backend. Tokens and roles are checked by the Tier 1 gateway (GW/tier1-gateway/values.yaml:65-97) and the Tier 2 gateway. D26, D27, D28, D39, D45 and D52 follow from this. The same finding was made for onboarding (E2): run the real gateway or copy its role table, do not invent a second validator. This needs a decision by Barry.
2. Upstream's validation is SHACL shape files, not a property list: prefixes, one offering shape per file that must equal the resource type, five links, sub-shapes (BERES/shacl/validation/schema, BE/service/shacl/ShaclValidationService.java:50-65, :111-126, :183-201). Run 1 found the same: a RESOURCE schema file must declare its resource type inside the Turtle (<Type>OfferingShape). None of the 55 decisions says this; D19 now does.
3. Missing from the decisions, found in upstream: (a) the upload must be a .ttl file of a text type (BE/util/ValidatorUtil.java:20-43); (b) a repeated create-version request with the same changelog and an isomorphic file returns 201 with the existing version and creates nothing (BE/service/SchemaServiceImpl.java:155-159 and :233-282); (c) a subscription is deleted after 10 failed deliveries (BE/service/HttpEventService.java:211-213, BERES/application.properties:53); (d) the schema name pattern allows a Unicode uppercase first letter and length 3 to 64 (BE/controller/SchemaController.java:77-82); (e) a new version's file must have the same resource type as the stored schema (BE/service/SchemaServiceImpl.java:383-399). Suggest adding (a), (b) and (c) as decisions of class A.
4. Webhook delivery and Provider e-mails: upstream is synchronous webhooks with a 3-attempt retry template, e-mails sent asynchronously to every Provider found through the Identity Provider and Authentication Provider, through Apprise. D24, D25, D41, D43 follow it; D50 is dropped.
5. Upstream does not re-publish a REVOKED schema by a new version, and publishes only through PATCH, which the OpenAPI forbids (D9, D12). With the OpenAPI as the newest source, a revoked RESOURCE schema stays revoked and a name change is 'revoke, then create' (D53). Whether SIMPL-33537/AC1 means more is open (D12).
6. Problem types: upstream mixes belgif, iana and simpl types (BE/exception/handler/GlobalExceptionHandler.java:61-64, :122, :359, :377, :477). The OpenAPI shows simpl types for most responses, iana:notFound for GET version. The build follows the OpenAPI per operation (D22, D47).
7. The semantic validation SDK is a binary dependency, so its rules and its behaviour when the Vocabulary Manager is down cannot be read (D23, D42, D51 are class D).

Class legend: A = spec gap, upstream decides ("A (confirmed)" means the decision already matches upstream and needs no change). B = spec clear, build follows the spec (an upstream difference is an upstream bug candidate, listed above). C = mainly asks owners to fix a spec document. D = still open: neither spec nor upstream settles it, or upstream code is ambiguous; a person must decide. DROP = the decision adds a feature upstream does not have and no spec in scope asks for it.

---

## D1 Older stories versus [ENHANCE] and SIMPL-33537 stories

- Class: C
- Verdict: The pairing of newer over older stories is right and agrees with rule 3. Two parts must change: the pair SIMPL-13365 by SIMPL-32797 (32797 is out of scope) and the last sentence, which lets every decision win over any story text. That sentence breaks rules 1 and 2.
- Evidence:
  - SPECS/stories/SIMPL-32797.md:4 (Status FOR SC TO RESPOND, not built upstream; out of scope)
  - OAS/schema_openapi.yaml:15 (version 1.36.3, newest source, commit cdfb297 dated 2026-11-16) is newer than every story (latest story update 2026-10-27, e.g. SPECS/stories/SIMPL-33537.md:4)
  - Legacy paths in older stories: SPECS/stories/SIMPL-32802.md:19 and :32 use /api/v1/schemas, upstream and OpenAPI serve /schemas (BE/controller/SchemaController.java:74)
- Fix asked of owners: Cancel or update the replaced originals; fix legacy paths in SIMPL-32802 and SIMPL-32807.
- Owner question: Confirm that each [ENHANCE] story replaces its original, cancel or update the originals, and replace the legacy path /api/v1/schemas in SIMPL-32802 and SIMPL-32807.
- Build becomes (new decision text): Where an [ENHANCE] story, or a story marked 'covered with the implementation of SIMPL-33537', restates an older story, the newer story replaces the older one on every point where they differ; criteria of the older story that the newer one does not touch still apply. Pairs: SIMPL-13343 by SIMPL-32258, SIMPL-13345 by SIMPL-32786, SIMPL-13346 by SIMPL-32787, SIMPL-13347 by SIMPL-32788, SIMPL-13353 by SIMPL-32802, SIMPL-13355 by SIMPL-32800, SIMPL-13357 by SIMPL-32807, SIMPL-13358 and SIMPL-20770 by SIMPL-32808, SIMPL-13364 by SIMPL-32798, SIMPL-15837 by SIMPL-32790, SIMPL-20686 by SIMPL-32801, SIMPL-14709, SIMPL-14712 and SIMPL-14791 by SIMPL-33694. SIMPL-13365, SIMPL-32497 and SIMPL-32797 are not built upstream and are out of scope. The frozen OpenAPI (upstream commit cdfb297, 2026-11-16) is newer than every story and wins over a story where they differ. Where all specs are silent, the upstream code decides. Misspelled codes and paths are read as meant: '409 CONFIG' and '409 Config' are 409 Conflict, '500 Error' is 500 Internal Server Error, '/schemas/{schemaName{}}' is /schemas/{schemaName}, '/api/v1/schemas' is /schemas.

## D2 Scope of the build

- Class: A
- Verdict: The scope list matches what upstream does for the schema operations and webhooks. One claim is wrong: out-of-scope operations are not 404 upstream. The MQP operations exist upstream. SIMPL-32497 is now out of scope too.
- Evidence:
  - Upstream has the controllers for the in-scope operations: BE/controller/SchemaController.java:36-149, BE/controller/SchemaMetadataController.java:26-86, BE/controller/WebhookController.java:29-48
  - Upstream also serves metadata quality profile operations (BE/controller/MetadataQualityProfileController.java:1-185) and has no /vocabularies operations (Vocabulary Manager owns them): so a MQP call is not a 404
  - OAS/schema_openapi.yaml:674-1561 lists the vocabulary and MQP operations; no story in scope covers them
  - GET /schemas/{schemaName} exists upstream (BE/controller/SchemaController.java:36-54) but not in the OpenAPI
- Build becomes (new decision text): Build and test only: the schema operations (GET /schemas, POST /schemas, PATCH /schemas/{schemaName}, GET /schemas/{schemaName} as upstream has it (D16), GET and POST /schemas/{schemaName}/versions, GET /schemas/{schemaName}/{version}), the three webhook operations, webhook event delivery, the Provider e-mail and the schema management UI. Out of scope: the six /vocabularies operations (owned by the Vocabulary Manager), the metadata quality profile operations (no story, no process step), SIMPL-28815 (billing clause in the resource description wizard, another component), SIMPL-32497 and SIMPL-32797 (not built upstream), the unused UpdateSchemaPayload and UpdateSchemaResponsePayload, and the catalogue and federated search checks of the retention stories (D18). Out-of-scope operations are not built and not tested; no behaviour is specified for a call to them.

## D3 Version identifier

- Class: A (confirmed)
- Verdict: Upstream does exactly this: server-generated whole number, highest plus 1, no client version. The OpenAPI says the same (integer as string).
- Evidence:
  - BE/service/SchemaServiceImpl.java:65 (first version from the external Versioning library; the OpenAPI examples show "1"), :174-181 (next version), :370-381 (highest version by number)
  - BE/controller/SchemaController.java:74-92 and :106-123 take no version parameter, so a stray form field is ignored
  - OAS/schema_openapi.yaml:2121 and :2157 (version is a monotonically increasing integer as a string); CC/common-components.yaml:412
  - Wire names: schemaVersion BE/controller/SchemaController.java:101, version in new-version response BE/service/SchemaServiceImpl.java:218, latestVersion BE/service/SchemaCategory.java (field latestVersion), version in list items OAS/schema_openapi.yaml:2096
  - Upstream still tolerates old stored x.x.x versions (BE/service/SchemaServiceImpl.java:348-368); not needed for a fresh build
- Build becomes: unchanged.

## D4 Schema identity key and addressing

- Class: B. Parts: A: confirmed upstream
- Verdict: The OpenAPI (newest source) says a name is unique within a schema type, revoked names stay reserved, and the same name may exist for RESOURCE and SEARCH. Upstream does the same. The three-part key (name, schemaType, resourceType) with three RESOURCE schemas per name is not in the OpenAPI or upstream and rests on older SIMPL-32802/AC4 (2026-10-13). The addressing rules (400 for an ambiguous name, resourceType on GET and PATCH) do not exist upstream.
- Evidence:
  - OAS/schema_openapi.yaml:163 (409 when the name is already in use for the same schema type; revoked names stay reserved; same name allowed across RESOURCE and SEARCH) and CC/common-components.yaml:33
  - Upstream key is (name, schemaType): BE/service/SchemaServiceImpl.java:341-346, BE/repository/SchemaCategoryRepository.java:143-152, SEARCH stored under a SEARCH- prefix BE/service/SchemaGraphNames.java:18-23
  - Revoked name stays taken whatever the status: BE/service/SchemaServiceImpl.java:341-346 (no status check)
  - RESOURCE needs resourceType (400): BE/service/SchemaServiceImpl.java:336-338; SEARCH with resourceType is 400: :333-335, :138-140, BE/service/SchemaMetadataService.java:41-43
  - Addressing upstream: GET /schemas/{name} and GET /schemas/{name}/{version} and PATCH take only schemaType (BE/controller/SchemaController.java:44, :65, :144), no resourceType; GET versions takes resourceType only as a filter and answers 404 on a mismatch (BE/service/SchemaMetadataService.java:68-72); POST versions accepts resourceType but only checks it for SEARCH (BE/service/SchemaServiceImpl.java:138-140)
  - Older SIMPL-32802/AC4: SPECS/stories/SIMPL-32802.md:77 ('same name and same resourceType'); OpenAPI is newer (rule 3)
- Fix asked of owners: SIMPL-32802 AC4 and the SIMPL-32798 hint contradict the OpenAPI (name reserved per schema type).
- Build becomes (new decision text): A schema is identified by the key (name, schemaType). For RESOURCE, resourceType is required; each name belongs to one resourceType. For SEARCH, resourceType is absent. POST /schemas returns 409 when a schema with the same name and the same schemaType exists, whatever its status, so a revoked schema's name cannot be reused within its type. The same name may exist once as RESOURCE and once as SEARCH. POST /schemas with schemaType RESOURCE (or omitted) and no resourceType returns 400. Any POST /schemas, POST versions or GET /schemas request with schemaType SEARCH and a resourceType returns 400. Operations that address a schema by name take schemaType (default RESOURCE): query parameter on GET and PATCH, form field on POST versions. PATCH, GET /schemas/{schemaName} and GET /schemas/{schemaName}/{version} ignore resourceType. GET versions uses resourceType as a filter: a value that differs from the schema's resourceType, or any value for SEARCH, gives 404. If no schema of that name and type exists the answer is 404.

## D5 One name for the schema identity

- Class: A (confirmed)
- Verdict: Matches upstream: the create form field and the controller parameter are both 'name', the create response property is schemaName.
- Evidence:
  - FE/components/views/UploadSchema/uploadSchemaStore.ts:213 (sends name: formData.schemaName)
  - BE/controller/SchemaController.java:82 (request param name), :94-103 (response schemaName)
  - OAS/schema_openapi.yaml:1969-2010 (CreateSchemaPayload name), :2121 region (CreateSchemaResponsePayload schemaName)
- Build becomes: unchanged.

## D6 Resource type values

- Class: A
- Verdict: Closed set of three is right, but upstream compares case-insensitively, stores the string as sent, and checks the type against the Turtle. Read filters do not reject unknown values.
- Evidence:
  - BE/service/ResourceType.java:15-18 (APPLICATION, DATA, INFRASTRUCTURE), :40-44 (fromString uses equalsIgnoreCase)
  - BE/controller/SchemaController.java:85-90 (resourceType: 3 to 64 chars, first letter uppercase, alphanumeric); same on BE/controller/SchemaMetadataController.java:33-39
  - Unknown value on create gives 400 because no resource type matches: BE/service/shacl/ShaclValidationService.java:121-126 and :292-311
  - GET /schemas with an unknown resourceType is just a filter, 200 and an empty list: BE/service/SchemaMetadataService.java:46-48 (no value check)
  - UI sends Data, Infrastructure, Application: FE/components/ListFilters.vue:73-77, FE/locales/en.json:40-42; default Data FE/components/views/UploadSchema/uploadSchemaStore.ts:60 and :70
- Build becomes (new decision text): resourceType follows the OpenAPI pattern (3 to 64 characters, first letter uppercase, alphanumeric). The known values are Data, Application and Infrastructure, matched case-insensitively; the value is stored as sent. On POST /schemas an unknown value gets 400, because it must match the offering shape in the Turtle (D19). As a filter on GET /schemas and GET versions any value passes the pattern and an unknown one returns an empty list or 404 (D4), not 400. The UI shows and sends Data, Application, Infrastructure. The values map one to one to offeringType data, application, infrastructure of the resource description.

## D7 Status of a new RESOURCE schema

- Class: B
- Verdict: The status rule is in the OpenAPI and upstream does it atomically. The statements that a schema stored as REVOKED raises no event and sends no e-mail are not upstream: it sends both. The specs are silent on that case.
- Evidence:
  - OAS/schema_openapi.yaml:158-161 (first schema PUBLISHED, second REVOKED, new schema PUBLISHED when all existing are REVOKED); SPECS/stories/SIMPL-32801.md:28-38
  - BE/repository/SchemaAggregateRepository.java:178-250 (one SPARQL update inserts PUBLISHED when none of that resourceType is PUBLISHED, else REVOKED); status returned BE/service/SchemaServiceImpl.java:97-99
  - Created as REVOKED upstream still sends 'New Schema Published' and then 'Schema Revoked' e-mails (BE/service/SchemaServiceImpl.java:101-107) and fires a SchemaRevoked webhook event (BE/service/SchemaServiceImpl.java:109-112)
  - SPECS/stories/SIMPL-33694.md:19-26 (AC1: notify when a schema is published) is silent on a schema stored as REVOKED
  - Status not in the POST response: BE/response/CreateSchemaResponse.java (schemaName, schemaVersion, validationWarnings)
- Build becomes (new decision text): POST /schemas with schemaType RESOURCE returns 201 when validation passes. The new schema gets status PUBLISHED when no other RESOURCE schema of the same resourceType is PUBLISHED; otherwise it is stored with status REVOKED and the published one stays PUBLISHED. The status is not in the POST response; tests read it with GET /schemas. Events and e-mails for a schema stored as REVOKED follow upstream: a SchemaRevoked event (D24) and the Provider e-mails of D25 are sent.

## D8 Only one published federated search schema

- Class: B
- Verdict: Rule matches OpenAPI, stories and upstream. The 409 detail text in the decision is invented: the OpenAPI and upstream use another sentence.
- Evidence:
  - OAS/schema_openapi.yaml:161-163 and CC/common-components.yaml:33,48-55 (409 detail 'There exists already another published search schema.')
  - BE/service/SchemaServiceImpl.java:40 (text), :81-83 (409 when a PUBLISHED SEARCH exists), BE/repository/SchemaCategoryRepository.java:207-228 (revoked ones do not count); same-name 409 :80 and :341-346
  - SPECS/stories/SIMPL-33537.md:23 and :39-44 (AC2), SPECS/stories/SIMPL-32801.md:57-67
  - Title and description are required request parameters: BE/controller/SchemaController.java:83-84
- Build becomes (new decision text): At most one SEARCH schema is PUBLISHED at any time, whatever its name. POST /schemas with schemaType SEARCH: 409 when a PUBLISHED SEARCH schema exists (detail 'There exists already another published search schema.'); otherwise 201 and the new schema is PUBLISHED. REVOKED SEARCH schemas do not count. A new SEARCH schema may not reuse the name of an existing SEARCH schema, revoked or not (409, D4). After revocation a SEARCH schema is published again by creating a new SEARCH schema with another name (D9, D12). description and title are required for SEARCH as for RESOURCE.

## D9 No publication through PATCH

- Class: B
- Verdict: The newest source (OpenAPI) says PATCH only revokes. Upstream backend and UI do publish through PATCH, so this is an upstream difference to report. Older stories (SIMPL-20529, SIMPL-20530, SIMPL-31098/AC2) ask for publish and are older than the OpenAPI.
- Evidence:
  - OAS/schema_openapi.yaml:231 (summary 'Revoke an existing resource description schema') and :2252 (SchemaStatusUpdateRequest: 'Only REVOKED is supported for this endpoint'); CC/common-components.yaml:531-541
  - Upstream accepts PUBLISHED: BE/dto/SchemaStatusUpdateRequest.java:17-19 (enum with both values), BE/service/SchemaServiceImpl.java:411-415 and :474-485 (publish if none other is published, else 409)
  - Upstream UI offers Publish on REVOKED schemas: FE/components/views/SchemaList/SchemaListTable.vue:238-262, :147-180
  - Older stories: SPECS/stories/SIMPL-31098.md:22 (PATCH to PUBLISHED answers 201), SPECS/stories/SIMPL-20529.md:11
- Build becomes (new decision text): PATCH /schemas/{schemaName} accepts only {"status": "REVOKED"}. Any other value, PUBLISHED included, gets 400. A REVOKED schema is published again only by creating a new schema when no schema of its scope is PUBLISHED (D7, D8); whether a new version also does it is open (D12). SIMPL-20529/AC1 and AC8, the publish scenarios of SIMPL-20530 and SIMPL-31098/AC2 are withdrawn because the OpenAPI of 2026-11-16 is newer; the UI has no Publish button. The 'publish a schema' action of SIMPL-17066/AC4 and AC10 is creating a schema, which needs GA_SCHEMA_ADMIN.

## D10 Revoking a schema that is already revoked

- Class: A
- Verdict: Upstream answers 409, and so does SIMPL-20529/AC7. The OpenAPI lists no 409 on PATCH but does not contradict it. The idempotent 200 in the decision is invented.
- Evidence:
  - BE/service/SchemaServiceImpl.java:431-433 (AlreadyExistsException 'Schema is already in status REVOKED'), BE/exception/handler/GlobalExceptionHandler.java:354-370 (409 Conflict)
  - SPECS/stories/SIMPL-20529.md:68-70 (409 when the schema is already in the requested status)
  - OAS/schema_openapi.yaml:268-333 (PATCH responses; no 409 listed, omission not contradiction)
- Build becomes (new decision text): PATCH with REVOKED on a schema that is already REVOKED returns 409 Conflict with detail 'Schema is already in status REVOKED'. It raises no event and sends no e-mail.

## D11 Status of a version

- Class: B
- Verdict: SIMPL-32807 asks for a PUBLISHED new version and a REVOKED previous one; upstream keeps one status per schema and no per-version status. The derived status per version in the versions list is in neither the OpenAPI nor upstream.
- Evidence:
  - SPECS/stories/SIMPL-32807.md:24-25 (new version PUBLISHED, previous REVOKED)
  - CC/common-components.yaml:361-395 (SchemaVersionMetadata has name, graphName, version, changelog, created, schemaType; no status)
  - BE/response/SchemaVersionMetadataResponse.java (same six fields); BE/service/SchemaMetadataService.java:80-88
  - Status lives on the schema category only: BE/repository/SchemaAggregateRepository.java:335-400 (new version updates latestVersion and modified, never status)
  - POST versions response hard-codes PUBLISHED: BE/service/SchemaServiceImpl.java:220
- Build becomes (new decision text): Status belongs to the schema. A version has no stored status and the versions list shows none. The status field of the POST versions response is the status of the schema after the call (PUBLISHED for a published schema, as SIMPL-32807/AC1 to AC3 and BP02C.05 say 'the previous version is revoked'). There is no SUPERSEDED value and the word 'unavailable' is not used. The meaning 'previous version is revoked' is not a separate status and raises no event.

## D12 New version of a revoked schema

- Class: D
- Verdict: SIMPL-33537 (2026-10-27) says a new version is published when no schema of the scope is published. Upstream creates the version but leaves the schema REVOKED, and still answers status PUBLISHED. A person must say which is meant.
- Evidence:
  - Upstream: a version update changes only latestVersion and modified: BE/repository/SchemaAggregateRepository.java:335-400; response status fixed to PUBLISHED: BE/service/SchemaServiceImpl.java:220; event type taken from the stored category status: :197-199
  - Upstream SEARCH rule: 409 'There exists already another published search schema.' only when the schema is not PUBLISHED and another SEARCH is: BE/service/SchemaServiceImpl.java:313-323
  - Upstream RESOURCE: no check at all on version creation for a REVOKED schema: BE/service/SchemaServiceImpl.java:137-223
  - Spec: SPECS/stories/SIMPL-33537.md:30-37 (AC1: no published schema, create new schema or new version, then publish), :61-66 (AC5)
  - OpenAPI POST versions summary names only the previous version, not the schema status: OAS/schema_openapi.yaml:461
- Owner question: After a new version of a REVOKED schema with no other published schema in its scope, is the schema PUBLISHED again (SIMPL-33537/AC1) or does it stay REVOKED (upstream)? If upstream is wrong, report it; if the story is wrong, fix SIMPL-33537/AC1.
- Build becomes (new decision text): POST /schemas/{schemaName}/versions is allowed for a REVOKED schema and creates the next version (201). For SEARCH, when another SEARCH schema is PUBLISHED the response is 409 with detail 'There exists already another published search schema.' and nothing is created. The status of a REVOKED schema after a new version (stays REVOKED as upstream, or becomes PUBLISHED as SIMPL-33537/AC1 says) is open: tests assert only the 201, the new version number and the 409 case, not the schema status afterwards.

## D13 Lifecycle of a schema in one table

- Class: C
- Verdict: The glossary table is a factory file derived from D7 to D12 and must be regenerated after they change. The CDM still has no transition table.
- Evidence:
  - Rows to change: D7 (events and e-mails for REVOKED storage), D10 (409), D12 (open); BE/service/SchemaServiceImpl.java:101-112, :431-433, :137-223
  - Transitions upstream: BE/service/SchemaServiceImpl.java:92-114 (create), :174-223 (version), :423-467 (status change)
- Fix asked of owners: CDM: add the lifecycle transition table.
- Owner question: Add the transition table to the CDM next to the value set.
- Build becomes (new decision text): The writers use the state and transition table in glossary.md (section 'Schema lifecycle'). It is the only lifecycle definition for the build; D7 to D12 are its rows as amended. Transitions: create to PUBLISHED or REVOKED (D7, D8), new version keeps the status and creates the next version (D11, D12), revoke PUBLISHED to REVOKED (PATCH), revoke REVOKED answers 409 (D10), PUBLISHED through PATCH is not available (D9). Each row names the event and the e-mail it raises (D24, D25).

## D14 New-version request and target schema

- Class: A
- Verdict: Flat fields, 404 for a missing schema, and unchanged title/description/resourceType all match upstream. Two corrections: resourceType is ignored for RESOURCE (and 400 for SEARCH), and the new content must have the same resource type as the stored schema.
- Evidence:
  - BE/controller/SchemaController.java:106-123 (schemaFile and changelog required; resourceType and schemaType optional); OAS/schema_openapi.yaml:2012-2045 (CreateNewSchemaVersionPayload)
  - 404 when no schema of that name and type: BE/service/SchemaServiceImpl.java:142-147 (SEARCH is stored under another name, so a RESOURCE-only name is a 404 for SEARCH, BE/service/SchemaGraphNames.java:18-23); SPECS/stories/SIMPL-32807.md:51-70
  - resourceType with SEARCH is 400: BE/service/SchemaServiceImpl.java:138-140; ignored for RESOURCE: :166-171 (type comes from the file and the stored schema)
  - New content must be the same resource type as the stored schema, else 400 VERROR_MISMATCH: BE/service/SchemaServiceImpl.java:383-399
  - Title and description come from the stored category: BE/service/SchemaServiceImpl.java:191, :212-222
  - Missing changelog or file is 400: BE/exception/handler/GlobalExceptionHandler.java:155-166 (MissingServletRequestPart and Parameter)
  - Same changelog and isomorphic content as the latest version returns 201 with the existing version, no new version: BE/service/SchemaServiceImpl.java:155-159, :233-282 (not in any decision, see cross-cutting finding 3)
- Build becomes (new decision text): The body of POST /schemas/{schemaName}/versions is exactly CreateNewSchemaVersionPayload as flat multipart fields: schemaFile and changelog required, schemaType (default RESOURCE) and resourceType optional. There is no metadata part and no schemaName field in the body; the name is the path parameter. schemaType selects which schema of that name gets the version (D4); resourceType is ignored for RESOURCE and gives 400 with SEARCH. If no schema of that name and type exists the response is 404, never 409 (the 409 of D12 for SEARCH is a different case). The new file must declare the same resource type as the stored schema, else 400. title, description, resourceType and schemaType of the schema never change through a new version. Missing changelog or schemaFile gives 400. The UI form for a new version takes schemaType from the schema being viewed and has no selection box.

## D15 Create request and Location header

- Class: A
- Verdict: Request shape, 400 and 415 match upstream. The Location format and the PUBLIC_BASE_URL variable are not upstream: upstream builds the URI from the request and adds no query string.
- Evidence:
  - BE/controller/SchemaController.java:74-92 (flat multipart fields; name, title, description, schemaFile required); 415 BE/exception/handler/GlobalExceptionHandler.java:472-488; pattern violations 400 :249-292
  - BE/util/LocationUriBuilder.java:25-31 (absolute URI .../schemas/{name}/{version} from the current request context, no query); used BE/controller/SchemaController.java:97-103 and :128-134
  - OAS/schema_openapi.yaml:481-484 and :599-606 (Location examples; the POST example with a UUID matches no path)
  - Upstream runs at the root path on port 8085; /v1 comes from the gateway or ingress: BERES/application.properties:2, ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/app-values/tier2-gateway/values-routes-authority.yaml:16-22 (StripPrefix=1)
  - Gap: for a SEARCH schema the Location lacks ?schemaType=SEARCH, so a GET on it addresses the RESOURCE schema of that name (upstream gap, spec SPECS/stories/SIMPL-32807.md:15 wants a URI for the new version)
- Build becomes (new decision text): POST /schemas takes the flat multipart fields of CreateSchemaPayload (schemaFile, name, title, description required; resourceType, schemaType optional), not a JSON metadata part. A missing required field, or a name or resourceType that breaks its pattern, gives 400 with Problem details; a body that is not multipart/form-data gives 415. The base path of the OpenAPI is /v1. The 201 Location header on POST /schemas and POST /schemas/{schemaName}/versions is the absolute URI of the created version built from the request: {scheme and host of the request}{context path}/schemas/{name}/{version}, with no query string. There is no PUBLIC_BASE_URL setting.

## D16 Latest content endpoint GET /schemas/{schemaName}

- Class: A
- Verdict: Upstream has this endpoint. Differences: it answers a Location header (not Content-Location), takes no resourceType, and returns the latest version whatever its status.
- Evidence:
  - BE/controller/SchemaController.java:36-54 (text/turtle, schemaType default RESOURCE, Location header); BE/service/SchemaServiceImpl.java:284-294 (latest version, 404 when none)
  - SPECS/stories/SIMPL-33537.md:17 (scope lists the operation), SPECS/stories/SIMPL-32788.md:11; operation missing in OAS/schema_openapi.yaml (only PATCH at :227-333)
  - Roles are enforced by the gateway: GET /schema-manager/schemas/** needs GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN, ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/app-values/tier1-gateway/values.yaml:65-69; Tier 2 lets Providers and Consumers read it (tier2-gateway/values-routes-authority.yaml:31-45), so it is not public
  - UI download of the latest content: FE/composables/useSchemas.ts:58-108
- Build becomes (new decision text): This service offers GET /v1/schemas/{schemaName} with query parameter schemaType (default RESOURCE). It returns 200, Content-Type text/turtle, the stored content of the schema's latest version (PUBLISHED or REVOKED), and a Location header with the URI of that version (D15). 404 when no schema of that name and type exists. resourceType is not a parameter of this operation. Same authentication and roles as the other reads (D26, D27): it is not public. The UI download of the latest content (SIMPL-20067) uses this operation. The SEARCH example in SIMPL-32788/AC3 is read as /schemas/FederatedSearchAsset?schemaType=SEARCH.

## D17 Version content endpoint and revoked versions

- Class: A
- Verdict: Behaviour matches upstream and the OpenAPI. Only the Location format reference and the role enforcement point change.
- Evidence:
  - BE/controller/SchemaController.java:56-72 (text/turtle, schemaType only, Location header); BE/service/SchemaServiceImpl.java:296-311 (no status check, so revoked versions are served)
  - 404 texts: BE/service/SchemaServiceImpl.java:303 and :307 and :401-403 equal the OpenAPI examples OAS/schema_openapi.yaml:643-657
  - Roles: ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/app-values/tier1-gateway/values.yaml:65-69 (GA_SCHEMA_VIEWER, GA_SCHEMA_ADMIN)
  - SPECS/stories/SIMPL-14354.md (revoked schemas stay retrievable), SPECS/stories/SIMPL-32436.md
- Build becomes (new decision text): GET /schemas/{schemaName}/{version} returns 200 with the Turtle content of that version (text/turtle), for any status of the schema, and the Location header of D15. 'Schema meta datas' in SIMPL-32798/AC3 and AC4 is a wording slip. SIMPL-13364 and SIMPL-32798 are this operation. It needs GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN, enforced by the gateway (D26, D27). 404 only when the schema (by name and type, D4) or the version does not exist, with the detail texts of the OpenAPI examples. resourceType is ignored.

## D18 Retention of revoked schemas: what is tested here

- Class: A (confirmed)
- Verdict: Upstream keeps revoked schemas and never deletes them; the catalogue is not called on revoke. SIMPL-32497 is out of scope and must leave the sentence.
- Evidence:
  - No delete path for schemas exists in the controllers: BE/controller/SchemaController.java:36-149; revoke only changes status: BE/service/SchemaServiceImpl.java:469-491
  - The Federated Catalogue client is used only for quality score recalculation: BE/service/QualityScoreRecalculationService.java:24,52, BE/client/FederatedCatalogueClient.java:45
  - SPECS/stories/SIMPL-32497.md is not built upstream (out of scope)
- Build becomes (new decision text): For this component, retention means: after revocation the schema still appears in GET /schemas?status=REVOKED, its versions in GET /schemas/{schemaName}/versions, and its content in GET /schemas/{schemaName} and GET /schemas/{schemaName}/{version}, all with 200. SIMPL-14354/AC1 is tested with these four reads. The catalogue and federated search outcomes of SIMPL-14701 and SIMPL-32436 ('reference in the published resource description', 'federated search disabled') are not tested in this build; they belong to the catalogue and search components.

## D19 Default properties: check, not enrich

- Class: A
- Verdict: Reject over enrich is right (stories and upstream agree). The check itself is not upstream: upstream validates the Turtle with SHACL shape files (prefixes, one offering shape that must match the resource type, five links, sub-shapes). The property list and the local-name matching in the decision are invented.
- Evidence:
  - BE/service/shacl/ShaclValidationService.java:50-65 and :227-241 (required prefixes gax-validation, rdf, sh, simpl, skos, xsd, dcterms, schema with fixed namespaces)
  - BE/service/shacl/ShaclValidationService.java:111-126 and :292-311 (the file must contain exactly one <Data|Application|Infrastructure>OfferingShape, equal to the requested resourceType; codes VERROR_NO_OTHER_TOP_LEVEL and VERROR_MISMATCH); BE/service/ResourceType.java:36-81
  - BE/service/shacl/ShaclValidationService.java:183-201 and :243-263 (per-type shapes, then shared shapes; first failing step stops)
  - Shape files: BERES/shacl/validation/schema/data/2A-top-level-6links_validator.ttl:15-97 (links generalServiceProperties, providerInformation, servicePolicy, edcRegistration, edcConnector), BERES/shacl/validation/schema/shared/4A-sub-level-GenServProp_validator.ttl:28-90 (offeringType, sharingMethodId, schema:version, dcterms:identifier), same folder for ProvInfo, ServPolicy, EdcReg, EdcConn, ContractClauses, billing
  - No default-property list with assetProperties, offeringPrice, contractTemplate, format or dataProperties exists in the shape files (BERES/shacl/validation/schema)
  - Stories reject, not enrich: SPECS/stories/SIMPL-14703.md:22, SPECS/stories/SIMPL-26105.md:29,38
- Build becomes (new decision text): Simpl-Open does not add default properties. A RESOURCE schema (create or new version) is checked with the upstream SHACL shape files, which the build copies (BERES/shacl/validation/schema, folders data, application, infrastructure, shared). The check, in this order: (1) the Turtle declares the prefixes gax-validation, rdf, sh, simpl, skos, xsd, dcterms and schema with the namespaces upstream expects; (2) the Turtle contains exactly one offering shape named DataOfferingShape, ApplicationOfferingShape or InfrastructureOfferingShape (case-insensitive local name), and it is the resource type of the request (create) or of the stored schema (new version); (3) that shape is a sh:NodeShape targeting simpl:DataOffering, simpl:ApplicationOffering or simpl:InfrastructureOffering, with the five links generalServiceProperties, providerInformation, servicePolicy, edcRegistration and edcConnector, and the sub-shapes with their mandatory properties (for example offeringType, schema:version and dcterms:identifier). A failure gives 400 (detail as D22). The term 'mandatory property' is kept for the sub-shape properties; the prefix of the detail follows D22. SIMPL-14703/AC3 and AC4 read as 'the schema fails syntax validation or lacks a default property'.

## D20 Validation rules for SEARCH schemas

- Class: A
- Verdict: No default properties for SEARCH upstream either. Upstream adds a SHACL check: the Turtle must be a well-formed SHACL graph with at least one shape. Order is semantic first, then this check.
- Evidence:
  - BE/service/shacl/ShaclValidationService.java:203-219 (validateSearchShacl: parse as shapes, at least one shape, else 400)
  - BE/service/SchemaServiceImpl.java:85-87 and :162-164 (semantic validation, then the SEARCH check; no default property step)
  - SPECS/stories/SIMPL-33537.md:21-37 (AC1 names rules and default properties for SEARCH, none listed)
- Build becomes (new decision text): No default properties are defined for SEARCH. A SEARCH schema gets the syntax check, the semantic check (D23) and a SHACL check: the content must be a well-formed SHACL shapes graph with at least one shape, else 400. No default property check.

## D21 Stored and returned content

- Class: A
- Verdict: Upstream stores the parsed RDF graph in Fuseki and returns a re-serialised Turtle with the saved prefixes. The content is RDF-equivalent but not the uploaded bytes.
- Evidence:
  - BE/util/ParserUtils.java:21-32 (file parsed to a Jena model); stored as a graph: BE/repository/SchemaAggregateRepository.java:178-250
  - BE/client/FusekiClient.java:42-70 (read back from Fuseki, parsed, prefixes reset, written as TURTLE_PRETTY)
  - SPECS/stories/SIMPL-32788.md:26 ('complete, raw SHACL content') and SPECS/stories/SIMPL-32802.md:19 ('store the submitted SHACL file as its content')
- Build becomes (new decision text): The service stores the uploaded schema as an RDF graph and every retrieval returns Turtle that is isomorphic to the upload (same triples, prefixes kept, serialisation and blank node labels may differ). Tests compare the parsed graphs, not the bytes.

## D22 Validation errors: status, detail and issues

- Class: B
- Verdict: The stories and the OpenAPI are clear on type and detail prefixes, so the build follows them; upstream differs (type, prefixes, issues). The stage order and the issue codes in the decision are not upstream: upstream runs syntax, then semantic, then the SHACL step, and only semantic errors carry issues.
- Evidence:
  - Spec: type urn:problem-type:simpl:badRequest OAS/schema_openapi.yaml:1796-1812 and CC/common-components.yaml:15-31; prefixes SPECS/stories/SIMPL-14795.md:35 and SIMPL-24172.md:54 ('Syntax Error: '), SIMPL-14797.md:55 and SIMPL-24174.md:56 ('Semantic Validation Error: '), SIMPL-14796.md:37 ('Mandatory properties error: '), SIMPL-24173.md:37 ('Default Properties Error: ')
  - Upstream order: file extension and media type (BE/util/ValidatorUtil.java:20-43), conflicts (BE/service/SchemaServiceImpl.java:78-83), Turtle parse (BE/util/ParserUtils.java:21-32), semantic (BE/service/SchemaServiceImpl.java:85), SHACL (:86-90)
  - Upstream bug candidates: 400 type is urn:problem-type:belgif:badRequest (BE/exception/handler/GlobalExceptionHandler.java:61, :122, :191); syntax prefix is 'Syntax error: ' lowercase (:245-246); semantic detail is 'Schema semantic validation failed' with issues (BE/service/SchemaSemanticValidator.java:61-62); mandatory-property detail is the raw VERROR codes, no prefix, no issues (BE/service/shacl/ShaclValidationService.java:253-258); title 'Schema validation failed' (GlobalExceptionHandler.java:86,124)
  - Issue codes: only the semantic SDK codes exist (D23). syntaxError, noNodeShape and defaultPropertyMissing do not exist upstream or in the OpenAPI (SchemaValidationIssue code is free text, OAS/schema_openapi.yaml:2175-2190)
- Build becomes (new decision text): All schema validation failures on POST /schemas and POST /schemas/{schemaName}/versions return 400 application/problem+json with type urn:problem-type:simpl:badRequest, nothing is created. Checks run in this order and stop at the first failure: (1) the upload is a .ttl file of a text type, else 400 ('Invalid file extension.' or 'Media type check error: ...'); (2) Turtle syntax: detail starts 'Syntax Error: '; (3) semantic validation (D23): detail starts 'Semantic Validation Error: ' and issues[] holds SchemaValidationIssue objects (code, description, location), all semantic errors together; (4) the SHACL check of D19 for RESOURCE, detail starts 'Default Properties Error: '; for SEARCH the check of D20. Tests assert the status, the type and the detail prefix, not the rest of the text. The four items of SIMPL-22407/AC3 map to: affected property and vocabulary term in location, failed rule in code, human-readable text in description. The one term is 'validation issue': an issue in Problem.issues is an error, an issue in validationWarnings is a warning.

## D23 Semantic validation: errors and warnings

- Class: D
- Verdict: Upstream hands semantic validation to the simpl-semantic-validation-sdk (OWL reasoning, Vocabulary Manager lookups). Its source is not in the checkout, so the exact rules (which namespaces are skipped, which terms fail) cannot be read. The skip list, the internal base and the unknownVocabularyTerm code in the decision are invented.
- Evidence:
  - BE/service/SchemaSemanticValidator.java:49-64 (calls SemanticValidationService; errors become SchemaSemanticValidationException with issues, warnings are returned)
  - BE/config/SemanticValidationConfig.java:22-40 (Vocabulary Manager base URL, standard namespaces from the SDK); BERES/application.properties:11-12,20-23
  - SDK issue codes (older build 1.0.1-SNAPSHOT.45 in ~/.m2/repository/eu/europa/ec/simpl/simpl-semantic-validation-sdk, class SemanticValidationIssueCodes): semanticError, localReferenceUnavailable, externalReferenceSkipped, externalReferenceUnavailable, externalTermUnavailable, deprecatedVocabularyReference, semanticReasoningSkipped; the pom uses 1.0.2-SNAPSHOT.61 (~/src/gitlab/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/pom.xml:36)
  - OpenAPI codes: OAS/schema_openapi.yaml:1803-1812 (localReferenceUnavailable), :2181 (externalReferenceSkipped)
  - SPECS/stories/SIMPL-22407.md:10-50 (notes: only self managed vocabularies, warnings for external ones, collect all errors)
- Owner question: Provide the source or the rules of the simpl-semantic-validation-sdk version 1.0.2-SNAPSHOT.61 (namespaces skipped, term checks, behaviour when the Vocabulary Manager answers no or errors), or say that the SDK is used as a black box.
- Build becomes (new decision text): Semantic validation is done by the simpl-semantic-validation-sdk, as upstream does, against the Vocabulary Manager (D42). Errors give 400 (D22) with issues; warnings never block and are returned in validationWarnings of the 201 response; all semantic errors are collected before answering. The issue codes are those of the SDK (including localReferenceUnavailable and externalReferenceSkipped, which the OpenAPI names). Which namespaces are internal, which are skipped and which terms fail is the SDK's behaviour and is not specified here. Tests assert only the two codes named in the OpenAPI.

## D24 Webhook events: triggers, payload, delivery

- Class: A
- Verdict: Triggers differ at the edges and the payload and delivery are not what the decision says. Upstream sends SchemaRevoked also when a schema is created or versioned as REVOKED, uses a nested payload, retries three times, and deletes a subscription after repeated failures.
- Evidence:
  - Triggers: BE/service/SchemaServiceImpl.java:109-112 (create: PUBLISHED or REVOKED event from the stored status), :197-199 (new version: event from the schema status), :451-452 (PATCH)
  - Payload: BE/service/Event.java:12-17 and BE/service/EventData.java:14-17, EventDataSchema.java:12-20, EventDataVersion.java:13-19; built BE/service/HttpEventService.java:91-125
  - Synchronous delivery before the API answers, failures only logged: BE/service/HttpEventService.java:46-67, BE/service/SchemaServiceImpl.java:112-114 and :556-567
  - Retry: 3 attempts, exponential backoff from 1 s with factor 1.5: BE/config/RestTemplateConfig.java:25-27 and :90-107; timeouts 2 s connect, 30 s read: BERES/application.properties:54-55
  - Failure count and auto delete after 10 failures: BE/service/HttpEventService.java:187-189 and :211-213, BE/repository/WebhookRepository.java:303-367, BERES/application.properties:53
  - SPECS/stories/SIMPL-19992.md:6-9 (no payload or delivery rule)
- Build becomes (new decision text): SchemaPublished is sent when a schema or version is stored and the schema status is PUBLISHED: POST /schemas creating a PUBLISHED schema, and POST versions on a PUBLISHED schema. SchemaRevoked is sent when PATCH changes a schema to REVOKED, and also when POST /schemas stores a schema as REVOKED or POST versions is made on a REVOKED schema. No event for an idempotent revoke (it answers 409, D10). Events cover RESOURCE and SEARCH schemas. Delivery is synchronous: after the change is stored and before the API answers, the service sends one HTTP POST per subscription whose events contain the event type, Content-Type application/json, body {"eventId": UUID, "eventType": "SchemaPublished" or "SchemaRevoked", "timestamp": ISO 8601 UTC, "data": {"schema": {"name", "uri", "title", "description", "resourceType", "schemaType", "status"}, "version": {"uri", "version", "changelog", "created"}}}. A delivery is tried up to 3 times with exponential backoff (1 s start, factor 1.5), connect timeout 2 s and read timeout 30 s. A 5xx outcome counts as a failure of the subscription; a subscription is deleted after 10 failures, and a later success resets the count. Any failure is logged and never changes the API response. The CDM sentence 'version creation does not emit a lifecycle event' does not apply.

## D25 Provider notifications by e-mail

- Class: A
- Verdict: SIMPL-33694 (newest, 2026-10-22) says all Providers, and upstream finds them through the Identity Provider and the Authentication Provider and sends through Apprise. The single configured address, the subject lines and the body labels in the decision are invented. RESOURCE only, after the change, failures logged: those parts match.
- Evidence:
  - Recipients: BE/service/ProviderRecipientDiscovery.java:19 (provider codes DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER), :26-78 (participants with a valid e-mail and an enabled provider identity attribute)
  - Sending: BE/service/ProviderNotificationService.java:25-77 (async, Apprise, failure logged only); config BERES/application.properties:23-46
  - RESOURCE only and only when enabled: BE/service/SchemaServiceImpl.java:508-510; e-mails sent at :101-107, :193-195, :445-447
  - Subjects and bodies: BE/service/SchemaServiceImpl.java:512-554 (subject 'SIMPL ' + type; lines Name, Title, Version, Description, Resource Type, Changelog; for a new version also 'Event occurrence date' and 'Follow-up actions'; revoke has Name and 'Event occurrence date')
  - Spec: SPECS/stories/SIMPL-33694.md:19-56 (all Providers, RESOURCE only, nothing on failure or SEARCH); older SPECS/stories/SIMPL-14712.md:37 (configured address) is replaced (rule 3)
  - 403 without GA_SCHEMA_ADMIN and no e-mail: gateway, ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/app-values/tier1-gateway/values.yaml:70-77
- Build becomes (new decision text): Provider notification is one e-mail per event to every Provider. The service finds the recipients when it sends: it pages through the Identity Provider participants, keeps those with a usable contact e-mail and an enabled identity attribute DATA_PROVIDER, APP_PROVIDER or INFRA_PROVIDER at the Authentication Provider, and sends each e-mail through Apprise. It is sent for RESOURCE schemas only, only when notification is enabled, asynchronously after the change is stored; a failure is logged and does not change the API response; never on a failed request. Subjects are 'SIMPL New Schema Published' (new schema), 'SIMPL New Schema Version Published' (new version) and 'SIMPL Schema Revoked' (PATCH revoke). A schema stored as REVOKED gets 'SIMPL New Schema Published' followed by 'SIMPL Schema Revoked'; a new version of a REVOKED schema still gets the version e-mail. The plain-text body has the lines Name, Title, Version, Description, Resource Type and, for a new version, Changelog, Event occurrence date and Follow-up actions; the revoke e-mail has Name and Event occurrence date. The case in SIMPL-14712 is 'valid token without GA_SCHEMA_ADMIN': 403 from the gateway and no e-mail.

## D26 Authentication and authorisation responses

- Class: A
- Verdict: Upstream does not check tokens or roles in the backend. The Tier 1 gateway does, and its 401 and 403 are not the problem+json of the OpenAPI. The UI disables (does not hide) write actions. Same finding as the onboarding review (E2).
- Evidence:
  - No token validation in the backend: BE/util/role/RoleUtil.java:13-26 (decodes claims without verifying, unused); GA_SCHEMA_ADMIN only as a constant BE/controller/WebhookController.java:25; no 401 handler in BE/exception/handler/GlobalExceptionHandler.java (only a Jena AccessDeniedException to 403 at :454-470)
  - Gateway role table for schema-manager: GW/tier1-gateway/values.yaml:65-97
  - OpenAPI lists 403 (ForbiddenResponse) on every operation and no 401 on schema or webhook operations: OAS/schema_openapi.yaml:135,195,303,438,507,631
  - UI: write actions are disabled without GA_SCHEMA_ADMIN: FE/pages/index.vue:33, FE/pages/schemas/[name]/index.vue:39, FE/util/authorization.ts:70-79; login redirect FE/router/authentication.ts:57
- Build becomes (new decision text): The service itself does not validate tokens or roles; the Tier 1 gateway does (GA_SCHEMA_VIEWER and GA_SCHEMA_ADMIN per route, D27). The build either runs the real gateway in the test environment or copies its role table into the component; no second token validator is invented. Denials are made by the gateway: 401 without or with a bad token, 403 without the role. The UI disables the write actions (new schema, new version, revoke) for users without GA_SCHEMA_ADMIN; if the API still answers 403, the UI shows the error as a message and changes nothing. An expired session in the UI sends the user to login. SIMPL-13361/AC2 is a UI test with a stubbed 403.

## D27 Role names and role matrix

- Class: A
- Verdict: Role names and the matrix match the gateway table and the UI. Enforcement is at the gateway, not in the service.
- Evidence:
  - GW/tier1-gateway/values.yaml:65-77 (GET /schema-manager/schemas/** GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN; POST and PATCH GA_SCHEMA_ADMIN)
  - Role definitions: ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/charts/data/keycloak/authority.yaml:450-455
  - UI: FE/util/authorization.ts:3-5 and :70-79 (admin can mutate and view, viewer can view); roles read from client-roles and realm_access.roles and resource_access: :24-62
  - SPECS/stories/SIMPL-17066.md (role names and inclusion)
- Build becomes (new decision text): The only role names are GA_SCHEMA_ADMIN and GA_SCHEMA_VIEWER; governance-admin and governance-viewer are the same roles and are not used. The Tier 1 gateway lists both roles for reads and GA_SCHEMA_ADMIN only for writes. Reads (GET /schemas, GET /schemas/{schemaName}, GET /schemas/{schemaName}/versions, GET /schemas/{schemaName}/{version}) need GA_SCHEMA_VIEWER or GA_SCHEMA_ADMIN. Writes (POST /schemas, POST /schemas/{schemaName}/versions, PATCH /schemas/{schemaName}) need GA_SCHEMA_ADMIN. 'List schema details' of SIMPL-17066 covers the three content and list reads. The same rules apply to RESOURCE and SEARCH schemas. Enforcement is by the gateway (D26). Webhook operations follow D28.

## D28 Access to webhook operations

- Class: B
- Verdict: SIMPL-24175 says participants subscribe through Tier 2 without attribute checks. The deployed gateways differ: Tier 1 denies POST /webhooks and allows GET and DELETE only for GA_SCHEMA_ADMIN; Tier 2 allows POST only for participants with an identity attribute. Spec and deployment disagree; the build follows the story for subscribe and upstream for list and delete.
- Evidence:
  - SPECS/stories/SIMPL-24175.md:45 ('no attribute check required ... this enables all participants', via the Tier 2 gateway)
  - GW/tier1-gateway/values.yaml:90-97 (GET and DELETE /schema-manager/webhooks/** need GA_SCHEMA_ADMIN), :110-111 (POST denied on Tier 1)
  - GW/tier2-gateway/values-routes-authority.yaml:23-29 (POST /schema-manager/webhooks route) and :46-52 (ABAC: DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER, CONSUMER required): differs from the story
  - The backend checks nothing: BE/controller/WebhookController.java:29-48; GET returns all subscriptions BE/service/WebhookService.java:26-29
- Build becomes (new decision text): The service does not check who calls the webhook operations; the gateways do. Subscribe (POST /webhooks) is open to participants with valid Tier 2 credentials without an attribute check (SIMPL-24175); the deployed Tier 2 route also requires a provider or consumer identity attribute, which is an upstream difference to report. List and delete (GET /webhooks, DELETE /webhooks/{webhookId}) need GA_SCHEMA_ADMIN at the Tier 1 gateway. 'Handles the request' in SIMPL-24175 means the normal 2xx answer; 'does not handle' means 401.

## D29 Webhook subscription rules

- Class: A
- Verdict: All listed rules match upstream. Upstream adds three details: duplicate event values in one request give 400, the target URL is normalised before the duplicate check, and the id is derived from URL and events.
- Evidence:
  - BE/service/WebhookService.java:103-121 (absolute http or https URL with a host, else 400 'The targetUrl is invalid or malformed.'); BE/dto/CreateWebhookRequest.java:21-29 (events required, at least one)
  - BE/service/WebhookService.java:36-39 (duplicate event values 400), :44-50 (409 'Webhook with the same targetUrl and events already exists.'), :123-131 (normalised URL, deterministic UUID from URL and events)
  - Unknown event 406 with the OpenAPI text: BE/exception/handler/GlobalExceptionHandler.java:490-508; text constant :79-80; OAS/schema_openapi.yaml:1657-1678
  - DELETE: BE/controller/WebhookController.java:43-48 (204), BE/service/WebhookService.java:66-75 (404 'Webhook with id ... was not found')
  - SPECS/stories/SIMPL-19992.md:34-70; OAS/schema_openapi.yaml:2354-2376 (uniqueItems, minItems)
- Build becomes (new decision text): targetUrl is checked for syntax only: an absolute URL with scheme http or https and a host; 'url', 'not-a-url', 'http://' and 'ftp://invalid.com' get 400; the service does not call the URL at subscription time. events must hold at least one value and no duplicate value (400 otherwise). An unknown event type such as SchemaExploded gets 406 with the OpenAPI detail text. The target URL is normalised; a subscription with the same normalised targetUrl and the same set of events as an existing one gets 409; the same URL with another set of events is a new subscription. DELETE returns 204, and 404 for an unknown id. webhookId is a UUID derived from the URL and the events. A subscription has no states: 'active' in SIMPL-19992/AC2 means 'existing'; GET /webhooks returns all subscriptions.

## D30 Fields of the schema list and the versions list

- Class: B
- Verdict: The OpenAPI fixes the fields: schema list items carry version and changelog; version items carry name, graphName, version, changelog, created and schemaType. The additions in the decision (created on schema items, status and resourceType on version items) are in neither the OpenAPI nor upstream. Upstream's schema list item lacks version and changelog, which is an upstream bug.
- Evidence:
  - OAS/schema_openapi.yaml:2042-2108 (GetAllSchemasResponsePayload items: name, description, title, resourceType, schemaType, version, changelog, status) and :88-109 example; CC/common-components.yaml:361-395 (version items)
  - Upstream schema list item is SchemaCategory (name, title, description, resourceType, schemaType, status, latestVersion, created, modified), no version or changelog: BE/service/SchemaCategory.java, BE/response/GetSchemaListResponse.java; versions BE/response/SchemaVersionMetadataResponse.java
  - Without schemaType only RESOURCE: BE/controller/SchemaMetadataController.java:40; SPECS/stories/SIMPL-33537.md:19-20
  - Paging wrapper: BE/response/GetSchemaListResponse.java and GetMetadataListResponse.java (page, totalPages, total, pageSize, next, metadata)
- Build becomes (new decision text): GET /schemas returns one item per schema (not per version) with the OpenAPI fields: name, title, description, resourceType (absent for SEARCH), schemaType, version and changelog of the latest version, status of the schema. Extra fields upstream returns (latestVersion, created, modified) may be present and are not asserted. Without schemaType it returns only RESOURCE schemas; there is no call that lists both types. GET /schemas/{schemaName}/versions returns items with name, graphName (null when not stored), version, changelog, created and schemaType, as CC/common-components.yaml SchemaVersionMetadata. The paging wrapper is the one of GetAllSchemasResponsePayload (page, totalPages, total, pageSize, next, metadata). No source has a creator: the UI drops the Creator columns. Title and description belong to the schema, are set at creation and never change.

## D31 Ordering, paging and sorting

- Class: A
- Verdict: Upstream orders the schema list by name only and the versions by the text of the version URI (so 10 sorts before 2); the OpenAPI says the latter. Paging defaults, empty-page rules and client-side sorting match.
- Evidence:
  - BE/repository/SchemaCategoryRepository.java:520 (ORDER BY ?name); BE/repository/SchemaMetaDataRepository.java:45,53 (ORDER BY ?s, the version subject URI); OAS/schema_openapi.yaml:344 ('deterministic by version-subject URI')
  - Defaults 1 and 20, page below 1 is 400: BE/controller/SchemaMetadataController.java:41-44, :73-76
  - GET /schemas beyond the last page: 200 with an empty list (BE/service/SchemaMetadataService.java:46-62); versions empty page 404 (:75-77); next null on last page (:105-135)
  - UI sorts the current page in the browser: FE/components/views/SchemaList/SchemaListTable.vue:7,31-96 (sortable columns)
- Build becomes (new decision text): GET /schemas orders by name ascending. GET /schemas/{schemaName}/versions orders by the version subject URI as text, as the OpenAPI says, so version 10 sorts before 2. Defaults page 1 and pageSize 20; page or pageSize below 1 gives 400; next is null on the last page. GET /schemas beyond the last page returns 200 with an empty list; GET versions beyond the last page returns 404 as the OpenAPI says. The UI sorts the rows of the current page only, in the browser; no sort parameter is added to the API.

## D32 UI: errors, messages and navigation

- Class: A
- Verdict: The form behaviour matches upstream; the fixed texts and the navigation do not. Upstream uses its own message texts, shows the result of a create on the list page, and has no Retry button.
- Evidence:
  - Form error banner with title and description lines: FE/components/views/UploadSchema/UploadSchema.vue:6-28, FE/util/shaclError.ts, FE/components/views/UploadSchema/uploadSchemaStore.ts:240-248
  - Texts: FE/locales/en.json:262 (published search conflict 'There exists already a published federated search schema definition'), :264 ('A schema with that name already exists.'), :53 ('Could not load schemas. Please try again later.'), :54 (created success)
  - Create success: message on the list page, FE/pages/index.vue:201-218; new version: navigates to the schema page FE/components/views/UploadSchemaVersion/uploadSchemaVersionStore.ts:77-90,199,253
  - Revoke: errors as notification (FE/components/views/SchemaList/SchemaListTable.vue:220), no Retry button found in FE/pages or FE/components; login redirect FE/router/authentication.ts:57
  - SPECS/stories/SIMPL-32808, SIMPL-32800 (no fixed texts)
- Build becomes (new decision text): Forms (create schema, create version): on an API error the UI stays on the form and shows a message at the top with the title and one line per description. Fixed texts follow the upstream locale file: 409 on create 'A schema with that name already exists.', or 'There exists already a published federated search schema definition' for the SEARCH conflict. SIMPL-13355/AC2 is triggered by an existing name (409) or an invalid file (400). Missing required fields are caught in the form with inline messages. List actions (revoke): errors appear as an error notification. After a successful create the form closes and the list page shows a success message; after a new version the user goes back to the schema page. On a failed list load the page shows 'Could not load schemas. Please try again later.' An expired session goes to login.

## D33 UI: revoking a schema

- Class: A
- Verdict: Revoke only for PUBLISHED schemas and a Cancel/Revoke confirmation match upstream. The success text differs. Upstream also has a Publish action, which the build leaves out (D9).
- Evidence:
  - FE/components/views/SchemaList/SchemaListTable.vue:238-262 (Revoke hidden on REVOKED, Publish hidden on PUBLISHED), :113-142 (confirmation with Cancel and Confirm)
  - Success: title 'Success', text 'Schema status changed', list refreshed: FE/pages/index.vue:240-245, FE/locales/en.json:49,56,77-81
  - Publish button and modal (upstream difference to the spec, D9): FE/components/views/SchemaList/SchemaListTable.vue:147-180, FE/pages/index.vue:247-253
- Build becomes (new decision text): The Revoke button shows only for PUBLISHED schemas. Clicking it opens a confirmation popup 'Do you want to revoke "{name}"?' with Cancel and a confirm button; Cancel closes it and does nothing. On success the list refreshes and shows the success message 'Success' with the text 'Schema status changed'. There is no Publish button (D9); upstream has one, which is an upstream difference to report.

## D34 UI: schema type and resource type filters

- Class: A (confirmed)
- Verdict: Upstream does exactly this in the list filter and in the create form.
- Evidence:
  - FE/components/ListFilters.vue:24-27 (resourceType disabled for SEARCH), :58-61 (cleared when SEARCH is chosen)
  - FE/components/views/UploadSchema/UploadSchema.vue:92-98 (disabled for SEARCH), FE/components/views/UploadSchema/uploadSchemaStore.ts:66-75 (cleared, not required)
- Build becomes: unchanged.

## D35 UI: downloads and story scope

- Class: A
- Verdict: Operations used match upstream. File names and message texts differ. Compare versions and editing are not in upstream.
- Evidence:
  - Latest download: FE/composables/useSchemas.ts:58-108 (file {name}.ttl at :94, text/turtle); version download :110-165 (file {name}-{version}.ttl at :150)
  - Texts: FE/locales/en.json:55 ('Schema "{name}" has been downloaded successfully'), :199 (version), :87 and :201 ('Download Error')
  - SIMPL-32797 (UI version details) is out of scope and not built upstream: SPECS/stories/SIMPL-32797.md:4
- Build becomes (new decision text): Downloading a version uses GET /schemas/{schemaName}/{version} with the schema's schemaType; downloading the latest content uses GET /schemas/{schemaName} (D16). The file names are {name}.ttl for the latest content and {name}-{version}.ttl for a version. Success shows 'Schema "{name}" has been downloaded successfully' (version: 'Schema "{name}" version "{version}" downloaded successfully'); any error shows a 'Download Error' message with the Problem detail. Comparing versions (SIMPL-13346) and editing the SHACL content (SIMPL-20067) are out of scope: download only. SIMPL-32797 is out of scope.

## D36 Terms for schema, schema types, actors and update

- Class: C
- Verdict: A naming rule for the factory, not a behaviour. The upstream UI texts use 'schema' and the schema type labels already; no upstream conflict found. The source of the names is the CDM glossary.
- Evidence:
  - FE/locales/en.json (no 'schema concept' or 'schema category' text in the UI)
  - BE/service/SchemaCategory.java keeps 'category' in code and in the wire type SchemaCategory (OAS/schema_openapi.yaml:2276), as the decision says
- Fix asked of owners: CDM and glossary naming (DDD-01, DDD-02).
- Owner question: Align the CDM names (Schema, SchemaMetadata, SchemaCategory) with the glossary in DDD-01 and DDD-02.
- Build becomes: unchanged.

## D37 Criteria that need an internal failure

- Class: B
- Verdict: The OpenAPI asks for a 500 problem+json on every operation, so the criteria are right. Upstream only maps Fuseki transport failures to that body; other runtime errors have no handler, so the body differs.
- Evidence:
  - OAS/schema_openapi.yaml:150,225,333,455,550,671 (InternalServerErrorResponse on every operation)
  - BE/exception/handler/GlobalExceptionHandler.java:172-175 and :228-241 (Jena transport failure to 500 problem+json); no handler for a generic RuntimeException (for example BE/service/SchemaServiceImpl.java:329)
  - SPECS/stories/SIMPL-32807.md (500 criterion), SIMPL-20528, SIMPL-20534
- Build becomes: unchanged.

## D38 Environment: base URL and ports

- Class: A
- Verdict: Upstream listens on port 8085 and serves paths without /v1; the gateway adds the prefix. It builds Location from the request, so PUBLIC_BASE_URL does not exist. Choosing port 8080 and /v1 is a harness choice that matches the OpenAPI server URL.
- Evidence:
  - BERES/application.properties:2 (server.port=8085), ~/src/gitlab/data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be/charts/values.yaml:27-28
  - BE/util/LocationUriBuilder.java:25-31 (Location from the request context)
  - OAS/schema_openapi.yaml:17 (server .../v1)
- Build becomes (new decision text): Backend at http://localhost:8080 with base path /v1 (the OpenAPI server path; upstream listens on port 8085 at the root and is fronted by a gateway that adds /v1). Location headers are built from the request URL (D15); there is no PUBLIC_BASE_URL. The UI runs at http://localhost:4200 and calls the backend base URL.

## D39 Environment: identity provider and test users

- Class: A
- Verdict: The service does not validate tokens upstream, so the signature setup is a harness choice. Role claims are read from realm_access.roles, as in the UI.
- Evidence:
  - BE/util/role/RoleUtil.java:20-26 (realm_access roles, no verification); FE/util/authorization.ts:24-62
  - Keycloak roles: ~/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart/charts/data/keycloak/authority.yaml:450-455
- Build becomes (new decision text): Tokens are OIDC JWTs with the roles in realm_access.roles (Keycloak layout). Upstream validates them at the Tier 1 gateway, not in the service (D26); the test environment uses the gateway or a stand-in that checks the role table of D27. Test users: ga-admin (GA_SCHEMA_ADMIN), ga-viewer (GA_SCHEMA_VIEWER), ga-norole (no schema role), participant (no role, used for webhooks). Tests may mint tokens with a local test key pair instead of running Keycloak.

## D40 Environment: store and test isolation

- Class: A (confirmed)
- Verdict: Behaviour is unchanged: each scenario needs an empty store. Upstream's store is an Apache Jena Fuseki dataset; the builder may choose another store because it is not visible in the API.
- Evidence:
  - BE/client/FusekiClient.java:31 (dataset ds_schemas), BERES/application.properties:5-6; BE/config/FusekiConfig.java
- Build becomes: unchanged.

## D41 Environment: mail stub

- Class: A
- Verdict: Upstream sends through Apprise, not SMTP, and finds the recipients through two other services. The stub must replace those three HTTP services.
- Evidence:
  - BERES/application.properties:23-46 (identity provider, authentication provider and Apprise base URLs and paths)
  - BE/client/AppriseClient.java:1-97, BE/client/IdentityProviderClient.java:1-55, BE/client/AuthenticationProviderClient.java:1-47
- Build becomes (new decision text): The harness stubs three HTTP services: the Identity Provider (participants list), the Authentication Provider (identity attributes per participant) and Apprise (notify). The stub for Apprise records each call (recipient, title, body) and tests read it. Settings: IDENTITY_PROVIDER_BASE_URL, AUTHENTICATION_PROVIDER_BASE_URL, APPRISE_BASE_URL, APPRISE_ENABLED, NOTIFICATION_ENABLED. The stubbed participants include at least one Provider with an e-mail and one without the Provider attribute.

## D42 Environment: vocabulary registry stub

- Class: D
- Verdict: Upstream asks the real Vocabulary Manager over HTTP through the SDK; there is no JSON fixture. A harness stub must speak the SDK's HTTP contract, which is not readable in the checkout.
- Evidence:
  - BE/config/SemanticValidationConfig.java:22-40; BERES/application.properties:11-12 (VOCABULARY_MANAGER_BASE_URL default http://localhost:8086/v1)
  - SDK classes VocabularyManagerLocalReferenceClient, VocabularyManagerExternalReferenceClient in ~/.m2/repository/eu/europa/ec/simpl/simpl-semantic-validation-sdk (binary only)
- Owner question: Give the Vocabulary Manager endpoints and answers the SDK calls, or an agreed test stub.
- Build becomes (new decision text): The harness stubs the Vocabulary Manager HTTP API at VOCABULARY_MANAGER_BASE_URL in the form the semantic validation SDK calls (D23). The exact requests and answers are taken from the SDK once its contract is available.

## D43 Environment: webhook receiver

- Class: A
- Verdict: The receiver idea is right. Timings change: delivery is synchronous with 3 attempts, 2 s connect and 30 s read timeout.
- Evidence:
  - BE/config/RestTemplateConfig.java:25-27,90-107; BERES/application.properties:54-55; BE/service/HttpEventService.java:163-217
- Build becomes (new decision text): Tests run a local HTTP receiver that records each POST (headers and JSON body) and can answer 200 or 500, or delay beyond the 30 second read timeout, to check D24 delivery: up to 3 attempts, and that failures do not change the API response. An answer of 500 counts as a failure of the subscription (deleted after 10).

## D44 Build contract: decisions over the frozen OpenAPI

- Class: B
- Verdict: A rule that decisions beat the OpenAPI breaks rules 1 and 2. The OpenAPI wins where it is clear; decisions only fill gaps, following upstream. Most items of the difference list fall away.
- Evidence:
  - OAS/schema_openapi.yaml:15-17 (version 1.36.3, upstream commit cdfb297, 2026-11-16)
  - Items that are upstream behaviour (kept): GET /schemas/{schemaName} BE/controller/SchemaController.java:36-54, Location format BE/util/LocationUriBuilder.java:25-31
  - Items that are invented (dropped): created on list items, status and resourceType on version items (D30), 401 on every operation (D26), one 404 type (D47), webhook allow list (D46), resourceType and version value rules beyond the pattern (D48)
- Build becomes (new decision text): The builder implements from the frozen OpenAPI plus these decisions. Where an OpenAPI statement is clear it wins over a decision; where the OpenAPI is silent the decisions follow the upstream code. Known gaps of the OpenAPI that upstream fills: GET /schemas/{schemaName} exists (D16); 401 and 403 come from the gateway (D26); the nine out-of-scope operations are not built (D2); the Location format is the one of D15, not the /schemas/<uuid>/version/N examples; webhook events are sent as D24 says, without a callbacks object. Where upstream differs from a clear OpenAPI statement (see the list of upstream bugs in the review), the build follows the OpenAPI and the contract tests assert it. The external reference GetSchemaVersionsResponsePayload (common-components.yaml) is built as given there.

## D45 Security scheme of the OpenAPI versus D26 to D28

- Class: A
- Verdict: The scheme text 'provided by gateway' says the same: the service does not check. The webhook claim 'never answers 403' is wrong: the Tier 1 gateway answers 403 for list and delete without GA_SCHEMA_ADMIN.
- Evidence:
  - OAS/schema_openapi.yaml:1757-1767 (OAuth2Auth 'OAuth2 authentication provided by gateway', placeholder URLs and scopes)
  - GW/tier1-gateway/values.yaml:90-97 (GA_SCHEMA_ADMIN for GET and DELETE webhooks) and OAS/schema_openapi.yaml:1595,1655,1725 (403 listed)
  - BE: no scope or role check in any controller (BE/controller/*.java)
- Build becomes (new decision text): The service does not validate tokens (D26). It never checks OAuth2 scopes: the read and write scopes of OAuth2Auth and the authorizationUrl and tokenUrl placeholders are ignored. The 403 listed on the webhook operations comes from the gateway (D28). Tests use the D39 test users; no test sends or expects scopes.

## D46 Webhook target allow list

- Class: DROP
- Verdict: Not in upstream and not asked by any story. Upstream checks the syntax only, so any http or https host is accepted and the service then POSTs to it. That is a server-side request forgery risk and should be raised with the owners as an upstream finding, not built into this component.
- Evidence:
  - BE/service/WebhookService.java:103-121 (syntax check only: absolute, http or https, host present)
  - BE/service/HttpEventService.java:152-172 (POST to the stored URL, no host check, redirects not controlled)
  - SPECS/stories/SIMPL-19992.md:42-52 (only syntax and scheme rules)
- Owner question: Upstream finding for the owners: webhook target URLs are not restricted (no allow list, no private address block), and the service POSTs to them (SSRF). Should the owners add an allow list upstream? Not built in this component.
- Build becomes (new decision text): Dropped. POST /webhooks checks the target URL for syntax only (D29), as upstream does.

## D47 One not-found problem type

- Class: B
- Verdict: The OpenAPI uses different 404 types per operation: urn:problem-type:iana:notFound for GET version, simpl:notFound for the others. One type for all contradicts the OpenAPI. Upstream gets two of them right and four wrong.
- Evidence:
  - OAS/schema_openapi.yaml:643,652 (GET version: iana:notFound, title 'Not Found'); SchemaNotFoundResponse OAS/schema_openapi.yaml:1815-1825 (simpl:notFound, 'Resource Not Found') used at :305 (PATCH), :440 (GET versions), :509 (POST versions); webhook DELETE :1727-1738 (simpl:notFound)
  - Upstream: Jena NotFoundException gives iana:notFound 'Not Found' (BE/exception/handler/GlobalExceptionHandler.java:372-388); used for GET version (BE/service/SchemaServiceImpl.java:303,307), PATCH (:497), POST versions (:146) and webhook DELETE (BE/service/WebhookService.java:71); GET versions uses simpl:notFound 'Resource Not Found' (GlobalExceptionHandler.java:410-413, BE/service/SchemaMetadataService.java:99-104)
  - Upstream bug candidates: PATCH, POST versions and webhook DELETE answer iana:notFound where the OpenAPI shows simpl:notFound
- Build becomes (new decision text): Every 404 of an in-scope operation answers application/problem+json with the type of its OpenAPI response: GET /schemas/{schemaName}/{version} and GET /schemas/{schemaName} use urn:problem-type:iana:notFound with title 'Not Found'; PATCH, POST versions, GET versions and webhook DELETE use urn:problem-type:simpl:notFound with title 'Resource Not Found'. The detail texts stay as D17 fixes them. Tests assert status, type and title per operation.

## D48 Value rules for resourceType and version

- Class: A
- Verdict: Version lookup rule matches upstream. The resourceType rule is stricter than upstream: reads never reject an unknown value, and SEARCH with resourceType is 400 only on three operations.
- Evidence:
  - Any version not stored is 404 with the OpenAPI text: BE/service/SchemaServiceImpl.java:306-308
  - Path pattern checked first (400): BE/controller/SchemaController.java:56-65 with @Validated, BE/exception/handler/GlobalExceptionHandler.java:249-292
  - SEARCH with resourceType 400 on GET /schemas BE/service/SchemaMetadataService.java:41-43, POST /schemas BE/service/SchemaServiceImpl.java:333-335, POST versions :138-140; GET versions answers 404 BE/service/SchemaMetadataService.java:68-72; GET version and PATCH ignore resourceType (BE/controller/SchemaController.java:56-72,136-148)
  - Unknown resourceType on reads is a filter: BE/service/SchemaMetadataService.java:46-48
- Build becomes (new decision text): resourceType: D6 applies. On POST /schemas an unknown value is 400. As a read filter an unknown value that passes the pattern gives an empty list (GET /schemas) or 404 (GET versions). schemaType SEARCH with a resourceType gives 400 on GET /schemas, POST /schemas and POST versions; on GET versions it gives 404; GET version, GET latest and PATCH ignore resourceType. version path parameter of GET /schemas/{schemaName}/{version}: it is looked up as given; any value that is not an existing version of the selected schema, whether well-formed ('7') or not ('abc', '1.0.0', '9.9.9'), gives 404 with the version-not-found detail of D17. Order of checks: path and query parameter patterns (400), then lookup (404).

## D49 Decisions over the BP02C process text

- Class: C
- Verdict: The reading of BP02C is mostly right, but 'decisions win over BP02C' breaks rule 2 and BP02C.04 (enrich) and BP02C.05 (previous version revoked) need owner fixes.
- Evidence:
  - SPECS/functional/bp02c-manage-resource-description-schemas.md (BP02C.04, BP02C.05, Overview)
  - Stories reject missing default properties: SPECS/stories/SIMPL-14703.md:22; OpenAPI POST description OAS/schema_openapi.yaml:158-163 matches the D7, D8 reading
  - No schema event step in BP02C; upstream sends events: BE/service/SchemaServiceImpl.java:109-114
- Fix asked of owners: BP02C.04, BP02C.05 and a step for schema events.
- Owner question: Fix BP02C.04 (reject, not enrich), add the event and notification steps, and state how a REVOKED schema is published again.
- Build becomes (new decision text): BP02C gives intent and vocabulary. Where BP02C is clear it is followed; where it conflicts with the OpenAPI or a newer story, the newer source wins (D1). Read BP02C.05 'upon successful validation ... is published' as: a valid request ends as the D13 table says, which may be PUBLISHED, stored as REVOKED (D7) or 409 for SEARCH (D8). Overview 'each resource type has one schema' means at most one PUBLISHED RESOURCE schema per resource type and at most one PUBLISHED SEARCH schema; more schemas may exist as REVOKED. BP02C.05 'the previous version is revoked' is the meaning of D11, with no event. BP02C.04 'enriches' is D19 (check, not enrich). BP02C has no step for schema events; the build sends them as D24 says to any subscribed participant. A subscriber is expected to stop offering a schema for new resource descriptions on SchemaRevoked and to start on SchemaPublished; that belongs to the subscriber and is not tested here.

## D50 Event and e-mail delivery: after the answer, with retries

- Class: DROP
- Verdict: An outbox, background worker, per-subscription ordering, failed-delivery log key and per-caller subscription cap do not exist upstream and no story asks for them. Upstream delivers synchronously with a retry template and deletes failing subscriptions (see D24).
- Evidence:
  - BE/service/HttpEventService.java:46-67 (sync delivery in the request), :163-217 (retry template, failure handling); BE/config/RestTemplateConfig.java:25-27,90-107
  - BE/service/ProviderNotificationService.java:25-37 (executor, async, no retry); BE/config/ProviderNotificationExecutorConfig.java
  - No subscription limit or caller subject stored: BE/service/WebhookService.java:31-64, BE/service/Webhook.java:9-14
- Owner question: Subscribers should ignore an eventId they have seen: upstream gives at-least-once only through its retry and no ordering guarantee. Raise as an upstream finding if the owners want a stronger guarantee.
- Build becomes (new decision text): Dropped. Event and e-mail delivery is as D24 and D25 say (synchronous webhook delivery with 3 attempts; asynchronous e-mail without retry). There is no outbox, no ordering guarantee, no per-caller limit and no retry setting.

## D51 Vocabulary Manager slow or down, and deprecated vocabularies

- Class: D
- Verdict: The 503 with Retry-After, the timeout of 3 s and the retry after 500 ms are not upstream. Upstream has no handler for an SDK failure, so the real behaviour when the Vocabulary Manager is down is not readable in the checkout. Deprecated vocabularies have an SDK code.
- Evidence:
  - No handler for semantic resolver failures: BE/exception/handler/GlobalExceptionHandler.java (no SemanticReferenceResolutionException, no 503); only transport failures of Jena become 500 (:172-175, :228-241)
  - Resolver timeout is the SDK default: BE/config/SemanticValidationConfig.java:33-39
  - SDK codes externalReferenceUnavailable and deprecatedVocabularyReference in ~/.m2/repository/eu/europa/ec/simpl/simpl-semantic-validation-sdk (class SemanticValidationIssueCodes)
- Owner question: What does Schema Manager answer when the Vocabulary Manager is down or slow (SDK issue, 5xx, or accept with a warning)? Should the OpenAPI list a 503?
- Build becomes (new decision text): The 503 answer, Retry-After header, timeouts and retry of the earlier text are dropped. What the semantic stage does when the Vocabulary Manager does not answer is the behaviour of the SDK (D23) and is not specified or tested. A term of a deprecated vocabulary gives a warning with the SDK code deprecatedVocabularyReference in validationWarnings of the 201.

## D52 Read path for the Provider hand-over (BP05B)

- Class: A
- Verdict: Upstream does expose the reads to Providers and Consumers, through the Tier 2 gateway with identity attributes, not with a GA role. 'No public read' stays true.
- Evidence:
  - GW/tier2-gateway/values-routes-authority.yaml:16-22 (GET /schema-manager/schemas and /schemas/** routed) and :31-45 (ABAC: DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER, CONSUMER)
  - Tier 1 reads need a GA role: GW/tier1-gateway/values.yaml:65-69
  - The service has no ingress of its own (SPECS/stories/SIMPL-24175.md:45)
- Build becomes (new decision text): Providers and Consumers do not call the Schema Manager directly. They read schemas through the Tier 2 gateway with an identity attribute (DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER or CONSUMER); the hand-over to BP05B goes through the catalogue component inside the agent (out of scope, D2, D18), which learns of changes from schema events (D24). A subscriber that reconciles after missed events reads GET /schemas the same way. No new role and no public read are added; D27 stands for Tier 1. Tests in this build cover the read with the ga-viewer user of D39 only; the Tier 2 route is outside this build.

## D53 Replacing a published schema, and revoking the last one

- Class: A
- Verdict: No atomic replace and no guard on revoking the last published schema match upstream. The rename flow in the decision relies on publishing through a new version (D12, open) and through PATCH (D9, not available), so it must be reordered.
- Evidence:
  - Revoking has no guard: BE/service/SchemaServiceImpl.java:423-467; a new schema is PUBLISHED when no schema of its scope is PUBLISHED: BE/repository/SchemaAggregateRepository.java:178-250
  - SPECS/stories/SIMPL-32436.md (revoke accepted), SPECS/stories/SIMPL-33537.md:61-66 (AC5)
- Build becomes (new decision text): There is no atomic replace operation. A change of content is a new version of the same schema (BP02C.02), which has no gap. A change of name for RESOURCE goes: revoke the old schema (PATCH), then create the new schema, which becomes PUBLISHED because no schema of its resource type is PUBLISHED; the gap lasts between the two requests. Creating the new schema first stores it as REVOKED (D7) and it cannot be published afterwards (D9). For SEARCH: revoke the old one, then create the new one (D8). Revoking the last PUBLISHED schema of a scope is allowed: 200 as D9 and D10, no warning in the API. The UI confirmation popup of D33 is the only safeguard. Tests check that after such a revoke the scope has no PUBLISHED schema and that a later create publishes again.

## D54 Concurrent writes in one scope

- Class: A
- Verdict: Upstream already serialises these writes: each create is one atomic conditional SPARQL update in Fuseki, and a version insert is guarded by the expected latest version. The loser outcomes match D7 and D8. Concurrent versions of one schema give 409 upstream.
- Evidence:
  - BE/repository/SchemaAggregateRepository.java:178-250 (INSERT PUBLISHED where no published schema of the resourceType exists, else INSERT REVOKED, both guarded against duplicates), :252-310 (SEARCH, one published globally)
  - Same key lost race: AlreadyExistsException BE/repository/SchemaAggregateRepository.java:99-101 and :115-117 (409)
  - Version race: BE/repository/SchemaAggregateRepository.java:140-170 and :335-400 (expected latest version, 409 'already exists or latest version changed')
  - Atomic publish: BE/repository/SchemaCategoryRepository.java:386-445
- Build becomes (new decision text): The rules 'one key' (D4) and 'at most one PUBLISHED schema per scope' (D7, D8) hold under concurrent requests. A scope is RESOURCE plus one resourceType, or SEARCH. Upstream does each write as one atomic conditional update in the store. The losing request is answered as if it had arrived after the winner: 409 for the same key (D4), REVOKED for a RESOURCE create (D7), 409 for SEARCH (D8). Two concurrent new versions of one schema: one wins, the other gets 409. Component test: 20 parallel creates of different names in one empty RESOURCE scope give exactly one PUBLISHED and nineteen REVOKED; 20 parallel SEARCH creates give one 201 and nineteen 409; 20 parallel creates of the same key give one 201 and nineteen 409.

## D55 Order of checks on schema writes

- Class: A
- Verdict: Upstream order differs: media type and parameter binding first, then the file type, then the conflict checks, then parsing, then semantic and SHACL validation. Authentication and role come from the gateway. Missing fields are caught before the conflict check, as in the decision; the 404 and 409 checks come before validation, as in the decision.
- Evidence:
  - POST /schemas: BE/service/SchemaServiceImpl.java:63-64 (resourceType rules 400), :78 (file extension and media type 400), :80 (same name 409), :81-83 (published SEARCH 409), :84 (Turtle parse 400), :85 (semantic), :86-90 (SHACL)
  - POST versions: BE/service/SchemaServiceImpl.java:138-140 (resourceType with SEARCH 400), :141 (file 400), :145-147 (schema not found 404), :148 (published SEARCH 409), :149 (parse), :155-159 (duplicate resubmission returns 201), :161-172 (semantic, SHACL)
  - Parameter binding and 415 and 406 before the service: BE/exception/handler/GlobalExceptionHandler.java:135-155, :155-166, :472-488
  - PATCH: BE/service/SchemaServiceImpl.java:425-433 (status value 400, schema 404, same status 409)
- Build becomes (new decision text): POST /schemas and POST /schemas/{schemaName}/versions check in this order and stop at the first failure: (1) token and role: gateway (D26); (2) request media type 415 and Accept 406; (3) request parameters 400: required fields, name and resourceType patterns; (4) POST /schemas: resourceType rules (D4, D6) 400, the upload is a .ttl file 400, same name 409, published SEARCH 409; POST versions: SEARCH with resourceType 400, the upload is a .ttl file 400, schema not found 404, another SEARCH published 409; (5) Turtle syntax, semantic validation and the SHACL check, all 400 (D22); (6) the atomic store step of D54. So a request that is both invalid and in conflict gets 409 and no validation issues. PATCH /schemas/{schemaName} checks: path pattern and status value 400, schema 404, same status 409.

## Summary table by decision

| Id | Class | Change needed |
|---|---|---|
| D1 | C | yes |
| D2 | A | yes |
| D3 | A | no |
| D4 | B | yes |
| D5 | A | no |
| D6 | A | yes |
| D7 | B | yes |
| D8 | B | yes |
| D9 | B | yes |
| D10 | A | yes |
| D11 | B | yes |
| D12 | D | yes |
| D13 | C | yes |
| D14 | A | yes |
| D15 | A | yes |
| D16 | A | yes |
| D17 | A | yes |
| D18 | A | yes |
| D19 | A | yes |
| D20 | A | yes |
| D21 | A | yes |
| D22 | B | yes |
| D23 | D | yes |
| D24 | A | yes |
| D25 | A | yes |
| D26 | A | yes |
| D27 | A | yes |
| D28 | B | yes |
| D29 | A | yes |
| D30 | B | yes |
| D31 | A | yes |
| D32 | A | yes |
| D33 | A | yes |
| D34 | A | no |
| D35 | A | yes |
| D36 | C | no |
| D37 | B | no |
| D38 | A | yes |
| D39 | A | yes |
| D40 | A | no |
| D41 | A | yes |
| D42 | D | yes |
| D43 | A | yes |
| D44 | B | yes |
| D45 | A | yes |
| D46 | DROP | yes |
| D47 | B | yes |
| D48 | A | yes |
| D49 | C | yes |
| D50 | DROP | yes |
| D51 | D | yes |
| D52 | A | yes |
| D53 | A | yes |
| D54 | A | yes |
| D55 | A | yes |
