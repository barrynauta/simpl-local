# Phase 2a and 2b log: provider side, consumer side (2b starts at item 17)

Each failure, its cause, the fix, and what it says about the install guide. Source refs are at the pinned tags, read with git show.
Phase 2a needed no more than two fixes per component, so no fallback was used for the components. The SD path is the real one
(SD tooling creates the SD), not prepared JSON-LD. Two things are stand-ins: the signature (stub) and quality scoring (stub).

## Findings that matter for the install guide

1. **EDC boots from dotted environment variable names.** The chart sets `web.http.port` and friends as env vars with dots
   (connector-be v1.1.3 charts/templates/deployment.yaml:200-252). Docker compose accepts such names. No properties file needed.
   The image entrypoint loads the OpenTelemetry java agent, so set `OTEL_JAVAAGENT_ENABLED=false` (Dockerfile). EDC was ready in 10 s
   with `mocked.agent.identity.attributes` copied from local/provider-config.properties:54. Postgres tables are auto-created.

2. **schema-sync-adapter: KAFKA_AUTH_TYPE value.** The feasibility note said any value other than SASL_PLAINTEXT is plain, with
   `DO_NOT_USE_THIS_TYPE`. For this service the value is bound to an enum (`KafkaProperties$AuthType`: NONE, SASL_PLAINTEXT,
   SASL_SSL, SSL) and boot fails with "No enum constant ...DO_NOT_USE_THIS_TYPE". Fix: `NONE`. Guide impact: the Kafka auth value is
   per service, do not copy it between services.

3. **Tier2 Feign client needs a certificate and key, even for plain http targets (big one).** schema-sync-adapter and sd-tooling call
   other services through `Tier2ClientDefaultConfig` (data1 common-tier2). It builds an OkHttp client with an mTLS key store that it
   fetches from the authentication provider: `GET tier1/v2/credentials/active` (JSON field `content`, PEM chain),
   `GET tier1/v2/keypairs/active` (`privateKey`, PEM), `GET tier1/v2/trustorAuthorities` (optional) and `GET tier1/v2/ephemeralProof`
   (`proof`). Source: OkHttpAuthenticationProviderAdapter.java lines 54, 133, 220 at simpl-http-client-lib v2.9.0.
   Symptom 1: NPE `JsonObject.get(...) is null` in getPrivateKey (the stub answered 404 JSON). Symptom 2 after serving the key pair:
   "Failed to load ephemeral proof" then `NoSuchElementException` in SyncSchemaManagerJob. Fix: the stub serves a self-signed
   certificate and key (stubs/demo-*.pem) and a fixed proof. The ephemeral proof is also POSTed to the peer URL, which returns 404 on
   our plain targets, and that is tolerated ("ephemeral proof send status: 404").
   The feasibility report said these services only decode a JWT. That holds for incoming calls (BearerTokenFilter) but not for these
   outgoing tier2 calls. The same applies in phase 2b to everything that calls the federated catalogue or schema manager through a tier2 client.
   Guide impact: the "IAA off" story is incomplete without a statement that an authentication provider answering these four
   endpoints is still required.

4. **sd-tooling: the Authorization header is mandatory even with the bearer filter off.** `WEB_MVC_BEARER_TOKEN_REQUIRED=false` stops
   JWT checking, but ConnectorAdapterClient and AuthenticationProviderClient declare `@RequestHeader("Authorization")` as required
   (ConnectorAdapterClient.java, AuthenticationProviderClient.java at v1.31.0). Without a header the call fails before reaching the
   filter. Any well-formed `Bearer <jwt>` works (smoke.sh builds an unsigned one).

5. **sd-tooling needs the authentication provider for the participant id.** SDServiceImpl.setParticipantId calls
   `GET /tier1/v2/participant` and puts `id` into `simpl:providedBy`. The stub returns `{"id":"demo-provider"}`.

6. **Asset orchestrator is called for every AO_PROCESSING template.** Resource address templates 11, 12, 13 (all application
   templates at v1.31.0) have subType AO_PROCESSING, so `registerWorkflow` POSTs `/v1/workflowDefinitions` to
   ASSET_ORCHESTRATOR_SERVICE_URL (AssetOrchestratorServiceImpl.java isRegistrable). Symptom: 404 from the stub. Fix: the stub
   answers 200 on POST and DELETE. Data templates (5, 7, 8, 9, 10) do not trigger it.

