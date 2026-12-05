# Simpl-Open R4.1 real stack, phases 1, 2a and 2b (authority catalogue chain, provider side, consumer side)

Published images of the real Simpl-Open R4.1 components, not rebuilt. IAA, monitoring and logging are off.
Phase 1 is the authority-side catalogue chain. Phase 2a adds the provider side (EDC, adapter, SD tooling, validation,
schema sync, files). Phase 2b adds the consumer side (second EDC, consumer adapter, catalogue client backend and UI, contract consumption, router).

## Run

    cd simpl-demo/real-stack
    docker compose -p simpl-real up -d
    bash smoke/smoke.sh          # 44 checks, waits for the stack itself (up to 4 min), prints ALL CHECKS PASSED
    docker compose -p simpl-real down       # add -v to wipe data
    # optional graph store (not needed, see phase 2b): docker compose -p simpl-real --profile neo4j up -d

If `up -d` leaves containers in state Created (seen once), run it a second time.
The catalogue UI is at http://localhost:38100/ (no login).

Needs access to code.europa.eu:4567 (public, no login) and Docker Hub. Neo4j downloads apoc, gds and n10s on first start (GitHub,
needs internet; plugins are kept in the `neo4jplugins` volume).

## What runs

| Service | Image | Host port | Heap | Mem cap |
|---|---|---|---|---|
| postgres (db: fed_cat plus 4 for phase 2, from init/01-databases.sh) | postgres:16-alpine | 35432 | n/a | 256 MB |
| kafka (Redpanda, single node, no auth) | redpandadata/redpanda:v24.2.7 | 39092 | n/a | 512 MB |
| neo4j 5.26.27 with apoc, graph-data-science, n10s | neo4j:5.26.27 | 37474 http, 37687 bolt | 256 MB + 128 MB page cache | 768 MB |
| fuseki | secoresearch/fuseki:5.3.0 | 33030 | 256 MB | 512 MB |
| schema-manager 1.0.2 | .../schema-manager/schema-manager-be:1.0.2 | 38085 | -Xmx256m | 512 MB |
| federated-catalogue (fc-service) 1.1.1 | .../federated-catalogue/catalogue-be:1.1.1 | 38081 | -Xmx384m | 768 MB |
| catalogue-adapter (query mapper) 1.1.26 | .../catalogue-search/query-mapper-adapter-be:1.1.26 | 38084 | -Xmx256m | 512 MB |

Images live under `code.europa.eu:4567/simpl/simpl-open/`; the full paths are in docker-compose.yml.
Health endpoint on all three Simpl services is `/health` (not `/actuator/health`).
Measured memory (docker stats after the smoke test, 5 Dec 2026): about 4.2 GB for the 14 long-running containers of phases 1 and 2a
(the limits above are caps, not reservations; the Java apps sit near their cap because docker counts page cache).

## Auth, without IAA

- No token validation anywhere in this chain. The catalogue reads identity attributes from the `User-Attributes` header, for example
  `User-Attributes: ["DATA_PROVIDER_PUBLISHER"]` (ProvidedBySearchController.java:23 and SearchResultProcessingService.java around 140 to 160 at v1.1.1).
  Without the header it falls back to decoding an Authorization bearer JWT unverified (claim `identity_attributes`).
- Schema manager reads `realm_access.roles` from a JWT only via RoleUtil and does not enforce it on the endpoints used here. Calls without any token work.

## Environment values and where they come from

Plain env vars replace the OpenBao init container (federated-catalogue charts/templates/deployment.yaml:39-108 at v1.1.1).

Federated catalogue (config file: src/main/resources/application.yml at v1.1.1)

| Variable | Value | Source |
|---|---|---|
| SPRING_DATASOURCE_URL, _USERNAME, _PASSWORD | jdbc:postgresql://postgres:5432/fed_cat, postgres, postgres | application.yml:35-38 (URL hard-coded, relaxed binding overrides it) |
| GRAPHSTORE_URI / _USER / _PASSWORD | bolt://neo4j:7687, neo4j, neo12345 | application.yml:69-72; docker/.env password |
| SPRING_NEO4J_URI and _AUTHENTICATION_* | same | workaround, see PHASE1-LOG.md item 3 |
| KAFKA_BOOTSTRAP_SERVERS | kafka:9092 | application.yml:46 |
| SMS_URL | http://schema-manager:8085 | application.yml schema-manager.url |
| FC_CALLBACK_URL | http://federated-catalogue:8081 | application.yml schema-manager.callback-url |
| SCHEMA_MANAGER_SUBSCRIPTION_ENABLED | true | application.yml; registers a webhook at schema manager (confirmed in both logs) |
| QUALITY_SCORING_VALIDATE_ENABLED | true | must stay true, PHASE1-LOG.md item 2 |
| OTEL_SDK_DISABLED | true | application.yml otel.sdk.disabled |

