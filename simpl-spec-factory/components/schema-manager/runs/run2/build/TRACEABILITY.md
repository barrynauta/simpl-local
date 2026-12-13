# Traceability: decisions to code and tests

Backend code is under `schema-manager-be/src/main/java/eu/europa/ec/simpl/schemamanager/`, backend
tests under `schema-manager-be/src/test/java/...` (class names below), UI tests under
`schema-manager-fe/tests/`. "API test" classes run the whole backend over HTTP against a real Fuseki.

| Decision | Implementation | Tests |
|---|---|---|
| D1 Newer stories win | Followed throughout; D-numbers below are the applied result. | n/a |
| D2 Scope | Only the 10 in-scope operations exist (`api/SchemaController`, `api/WebhookController`); decided OpenAPI drops the rest (`tools/build_openapi.py`). | `SecurityApiTest.publicEndpoints` (no /vocabularies in the served OpenAPI), `ReadApiTest.undeclaredMethodsAre405AndUnknownPaths404` |
| D3 Version ids "1","2" | `simpl-schema-versioning` in `service/SchemaService`; field names in `api/ApiPayloads`. | `SchemaLifecycleApiTest`, `ReadApiTest.versionsOrderedByVersionSubjectAndPaged` |
| D4 Key (name, schemaType), resourceType rules | `domain/SchemaKey`, `api/RequestRules.resourceTypeForCreate`, `SchemaController.list`, `SchemaService.versions`. | `CreateRulesApiTest.resourceTypeRules`, `sameNameIsAllowedForTheOtherSchemaType`, `ReadApiTest.listParameterErrors`, `searchVersionsWithResourceTypeIs404` |
| D5 Wire names | `api/ApiPayloads`, form fields in `SchemaController`. | API tests read `name`, `schemaName`, `schemaVersion` |
| D6 Resource type values | `domain/ResourceType` (case-insensitive, stored as sent), `RequestRules.PASCAL_CASE`. | `CreateRulesApiTest.offeringShapeMustMatchTheResourceType`, `resourceTypeRules`, `ReadApiTest.listFiltersAndPaging` (unknown filter: empty) |
| D7 New RESOURCE status | `domain/SchemaLifecycle.statusOfNewSchema`, under `service/WriteLock`. | `CreateRulesApiTest.secondResourceSchemaOfATypeIsStoredRevoked`, `DomainRulesTest.lifecycle`, `NotificationApiTest.versionRevokeAndRevokedOnCreate` |
| D8 One published SEARCH | `SchemaLifecycle`, `SchemaService.createSchema`. | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `ConcurrencyApiTest.twentySearchCreates` |
| D9 PATCH only REVOKED | `SchemaController.revoke`. | `PatchApiTest.onlyRevokedIsAccepted` |
| D10 Revoke twice 409 | `SchemaLifecycle.checkRevocable`. | `SchemaLifecycleApiTest`, `WebhookApiTest.eventsAreDeliveredBeforeTheAnswer` (no second event) |
| D11 Version has no status | `ApiPayloads.SchemaVersionMetadata`, `CreateVersionResponse.status` = schema status. | `SchemaLifecycleApiTest` |
| D12 New version of REVOKED | `SchemaLifecycle.statusAfterNewVersion`. | `VersionRulesApiTest` (republish, stays revoked, SEARCH 409) |
| D13 Lifecycle table | `domain/SchemaLifecycle` is the one table. | `DomainRulesTest.lifecycle` |
| D14 New-version request | `SchemaController.createVersion`, `SchemaService.createVersion`. | `VersionRulesApiTest.requestChecks`, `resourceTypeOfTheRequestIsIgnoredForResource`, `missingSchemaIs404WithSimplType` |
| D15 Create request, Location | `SchemaController.create`, `service/UriContext`. | `SchemaLifecycleApiTest`, `CreateRulesApiTest.requestThatIsNotMultipartIs415` |
| D16 GET latest content | `SchemaController.latest`. | `SchemaLifecycleApiTest`, `ReadApiTest.contentReadsUseIanaNotFound` |
| D17 GET version content | `SchemaController.version`, `SchemaService.versionContent`. | `ReadApiTest.contentReadsUseIanaNotFound` |
| D18 Retention | Revoked schemas stay readable in all four reads. | `SchemaLifecycleApiTest` (read after revoke), `ReadApiTest.listFiltersAndPaging` (status=REVOKED) |
| D19 Default properties check | `validation/DefaultPropertiesValidator`. | `ValidationStagesTest` (prefixes, shape, links, properties), `CreateRulesApiTest.fileChecksInOrder` |
| D20 SEARCH validation | `validation/SearchShapesValidator`, `TurtleSyntaxValidator` (at least one shape). | `ValidationStagesTest.searchStage`, `CreateRulesApiTest.fileChecksInOrder` |
| D21 Stored and returned content | `store/FusekiSchemaRepository` (graph per version, prefixes kept), Turtle writer in `SchemaService`. | `SchemaLifecycleApiTest` (isomorphic, prefixes) |
| D22 Validation errors | `validation/*` prefixes and issues, `api/ProblemWriter`. | `CreateRulesApiTest.fileChecksInOrder`, `ValidationStagesTest.pipelineStopsAtTheFirstFailingStage` |
| D23 Semantic validation | `validation/SdkSemanticValidator` (SDK 1.0.1-SNAPSHOT.45). | `CreateRulesApiTest.warningsOfTheSemanticStageAreReturned`, `ValidationStagesTest.pipelineStopsAtTheFirstFailingStage` |
| D24 Webhook events | `events/SchemaEventPublisher`, `RestWebhookSender`, `SchemaEvent`. | `WebhookApiTest.eventsAreDeliveredBeforeTheAnswer`, `failingReceiverIsRetriedAndDroppedAfterTenFailures`, `successResetsTheFailureCount`, `SchemaEventPublisherTest`, `FaultApiTest.webhookStoreFailureDoesNotChangeTheAnswer` |
| D25 Provider e-mails | `notification/*`. | `NotificationApiTest`, `ProviderNotifierTest`, `HttpParticipantDirectoryTest`; live: Mailpit in the stack |
| D26, D27 Auth and roles | `config/SecurityConfig` (JWT validation, role table, 401/403 problems). | `SecurityApiTest`, `smoke.sh` |
| D28 Webhook access | `SecurityConfig`. | `SecurityApiTest.userWithoutRoleCanOnlySubscribe`, `viewerCannotWrite` |
| D29 Webhook rules | `domain/WebhookRules`, `service/WebhookService`. | `WebhookApiTest`, `DomainRulesTest` |
| D30 List fields | `ApiPayloads.SchemaMetadata`, `SchemaVersionMetadata`. | `SchemaLifecycleApiTest`, `ReadApiTest` |
| D31 Order and paging | `FusekiSchemaRepository` (ORDER BY name, STR(version IRI)), `SchemaController` (next, caps). | `ReadApiTest.listFiltersAndPaging`, `versionsOrderedByVersionSubjectAndPaged` |
| D32 UI errors and messages | `schema-manager-fe/src/views/*`, `src/api/messages.ts`, `src/i18n/en.ts`. | `forms.spec.ts`, `list.spec.ts`, `messages.spec.ts` |
| D33 UI revoke | `SchemaListView.vue`. | `list.spec.ts` |
| D34 UI schema type filter | `CreateSchemaView.vue`, `SchemaListView.vue`. | `forms.spec.ts`, `list.spec.ts` |
| D35 UI downloads | `src/utils/downloadSchema.ts`. | `units.spec.ts`, `list.spec.ts` |
| D36 Terms | Names in code, UI texts, docs. | n/a |
| D37 Internal failure | `api/ApiExceptionHandler` (500), one SPARQL update per write. | `FaultApiTest` |
| D38, D39 Environment | Build profile ports (DEVIATIONS.md row), Keycloak realm `infra/keycloak/simpl-realm.json`. | `smoke.sh`, `SecurityApiTest` |
| D40 Empty store at start | Stack is handed over with an empty dataset; no reset endpoint. | n/a |
| D41 Mail stub | `infra/stubs` (IdP, AuthProvider) plus real Apprise and Mailpit. | `NotificationApiTest`, live check in BUILD-LOG |
| D42 Vocabulary stub | `infra/stubs` port 8086, `docs/INTERFACES.md`. | `CreateRulesApiTest.warningsOfTheSemanticStageAreReturned` |
| D43 Webhook receiver | Host port 8298 reachable through `host.docker.internal`. | `WebhookApiTest` (local receiver) |
| D44, D45 Decisions over the OpenAPI | Decided OpenAPI, no scope checks. | `SecurityApiTest.publicEndpoints` |
| D47 Not-found types | `domain/NotFoundException.simpl/iana`. | `ReadApiTest.contentReadsUseIanaNotFound`, `VersionRulesApiTest.missingSchemaIs404WithSimplType`, `PatchApiTest`, `WebhookApiTest` |
| D48 Values of resourceType and version | `RequestRules`, `SchemaService.versionContent`. | `ReadApiTest.contentReadsUseIanaNotFound` (odd versions 404) |
| D49 BP02C reading | Lifecycle per D13. | n/a |
| D51 Vocabulary Manager down | SDK behaviour, not specified. | n/a |
| D52 Read path | Viewer role only. | `SecurityApiTest` |
| D53 Replace, revoke last | Allowed, no warning. | `CreateRulesApiTest.onlyOnePublishedSearchSchema` |
| D54 Concurrent writes | `service/WriteLock` around check and store. | `ConcurrencyApiTest` |
| D55 Order of checks | `SchemaController` then `SchemaService`, `AcceptCheck` before parameters. | `CreateRulesApiTest.fileExtensionComesBeforeNameConflict`, `ReadApiTest.contentNegotiation` |