7. **Contract clause hashes are computed by downloading the documents.** HashServiceImpl hashes the files behind `dcterms:source`
   (hash-config.yml). Documents come from simpl-files (nginx, static/pdf). The shape pattern for `dcterms:source` requires a host
   name with a dot, so `http://simpl-files/...` was rejected ("Value does not match pattern ..."). Fix: network alias
   `files.simpl.test` on the simpl-files service. Guide impact: contract clause URLs must be dotted host names reachable from sd-tooling.
   (simpl-files serves on port 80 inside the container, nginx.conf at 1.4.0, so the host mapping is 38088:80.)

8. **The only data-offering shape in the repos is stale.** validation-be v1.21.1 test resources hold `sd-data-shape-valid.ttl`. Schema
   manager 1.0.2 rejects it: first for missing prefixes (VERROR_0A_PREFIX_DCTERMS, _SCHEMA), then for missing identifier, version and
   sharingMethodId properties (VERROR_4A_GSP_*), then for the billing schema shape (VERROR_4A_BS_*). I stopped after three
   attempts and used the shape from phase 1, ApplicationOffering, so the demo offering is an application offering, not a data
   offering. A data shape that schema manager 1.0.2 accepts would have to be derived from the application shape.
   Source of the current shapes: sdtooling-sd-schemas-utils (resource-description-schemas), the file in ontology/ and
   yaml2shape/ differs per tag (v1.9.0 has yaml2ontology/, v1.17.0 and later have ontology/).

9. **SD validation details found while building the payload** (each came as a 400 "Invalid SD Json" from sd-tooling, with the field
   name in the issue list): `dcat:format` must be typed `xsd:anyURI`; `simpl:slaAgreementsEntry` needs `dcterms:type`;
   `dcterms:source` needs the dotted host (item 7); `simpl:offeringType`, `simpl:sharingMethodId`, `dcterms:identifier`,
   `schema:version`, `simpl:providedBy` must be present as empty strings (sd-tooling fills them); `simpl:edcRegistration` and
   `simpl:edcConnector` are added by the connector adapter (do not send them). The working payload is smoke/make_payload.py.

10. **`finalized` is not atomic.** sd-tooling registers asset, two policies and a contract definition in the EDC (step
    `connectorAdapterService.registerV2`) before it validates the SD against the shape (EnrichServiceImpl.java enrichAndValidateV3,
    last statement). Every validation failure therefore leaves an orphan EDC asset and contract definition. I hit this 4 times
    and cleaned up by hand with DELETE on /management/v3/contractdefinitions/{id} and /assets/{id}. Worth a bug report: Medium
    (data pollution in the provider EDC catalogue, visible to consumers, grows with every failed publish attempt).

11. **The federated catalogue rejects every SD until the SIMPL ontology is loaded into it.** Publish returned
    404 `Schema with id http://w3id.org/gaia-x/simpl# was not found` (SchemaStoreImpl.java:247, called from
    OntologyVerificationService.java:39, id from `federated-catalogue.simpl.ontologyName`, application.yml:110 at catalogue-be v1.1.1).
    The webhook from schema manager only delivers the SHACL shape (WebhookService.java), not the ontology. Fix: `POST /schemas` to the
    catalogue with `smoke/simpl_ontology.ttl` (from sdtooling-sd-schemas-utils v1.18.1 ontology/simpl_ontology_generated.ttl),
    now part of the bootstrap container. Guide impact: the ontology load is an undocumented authority bootstrap step.

12. **Unsigned VC is accepted, quality scoring stub is enough.** With vc-signature verification off (application.yml:105 at v1.1.1)
    the FC accepts the stub-signed VC. The quality scoring stub returns one sh:ValidationReport with a profile score (weighted 1.0,
    threshold 0.5, status PASSED, no dimensions, no rules); the publish response then carries
    `qualityAssessment.overall.classification = "Demo"`. The SD tooling publish path goes through the tier2 client (item 3), so the
    fallback "publish straight to the catalogue" was not needed.