Schema manager (src/main/resources/application.properties at v1.0.2)

| Variable | Value | Source |
|---|---|---|
| FUSEKI_BASE_URL | http://fuseki:3030 | application.properties:5 |
| ADMIN_USERNAME / ADMIN_PASSWORD | admin / admin1234 | application.properties:3-4; local/docker-compose.yml (fuseki ADMIN_PASSWORD) |
| NOTIFICATION_ENABLED | false | application.properties:21 (avoids apprise) |
| SEMANTIC_VALIDATION_ENABLED | false | application.properties:15 (avoids vocabulary manager) |
| EMAIL_ADDRESS | dummy | application.properties:33, has no default, boot needs a value |

Catalogue adapter (application.properties at v1.1.26)

| Variable | Value | Source |
|---|---|---|
| FEDERATED_CATALOOGUE_CLIENT_URL (sic, upstream typo) | http://federated-catalogue:8081 | application.properties:4 |
| OTEL_SDK_DISABLED | true | application.properties:5 |

All Spring services also get `JAVA_TOOL_OPTIONS=-Xmx...` (see table). Kafka and Postgres are exposed on the host for debugging only.

## Workarounds

1. QUALITY_SCORING_VALIDATE_ENABLED must be `true` although no quality scoring service exists (bean needed at boot).
2. SPRING_NEO4J_* needed in addition to GRAPHSTORE_*.
3. Redpanda stands in for Kafka (compose only; the catalogue only produces to topic score-request).
4. Neo4j plugins are fetched at first start from the internet.

## Smoke results (bash smoke/smoke.sh)

Health of the three services and Fuseki answers. Schema manager accepts the test shape
(`application-offeringShape.ttl`, copied from the schema-manager test resources at v1.0.2) and lists it. The catalogue answers
a Cypher `/query` (empty result) with the User-Attributes header. The adapter forwards quick and advanced search to the catalogue
(proof: with the catalogue stopped the adapter returns 500).
POST /schemas needs PascalCase `name`, `title`, `description`, `resourceType`, `schemaFile` as multipart.

## Phase 2a: provider side

Added to the same compose project. Same host port scheme (3xxxx). All Spring apps run with `-Xmx256m -Xss512k` (EDC `-Xmx320m`).

| Service | Image (tag) | Host port | Mem cap | Note |
|---|---|---|---|---|
| edc-provider | connector/connector-be:1.1.3 | 39193 management, 39194 DSP | 576 MB | own DB edc_provider |
| edc-adapter-provider | connector/edc-connector-adapter-be:1.19.2 | 38086 | 576 MB | profile `provider` |
| sd-tooling | resource-description-tooling/sd-tooling-be:1.31.0 | 38082 | 576 MB | |
| validation | metadata-description/validation/validation-be:1.21.1 | 38083 | 640 MB | |
| schema-sync-provider | schema-management/schema-manager/schema-sync-adapter-be:1.8.1 | 38087 | 640 MB | DB schema_sync_provider, Kafka |
| simpl-files | development/data1/simpl-files:1.4.0 (nginx) | 38088 | 64 MB | alias files.simpl.test |
| stubs | python:3.12-alpine plus stubs/stubs.py | 38090 | 64 MB | our code, see below |
| neo4j-init | neo4j:5.26.27 (one-shot) | | | n10s graph config |
| init-schemas | busybox (one-shot) | | | chown of the shared schema volume |
| bootstrap | curlimages/curl (one-shot) | | | demo shape to schema manager, SIMPL ontology to the catalogue |

Full image paths are in docker-compose.yml (prefix `code.europa.eu:4567/simpl/simpl-open/`).

### What the stubs answer (stubs/stubs.py, 80 lines, not part of Simpl-Open)

