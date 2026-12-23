# Simpl-Local

[![License](https://img.shields.io/github/license/barrynauta/simpl-local)](LICENSE)

A monorepo of **local-evaluation stacks for Simpl-Open components**, designed to prove component modularity by running each in isolation on a single 16 GB Mac (OrbStack or Docker Desktop). Each subdirectory is a self-contained scripts-and-documentation project that clones the relevant upstream source from [`code.europa.eu/simpl`](https://code.europa.eu/simpl) at build time, builds it, and runs it under Docker Compose against only the dependencies that component genuinely needs.

No upstream Simpl-Open source code is committed to this repo. Each stack's `start.sh` clones what it needs into a gitignored `repos/` directory; the demo stacks use the published images. The spec factory and its generated components, the requirements pages and the documentation drafts are this repo's own work.

## Spec factory: presentations

The [spec factory](./simpl-spec-factory/README.md) checks if specifications are good enough to build from, by letting AI agents test and build a component from them. A personal experiment, not commissioned by DG Connect or a Simpl contractor.

- **General deck:** [PowerPoint](./simpl-spec-factory/presentations/spec-factory.pptx) · [PDF](./simpl-spec-factory/presentations/spec-factory.pdf)
- **Simpl deck:** [PowerPoint](./simpl-spec-factory/presentations/spec-factory-simpl.pptx) · [PDF](./simpl-spec-factory/presentations/spec-factory-simpl.pdf), the question, the answer so far, the method applied to Simpl-Open and the results
- **In plain words:** [How the spec factory works](./simpl-spec-factory/HOW-IT-WORKS.md)
- **Run a generated component yourself:** [installation guide](./simpl-spec-factory/INSTALL.md), a `git clone` and one start command per component (Schema Manager, Off-boarding, Onboarding)

---

## Subprojects

| Folder | Component | Status | What it does |
|--------|-----------|--------|--------------|
| [`simpl-catalogue/`](./simpl-catalogue/README.md) | Federated Catalogue (`simpl-fc-service` + `simpl-catalogue-client` UI + `poc-gaia-edc` query-mapper-adapter) | Re-verified 2026-06-12: bruno 13/13 ✓ (incl. pinned advanced-search 500 + removed-Keycloak 501) — against May-era clones; upstream `main` has drifted (commits up to 2026-06-02/09) | Local catalogue with REST API, browser UI, and access-policy-aware search via QMA. Backed by Postgres + Neo4j. Full advanced search (`xfsc-advsearch-be`), full SD lifecycle, and contract negotiation are out of scope — see subproject README. |
| [`simpl-notification-service/`](./simpl-notification-service/README.md) | Notification Service | Process runs; **email path non-functional (re-verified empty 2026-05-15)** — the consumer config hardcoded `SASL_PLAINTEXT`/`PLAIN` and crashed against any plain broker. Upstream component **assessed FAIL** at that date (SMS-channel stub, Kafka transport disproportionate, hardcoded-SASL consumer; see subproject README). **Upstream release 2.7.0 (main, 2026-06-08) claims fixes for the cited defects**: SASL settings now env-configurable, SIMPL-28516 SMS silent data loss fixed, SIMPL-28045 DLT/DLQ handling fixed, full-message-body logging fixed. Local re-verification pending (`repos/` absent — run `./start.sh` to clone 2.7.0 and re-test). | Spring Boot Kafka consumer that *intends* to dispatch emails but cannot in any documented local configuration. Comes with Kafka, Kafka UI, and Mailpit for SMTP capture — Mailpit stays empty because the consumer crashes at startup. To watch the email path end-to-end including the schema-manager Mailinator-leak demonstration, use [`simpl-schema-manager/`](./simpl-schema-manager/README.md) with `./start.sh --with-notifications` (its broker is SASL-configured to satisfy the hardcoded consumer expectations). |
| [`simpl-orchestration/`](./simpl-orchestration/README.md) | Orchestration Platform (Dagster) | Demonstration stack — re-verified 2026-06-12: bruno 13/13 ✓, Dagster webserver healthy (UI on :3001). Note: `repos/` clones were absent; verified from existing images (re-tagged `simpl-orchestration-local-*` → `simpl-orchestration-*` after the folder rename) | Local Dagster-based orchestration stack with seed data and a Bruno collection for exploring the pipeline. |
| [`simpl-vocabulary-manager/`](./simpl-vocabulary-manager/README.md) | Vocabulary Manager + UI (`simpl-vocabulary-manager`, `simpl-vocabulary-manager-ui`) | Verified end-to-end 2026-06-12 incl. UI (health, seed, JWT-free upload 201, content roundtrip, UI render + proxy) | Spring Boot REST service + Vue 3 UI managing Turtle vocabularies (versioned uploads, external-vocabulary registration, semantic validation incl. bounded OWL reasoning). Single backing service: Apache Jena Fuseki on host port 3031 (clash-free next to the schema-manager stack); UI on 4323. **No auth machinery needed** — backend `JWT.decode()`s the Bearer token without signature verification; the UI's Keycloak switch is disabled via empty env-config values, with a planted long-lived `token` cookie carrying `GA_VOCABULARY_ADMIN` + `email` to open the role gates and feed the API client. UI pinned to branch `release-1.0.0` (upstream `main` is an empty stub); production builds bake base `/vocabulary-ui/`, overridden to `/` at image build. Internal deps resolve anonymously (Maven SDK + npm `@simpl/vue-components` from public code.europa.eu registries). |
| [`simpl-schema-manager/`](./simpl-schema-manager/README.md) | Schema Manager + UI (`simpl-schema-manager`, `simpl-schema-manager-ui`) | Re-verified 2026-06-12: bruno 14/14 ✓ (API, Fuseki 4/4 datasets, UI, proxy-auth, Kafka producer) — against mid-May clones; upstream `main` has drifted (commits to 2026-06-04). **Upstream notification recipient defaults to a public Mailinator inbox; every schema lifecycle event leaks audit trail there** (see subproject README) | Spring Boot REST service + Vue 3 UI managing JSON-LD/SHACL schemas, versions, and webhook subscribers. Comes with Apache Jena Fuseki (RDF triplestore), Kafka, and Kafka UI. Auto-creates four Fuseki datasets at boot. **Keycloak deliberately bypassed** via empty UI env vars (built-in `isAuthenticationEnabled()` switch) + nginx auth-header injection of a hand-crafted JWT (backend uses `JWT.decode()`, no signature verification). Mechanics in [`docs/schema-manager-bypass.md`](./simpl-schema-manager/docs/schema-manager-bypass.md). |
| [`simpl-edc/`](./simpl-edc/README.md) | EDC connector — two-agent (provider + consumer) | Verified end-to-end 2026-06-13: negotiation FINALIZED, MinioS3-PUSH transfer COMPLETED, file confirmed in consumer-bucket (needs Java 21 runtime — vendored Gaia-X S3 extension) | **The first two-agent stack**: two Simpl EDC connectors (same image, provider/consumer configs) driving a real DSP exchange — catalogue → contract negotiation → `MinioS3-PUSH` transfer of an object from `provider-bucket` to `consumer-bucket`. Backing: 2× Postgres + MinIO. **No auth machinery** — inherits upstream `local/` bypasses: hardcoded `mocked.agent.identity.attributes` (no Tier-1/Keycloak), `contractmanager.extension.enabled=false` (auto-finalize, no contract-manager mock), in-memory vault (no OpenBao), and `start.sh` flips `transfer.extension.enabled=false` (no Dagster callback). `start.sh` regenerates containerized configs from upstream (localhost→service-name) each run. First build ~10 min (EDC Maven tree). Design + wiring in [`docs/edc-two-agent-design.md`](./simpl-edc/docs/edc-two-agent-design.md). |
| [`simpl-contract/`](./simpl-contract/README.md) | Contract service (`contract` backend + `contract-ui` shell) | Verified 2026-06-26: backend health-green (Postgres + Kafka, env-driven `default` profile); UI **read path** renders a seeded agreement through nginx; **create-contract-data Kafka round-trip** green (`errorCode 0`, rendered HTML + SHA-256). **`contract-ui` is a non-integrated stub upstream** (copied Monitoring FE — `package.json` still `monitoring-reporting-fe`, `httpClient` never called, fake "Alexander WILLIAMS" header) — this stack adds the integration. | Spring Boot contract-establishment backend (R17 family) + React/Vite UI behind nginx. **Configurable auth switch** (`VITE_PUBLIC_AUTH_MODE`) added via a pull-safe `ui-overlay/` to disable Keycloak (contract-ui has no upstream switch and hardwires a remote sandbox + `localhost:3001` redirect). nginx injects the backend's `X-Api-Key` (OpenAPI `ApiKeyAuth`), keeping the secret out of the browser bundle. `ContractViewPage` overlay calls `GET /contract/v1/agreements/{id}`; `seed.sh` seeds data. A WireMock `catalogue-stub/` + `drive-create.sh` exercise the create-contract-data flow end to end. **Full create/sign is out of scope** — agreements persist only in the EDC-connector-driven *sign* flow (signer `/v1/documents/sign` + vc-issuer + wallet `/v1/wallets` + catalogue); `wallet-service` is develop-only and the shipped `stubs` service is stale (wrong signer path, no vc/wallet) → the component is **not independently runnable end to end**. Design in [`docs/architecture.md`](./simpl-contract/docs/architecture.md); upstream-stub findings in [`docs/contract-ui-stub-findings.md`](./simpl-contract/docs/contract-ui-stub-findings.md). |
| [`simpl-sd-tooling/`](./simpl-sd-tooling/README.md) | SD Tooling (`simpl-sd-ui` + `sdtooling-api-be` + `sdtooling-validation-api-be`) | Verified end-to-end 2026-07-06: 3 seeded schemas served, SHACL-driven 8-step wizard renders, full API authoring loop green (enrich → finalize/sign → publish) against one WireMock standing in for all peers | The Creation Wizard a provider uses to author, SHACL-validate, sign, and publish Self-Descriptions. Astro SSR UI (BFF pattern) + two Spring Boot backends, **no datastores at all** - schemas are static TTL/JSON pairs on a volume (replacing the schema-sync-adapter chain: Postgres + Kafka + IAA not needed). **No auth** (`WEB_MVC_BEARER_TOKEN_REQUIRED=false` + empty Keycloak env in the UI; validation-api has no security upstream at all). One WireMock stubs authentication-provider, connector-adapter (echoes the SD + injects the EDC fields the real adapter adds), asset-orchestrator, vc-issuer, catalogue-adapter, federated-catalogue, and the tier2 clients' mTLS keypair bootstrap (throwaway self-signed key, generated + gitignored). Upstream gotchas documented: `${env.PROJECT_RELEASE_VERSION}` poms, any-non-empty `USE_MOCK_APIS` enables UI mocks. |
| [`simpl-files/`](./simpl-files/README.md) | Simpl-Files (contract/SLA template server) | Verified standalone 2026-07-21: one nginx container, **zero dependencies**; `/status` UP and the contract-template JSON served | Stock nginx serving static contract/SLA templates (JSON + PDF, baked into the image) that a provider references by URL when authoring a Self-Description via SD-Tooling. **No auth, no datastore, no dependencies**: Docker `run` is the whole local form (the repo's Helm chart is the k8s / agent-embedded form; the shipped install/deployment guides are ignored, their `docker run` mounts the wrong path). Tier-2 Provider-Agent leaf, mis-listed as a flat "Mandatory Component" though only a provider needs it. |
| [`simpl-spec-factory/`](./simpl-spec-factory/README.md) | Spec factory: checks if specifications are good enough to build from, by letting AI agents test and build a component from them | Latest runs (December 2026), each judged against one fixed definition of good enough: Off-boarding run 7 (353 of 354 scenarios, own tests 99.5% line coverage), Onboarding run 6 (GOOD ENOUGH, 481 of 502 criteria), Schema Manager run 2 (GOOD ENOUGH, 171 of 188 criteria). Earlier: Vocabulary Manager run 14 (2026-11-23, 664 of 668 scenarios) | **Not an upstream stack**: a personal experiment. The generated components live on their own branches (`offboarding`, `onboarding-run2`, `schema-manager`); [run one yourself](./simpl-spec-factory/INSTALL.md) with `git clone` and `docker compose up`. Start with [How the spec factory works](./simpl-spec-factory/HOW-IT-WORKS.md) (plain words) or the [presentations](./simpl-spec-factory/presentations/README.md). Every gap in the specifications becomes a written decision with a question for its owner; tests and code are written by separate agents that never see each other's work. |
| [`requirements-poc/`](./requirements-poc/README.md) | Requirements publication proof of concept: ten Jira requirements items (L0 to user story) as readable, traceable pages | Built 2026-11-10 from the PSO export of the same ten items: 3 of 10 trace to a business process in Jira, 1 only from the public process page, 6 tagged as orphans | **Not an upstream stack**: a one-off counter proposal to the first publication attempt in `simpl/pso/jira-test-issues`, for internal PSO review. Start page, levels from the Development Handbook, a view per business process, an item table, a trace-gap check against the handbook linking rules, and a [proposal](./requirements-poc/proposal.md) with 11 requirements for the generator PSO will build. One page per item, named after the Jira key. |
| [`Requirements/`](./Requirements/README.md) | Simpl-Open requirements by business process: one folder per business process, its page is the L0 item with the L1 folders directly inside, plus the business process description and dynamic view | Built 2026-12-08 from the foundations `requirements` export (7 Dec 2026) and `business-processes`: 24 processes with requirements, 1876 items, 0 dead links; the non-functional L0 (SIMPL-10886) left out | **Not an upstream stack**: generated by [`tools/build-requirements/build.py`](./tools/build-requirements/README.md). Run it again after each export; it rebuilds `Requirements/` from scratch. |
| [`simpl-offboarding/`](./simpl-offboarding/README.md) | Off-boarding a participant: a new business process, written from scratch | Experiment of the AI mini-lab (4 Dec 2026) | **Not an upstream stack**: the process taken through the eight steps from business process to specifications; the specifications the spec factory builds Off-boarding from. |
| [`simpl-demo/`](./simpl-demo/README.md) | Demo stacks: one participant's life in a data space (join, publish, share, leave) through the real user interfaces | `real-stack/`: published R4.1 images (catalogue chain, provider and consumer side), smoke test 44 checks; `real-stack/full/`: the full R4.1 stack with IAA, shown in the [demo video](./simpl-demo/real-stack/demo/demo-full.mp4) (12 min, with voice: real Onboarding, factory-built Off-boarding run 7, one thread from the specifications); `builds/`: the factory-built Onboarding and Off-boarding used in the [earlier video](./simpl-demo/real-stack/demo/demo.mp4) (8 min, without IAA) | Published Simpl-Open R4.1 images, not rebuilt; the parts that are not R4.1 (factory builds, stubs, glue) are named in [`real-stack/README.md`](./simpl-demo/real-stack/README.md). |
| [`simpl-infrastructure/`](./simpl-infrastructure/README.md) | Infrastructure provisioning (`infrastructure-be`, `infrastructure-fe`) | Built and verified 2026-07-12 | Backend for deployment scripts, provisioner templates and cloud environments, plus the React UI, with Postgres and Kafka. The external provisioner it talks to is not part of the stack. |
| [`simpl-infrastructure-provisioner/`](./simpl-infrastructure-provisioner/README.md) | Crossplane Infrastructure Provisioner | Experiment: validation of the upstream installation guides | **Kubernetes based** (Helm on OrbStack's built-in Kubernetes), because the component has no Docker Compose form. |
| `sd-ui-guide-walkthrough/` | Walkthrough of the SD UI user guide | Bug reports only | Findings in [`simpl-sd-ui`](./sd-ui-guide-walkthrough/bug-reports/simpl-sd-ui.md) and [`simpl-vue-components`](./sd-ui-guide-walkthrough/bug-reports/simpl-vue-components.md). |
| [`documentation-restructure/`](./documentation-restructure/README.md) | Draft structure for the Simpl-Open documentation | Work in progress, not validated | **Not an upstream stack**: the structural blueprint of Simpl-Open as one navigable tree. |

*Status dates are per-stack verification dates against upstream `main` at that time. Matrix last reviewed: 2026-12-11 (new rows and the spec factory row; older statuses kept with their own dates).*

---

## What each component is for

Short summaries drawn from the [Simpl-Open Functional and Technical Architecture
Specifications](https://code.europa.eu/simpl/simpl-open/architecture/-/blob/master/functional_and_technical_architecture_specifications/Functional-and-Technical-Architecture-Specifications.md)
(FTA) so this index page also serves as a quick reference for *what each upstream
component is supposed to do* — not just what the local stack reproduces.

### `simpl-catalogue` — Federated Catalogue Service

The Governance Authority's central publication point for signed **Self-Descriptions**
— structured metadata documents describing every dataset, application, or
infrastructure offering in the data space. Providers publish a Self-Description; the
catalogue indexes it, validates it against the active schemas, and makes it searchable
to consumers.

Internally the Catalogue is several services: a database of persisted
Self-Descriptions, a **Search Engine** that indexes them, a **Vocabulary Datastore**
loaded with ontologies and schemas, a **Management Service** for lifecycle operations
(e.g. revocation), and three validation layers (Syntax, Semantic/SHACL, and Quality
Rule). Searches go through the **Query Mapper Adapter**, which embeds policy-based
filtering via the **Policy Filter Service** so users only ever see results their
permissions allow.

The local stack runs the `simpl-fc-service` backend, the `simpl-catalogue-client` UI,
and the `poc-gaia-edc` query-mapper-adapter against Postgres + Neo4j. Schemas the
catalogue validates against come from the Schema Management Service (see below).

### `simpl-schema-manager` — Schema Management Service

The **Metadata Description building block** of the Simpl architecture. The Governance
Authority uses it to define *the structure that every Self-Description in the data
space must conform to*: which properties exist, what data types they take, what
constraints apply, which controlled vocabularies are valid.

The schemas are **serialised as Turtle (`.ttl`) files** containing **SHACL shapes**
and **ontology fragments** in RDF. These TTL schemas drive three things across the
federation:

1. **UI form generation** — the SD Tooling and the catalogue's advanced-search UI
   automatically generate fields from the published schemas, so a participant filling
   in a Self-Description sees exactly the fields the schema demands.
2. **Validation** — the catalogue's Semantic Validation Service uses the same SHACL
   shapes to validate Self-Descriptions before publication; anything that doesn't
   conform is rejected.
3. **Federation sync** — the Schema Synch Service propagates updates from the
   Governance Authority's schema-manager to every Provider Node, so every participant
   always works against the current schema standards.

The schema-manager backend persists the TTL graphs into an Apache Jena Fuseki RDF
triplestore (four datasets: `ds_schemas`, `ds_schema_metadata`, `ds_schema_categories`,
`ds_webhooks`) and broadcasts schema lifecycle events (create / new version / publish
/ revoke) over **Kafka** to subscribed webhook consumers and to the email
notification-service. The TTL files in `simpl-schema-manager/samples/` are copies of
the upstream test suite's canonical valid SHACL shapes — drop one into the UI's
"Upload schema" form to exercise the full validate-and-publish loop.

### `simpl-orchestration` — Data Orchestration Service

The **Orchestration Platform** executes **Data Workflows** — multi-step pipelines
that process or pre-process data using custom or built-in services (data
anonymisation, transformation, validation, etc.). When a consumer acquires a data
offering, the workflow associated with that offering is what actually produces the
data the consumer receives.

The platform is built on **Dagster** with a few Simpl-specific wrappers:

- **Orchestration Engine** (Dagster Daemons) — schedules, sensors, run queueing;
  long-running daemons that coordinate workflow execution.
- **Orchestration Run Worker** (K8sRunLauncher) — launches each workflow run as a
  Kubernetes job.
- **Orchestration Management UI** (Dagit) — Dagster's browser console for inspecting
  pipelines, runs, logs, and asset materialisations.
- **Orchestration Engine API** — Dagster's GraphQL API; the programmatic interface
  used by the Asset Orchestrator and other components.
- **Asset Orchestrator** — a Simpl-developed component on top that bridges the
  catalogue's data/application offerings to Dagster workflows.
- **Repository (Gitea)** — version-controlled workflow source code, so every change
  to a job graph, op, resource config, or schedule is captured as a commit with
  author, timestamp, and diff.
- **Auth Proxy** — sidecar that integrates the platform with the IAA stack without
  coupling Dagster directly to Keycloak.

The local stack runs Dagster + Asset Orchestrator + seed pipelines so the workflow
loop is explorable without the IAA + Gitea environment.

---

## Why this exists

Simpl-Open is delivered as an integrated bundle (`common-deployer`) that brings up dozens of components, Kafka, Keycloak, Vault, ArgoCD, and Helm in a single orchestrated start. That bundle is appropriate for full agent deployment but unhelpful when the question is *"does component X work in isolation?"* Each subproject here answers that question for one component, with the smallest dependency footprint that makes the component functional.

The design principles each subproject follows:

- **No ArgoCD, no Helm, no Vault as per-component prerequisites.** Kubernetes is an acceptable substrate; the production orchestration layer is not.
- **Authentication is deliberately omitted** when the component does not require it. Keycloak and Tier-1/Tier-2 gateways are out of scope for modularity proofs.
- **Secrets are plain environment variables.** No HashiCorp Vault, no OpenBao.
- **Defaults match upstream where possible**; deviations are documented in each subproject's "Known limitations" section.

---

## Quick start

Each subproject has its own `start.sh`. Pick the component you want to evaluate:

```
git clone https://github.com/barrynauta/simpl-local.git
cd simpl-local

cd simpl-catalogue && ./start.sh             # Federated Catalogue stack
# or
cd simpl-notification-service && ./start.sh  # Notification Service stack
# or
cd simpl-orchestration && ./start.sh         # Dagster orchestration stack
# or
cd simpl-schema-manager && ./start.sh        # Schema Manager (Fuseki + Kafka) stack
```

The other stacks start the same way; see each folder's README. For a component built by the spec factory, follow the [installation guide](./simpl-spec-factory/INSTALL.md).

First runs take 8 to 20 minutes per component (Maven dependency download + Docker image builds). Subsequent starts are under 30 seconds. Each subproject's README has component-specific verification steps.

To stop:

```
cd <subproject> && ./stop.sh          # preserve volumes
cd <subproject> && ./stop.sh --full   # wipe everything
```

---

## Prerequisites

Common to all subprojects:

| Tool | Version | Notes |
|------|---------|-------|
| Docker | 20.10+ | [OrbStack](https://orbstack.dev/) recommended on Mac |
| Docker Compose | 2.0+ | Bundled with OrbStack and Docker Desktop |
| Java JDK | 17 or 21 | Only for stacks that build on the host: `simpl-catalogue` compiles to 17, `simpl-notification-service` and `simpl-edc` need 21. The spec factory components build inside Docker. |
| Git | 2.30+ | |

System minimums vary per subproject. Allocate at least 8 GB to Docker if running `simpl-catalogue`; 4 GB suffices for `simpl-notification-service`. See each subproject's README for exact recommendations.

---

## Repository structure

One folder per stack or experiment, listed in the [subprojects table](#subprojects) above. A stack folder usually holds a `README.md` (walkthrough, status, findings), `docker-compose.yml`, `start.sh` and `stop.sh`, a `docs/` folder and often a `bruno/` smoke-test collection. Cross-cutting documents are in [`documentation/`](./documentation/README.md), helper scripts in `tools/`.

Each subproject was previously a standalone repository (`simpl-catalogue-local`, `simpl-notification-service-local`, `simpl-orchestration-local`) and was absorbed into this monorepo via `git subtree add`, preserving full commit history. The original repositories on GitHub have been archived. `simpl-schema-manager/` was added directly into the monorepo (no prior standalone repo).

---

## Documentation

Cross-cutting reference material lives in [`documentation/`](./documentation/README.md). Per-stack docs stay under each subproject's own `docs/` folder.

- [`documentation/simpl-dataspace-landscape.md`](./documentation/simpl-dataspace-landscape.md) - non-technical orientation guide to how Simpl, Gaia-X, DSSC, IDSA, EDC, Tractus-X, Catena-X, Prometheus-X, X-Road, and FIWARE relate to each other.
- [`documentation/simpl-dssc-mapping.md`](./documentation/simpl-dssc-mapping.md) — full mapping of Simpl-Open onto the DSSC Data Spaces Blueprint V3.0 (key concepts and building blocks), with diagrams, coverage ratings, divergences, and standards alignment.
- [`documentation/simpl-tractusx-comparison.md`](./documentation/simpl-tractusx-comparison.md) - technical comparison of Simpl-Open with Eclipse Tractus-X / Catena-X (shared EDC/DSP foundations, identity and semantics divergences, component mapping, local-evaluation tooling).

---

## License

EUPL-1.2 — matches upstream Simpl-Open licensing. See `LICENSE` in each subproject directory.

Upstream components cloned into each subproject's `repos/` directory at build time retain their own upstream licenses.

---

## Related

- **Simpl-Open programme:** [simpl-programme.ec.europa.eu](https://simpl-programme.ec.europa.eu/)
- **Upstream source:** [`code.europa.eu/simpl`](https://code.europa.eu/simpl)
- **Architecture (canonical since June 2026):** [`foundations/architecture` on code.europa.eu](https://code.europa.eu/simpl/simpl-open/foundations/architecture/-/blob/main/functional_and_technical_architecture_specifications/Functional-and-Technical-Architecture-Specifications.md) — the FTA document is being sunset; this repo is becoming the main source for architectural information. (Old `simpl/simpl-open/architecture` project is being archived.)