13. **Search visibility follows the access policy.** The quick search through the catalogue adapter returned 0 with
    `User-Attributes: ["DATA_PROVIDER_PUBLISHER"]` and 1 with `["CONSUMER"]`. The demo access policy gives action
    `http://simpl.eu/odrl/actions/search` to assignee `CONSUMER`. So the demo router in phase 2b must send CONSUMER (or the
    attribute the access policy names) for the consumer-side user.

14. **n10s graph config.** `n10s.graphconfig.show()` was empty after phase 1. GraphDbConfig.java:44 would init it, but the class has no
    `@Configuration` or `@Component` (GraphDbConfig.java at v1.1.1), so it never runs. A one-shot `neo4j-init` container now runs the
    same two statements (graphconfig.init and the unique-uri constraint). Observation: SD publish, quick search and empty-filter
    advanced search all worked before the init, and after it the graph still holds only the `_GraphConfig` node. Search is served
    from the Postgres table `sdfiles` (SelfDescriptionDaoImpl.selectActiveContentByQuickSearch). So at v1.1.1 the graph store is
    not on the publish path, and Neo4j (about 600 MB) looks unnecessary for these flows. To confirm: a filtered advanced search
    (with properties) in phase 2b, which may use the graph. Not tested yet.

15. **Jena "Content is not allowed in prolog" is harmless.** It appears at the first FC scheduler run and again at ontology upload
    (RDF/XML parse attempt before turtle). The ontology loads, SDs publish.

16. **Memory.** After the smoke test the 14 long-running containers use about 4.2 GB (docker stats). The Java apps run close to their
    caps because docker counts page cache; limits were raised for validation and schema-sync (640 MB), sd-tooling and the adapter
    (576 MB) after seeing 447 of 448 and 505 of 512 MB.

## Not failures, but easy to trip over

- Docker compose does not recreate a container when only a bind-mounted file changes. After editing stubs/stubs.py run
  `docker restart simpl-real-stubs-1`.
- `docker logs --since` plus a timeout loop is the reliable way to wait for a restarted JVM; plain `docker logs` also shows the previous run.
- schema-sync-adapter has two ways to fill its volume: the webhook plus Kafka event, and the periodic job (JOB_SYNC_* variables).
  Both were seen working (event origin INTERNAL processed, file written in the first minute).