| Endpoint | Called by | Why | Source |
|---|---|---|---|
| POST /qualityscoring/validate | federated catalogue, on every SD publish | must return a JSON-LD sh:ValidationReport with mqr:hasProfileScore (score, threshold, label) | SelfDescriptionService.java:305, QualityScoringService.java at catalogue-be v1.1.1; QualityScoringRestClient.java |
| GET /tier1/v2/credentials/active, /keypairs/active, /ephemeralProof, /trustorAuthorities | any Feign client with Tier2ClientDefaultConfig (schema-sync-adapter, sd-tooling) | builds an mTLS keystore even for plain http targets; we serve a self-signed cert and key (stubs/demo-*.pem, generated with openssl, demo only) | OkHttpAuthenticationProviderAdapter.java lines 54, 133, 220 at simpl-http-client-lib v2.9.0; Tier2ClientDefaultConfig.java (data1 common-tier2) |
| GET /tier1/v2/participant, /identityAttributes | sd-tooling | participant id for the SD, dropdown data | AuthenticationProviderClient.java at sd-tooling-be v1.31.0 |
| POST /vcIssuerService/v1/credentials/issue | sd-tooling finalize | wraps the SD in an unsigned VC (proof type DemoStubSignature). FC has vc-signature verification off | VCIssuerClient.java, SignerServiceImpl.java at sd-tooling-be v1.31.0; application.yml:105 at catalogue-be v1.1.1 |
| POST/DELETE /v1/workflowDefinitions | sd-tooling, for template 13 (subType AO_PROCESSING) | asset orchestrator registration | AssetOrchestratorServiceImpl.java at sd-tooling-be v1.31.0 |

### Environment values, provider side

EDC (config via dotted env var names, exactly as the chart does: charts/templates/deployment.yaml:200-252 at connector-be v1.1.3; values from local/provider-config.properties at v1.1.3)

| Variable | Value | Source |
|---|---|---|
| web.http.port / management / protocol / control / public | 19191 / 19193 / 19194 / 19192 / 19291, paths /api /management /protocol /control /public | local/provider-config.properties:1-10 |
| edc.api.auth.key | password | local/provider-config.properties:12 (send as header X-Api-Key) |
| edc.participant.id, edc.ids.id, edc.component.id | provider, urn:connector:provider, provider | local/provider-config.properties:14,15,31 |
| edc.dsp.callback.address | http://edc-provider:19194/protocol | local/provider-config.properties:13 (container host name instead of localhost) |
| edc.datasource.default.* and edc.datasource.policy.* | jdbc:postgresql://postgres:5432/edc_provider, postgres, postgres | local/provider-config.properties:24-30 |
| edc.sql.schema.autocreate | true | local/provider-config.properties:26 |
| contractmanager.extension.enabled | false | local/provider-config.properties:33 (negotiation finalises on its own, local/README.MD) |
| mocked.agent.identity.attributes | base64 list with DATA_SEARCHER and CONSUMER | local/provider-config.properties:54 (read by IamExtension, replaces the call to the authentication provider) |
| edc.kafka.* | dummies, PLAINTEXT | local/provider-config.properties:60-62 (required by README, jars commented out in pom) |
| OTEL_JAVAAGENT_ENABLED | false | the image entrypoint loads the OpenTelemetry java agent (Dockerfile) |

edc-connector-adapter 1.19.2 (env names from charts/templates/deployment.yaml:100-190 at v1.19.2)

| Variable | Value | Source |
|---|---|---|
| SPRING_PROFILES_ACTIVE | provider | application.properties:7 |
| EDC_CONNECTOR_BASE_URL | http://edc-provider:19193 | application.properties:34 (management port) |
| EDC_CONNECTOR_TIER2_BASE_URL | http://edc-provider:19194 | application-provider.properties:15, becomes simpl:providerEndpointURL in the SD |
| EDC_CONNECTOR_PARTICIPANT_ID | provider | application-provider.properties:11 |
| FEDERATED_CATALOGUE_TIER2_GATEWAY_URI, _PATH_PREFIX | http://federated-catalogue:8081, empty | application.properties:41,43 |
| WEB_MVC_BEARER_TOKEN_REQUIRED | false | application.properties:69 |

sd-tooling 1.31.0 (application.properties at v1.31.0)