## Main rules

| Rule | Where |
|---|---|
| MACH-07 configuration from the environment | `application.yml` placeholders, compose environment |
| MACH-08, NFR-07 health and graceful shutdown | Actuator probes, `server.shutdown: graceful`, executors wait on shutdown |
| MSV-06 dependency behaviour | QUALITY.md table "Dependencies" |
| MSV-09, NFR-08 correlation id, structured logs, metrics | `config/CorrelationId`, ECS JSON logs, `/v1/actuator/prometheus` |
| OWT-A07 token validation | `SecurityConfig.jwtDecoder` (signature, issuer, audience, expiry) |
| OWT-A03, OWASP-07 SBOM and scans | `sbom/`, SECURITY-SCAN.md |
| NFR-04, NFR-05 limits | QUALITY.md table "Limits" |
| NFR-06 backup and restore | `stack.sh backup` and `restore`, QUALITY.md |
| NFR-09 coverage and mutation | QUALITY.md |
| CODE-01, CODE-05 formatters | Spotless Palantir (checked in `verify`), Prettier (`npm run format:check`) |
| REUSE-07 | REUSE.md |

## Stories and acceptance criteria

Every story in `input/specs/stories/` and every acceptance criterion (AC), numbered in story order. Backend classes are relative to the main package. Backend tests are written `Class.method`; UI tests are written `file.spec.ts` "test name" (folder `schema-manager-fe/tests/`). "None" in the Tests column means no test of this build asserts that AC. Where a newer story replaces an older one (D1), the older story's rows point to the same code and tests.

### SIMPL-13343 List schemas via API (In scope, replaced by SIMPL-32258, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | GET /schemas: 200, paged, 20 per page, metadata | `api/SchemaController.list`, `ApiPayloads.SchemaMetadata` (D30, D31) | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Filters status and resourceType | `SchemaController.list`, `store/SchemaFilter`. Changed by D6: `data-schema` breaks the pattern (400); an unknown valid value gives an empty list | `ReadApiTest.listFiltersAndPaging` |
| AC3 | No token: 401 | `config/SecurityConfig` (D26) | `SecurityApiTest.everyOperationNeedsAValidToken` |
| AC4 | No role: 403 | `SecurityConfig`. Changed by D27: roles are GA_SCHEMA_VIEWER and GA_SCHEMA_ADMIN | `SecurityApiTest.userWithoutRoleCanOnlySubscribe` |
| AC5 | Invalid query parameter: 400 problem | `RequestRules.statusFilter` | `ReadApiTest.listParameterErrors` |

### SIMPL-13345 Versions of a schema via API (In scope, replaced by SIMPL-32786, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | 200, every version with metadata | `SchemaController.versions`, `SchemaService.versions` (D30, D31) | `ReadApiTest.versionsOrderedByVersionSubjectAndPaged`, `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Illegal name: 400 | `RequestRules.pathSchemaName` | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |
| AC3 | Unknown name: 404 | `SchemaService.versions`, `domain/NotFoundException` (D47) | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |

### SIMPL-13346 Versions page in the UI (In scope, replaced by SIMPL-32787, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Page calls GET versions; table with Version, Status, Date, Creator, changelog; sortable | `views/SchemaDetailView.vue`. Changed by D11, D30: no Status and no Creator column. Compare is out of scope (D35) | forms.spec.ts "lists the versions with the decided columns and no status or creator" |

### SIMPL-13347 Latest content via API (In scope, replaced by SIMPL-32788, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Latest version: 200, text/turtle, full content | `SchemaController.latest`, `SchemaService.latestContent` (D16, D21). Changed by D3: versions are "1", "2". Changed by D16: not public | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `ReadApiTest.versionsOrderedByVersionSubjectAndPaged` |
| AC2 | 404 | `NotFoundException` iana type (D47) | `ReadApiTest.contentReadsUseIanaNotFound` |

### SIMPL-13353 Create a schema via API (In scope, replaced by SIMPL-32802, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Validate, create, version 1.0.0 with default changelog, 201 and Location | `SchemaController.create`, `SchemaService.createSchema`, `validation/SchemaDefinitionValidator`. Changed by D3: version "1". Changed by D15: flat multipart, Location of the version | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Same name: 409, nothing created | `SchemaService.createSchema` (D4) | `CreateRulesApiTest.sameNameConflictsAlsoWhenRevoked`, `ConcurrencyApiTest.twentyCreatesOfOneKey` |
| AC3 | Syntax error: 400 with details | `validation/TurtleSyntaxValidator`, `api/ProblemWriter` (D22) | `CreateRulesApiTest.fileChecksInOrder` |

### SIMPL-13355 Create a schema via the UI (In scope, replaced by SIMPL-32800, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Form, POST /schemas, success message, go to details page | `views/CreateSchemaView.vue`. Changed by D32: the form closes and the list page shows the success message. Changed by D6: values Data, Application, Infrastructure | forms.spec.ts "creates a schema, closes the form and shows a success message on the list page" |
| AC2 | API 400 or 409: stay on the form with a message | `CreateSchemaView.vue`, `api/messages.ts` (D32) | forms.spec.ts "stays on the form with the decided text for an existing name (409)", "shows the title and one line per issue for an invalid file (400)" |

### SIMPL-13357 New version via API (In scope, replaced by SIMPL-32807, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | SemVer version, stored, PUBLISHED, previous REVOKED, 201, Location, body | `SchemaController.createVersion`, `SchemaService.createVersion`. Changed by D3 (server version), D11 (no version status), D14 (flat fields), D15 (Location) | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Unknown schema: 404 | `SchemaService.createVersion` (D14, D47) | `VersionRulesApiTest.missingSchemaIs404WithSimplType` |
| AC3 | Existing version number: 409 | Not implemented: withdrawn by D3 (clients send no version). A 409 only occurs on a race (D54) | `ConcurrencyApiTest.twoConcurrentNewVersions` (race only) |
| AC4 | Invalid SHACL: 400 | `SchemaDefinitionValidator` (D22) | `VersionRulesApiTest.requestChecks` |
| AC5 | Malformed metadata: 400 | Version format part withdrawn by D3. Missing changelog: `RequestRules.requiredText` (D14) | `VersionRulesApiTest.requestChecks` |
| AC6 | Server error: 500 | `api/ApiExceptionHandler` (D37) | `FaultApiTest.storeFailureOnNewVersionAndRevokeKeepsTheOldState` |

### SIMPL-13358 New version via the UI (In scope, replaced by SIMPL-32808, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Button, form with SemVer, changelog and file, POST, back to details page | `views/NewVersionView.vue`, `SchemaDetailView.vue`. Changed by D3: no version field | forms.spec.ts "creates a version and goes back to the schema page", "pages and navigates" |
| AC2 | Inline validation, submit disabled | `NewVersionView.vue`. SemVer check withdrawn by D3 | forms.spec.ts "has no version or schema type field and validates inline" (disabled button not asserted on this form) |
| AC3 | API error: stay on the form, message at the top | `NewVersionView.vue`, `api/messages.ts` (D32). The "version exists" 409 no longer occurs (D3) | forms.spec.ts "stays on the form and shows the problem on 400 and on timeout"; messages.spec.ts "keeps the detail of a conflict on the version form" |

### SIMPL-13360 Revoke via API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | PATCH REVOKED: 200 with status | `SchemaController.revoke`, `SchemaService.revoke` (D9, D13) | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `PatchApiTest.onlyRevokedIsAccepted` |
| AC2 | Unknown schema: 404 | D47 | `PatchApiTest.missingSchemaAndPatternChecks` |
| AC3 | Other role: 403 | `SecurityConfig` (D26, D27) | `SecurityApiTest.viewerCannotWrite` |
| AC4 | Invalid status value: 400 | `SchemaController.revoke` (D9) | `PatchApiTest.onlyRevokedIsAccepted` |

### SIMPL-13361 Revoke via the UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Revoke, confirm, PATCH, list refreshed, success message | `views/SchemaListView.vue` (D33). Changed by D33: message "Success" / "Schema status changed" | list.spec.ts "revokes, shows Success / Schema status changed and refreshes", "asks for confirmation and Cancel does nothing", "shows Revoke only for PUBLISHED schemas" |
| AC2 | 403: error notification with detail, status unchanged | `SchemaListView.vue`, `stores/notifications.ts` (D26) | list.spec.ts "shows a 403 as an error notification and changes nothing" |
| AC3 | 400: error notification, status unchanged | Same error path as AC2 | None for 400. The path is tested with 403 and 409 (list.spec.ts "shows a 409 detail as an error notification") |
| AC4 | 404: error notification | Same error path as AC2 | None for 404 (see AC3) |
| AC5 | 406: error notification | Same error path as AC2 | None for 406 (see AC3) |
| AC6 | 500: error notification | Same error path as AC2 | None for 500 (see AC3) |

### SIMPL-13364 Version content via API (In scope, replaced by SIMPL-32798, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | 200 with the content of the version | `SchemaController.version`, `SchemaService.versionContent` (D17, D21) | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Unknown version: 404 | D17, D47, D48 | `ReadApiTest.contentReadsUseIanaNotFound` |
| AC3 | Unknown schema: 404 | `SchemaService.versionContent` (D17) | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |

### SIMPL-13365 Version download in the UI (Out of scope (D1))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Download a version, success message | Out of scope (D1: not built upstream). The UI has a version download anyway (D35): `utils/downloadSchema.ts`, `SchemaDetailView.vue` | forms.spec.ts "downloads a version as {name}-{version}.ttl with the decided message" |
| AC2 | Download error message | Out of scope (D1). Built as a "Download Error" notification (D35) | None for a version download error (list.spec.ts "shows Download Error with the problem detail" covers the latest download) |

### SIMPL-14354 Retain a revoked schema, API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Revoked schema still readable | Revoke only changes the status, nothing is deleted (`SchemaService.revoke`, D18) | `SchemaLifecycleApiTest.createVersionListReadRevoke` (version content after revoke), `ReadApiTest.listFiltersAndPaging` (status=REVOKED). GET latest and GET versions after a revoke are not asserted |

### SIMPL-14701 Retain a revoked schema, UI (Out of scope (D18))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Catalogue reference stays valid | Out of scope (D18): catalogue component | None |

### SIMPL-14703 Syntax and default properties check (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Valid new schema is created | `SchemaDefinitionValidator`, `validation/DefaultPropertiesValidator` (D19) | `CreateRulesApiTest.offeringShapeMustMatchTheResourceType`, `ValidationStagesTest.validOfferingsPass` |
| AC2 | Valid new version is created | Same, against the stored resource type (D19) | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC3 | Invalid new schema is not created | D19, D22. Read by D19 as "fails syntax or lacks a default property" | `CreateRulesApiTest.fileChecksInOrder`, `ValidationStagesTest.prefixChecks`, `offeringShapeChecks`, `defaultPropertyChecks` |
| AC4 | Invalid new version is not created | Same | `VersionRulesApiTest.requestChecks` (syntax), `resourceTypeOfTheRequestIsIgnoredForResource` (default properties) |

### SIMPL-14709 Mail on a new schema (In scope, replaced by SIMPL-33694, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Mail with name, title, version, description, resource type, follow-up | `notification/ProviderNotifier.schemaCreated`, `ProviderMessages` (D25) | `NotificationApiTest.publishedSchemaIsMailedToProvidersWithAnAddress`, `ProviderNotifierTest.eachProviderGetsTheMails` |
| AC2 | Failed publication: no mail | Notifier runs only after the store step (`SchemaService.createSchema`) | `FaultApiTest.storeFailureOnCreateStoresNothingAndSendsNothing`. No test for a rejected (400 or 409) create |

### SIMPL-14712 Mail on a new version (In scope, replaced by SIMPL-33694, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Mail with changelog, name, version, date, follow-up | `ProviderNotifier.versionCreated` (D25) | `NotificationApiTest.versionRevokeAndRevokedOnCreate`, `ProviderNotifierTest.eachProviderGetsTheMails` |
| AC2 | Failed new version: no mail | Notifier runs only after the store step (`SchemaService.createVersion`) | None: `FaultApiTest.storeFailureOnNewVersionAndRevokeKeepsTheOldState` does not check mails |
| AC3 | No GA_SCHEMA_ADMIN: 403, no mail | `SecurityConfig`. Changed by D25: "valid token without GA_SCHEMA_ADMIN" | `SecurityApiTest.viewerCannotWrite` (403). The "no mail" part is not asserted |

### SIMPL-14791 Mail on revoke (In scope, replaced by SIMPL-33694, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Revoke mail with name, date, follow-up | `ProviderNotifier.schemaRevoked`. Changed by D25: body has Name and Event occurrence date | `NotificationApiTest.versionRevokeAndRevokedOnCreate` |
| AC2 | Failed revoke: no mail | Notifier runs only after the store step; a repeated revoke (409) sends none (D10) | None: no test checks mails after a failed or repeated revoke |

### SIMPL-14795 Syntax error message, API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Syntax error: message "Syntax Error: " | `TurtleSyntaxValidator` (D22) | `CreateRulesApiTest.fileChecksInOrder`, `VersionRulesApiTest.requestChecks`, `ValidationStagesTest.syntaxStage` |
| AC2 | Valid syntax: no error | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |

### SIMPL-14796 Default property error message, API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Missing property: error with reason | `DefaultPropertiesValidator`. Changed by D22: prefix "Default Properties Error: " (story: "Mandatory properties error:") | `CreateRulesApiTest.fileChecksInOrder`, `offeringShapeMustMatchTheResourceType` |
| AC2 | Valid schema: no error | Same | `CreateRulesApiTest.offeringShapeMustMatchTheResourceType` (201 cases) |

### SIMPL-14797 Semantic error message, API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | New schema with invalid rules: error with reason | `validation/SdkSemanticValidator`, `SchemaDefinitionValidator` (D22, D23) | `ValidationStagesTest.pipelineStopsAtTheFirstFailingStage` (unit, fake validator). No API test produces a semantic error |
| AC2 | New version with invalid rules: error with reason | Same pipeline for versions | Same unit test only. No API test |
| AC3 | Valid new schema: no error | Warnings do not block (D23) | `CreateRulesApiTest.warningsOfTheSemanticStageAreReturned` |
| AC4 | Valid new version: no error | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |

### SIMPL-15837 Schema list in the UI (In scope, replaced by SIMPL-32790, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | GET /schemas first page; columns; sort; paging | `SchemaListView.vue`, `utils/sort.ts`. Changed by D30: no Creator column. Changed by D31: sorts the current page in the browser | list.spec.ts "loads the first page of RESOURCE schemas and shows the decided columns", "sorts the rows of the current page in the browser", "pages with next and previous"; units.spec.ts "sorts names without case and versions as numbers" |
| AC2 | Filters call the API again | `SchemaListView.vue` | list.spec.ts "applies filters and clears and disables resourceType for SEARCH (D34)" |
| AC3 | Name click opens the details page | `router.ts`, `SchemaListView.vue` | list.spec.ts "opens the detail page on a name click" |
| AC4 | Load failure or no role: no table, message, retry | `SchemaListView.vue` (D32 text), `api/client.ts` (401 goes to login) | list.spec.ts "shows the decided text when the list cannot be loaded, and retries", "shows the decided text when the backend is down", "sends the user to login when the session expired". No test with a 403 (no role); no separate "no permission" text is built |
| AC5 | Empty result: headers, message, no pager | `SchemaListView.vue` (one text "No schemas found." for both cases) | list.spec.ts "shows an empty table message without pager" |

