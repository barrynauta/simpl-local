# Traceability

From decisions and stories to code and tests. Paths: `be` = `backend/src/main/java/eu/europa/ec/simpl/schemamanager`,
`bt` = `backend/src/test/java/eu/europa/ec/simpl/schemamanager`, `fe` = `frontend/src`, `ft` = `frontend/tests/unit`.
Main backend test classes: `SchemaApiIntegrationTest` (SA), `WebhookApiIntegrationTest` (WA),
`ConcurrencyIntegrationTest` (CI), `StoreFailureIntegrationTest` (SF), `StoreDownIntegrationTest` (SD),
`JwtValidationIntegrationTest` (JW), `FusekiRepositoryIntegrationTest` (FR), `ValidationTest` (VT), `DomainTest` (DT),
`WebhookEventDispatcherTest` (WD), `EmailProviderNotifierTest` (EN).

## Decisions

| Decision | Code | Tests |
|---|---|---|
| D1 newer stories win | whole build follows the [ENHANCE] and SIMPL-33537 stories | all |
| D2 scope | be/api/SchemaController, WebhookController; out-of-scope paths answer 404 in be/api/OutOfScopeController | SA securityAndProtocolErrors |
| D3 versions "1", "2" | be/application/SchemaService (simpl-schema-versioning `Versioning`) | SA newVersionLifecycleAndReads, CI |
| D4 key (name, schemaType), SEARCH+resourceType rules | be/application/SchemaService, be/api/SchemaController, be/store/Sparql (schema IRI per type) | SA resourceTypeRulesOnCreate, newVersionErrors, searchSchemaIsGloballyUnique |
| D5 one name (schemaName) | be/api, OpenAPI | SA |
| D6 resource type values | be/domain/ResourceType, be/api/RequestChecks | SA listPagingAndValidation, resourceTypeRulesOnCreate; DT parsing |
| D7 status of a new RESOURCE schema | be/domain/SchemaLifecycle, be/store/FusekiSchemaRepository.create | SA secondSchemaOfSameResourceType..., CI, FR conditionalWrites, DT |
| D8 one published SEARCH schema | SchemaLifecycle, FusekiSchemaRepository | SA searchSchemaIsGloballyUnique, CI parallelSearchCreates... |
| D9 PATCH only REVOKED | be/api/SchemaController.revoke | SA revokeRules |
| D10 revoke REVOKED is 409 | SchemaLifecycle.checkRevoke, FusekiSchemaRepository.revoke | SA revokeRules, CI, DT |
| D11 status on schema only | be/api/ApiDtos.VersionItem (no status) | SA newVersionLifecycleAndReads |
| D12 new version of a revoked schema | SchemaLifecycle.statusOnNewVersion, FusekiSchemaRepository.addVersion | SA newVersionLifecycleAndReads, searchSchemaIsGloballyUnique; DT |
| D13 lifecycle table | be/domain/SchemaLifecycle | DT |
| D14 new-version request | SchemaController.createVersion, SchemaService.createVersion | SA newVersionErrors |
| D15 Location, 415 | SchemaController (versionUri), ApiExceptionHandler | SA createsResource..., newVersionErrors, securityAndProtocolErrors |
| D16 GET /schemas/{schemaName} | SchemaController.latest; decided OpenAPI | SA newVersionLifecycleAndReads |
| D17 version content | SchemaController.version | SA newVersionLifecycleAndReads |
| D18 retention | reads ignore status | SA newVersionLifecycleAndReads |
| D19 default property check | be/validation/DefaultPropertyCheck | VT, SA uploadChecksInDecidedOrder |
| D20 SEARCH rules | be/validation/SearchShapesCheck | VT searchShapes, SA searchSchemaIsGloballyUnique |
| D21 stored and returned content | FusekiSchemaRepository.content (prefixes kept), Turtle writer | SA (isomorphic + prefixes), FR schemaRoundTrip... |
| D22 validation errors and order | be/validation/UploadCheck, SyntaxCheck, SchemaValidator | SA uploadChecksInDecidedOrder, VT |
| D23 semantic validation | be/validation/SdkSemanticCheck (simpl-semantic-validation-sdk) | SA uploadChecksInDecidedOrder (localReferenceUnavailable, warnings) |
| D24 webhook events | be/events/WebhookEventDispatcher, SchemaEvent | WA events..., WD |
| D25 Provider e-mails | be/notification/* | SA secondSchema... (both mails), EN |
| D26 401 and 403 | be/config/SecurityConfig (resource server, problem writers) | SA securityAndProtocolErrors, JW |
| D27 role matrix | SecurityConfig.securityFilterChain | SA, WA, JW |
| D28 webhook access | SecurityConfig | WA subscribeListAndDelete |
| D29 webhook rules | be/application/WebhookService, WebhookController | WA requestValidation, subscribeListAndDelete; FR webhookLifecycle |
| D30 list fields | ApiDtos.SchemaListItem, VersionItem | SA |
| D31 ordering and paging | FusekiSchemaRepository.list/listVersions, SchemaController.link | SA listPagingAndValidation, newVersionErrors |
| D32 UI texts and navigation | fe/locales/en.json, fe/api/problems.ts, fe/views/* | ft/problem-texts.spec.ts, forms.spec.ts, list-view.spec.ts |
| D33 UI revoke | fe/components/RevokeDialog.vue | ft/detail-view.spec.ts, list-view.spec.ts |
| D34 UI filters | fe/views/SchemaListView.vue, CreateSchemaView.vue | ft/list-view.spec.ts, forms.spec.ts |
| D35 UI downloads | fe/composables/useDownload.ts, utils/download.ts | ft/detail-view.spec.ts |
| D36 terms | code, UI labels (frontend/documents/NOTES.md) | ft |
| D37 internal failure 500 | ApiExceptionHandler (generic 500 problem) | not provoked by a test (no injection point; D37 lets tests skip it) |
| D38 base path /v1 | application.yml context path; ports from the build profile | smoke.sh |
| D39 identity provider and users | infra/keycloak/simpl-realm.json | smoke.sh, JW |
| D40 store, no reset endpoint | Fuseki TDB2, no test endpoint | FR, SA (tests clear the store through SPARQL, not the API) |
| D41 mail stub | infra/stubs (IdP, AuthP), Apprise to Mailpit | EN, manual check in BUILD-LOG |
| D42 vocabulary stub | infra/stubs/nginx.conf (vocabulary-manager server) | SA (stub server in tests) |
| D43 webhook receiver | host.docker.internal:host-gateway in compose | WA (stub receiver) |
| D44 decisions over the OpenAPI | tools/make_openapi.py, backend/openapi/schema_openapi.yaml | SA openapi.yaml served |
| D45 no scope checks | SecurityConfig checks roles only | JW |
| D47 404 types | ProblemType.NOT_FOUND / IANA_NOT_FOUND per operation | SA, WA |
| D48 version looked up as given | SchemaService.version, firewall allows encoded percent | SA (01, 3, 9%) |
| D49 BP02C reading | as D7, D8, D11, D24 | as those |
| D51 deprecated vocabularies give warnings | SdkSemanticCheck passes SDK warnings to validationWarnings | not tested (stub knows no vocabulary) |
| D52 read path | reads with GA_SCHEMA_VIEWER | SA |
| D53 revoke last published | no guard on revoke | SA duplicateName..., newVersionLifecycleAndReads |
| D54 concurrent writes | FusekiSchemaRepository conditional updates | CI (four scenarios), FR conditionalWrites |
| D55 order of checks | SchemaService.create/createVersion, SchemaController | SA uploadChecksInDecidedOrder, searchSchemaIsGloballyUnique (409 before syntax) |

## Stories

| Story | Built in | Decisions |
|---|---|---|
| SIMPL-13343, 32258 list schemas (API) | GET /schemas | D30, D31 |
| SIMPL-13345, 32786 versions (API) | GET /schemas/{schemaName}/versions | D11, D30, D31 |
| SIMPL-13346, 32787 versions (UI) | SchemaDetailView | D32 |
| SIMPL-13347, 32788 latest content (API) | GET /schemas/{schemaName} | D16 |
| SIMPL-13353, 32802 create (API) | POST /schemas | D3, D4, D7, D15 |
| SIMPL-13355, 32800 create (UI) | CreateSchemaView | D32, D34 |
| SIMPL-13357, 32807 new version (API) | POST /schemas/{schemaName}/versions | D12, D14 |
| SIMPL-13358, 32808, 20770 new version (UI) | NewVersionView (no version field) | D3, D32 |
| SIMPL-13360, 20529 revoke (API) | PATCH /schemas/{schemaName} | D9, D10 |
| SIMPL-13361, 20530 revoke (UI) | RevokeDialog | D33 |
| SIMPL-13364, 32798 version content (API) | GET /schemas/{schemaName}/{version} | D17, D48 |
| SIMPL-13365 version details (UI) | SchemaDetailView, download | D35 |
| SIMPL-14354, 14701, 32436 retention | reads of REVOKED schemas | D18 |
| SIMPL-14703, 26105, 14796, 14797 default properties | DefaultPropertyCheck | D19, D22 |
| SIMPL-14795 syntax error (API) | SyntaxCheck | D22 |
| SIMPL-22407 semantic validation (API) | SdkSemanticCheck | D23 |
| SIMPL-24172, 24173, 24174 validation messages (UI) | ProblemBox, problems.ts | D22, D32 |
| SIMPL-14709, 14712, 14791, 33694 Provider e-mails | notification package | D25 |
| SIMPL-15837, 32790 list (UI) | SchemaListView | D31, D32, D34 |
| SIMPL-17066 access control Tier 1 | SecurityConfig, UI role checks | D26, D27 |
| SIMPL-24175 access control Tier 2 | not built (Tier 2 gateway, D52) | D52 |
| SIMPL-19992 webhook subscriptions | /webhooks, WebhookEventDispatcher | D24, D28, D29 |
| SIMPL-20067 latest content (UI) | download in SchemaDetailView | D16, D35 |
| SIMPL-20528, 20534 version numbers | simpl-schema-versioning | D3 |
| SIMPL-20686, 32801 automatic status | SchemaLifecycle | D7 |
| SIMPL-31098, 33537 federated search schema | schemaType SEARCH | D8, D20 |
| SIMPL-28815, 32497, 32797 | not built (out of scope, D2) | D2 |