| Variable | Value | Source |
|---|---|---|
| WEB_MVC_BEARER_TOKEN_REQUIRED | false | :87 (the Authorization header must still be present, it is a required request header; any well-formed JWT works) |
| CONNECTOR_ADAPTER_SERVICE_URL | http://edc-adapter-provider:8080 | :103 |
| SCHEMA_SYNC_ADAPTER_SERVICE_URL | http://schema-sync-provider:8080 | :106 |
| SCHEMA_SYNC_SERVICE_REPOSITORY_PATH | /home/simpluser/data/schemas, shared volume `schemas` (read only here) | :29, chart volume data-storage |
| VALIDATION_SERVICE_URL | http://validation:8080 | :109 |
| AUTHENTICATION_PROVIDER_SERVICE_URL | http://stubs:8080 | :100 |
| VC_ISSUER_SERVICE_URL, _API_KEY, _CLIENT_ID | http://stubs:8080/vcIssuerService, demo, demo | :112, :114, :116; SignerServiceImpl.java (@Value vc-issuer.*) |
| ASSET_ORCHESTRATOR_SERVICE_URL | http://stubs:8080 | :97 |
| FEDERATED_CATALOGUE_TIER2_GATEWAY_URL, _PATH_PREFIX | http://federated-catalogue:8081, empty | :58, :61 |

schema-sync-adapter 1.8.1 (application.properties and chart at v1.8.1)

| Variable | Value | Source |
|---|---|---|
| SPRING_DATASOURCE_MAIN_JDBC_URL / _USERNAME / _PASSWORD | jdbc:postgresql://postgres:5432/schema_sync_provider, postgres, postgres | application.properties:38 |
| KAFKA_BOOTSTRAP_SERVERS, KAFKA_CONSUMER_GROUP_ID, KAFKA_TOPIC_PROCESS_SCHEMA_EVENT | kafka:9092, schema-sync-adapter-provider, same name | chart values.yaml:124-133 |
| KAFKA_AUTH_TYPE | NONE (enum NONE, SASL_PLAINTEXT, SASL_SSL, SSL) | KafkaProperties.AuthType |
| KAFKA_FATAL_IF_BROKER_NOT_AVAILABLE | false | chart values.yaml:131 |
| SCHEMA_MANAGER_TIER2_GATEWAY_URL, _PATH_PREFIX | http://schema-manager:8085, empty | application.properties:85, :87 |
| WEBHOOK_REGISTRATION_TARGET_URL | http://schema-sync-provider:8080 | application.properties:94 (schema manager gets the webhook .../v1/schemas/events) |
| JOB_SYNC_SCHEMA_MANAGER_INITIAL_DELAY_SECONDS, _INTERVAL_SECONDS | 10, 60 | chart values.yaml:70-72 (defaults 30 and 900) |
| SCHEMA_SYNC_SERVICE_REPOSITORY_PATH | /home/simpluser/data/schemas | chart values.yaml:61 |
| AUTHENTICATION_PROVIDER_SERVICE_URL | http://stubs:8080 | application.properties:127 |

Federated catalogue gets one more value in phase 2a: QUALITY_SCORING_URL=http://stubs:8080 (application.yml:155 at v1.1.1).

### The demo self-description