### SIMPL-17066 Tier 1 access control (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Admin may create | `SecurityConfig` role table (D26, D27) | `SchemaLifecycleApiTest.createVersionListReadRevoke` (admin token) |
| AC2 | Admin may create a version | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC3 | Admin may revoke | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC4 | Admin may publish | Changed by D9: publish means create | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC5 | Viewer or admin may list details | Same (reads: both roles) | `SecurityApiTest.viewerCannotWrite` (viewer GET /schemas 200), `SchemaLifecycleApiTest.createVersionListReadRevoke` (viewer reads) |
| AC6 | Viewer or admin may list versions | Same | `ReadApiTest.versionsOrderedByVersionSubjectAndPaged` (viewer) |
| AC7 | No admin role: create denied | Same; the UI hides write actions (D26) | `SecurityApiTest.viewerCannotWrite`; list.spec.ts "hides write actions for a viewer" |
| AC8 | No admin role: new version denied | Same | `SecurityApiTest.viewerCannotWrite`; forms.spec.ts "hides New version for a viewer and goes back to the list" |
| AC9 | No admin role: revoke denied | Same | `SecurityApiTest.viewerCannotWrite`; list.spec.ts "hides write actions for a viewer" |
| AC10 | No admin role: publish denied | Changed by D9: same as create | `SecurityApiTest.viewerCannotWrite` |
| AC11 | No role: list details denied | Same | `SecurityApiTest.userWithoutRoleCanOnlySubscribe` (GET /schemas, GET latest). GET version content without a role is not tested |
| AC12 | No role: list versions denied | Same | None: no test calls GET versions without a role |

### SIMPL-19992 Webhook subscriptions (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Subscribe: 201 with webhookId | `api/WebhookController.subscribe`, `service/WebhookService`, `domain/WebhookRules` (D29) | `WebhookApiTest.subscribeListDelete` |
| AC2 | List includes the subscription | `WebhookController.list`. Changed by D29: "active" means existing; D28: admin only | `WebhookApiTest.subscribeListDelete` |
| AC3 | Delete: 204 | `WebhookController.delete` | `WebhookApiTest.subscribeListDelete` |
| AC4 | Invalid URL: 400 | `WebhookRules` (D29: syntax only) | `WebhookApiTest.invalidTargetUrls`, `DomainRulesTest.invalidTargetUrls` |
| AC5 | No event type: 400 | D29 | `WebhookApiTest.eventRules` |
| AC6 | Unknown event type rejected | Changed by D29: 406 with the OpenAPI detail | `WebhookApiTest.eventRules` (value "test"), `DomainRulesTest.events` |
| AC7 | Delete unknown id: 404 | D29, D47 | `WebhookApiTest.subscribeListDelete` |

### SIMPL-20067 Latest content download in the UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Download calls GET /schemas/{name} and saves the file | `utils/downloadSchema.ts`, `SchemaListView.vue` (D16). Changed by D35: download only, no editing | list.spec.ts "downloads the latest content as {name}.ttl with the decided message"; units.spec.ts "names the files", "saves a blob through a link" |
| AC2 | API error: message | Changed by D35: "Download Error" notification with the Problem detail | list.spec.ts "shows Download Error with the problem detail" |

### SIMPL-20528 Initial version number (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Initial version assigned | `SchemaService.createSchema` (D3: "1") | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Failure: 500 | `ApiExceptionHandler` (D37) | `FaultApiTest.storeFailureOnCreateStoresNothingAndSendsNothing` |

### SIMPL-20529 Change status via API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | PATCH PUBLISHED: 200 | Not implemented: withdrawn by D9. PUBLISHED gets 400 | `PatchApiTest.onlyRevokedIsAccepted` (400) |
| AC2 | PATCH REVOKED: 200 with name and status | `SchemaController.revoke` | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `PatchApiTest.onlyRevokedIsAccepted` |
| AC3 | Other value: 400 | D9 | `PatchApiTest.onlyRevokedIsAccepted` |
| AC4 | No admin role: 403 | `SecurityConfig` | `SecurityApiTest.viewerCannotWrite` |
| AC5 | Unknown schema: 404 | D47 | `PatchApiTest.missingSchemaAndPatternChecks` |
| AC6 | Bad Accept: 406 | `api/AcceptCheck` | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` (PATCH with Accept text/html), `ReadApiTest.contentNegotiation` (GET) |
| AC7 | Same status: 409 | `SchemaLifecycle.checkRevocable` (D10) | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `DomainRulesTest.lifecycle` |
| AC8 | Publish while another is published: 409 | Not implemented: withdrawn by D9 (no publish through PATCH) | None (not applicable) |
| AC9 | Server error: 500, no change | D37 | `FaultApiTest.storeFailureOnNewVersionAndRevokeKeepsTheOldState` |

### SIMPL-20530 Change status via the UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Revoke: success message, list shows REVOKED | `SchemaListView.vue`. Changed by D33: text "Schema status changed" | list.spec.ts "revokes, shows Success / Schema status changed and refreshes" |
| AC2 | Publish button | Not implemented: D9, D33 (no Publish button) | None |
| AC3 | Publish: 409 message | Not implemented: D9 | None |
| AC4 | Publish: other error | Not implemented: D9 | None |

### SIMPL-20534 Next version number (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Next version assigned | `SchemaService.createVersion` (D3: highest plus 1) | `ReadApiTest.versionsOrderedByVersionSubjectAndPaged`, `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | Failure: 500 | D37 | `FaultApiTest.storeFailureOnNewVersionAndRevokeKeepsTheOldState` |

### SIMPL-20686 Status of a new schema (In scope, replaced by SIMPL-32801, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | First of a resource type: PUBLISHED | `domain/SchemaLifecycle.statusOfNewSchema` (D7) | `CreateRulesApiTest.secondResourceSchemaOfATypeIsStoredRevoked`, `DomainRulesTest.lifecycle` |
| AC2 | One is PUBLISHED: new one REVOKED, old stays | D7, `service/WriteLock` (D54) | `CreateRulesApiTest.secondResourceSchemaOfATypeIsStoredRevoked`, `ConcurrencyApiTest.twentyCreatesInOneScope` |
| AC3 | Only REVOKED ones: PUBLISHED | D7, D53 | `DomainRulesTest.lifecycle` (unit only). No API test creates a RESOURCE schema after the published one was revoked |