- Every `finalized` call that passes creates a new EDC asset. smoke.sh checks for an existing published offering first, so re-runs do not pile up assets.
- The EDC catalogue test is a DSP catalog request from the provider to itself (management API `catalog/request`, counterPartyAddress
  http://edc-provider:19194/protocol). This exercises the DSP endpoint, the mocked identity attributes and the access policy evaluation.
  A real consumer connector is phase 2b.


# Phase 2b: consumer side

Four fixes in total. No fallback was needed: negotiation ran through contract-consumption (the UI path), not the EDC fallback.

17. **edc-connector-adapter (consumer profile) needs SASL placeholders even without SASL.** Boot failed with
    `Could not resolve placeholder 'kafka.auth.sasl.username'` in kafkaConfig. application-consumer.properties comments the two properties
    out ("moved in vault"), so without the OpenBao init they have no value. Fix: `KAFKA_AUTH_SASL_USERNAME=dummy` and `_PASSWORD=dummy`,
    `KAFKA_AUTH_TYPE` empty (the file says blank means no auth), `KAFKA_FATAL_IF_BROKER_NOT_AVAILABLE=false`. Here the Kafka auth
    value is yet another variant (blank), after NONE for the schema-sync-adapter and the feasibility note's DO_NOT_USE_THIS_TYPE.
    Guide impact: three Kafka-auth conventions in one release.

18. **The catalogue UI calls its own PUBLIC_* urls from the server side too.** First start: the UI loaded but `/api/schemas` answered 503
    (ECONNREFUSED 127.0.0.1:38100). The Astro app has server routes (`src/pages/api/...`) that proxy to PUBLIC_SEARCH_API_URL and
    PUBLIC_CONTRACT_CONSUMPTION_API_URL, and the same values are handed to the browser as `window.envVars`. In a real install both sides
    use the public tier1-gateway name. Fix: catalogue-ui runs with `network_mode: service:router` and the router listens on 38100, so
    `http://localhost:38100` works from the host browser and from inside the UI container. `/api/userinfo` answers 401 with Keycloak off, and
    the UI does not mind. Guide impact: PUBLIC_* urls must be reachable from the UI pod itself, not only from the browser.

19. **Identity attribute has to travel as a JWT claim between catalogue-client-be and the catalogue adapter.** The router sends both
    `User-Attributes: ["CONSUMER"]` and `Authorization: Bearer <unsigned jwt, identity_attributes ["CONSUMER"]>`. Search works with both; the
    adapter reads the claim when the header is absent (phase 1 finding). Without a bearer, catalogue-client-be and contract-consumption refuse
    the call (required header, same as item 4). No other IAA call was needed on the consumer side: the tier2 clients of catalogue-client-be
    (catalogue adapter, federated catalogue, schema manager) did not need the mTLS keystore stub as used in item 3. The stubs are only called
    for AUTHENTICATION_PROVIDER_SERVICE_URL (never hit in these flows).

20. **Neo4j is not needed.** With the `neo4j` and `neo4j-init` services behind a compose profile and removed from the federated catalogue's
    `depends_on`, the whole proof passed from a clean start: publish, quick search, advanced search with a property filter
    (`simpl:GeneralServiceProperties.name`), UI, negotiation, transfer. The catalogue boots even though SPRING_NEO4J_URI points to a host that
    does not exist (the driver connects lazily). The only thing that breaks is the Cypher endpoint `POST /query` of the catalogue (500), which
    smoke.sh now only tests when Neo4j runs. Confirms the phase 2a suspicion (item 14): search is served from Postgres at v1.1.1. Saves 0.6 GB.
    Caveat: the property filter used here is a simple one; filters with numeric ranges or `minimumScore` were not tried
    (`{"minimumScore":0.5}` alone returns 400 from the adapter, so the request format needs a type node as well).

21. **Contract negotiation works end to end with the contract manager off.** `contractmanager.extension.enabled=false` on both EDCs and the
    negotiation finalises by itself: consumer negotiation FINALIZED within seconds, provider negotiation FINALIZED with the same
    `contractAgreementId`. The offer id from contract-consumption is `contractDefinitionId:assetId|<def id>:<asset id>`. The request needs the
    provider's DSP base url in `providerEndpoint` (`http://edc-provider:19194`, the adapter appends `/protocol`), the asset id and the contract
    definition id; the UI gets both from the catalogue search result (the SD holds them in the edcRegistration data). Policy shown in the offer:
    `deletion equal after_use`. The access policy for search is separate (assignee CONSUMER, item 13).

22. **Transfer path exists and completes, for the AppLogic template only.** `POST /v1/transfers` on contract-consumption validates the
    resource address against template 13 (via validation-be): `type` must be `AppLogic`, `consumerEmail` and `emailEncryptionKey`
    (at least 32 characters) are required, else 400 with the missing fields. The EDC transfer type becomes `AppLogic-PUSH`. Consumer transfer
    COMPLETED, provider transfer DEPROVISIONED. Nothing is delivered anywhere (no data plane target for AppLogic in this stack); the process
    state is what is proven. A real data transfer (HttpData, Kafka) would need an offering with such a template and a sink.

23. **Smoke race on first start (fixed in smoke.sh).** From a clean start the schema file `ApplicationOffering.ttl` reaches the shared
    volume up to a minute after the sync adapter first answers `/v1/schemas/ApplicationOffering/1` (the answer is fetched on demand from the schema
    manager, the file is written by the periodic job, JOB_SYNC interval 60 s). A smoke run in that window failed with 404 "schema metadata not found"
    from sd-tooling and 422 on publish. smoke.sh now waits for the file, the ontology and the adapters. Guide impact: a freshly installed provider
    cannot create an SD for up to one sync interval after the schema appears in the schema manager.

24. **Compose flake.** Once `docker compose up -d` returned while catalogue-client-be, router and catalogue-ui were left in state Created (not started).
    A second `up -d` started them. Not reproduced on the next two clean starts.

## Not failures, phase 2b

- The provider EDC contract-negotiation query does not filter on `contractAgreementId`; list and match in the script.
- Playwright selectors of the UI: `#quick-search-inpage` and `#quick-search-submit-button` (the toolbar search box on top is a different, disabled input).
- Memory without Neo4j: 5.3 GB for 19 containers (smoke/docker-stats.txt).