The shape is the one from phase 1 (ApplicationOffering, copied from schema-manager test resources at v1.0.2). The SD is built by
`smoke/make_payload.py` as a v1 /finalized payload: sdJson plus properties.resourceAddress with templateId 13
(PROVIDER_HOSTED_MANUAL, subType AO_PROCESSING). Contract clause documents are served by simpl-files
(http://files.simpl.test/static/pdf/..., the alias exists because the shape pattern for dcterms:source wants a dotted host name).
Flow: `POST sd-tooling /v1/selfDescriptions/finalized?schemaId=ApplicationOffering` (registers asset, two policies and a contract
definition in the provider EDC, computes the document hashes, validates against the synced shape through validation-be, signs through
the stub) then `POST sd-tooling /v1/selfDescriptions/publications` (to the federated catalogue through the tier2 client).
Search needs the identity attribute CONSUMER, because the demo access policy has assignee CONSUMER and action search:
`curl -H 'User-Attributes: ["CONSUMER"]' 'localhost:38084/selfDescriptions?searchString=Demo%20application%20offering'`.

## Workarounds, phase 2a (details and causes in PHASE2-LOG.md)

5. `KAFKA_AUTH_TYPE=NONE` for the schema-sync-adapter (the feasibility note had a different value for another service).
6. The tier2 Feign client needs an mTLS keystore even for http targets: the stubs serve a self-signed key pair.
7. The federated catalogue rejects every SD until the SIMPL ontology is loaded into it (bootstrap step).
8. SD tooling `finalized` is not atomic: it registers the EDC asset before validation, so every failed attempt leaves an orphan asset.
9. n10s graph config is initialised in an init step. It was not needed for publish or search at v1.1.1 (see PHASE2-LOG.md).

## Phase 2b: consumer side

Same compose project. Neo4j is no longer started by default (profile `neo4j`), see PHASE2-LOG.md item 20.

| Service | Image (tag) | Host port | Mem cap | Note |
|---|---|---|---|---|
| edc-consumer | connector/connector-be:1.1.3 | 49193 management, 49194 DSP | 576 MB | own DB edc_consumer, participant `consumer` |
| edc-adapter-consumer | connector/edc-connector-adapter-be:1.19.2 | 48086 | 576 MB | profile `consumer`, Kafka |
| contract-consumption | resource-consumption/contract-consumption-adapter-be:1.25.1 | 48089 | 512 MB | |
| catalogue-client-be (advanced search) | catalogue-search/catalogue-client-be:1.27.0 | 48090 | 512 MB | |
| catalogue-ui (Astro SSR) | catalogue-search/catalogue-client-fe:2.10.1 | via router | 256 MB | shares the router's network namespace |
| router (nginx) | nginx:1.27-alpine | 38100 | 32 MB | the only entry point for the UI |

The consumer reuses the provider's schema-sync-adapter (one shared `schemas` volume, read only for catalogue-client-be), the validation
service and the stubs. A second schema-sync-adapter (DB schema_sync_consumer exists, unused) is not needed: catalogue-client-be only reads
the shape files, and contract-consumption only calls validation-be.

### Router (router/nginx.conf), stands in for tier1-gateway

Listens on 38100. `/` goes to the catalogue UI (127.0.0.1:4321), `/api/search/` to catalogue-client-be, `/api/consumption/` to contract-consumption.
On the two API paths it sets `User-Attributes: ["CONSUMER"]` and `Authorization: Bearer <unsigned JWT with identity_attributes ["CONSUMER"]>`.
Both are needed: catalogue-client-be forwards only the Authorization header to the catalogue adapter, so the identity attribute reaches the
catalogue as the decoded `identity_attributes` claim (the User-Attributes header does not survive that hop). The UI also has its own server-side
routes under `/api/...` (schemas, userinfo, ...) that call the PUBLIC_*_URL values. Those values are `http://localhost:38100/...` so that the
browser (host) and the UI server (container) use the same url; this works because catalogue-ui runs with `network_mode: service:router`.

### Environment values, consumer side

EDC consumer: identical to the provider EDC (table above) with these differences: `edc.participant.id=consumer`, `edc.ids.id=urn:connector:consumer`,
`edc.component.id=consumer`, DB `edc_consumer`, dsp callback `http://edc-consumer:19194/protocol` (local/consumer-config.properties:1-18, :43 at connector-be v1.1.3).
`mocked.agent.identity.attributes` is the same base64 list (DATA_SEARCHER, CONSUMER) as local/consumer-config.properties:43.
`transfer.extension.enabled=false` (the local file has true plus a dagster url; we do not need the external app).

edc-connector-adapter 1.19.2, profile consumer (application-consumer.properties and chart deployment.yaml:100-190 at v1.19.2)

| Variable | Value | Source |
|---|---|---|
| SPRING_PROFILES_ACTIVE | consumer | application.properties:7 |
| EDC_CONNECTOR_BASE_URL | http://edc-consumer:19193 | application.properties:34 |
| EDC_CONNECTOR_API_KEY_VALUE | password | application-consumer.properties:9, chart deployment.yaml:137 (must equal edc.api.auth.key) |
| SPRING_KAFKA_BOOTSTRAP_SERVERS | kafka:9092 | application-consumer.properties:16, chart :181 |
| KAFKA_AUTH_TYPE | empty (blank means no auth) | application-consumer.properties:42 (the file default SASL_PLAINTEXT is wrong here) |
| KAFKA_AUTH_SASL_USERNAME / _PASSWORD | dummy / dummy | application-consumer.properties:46-48 and chart :148-151; the placeholder must resolve even without SASL, see PHASE2-LOG.md item 17 |
| KAFKA_FATAL_IF_BROKER_NOT_AVAILABLE | false | application-consumer.properties:39 (the broker exists, set false anyway) |
| WEB_MVC_BEARER_TOKEN_REQUIRED | false | application.properties:69 |

contract-consumption-adapter 1.25.1 (application.properties at v1.25.1)

| Variable | Value | Source |
|---|---|---|
| WEB_MVC_BEARER_TOKEN_REQUIRED | false | :50 (the Authorization header is still needed, the router adds it) |
| CONNECTOR_ADAPTER_SERVICE_URL | http://edc-adapter-consumer:8080 | :76 |
| VALIDATION_SERVICE_URL | http://validation:8080 | :78 (validates the AppLogic resource address of a transfer) |

catalogue-client-be 1.27.0 (application.properties at v1.27.0)

| Variable | Value | Source |
|---|---|---|
| WEB_MVC_BEARER_TOKEN_REQUIRED | false | :22 |
| CATALOGUE_ADAPTER_TIER2_GATEWAY_URL, _PATH_PREFIX | http://catalogue-adapter:8084, empty | :50, :53 |
| FEDERATED_CATALOGUE_TIER2_GATEWAY_URL, _PATH_PREFIX | http://federated-catalogue:8081, empty | :61, :64 |
| SCHEMA_MANAGER_TIER2_GATEWAY_URL, _PATH_PREFIX | http://schema-manager:8085, empty | :71, :73 |
| AUTHENTICATION_PROVIDER_SERVICE_URL | http://stubs:8080 | :80 |
| SCHEMA_SYNC_ADAPTER_SERVICE_URL | http://schema-sync-provider:8080 | :82 |
| SCHEMA_SYNC_SERVICE_REPOSITORY_PATH | /home/simpluser/data/schemas (shared volume, read only) | :42 |

catalogue-client-fe 2.10.1 (.env.example, src/util/getEnv.ts, Dockerfile at v2.10.1): all `PUBLIC_*` are read from the container environment at runtime.
`PUBLIC_AUTH_KEYCLOAK_SERVER_URL`, `_REALM`, `_CLIENT_ID` empty (login off, `/api/userinfo` then answers 401, which is expected),
`PUBLIC_SEARCH_API_URL=http://localhost:38100/api/search`, `PUBLIC_SEARCH_API_VERSION=v1`,
`PUBLIC_CONTRACT_CONSUMPTION_API_URL=http://localhost:38100/api/consumption`, `PUBLIC_CONTRACT_CONSUMPTION_API_VERSION=v1`,
`PUBLIC_AGENT_TYPE=consumer`, `USE_MOCK_APIS=false`. Node 22, port 4321.

### How to run the proof

    bash smoke/smoke.sh        # 44 checks; the last line before the verdict is RESULT with the ids
    cat smoke/last-run.txt     # output of the last clean-start run
    smoke/ui-search.png        # screenshot of the UI search (Playwright, venv /private/tmp/pwvenv, skipped when absent)

(a) Advanced search: `POST localhost:38100/api/search/v1/selfDescriptions/advanced` with
`{"simpl:GeneralServiceProperties":{"name":"Demo application offering"}}` finds the offering (catalogue-client-be to catalogue adapter to federated catalogue).
(b) UI: Playwright opens `http://localhost:38100/`, types the name in the quick search, expects "1 result".
(c) Negotiation, through contract-consumption (the real UI path), not the EDC fallback:
`POST /api/consumption/v1/connectorCatalog/assets` and `POST /api/consumption/v1/contracts` with
`{"assetId":..,"contractDefinitionId":..,"providerEndpoint":"http://edc-provider:19194"}`, then `GET /api/consumption/v1/contracts/{id}` until FINALIZED.
The provider side is checked on the provider EDC management API (`contractnegotiations/request`, `contractagreements/{id}`).
A transfer follows with `POST /api/consumption/v1/transfers` (templateId 13, dataDestination type `AppLogic`, `consumerEmail`, `emailEncryptionKey` of 32 characters);
the consumer transfer reaches COMPLETED and the provider one DEPROVISIONED.

Result of the clean-start run (5 Dec 2026): negotiation 5ece669a-2d47-4755-9451-e465c032688f FINALIZED on the consumer EDC, provider negotiation
e1038773-b1ac-4b3b-9898-f9de4799a5f4 FINALIZED, agreement 2909a569-039b-4476-a1dc-41553a1f585c on both, transfer f1e6a7c4-0fd1-4358-98e3-9db5d9d50c1f COMPLETED.
Ids change on every run. Every run adds one negotiation and one transfer; no orphans.

### Memory

Whole stack, 19 long-running containers, no Neo4j: 5.3 GB (`smoke/docker-stats.txt`, taken right after the smoke run). Neo4j would add about 0.6 GB.

## Phase 3: one participant story (Onboarding build, real stack, Off-boarding build)

    bash demo/clean-start.sh        # about 3 minutes: demo-onboarding, demo-offboarding and simpl-real from zero, ends with the phase 2 smoke
    bash demo/run-story.sh          # about 3 minutes, prints every step, 54 or more PASS lines, ends with STORY PASSED
    bash smoke/smoke.sh story       # the phase 1 to 2b checks, then the story (56 story checks)

Needs the factory build images already present (nothing is rebuilt) and the factory builds in `../builds/{onboarding,offboarding}` (ports +20000: Onboarding API 28396, Keycloak 28393;
Off-boarding API 28486, Keycloak 28483, stubs 28480, agents 28481). Memory about 7.6 GiB for the three projects. The story can be re-run on the same stacks (new organisations each time).
After a story the EDCs run with the story's identity (`.env`), the story's provider is off-boarded and the phase 2b negotiation checks of the smoke test are expected to fail until `demo/clean-start.sh`.

The story: 1. Onboarding: provider and consumer organisations apply, notary1 assigns identity attributes and approves; the `participantId` is the identity.
2. Link: the Off-boarding stubs are programmed for the two ids, the EDCs get the ids and use the participant registry (`glue/registry.py`, port 38091) instead of
`mocked.agent.identity.attributes`. 3. Real stack: provider publishes (SD, EDC asset, catalogue), consumer searches, negotiates, transfers; a gated offering shows identity attributes at work.
4. Off-boarding: attempt 1 STOPPED (agreements and published offering, counts read from the real EDC and catalogue), the provider revokes its SD and the agreements are recorded as ended,
attempt 2 COMPLETED, repeat gives 409. 5. Effect: registry answers `[]` for the provider, then catalogue, negotiation, transfer and self-negotiation tests; results are in PHASE3-LOG.md (F3).

| Part | Real | Simulated |
|---|---|---|
| Onboarding (applicant, notary, approval, participant id, attributes) | the factory build | its Identity Provider, Security Attributes Provider, Users and Roles stubs |
| Participant registry for the EDCs | our glue, reads the Onboarding API and the Off-boarding Identity Provider status live | stands in for the Tier 1 authentication provider |
| Provider, consumer, EDCs, catalogue, SD tooling, DSP, negotiation, transfer | Simpl-Open R4.1 as in phase 2 | signature and quality scoring stubs (phase 2) |
| Off-boarding (checks, status moves, credential revoke, notification) | the factory build | Identity Provider, Contract Manager agent, Catalogue count, Users and Roles, Onboarding users neighbours (WireMock), programmed by the glue |
| The counts the checks read | computed from the real provider EDC and the real federated catalogue | the Contract Manager ledger that ends agreements (EDC 1.1.3 cannot), the answerer is WireMock |
| Gated offering (contract policy needs attribute CONSUMER) | policy evaluated by the real EDC function | registered by the glue straight in the EDC |

Files: `demo/run-story.py` (story), `demo/run-story.sh`, `demo/clean-start.sh`, `glue/registry.py`, compose changes (`registry`, `PROVIDER_ID`, `CONSUMER_ID`, `*_ATTRS`, `*_AUTH_URL`, read from `.env`), `stubs/stubs.py`
(provider id from the registry), `smoke/make_payload.py` (assigner from `PROVIDER_ID`). Findings, failures and the phase 4 estimate: PHASE3-LOG.md.

## Left for later phases

Phase 4: captioned video through the UIs (estimate in PHASE3-LOG.md).