### SIMPL-20770 No version field in the UI (In scope, replaced by SIMPL-32808, D1)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Form has no version field | `NewVersionView.vue` (D3) | forms.spec.ts "has no version or schema type field and validates inline" |
| AC2 | POST without version, 201, back with the new version visible | Changed by D32: back to the schema page | forms.spec.ts "creates a version and goes back to the schema page"; units.spec.ts "posts flat multipart forms" |
| AC3 | API error: message with the detail | Changed by D32: stays on the form with the message at the top | forms.spec.ts "stays on the form and shows the problem on 400 and on timeout" |

### SIMPL-22407 Semantic validation (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | New schema passes: created, details returned | `SdkSemanticValidator` (D23) against the vocabulary stub (D42) | `CreateRulesApiTest.warningsOfTheSemanticStageAreReturned` |
| AC2 | New version passes: created | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC3 | New schema fails: not created, errors with property, rule, term, text | Changed by D22: location, code, description. All errors collected by the SDK (D23) | `ValidationStagesTest.pipelineStopsAtTheFirstFailingStage` (unit, fake validator). No API test with a semantic error |
| AC4 | New version fails: not created, old version unchanged | Same | Same unit test only. "Old version unchanged" is not asserted |

### SIMPL-24172 Syntax error message, UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Invalid new schema: message with reason | `CreateSchemaView.vue`, `components/ErrorBanner.vue`, `api/messages.ts` (D32) | forms.spec.ts "shows the title and one line per issue for an invalid file (400)"; messages.spec.ts "shows the detail when there are no issues" (no test with a "Syntax Error" detail on create) |
| AC2 | Invalid new version: message with reason | `NewVersionView.vue` | forms.spec.ts "stays on the form and shows the problem on 400 and on timeout" (Syntax Error detail) |
| AC3 | Valid new schema: no error | Same | forms.spec.ts "creates a schema, closes the form and shows a success message on the list page" |
| AC4 | Valid new version: no error | Same | forms.spec.ts "creates a version and goes back to the schema page" |

### SIMPL-24173 Default property error message, UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Missing property: message with reason | Same banner shows the "Default Properties Error: " detail (D22, D32) | None with a Default Properties detail. The banner is tested with other 400 details (forms.spec.ts "shows the title and one line per issue for an invalid file (400)", messages.spec.ts "shows the detail when there are no issues") |
| AC2 | Valid schema: no error | Same | forms.spec.ts "creates a schema, closes the form and shows a success message on the list page" |

### SIMPL-24174 Semantic error message, UI (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Invalid new schema: message with reason | `ErrorBanner.vue`, one line per issue (D32) | forms.spec.ts "shows the title and one line per issue for an invalid file (400)"; messages.spec.ts "shows one line per issue description" |
| AC2 | Invalid new version: message with reason | `NewVersionView.vue`, same banner | forms.spec.ts "stays on the form and shows the problem on 400 and on timeout" (syntax detail; no semantic case on the version form) |
| AC3 | Valid new schema: no error | Warnings shown, not errors (D23) | forms.spec.ts "creates a schema, closes the form and shows a success message on the list page" |
| AC4 | Valid new version: no error | Same | forms.spec.ts "creates a version and goes back to the schema page" |

### SIMPL-24175 Tier 2 access to webhooks (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Valid Tier 2 credentials: request handled | `SecurityConfig`: POST /webhooks needs a valid token, no role (D28). The Tier 2 gateway is outside this build (D52) | `SecurityApiTest.userWithoutRoleCanOnlySubscribe` |
| AC2 | Invalid credentials: not handled | Changed by D28: 401 | `SecurityApiTest.everyOperationNeedsAValidToken` (bad tokens on POST /webhooks) |
| AC3 | Not authenticated: not handled | 401 (D28) | `SecurityApiTest.everyOperationNeedsAValidToken` (no token) |

### SIMPL-26105 UUID and Version default properties (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | New schema with UUID and Version: created | `DefaultPropertiesValidator` (D19: dcterms:identifier, schema:version) | `ValidationStagesTest.validOfferingsPass`, `CreateRulesApiTest.offeringShapeMustMatchTheResourceType` |
| AC2 | New version with them: created | Same | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC3 | New schema without them: rejected | Same | `CreateRulesApiTest.fileChecksInOrder` (dcterms:identifier), `ValidationStagesTest.defaultPropertyChecks` (schema:version) |
| AC4 | New version without them: rejected | Same validator on new versions | None with a missing UUID or Version on a new version. `VersionRulesApiTest.resourceTypeOfTheRequestIsIgnoredForResource` covers another default property failure on a version |

### SIMPL-28815 Billing schema in the resource description wizard (Out of scope (D2))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Wizard shows billing clause fields | Out of scope (D2): another component | None |
| AC2 | Billing clause added, document stored | Out of scope (D2) | None |
| AC3 | Invalid field blocks submit | Out of scope (D2) | None |
| AC4 | Only one billing schema | Out of scope (D2) | None |
| AC5 | Replace the document | Out of scope (D2) | None |
| AC6 | Remove the document | Out of scope (D2) | None |

### SIMPL-31098 Publish a federated search schema (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | First SEARCH schema: 201, published | `SchemaService.createSchema`, `SchemaLifecycle` (D8) | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `sameNameIsAllowedForTheOtherSchemaType` |
| AC2 | PATCH PUBLISHED on a SEARCH schema | Not implemented: withdrawn by D9 | `PatchApiTest.onlyRevokedIsAccepted` (PUBLISHED gives 400) |
| AC3 | Second SEARCH schema: 409 | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `ConcurrencyApiTest.twentySearchCreates` |

### SIMPL-32258 List schemas via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | No schemaType: RESOURCE, paged 20, metadata | `SchemaController.list` (D30, D31) | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `ReadApiTest.listFiltersAndPaging` |
| AC2 | schemaType=SEARCH | Same | `ReadApiTest.listFiltersAndPaging`, `CreateRulesApiTest.sameNameIsAllowedForTheOtherSchemaType` |
| AC3 | Filters status and resourceType | Same (D6) | `ReadApiTest.listFiltersAndPaging` |
| AC4 | No token: 401 | `SecurityConfig` | `SecurityApiTest.everyOperationNeedsAValidToken` |
| AC5 | No role: 403 | `SecurityConfig` | `SecurityApiTest.userWithoutRoleCanOnlySubscribe` |
| AC6 | Invalid query parameter: 400 | `RequestRules` | `ReadApiTest.listParameterErrors` |

### SIMPL-32436 Retain revoked schemas for resource descriptions (Out of scope (D18))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Catalogue reference stays valid | Out of scope (D18): catalogue component. Retention in this component: see SIMPL-14354 | None |
| AC2 | Revoked SEARCH schema disables federated search | Out of scope (D18): search component. Revoking the last SEARCH schema is allowed (D53) | `CreateRulesApiTest.onlyOnePublishedSearchSchema` (the revoke itself) |

### SIMPL-32497 Retain revoked schemas, UI (Out of scope (D2))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Catalogue reference stays valid | Out of scope (D2: not built upstream) | None |
| AC2 | Revoked SEARCH schema disables federated search | Out of scope (D2) | None |

### SIMPL-32786 Versions of a schema via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | No schemaType: RESOURCE versions with metadata | `SchemaController.versions` (D4, D30) | `ReadApiTest.versionsOrderedByVersionSubjectAndPaged` |
| AC2 | schemaType=SEARCH | Same | `ReadApiTest.searchVersionsWithResourceTypeIs404` (200 case) |
| AC3 | Illegal name: 400 | `RequestRules.pathSchemaName` | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |
| AC4 | Unknown name: 404 | D47 | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |

### SIMPL-32787 Versions page in the UI, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | GET versions with schemaType; columns incl. Status, ResourceType, Creator; sortable | `SchemaDetailView.vue`. Changed by D11, D30: no Status, ResourceType or Creator column | forms.spec.ts "lists the versions with the decided columns and no status or creator" |

### SIMPL-32788 Latest content via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | No schemaType: latest RESOURCE content | `SchemaController.latest` (D16, D21) | `SchemaLifecycleApiTest.createVersionListReadRevoke`, `ReadApiTest.versionsOrderedByVersionSubjectAndPaged` |
| AC2 | schemaType=RESOURCE | Same | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |
| AC3 | schemaType=SEARCH | Same (D16 reading of the example) | `CreateRulesApiTest.sameNameIsAllowedForTheOtherSchemaType` (status 200 only, content not compared) |
| AC4 | 404 | D47 | `ReadApiTest.contentReadsUseIanaNotFound` |

### SIMPL-32790 Schema list in the UI, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | First page; columns incl. SchemaType; sort; paging | `SchemaListView.vue`. Changed by D30: no Creator column; D31: browser sort | list.spec.ts "loads the first page of RESOURCE schemas and shows the decided columns", "sorts the rows of the current page in the browser", "pages with next and previous" |
| AC2 | Filters incl. schemaType | `SchemaListView.vue`, `api/schemas.ts` (D34) | list.spec.ts "applies filters and clears and disables resourceType for SEARCH (D34)"; units.spec.ts "never sends resourceType with SEARCH (D34)" |
| AC3 | Name click opens the details page | `router.ts` | list.spec.ts "opens the detail page on a name click" |
| AC4 | Load failure or no role: message, retry | As SIMPL-15837/AC4 | As SIMPL-15837/AC4 (no test with a 403) |
| AC5 | Empty result | `SchemaListView.vue` | list.spec.ts "shows an empty table message without pager" |

### SIMPL-32797 Version download in the UI, with schema type (Out of scope (D2))

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Download a version, success message | Out of scope (D2, D35). Built anyway per D35, see SIMPL-13365/AC1 | forms.spec.ts "downloads a version as {name}-{version}.ttl with the decided message" |
| AC2 | Download error message | Out of scope (D2, D35) | None for a version download error |

### SIMPL-32798 Version content via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | No schemaType: RESOURCE version | `SchemaController.version` (D17: Turtle content; "schema meta datas" is read as content) | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | With schemaType RESOURCE or SEARCH | Same; resourceType ignored (D4) | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |
| AC3 | Unknown version: 404 | D47, D48 | `ReadApiTest.contentReadsUseIanaNotFound` |
| AC4 | Unknown schema: 404 | D17 | `ReadApiTest.lookupErrorsAndExplicitSchemaTypeOnReads` |

### SIMPL-32800 Create a schema via the UI, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Default RESOURCE, POST, success, details page | `CreateSchemaView.vue`. Changed by D32: back to the list with a success message. Changed by D5: field `name` | forms.spec.ts "creates a schema, closes the form and shows a success message on the list page" |
| AC2 | SEARCH: resourceType disabled and not sent | D34 | forms.spec.ts "clears and disables resourceType for SEARCH and never sends it (D34)"; units.spec.ts "posts flat multipart forms" |
| AC3 | RESOURCE name exists: 409 message | `api/messages.ts` (D32) | forms.spec.ts "stays on the form with the decided text for an existing name (409)" |
| AC4 | SEARCH name exists: 409 message | Same text (D32) | messages.spec.ts "shows the decided text for a name conflict on create" (no SEARCH-specific UI test) |
| AC5 | Published SEARCH exists: 409 message | Changed by D32: "There exists already a published federated search schema definition" | forms.spec.ts "stays on the form with the decided text for the search conflict (409)"; messages.spec.ts "shows the decided text for the search schema conflict on create" |

### SIMPL-32801 Status of a new schema, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | First RESOURCE of a type: PUBLISHED | `SchemaLifecycle.statusOfNewSchema` (D7) | `CreateRulesApiTest.secondResourceSchemaOfATypeIsStoredRevoked`, `DomainRulesTest.lifecycle` |
| AC2 | One PUBLISHED: new one REVOKED | D7, D54 | `CreateRulesApiTest.secondResourceSchemaOfATypeIsStoredRevoked`, `ConcurrencyApiTest.twentyCreatesInOneScope` |
| AC3 | Only REVOKED ones: PUBLISHED | D7, D53 | `DomainRulesTest.lifecycle` (unit only). No API test for RESOURCE |
| AC4 | First SEARCH: PUBLISHED | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `DomainRulesTest.lifecycle` |
| AC5 | Only REVOKED SEARCH: PUBLISHED | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema` (201 after revoke), `VersionRulesApiTest.searchVersionRules` |
| AC6 | Published SEARCH exists: 409 | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `ConcurrencyApiTest.twentySearchCreates` |

### SIMPL-32802 Create a schema via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | RESOURCE by default: 201, Location | `SchemaController.create` (D3). Changed by D15: Location of the version | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | SEARCH: 201 | D8, D20 | `CreateRulesApiTest.sameNameIsAllowedForTheOtherSchemaType` (with Location), `onlyOnePublishedSearchSchema` |
| AC3 | SEARCH with resourceType: 400 | `RequestRules.resourceTypeForCreate` (D4) | `CreateRulesApiTest.resourceTypeRules` |
| AC4 | RESOURCE same name: 409 | Changed by D4: key (name, schemaType), any resourceType and status | `CreateRulesApiTest.sameNameConflictsAlsoWhenRevoked`, `ConcurrencyApiTest.twentyCreatesOfOneKey` |
| AC5 | SEARCH same name: 409 | D4 | None with a same-name SEARCH create |
| AC6 | Another published SEARCH: 409 | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema` |
| AC7 | Invalid SHACL: 400 | D22 | `CreateRulesApiTest.fileChecksInOrder` |

### SIMPL-32807 New version via API, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | RESOURCE by default: stored, 201, Location, body | `SchemaController.createVersion`. Changed by D14: flat fields, no metadata part. Changed by D11: "previous version revoked" is not a status | `SchemaLifecycleApiTest.createVersionListReadRevoke` |
| AC2 | schemaType=RESOURCE given | Same | `VersionRulesApiTest.newVersionOfARevokedSchemaStaysRevokedWhenAnotherIsPublished` (sends RESOURCE) |
| AC3 | SEARCH version | D12, D14 | `VersionRulesApiTest.searchVersionRules` |
| AC4 | Unknown RESOURCE schema: 404 | D14, D47 | `VersionRulesApiTest.missingSchemaIs404WithSimplType` |
| AC5 | Unknown SEARCH schema: 404 | D14 | `VersionRulesApiTest.missingSchemaIs404WithSimplType` |
| AC6 | Name exists only under the other type: 404 | D14 (the "version exists" line has no meaning, D3) | None with a name that exists only under the other schemaType |
| AC7 | Invalid SHACL: 400 | D22 | `VersionRulesApiTest.requestChecks`, `resourceTypeOfTheRequestIsIgnoredForResource` |
| AC8 | Missing changelog: 400 | D14 | `VersionRulesApiTest.requestChecks` |
| AC9 | Server error: 500 | D37 | `FaultApiTest.storeFailureOnNewVersionAndRevokeKeepsTheOldState` |

### SIMPL-32808 New version via the UI, with schema type (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Changelog and file, default RESOURCE, 201, back to the details page | `NewVersionView.vue` (D14, D32) | forms.spec.ts "creates a version and goes back to the schema page"; units.spec.ts "posts flat multipart forms" (RESOURCE) |
| AC2 | User fills in schemaType | Changed by D14: no selection box; schemaType comes from the viewed schema | forms.spec.ts "has no version or schema type field and validates inline" |
| AC3 | SEARCH version | Same | forms.spec.ts "creates a version and goes back to the schema page" (SEARCH) |
| AC4 | Inline validation, submit disabled | `NewVersionView.vue` | forms.spec.ts "has no version or schema type field and validates inline" (disabled button not asserted on this form) |
| AC5 | API error: stay on the form, message at the top | D32. Changed by D14: a missing schema gives 404, not 409 | forms.spec.ts "stays on the form and shows the problem on 400 and on timeout"; messages.spec.ts "keeps the detail of a conflict on the version form" |

### SIMPL-33537 Federated search schema API (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | Create or version SEARCH: validated, server version, published | `SchemaService`, `validation/SearchShapesValidator` (D20), `SchemaLifecycle` (D8, D12) | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `fileChecksInOrder` (bad SEARCH file), `VersionRulesApiTest.searchVersionRules`, `ValidationStagesTest.searchStage` |
| AC2 | Second SEARCH while one is published: 409 | D8 | `CreateRulesApiTest.onlyOnePublishedSearchSchema`, `ConcurrencyApiTest.twentySearchCreates` |
| AC3 | List filter, schemaType in items, resourceType gives 400 | D4, D30, D48 | `ReadApiTest.listFiltersAndPaging`, `listParameterErrors`, `CreateRulesApiTest.sameNameIsAllowedForTheOtherSchemaType` |
| AC4 | SEARCH latest, version and versions; raw SHACL | D16, D17 | `CreateRulesApiTest.sameNameIsAllowedForTheOtherSchemaType` (latest, status only), `ReadApiTest.searchVersionsWithResourceTypeIs404` (versions). No API test reads a SEARCH version or compares SEARCH content |
| AC5 | Revoke SEARCH, GET shows REVOKED, publish again | D9, D53 | `CreateRulesApiTest.onlyOnePublishedSearchSchema` (revoke 200, new SEARCH 201). The REVOKED status of the SEARCH schema in a GET is not asserted |

### SIMPL-33694 Provider mails only for RESOURCE schemas (In scope)

| AC | Criterion (short) | Implementation | Tests |
|---|---|---|---|
| AC1 | New RESOURCE schema: mail | `ProviderNotifier.schemaCreated` (D25) | `NotificationApiTest.publishedSchemaIsMailedToProvidersWithAnAddress` |
| AC2 | New version: mail | `ProviderNotifier.versionCreated` | `NotificationApiTest.versionRevokeAndRevokedOnCreate` |
| AC3 | Revoke: mail | `ProviderNotifier.schemaRevoked` | `NotificationApiTest.versionRevokeAndRevokedOnCreate` |
| AC4 | Failed operation: no mail | Notifier runs only after the store step | `FaultApiTest.storeFailureOnCreateStoresNothingAndSendsNothing` (create only). No test for a failed new version or revoke |
| AC5 | SEARCH change: no mail | `ProviderNotifier` checks the schema type (D25) | `NotificationApiTest.searchSchemasSendNoMail`, `ProviderNotifierTest.disabledOrSearchSendsNothing` |
