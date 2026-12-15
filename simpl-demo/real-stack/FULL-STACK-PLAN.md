# Full Simpl-Open R4.1 dataspace in Docker Compose: build plan

Read-only research, 8 Dec 2026. Nothing was started, pulled or stopped, and docker was not run. Network use was limited to anonymous HTTP reads: registry manifest GETs on code.europa.eu:4567 (no layers), and the five small agent sub-chart packages from the project helm registries (a few KB each, kept outside the repo in the session scratch folder).
All paths are relative to `/Users/barrynauta/src/gitlab` unless stated. Tags are read with `git show <tag>:<path>`. The obsolete `development/` tree and `~/Documents/Archi` were not used as sources.

Goal (Barry, 8 Dec 2026): everything with all UIs, from upstream images and charts, only Off-boarding is new code. Authority agent with full IAA, a data provider agent and a consumer agent each with their own IAA, the catalogue chain, the EDC connectors, the Off-boarding service. Monitoring and logging stay out.

## 0. Decisions and findings in one page

1. R4.1 pins are the Hamburg release tags: Governance Authority agent chart v4.1.3, Data Provider agent chart v4.1.4, Consumer agent chart v4.1.4 (CHANGELOG.md of each, all dated 2026-11-26). They pin `authority-iaa` 1.9.25, `provider-iaa` 1.9.25, `consumer-iaa` 1.9.26.
2. The catalogue chain pins in `simpl-real` already equal R4.1 (schema manager 1.0.2, fc-service 1.1.1, adapter 1.1.26, EDC 1.1.3, EDC adapter 1.19.2, sd-tooling 1.31.0, validation 1.21.1, schema sync 1.8.1, simpl-files 1.4.0, catalogue UI 2.10.1, contract consumption 1.25.1, advsearch 1.27.0). Checked against the published sub-charts (section 1.5). R4.1 also deploys five things `simpl-real` does not run: schema manager UI 1.8.0, vocabulary manager 1.0.0 and UI 1.4.0, the quality scoring service 1.0.0 (replaces our stub) and the SD UI 1.17.1.
3. The Authentication Provider does NOT need OpenBao in R4.1. It stores keys in its own database by default (`security.secret.location: database`, chart `vaultConfig: {}`). This corrects FEASIBILITY-REAL-ONBOARDING.md R1 ("needs OpenBao"). OpenBao is only read by the Kubernetes secret injection (bank-vaults `vault:` env values), which does not exist in Compose. So OpenBao is present for fidelity and as the seed source, not as a runtime dependency (section 2.3).
4. The Keycloak plugin needs two things at login: Users and Roles (user found by e-mail, roles, role identity attributes) and the Authentication Provider of the SAME agent (`/participant`, `/participant/identityAttributes`, `/credentials/active`). So an agent must be initialised (keypair, participant, credential) before any plugin login works. The authority initialisation can be done with plain HTTP calls to the backends, no token (section 2.4).
5. EJBCA is configured by an upstream init image, `development/iaa/ejbca-preconfig:1.0.3`, which is the EJBCA CE 8.2.0.1 image plus a script. The script needs `kubectl` only to store the SuperAdmin keystore as a Kubernetes secret. A 5 line `kubectl` shim removes that (section 2.2).
6. Local TLS with real FQDNs (`*.simpl.test`) removes the phase B issuer problem. One proxy, network aliases so containers resolve the same names, one local CA trusted by the JVMs. Tier 2 hosts (`tls.*`) must NOT go through the proxy: the Tier 2 gateway terminates mTLS itself (section 2.1).
7. Size: about 75 long-running containers (67 core, 8 optional) plus about 6 one-shot jobs. Expected memory 22.9 GiB core, 24.7 GiB with all optional parts, against a 20 GiB budget. Four named levers bring it to about 20 GiB (section 3).
8. Effort: about 59 hours (range 45 to 75) in six phases (section 4).

## 1. Component inventory

Registry prefix `R` = `code.europa.eu:4567/simpl/simpl-open/`. Status: `iaa` = already running in `simpl-iaa`, `real` = already running in `simpl-real`, `new` = not run yet. "In (opt)" = in scope but first to cut if memory is short.

Source legend (each is `git show <tag>:<file>` in the named clone, or the published package for 1.5):
- [A] `cross-cutting/agents/agent-iaa/authority-iaa-chart` v1.9.25, `charts/values.yaml`; [AY] same repo, `charts/templates/application.yaml`.
- [P] `.../provider-iaa-chart` v1.9.25, `charts/values.yaml`. [C] `.../consumer-iaa-chart` v1.9.26, `charts/values.yaml`. (Both have the same line layout: keycloak 28-44, plugin 45-47, auth_provider 54-67, users_roles 68-81, consent_management 82-94, users_roles_fe 95-105, authentication_provider_fe 106-116, consent_management_fe 117-127, tier1_gateway 128-140, tier2_gateway 141-155, tier2_proxy 156-167, redis 168-180.)
- [CC] `cross-cutting/agents/common-components-chart` v4.1.2, `charts/values.yaml`.
- Agent charts: `cross-cutting/agents/governance-authority-agent-chart` v4.1.3 `charts/values.yaml:25-44`; `data-provider-agent-chart` v4.1.4 `:32-79`; `consumer-agent-chart` v4.1.4 `:26-66`.

### 1.1 Shared infrastructure (one instance for all three agents)

| Service | Image and tag | Source | In / Out | Status |
|---|---|---|---|---|
| postgres | postgres:16-alpine, about 22 databases | [CC] uses the Zalando operator (values 174-175); we keep our own image | In | iaa and real (merge into one) |
| kafka | redpandadata/redpanda:v24.2.7, PLAINTEXT | [CC] has strimzi kafka (119-140) and redpanda (156-161); SASL is overridden, see 2.8 | In | iaa and real (merge) |
| redis x3 (one per agent) | redis:7.2-alpine, password `redis` | [A] app-values/Redis/values.yaml:22-24 (image redis 7.2), chart bitnami 19.6.0 [A]:215-217 | In | iaa (one) |
| openbao (dev mode, 1 node) | openbao image of chart 0.30.8 (image tag not read, unverified) | [CC]:45-51 (HA, 3 replicas in the real cluster) | In (reduced) | new |
| reverse proxy | caddy:2 (our choice, not upstream) | none, replaces nginx-ingress and cert-manager | In | new (real has a small nginx router) |
| certgen (one-shot) | our script, pattern of `simpl-open-offboarding-run5/build/work/certgen/gen.py` | none | In | new |
| mailpit | axllent/mailpit (tag unverified) | [CC]:230-235; mailto URL in [AY]:718 | In (opt) | new |
| apprise | apprise notification service (image unverified) | [CC]:214-219; URL in [AY]:717 | In (opt) | new |
| Out: ELK / ECK, OTEL collectors, filebeat, kube-state, eck-monitoring | | [CC]:62-71, authority/provider/consumer `*_monitoring` charts at 1.0.1 | Out | not run. Reason: Barry's scope. Every service config that names `collector.<tag>` for OTLP is set to tracing probability 0 |

### 1.2 Authority agent, IAA part (authority-iaa 1.9.25 under governance-authority-agent-chart v4.1.3)

| Service | Image under R (or other) | Tag | Source | In / Out | Status |
|---|---|---|---|---|---|
| keycloak (realms `authority`, `onboarding`) | keycloak/keycloak (we use quay.io/keycloak/keycloak) | 26.4 (chart), 26.4.7 (ours) | [AY]:75-77 | In | iaa (patched realms, no plugin) |
| Simpl Keycloak plugin `keycloak-authenticator` (jar) | Maven package, project 2214 | 2.9.2 | [A]:44-46, download [AY]:159 | In | new |
| eIDAS demo and oid4vp plugins (jars) | project 2218 0.5.4, 2269 0.0.3 | | [A]:47-52, [AY]:160-176 | Out (eidas.enabled false, oid4vp.enabled false [A]:297-300). The default `authority.json` references only `attribute-authenticator`; loading without the eidas jar is unverified | |
| ejbca | `development/iaa/ejbca-preconfig` (EJBCA CE 8.2.0.1 + script) | 1.0.3 | [AY]:216-239; Dockerfile `FROM keyfactor/ejbca-ce:8.2.0.1` at ejbca-preconfig v1.0.3 (`cross-cutting/samples/ejbca-preconfig`) | In | new |
| onboarding-be | `R/governance/participant-management/onboarding/onboarding/onboarding-be` | 3.0.4 | [A]:161-173 | In | iaa |
| onboarding-fe | `.../onboarding/onboarding/onboarding-fe` | 3.0.5 | [A]:139-149 | In | new |
| identity-provider-be | `R/security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-be` | 3.0.5 | [A]:188-201 | In | iaa |
| identity-provider-fe (notary UI) | `.../identity-provider/identity-provider-fe` | 3.0.8 | [A]:128-138 | In | new |
| security-attributes-provider-be | `R/security/access-control-and-trust/security-attribute-provider-federation/security-attributes-provider/security-attributes-provider-be` | 3.0.5 | [A]:80-92 | In | iaa |
| security-attribute-provider-fe | `.../security-attributes-provider/security-attribute-provider-fe` | 3.0.2 | [A]:150-160 | In | new |
| users-roles-be | `R/governance/participant-management/user-roles/user-roles/users-roles-be` | 3.0.4 | [A]:93-105 | In | iaa |
| users-roles-fe | `.../user-roles/user-roles/users-roles-fe` | 3.0.4 | [A]:117-127 | In | new |
| authentication-provider-be | `R/security/access-control-and-trust/authentication-provider-federation/authentication-provider/authentication-provider-be` | 3.0.7 | [A]:202-214 | In | new |
| authentication-provider-fe | `.../authentication-provider/authentication-provider-fe` | 3.0.5 | [A]:106-116 | In | new |
| tier-1-gateway | `R/security/access-control-and-trust/supporting-security-services/gateway/tier-1-gateway` | 3.0.5 | [A]:67-79 | In | iaa |
| tier-2-gateway | `.../gateway/tier-2-gateway` | 3.0.7 | [A]:174-187 | In | new |
| tier-2-proxy | `.../gateway/tier-2-proxy` | 1.7.2 | [A]:227-239 | In | new |
| landing page (python http.server with a static page) | python:3.14.4 in the chart | | `charts/templates/frontend/root/deployment.yaml` | In (opt, any static server works) | new |
| redis | see 1.1 | | | In | iaa |
| postgrest, walt.id verifier | | | [A]:250-295, `charts/templates/walt.id/` | Out (test only, oid4vp off) | |

Registry check, 8 Dec 2026 (anonymous manifest GET, HTTP 200, no pull): authentication-provider-be 3.0.7, authentication-provider-fe 3.0.5, tier-2-gateway 3.0.7, tier-2-proxy 1.7.2, tier-1-gateway 3.0.5, users-roles-fe 3.0.4, onboarding-fe 3.0.5, identity-provider-fe 3.0.8, security-attribute-provider-fe 3.0.2, `development/iaa/ejbca-preconfig` 1.0.3. Compressed layer sizes: AP-be 462 MB, T2 gateway 427 MB, T1 gateway 377 MB, T2 proxy 294 MB, ejbca-preconfig 414 MB, each FE about 20 MB. Image architecture was not read; all earlier Simpl images were linux/amd64 only (iaa/README.md deviation 13), assumed the same.

### 1.3 Authority agent, catalogue chain (authority-gaia-x-edc 1.2.7)

| Service | Image under R | Tag | Source | In / Out | Status |
|---|---|---|---|---|---|
| fuseki | secoresearch/fuseki:5.3.0 | | simpl-real compose | In | real |
| schema-manager-be | `data/semantics-and-vocabulary/schema-management/schema-manager/schema-manager-be` | 1.0.2 | [AGX] values.yaml:54-57 | In | real |
| schema-manager-fe | `.../schema-manager/schema-manager-fe` | 1.8.0 | [AGX]:70-73 (project 2093 is that path) | In | new (manifest 200) |
| federated catalogue fc-service | `integration/resource-discovery/resource-catalogue/federated-catalogue/catalogue-be` | 1.1.1 | [AGX]:30-33 | In | real |
| catalogue adapter | `integration/resource-discovery/search-engine/catalogue-search/query-mapper-adapter-be` | 1.1.26 | [AGX]:45-48 | In | real |
| quality-scoring-service | `data/data-governance/data-quality-rules` (registry path of project 2113; chart name `quality-scoring-service-charts`) | 1.0.0 | [AGX]:102-105 | In | new (replaces stub; manifest 200; that tag equals the chart version is unverified) |
| vocabulary-manager-be | `data/semantics-and-vocabulary/vocabulary-hub/vocabulary-manager/vocabulary-manager-be` | 1.0.0 | [AGX]:86-89 | In (opt) | new |
| vocabulary-manager-fe | `.../vocabulary-manager/vocabulary-manager-fe` | 1.4.0 | [AGX]:119-122 | In (opt) | new |
| neo4j | neo4j:5.26.27 | | simpl-real profile `neo4j` | Out for now (not needed at fc 1.1.1 per README of real-stack) | optional |

[AGX] = `authority-gaia-x-edc-1.2.7.tgz` from `https://code.europa.eu/api/v4/projects/2102/packages/helm/stable/charts/` (the local clone has the chart only in the obsolete development tree, newest tag v1.2.0).

### 1.4 Data provider agent (data-provider-agent-chart v4.1.4)

| Service | Image under R | Tag | Source | In / Out | Status |
|---|---|---|---|---|---|
| keycloak (realm `participant`, plus `dataprovider` in the chart) | quay.io/keycloak/keycloak | 26.4.7 | provider-iaa [P]:28-44; realm `charts/data/keycloak-dataprovider/participant.yaml` | In | new |
| plugin 2.9.2 | | | [P]:45-47 | In | new |
| users-roles-be 3.0.4, users-roles-fe 3.0.4 | as 1.2 | | [P]:68-81, 95-105 | In | new |
| authentication-provider-be 3.0.7, authentication-provider-fe 3.0.5 | as 1.2 | | [P]:54-67, 106-116 | In | new |
| tier-1-gateway 3.0.5, tier-2-gateway 3.0.7, tier-2-proxy 1.7.2 | as 1.2 | | [P]:128-167 | In | new (T1 is `iaa` for authority only) |
| consent-management-be | `R/governance/consent-management/consent-management/consent-management-service/consent-management-be` | 3.0.2 | [P]:82-94 | In (opt) | new (manifest 200) |
| consent-management-fe | `.../consent-management-service/consent-management-fe` | 1.0.2 | [P]:117-127 | In (opt) | new (manifest 200) |
| edc (connector-be) | `R/integration/resource-sharing/resource-sharing-runtime/connector/connector-be` (ours: `simpl-demo/connector-be:1.1.3-offb31`, patch in `real-stack/offb31`) | 1.1.3 | provider-gaia-x-edc 1.2.8 values.yaml:33-36 | In | real |
| catalogue-ui | `.../search-engine/catalogue-search/catalogue-client-fe` | 2.10.1 | [PGX]:50-53 | In | real (on consumer side) |
| sd-ui | `R/governance/resource-management/metadata-description/resource-description-tooling/sd-tooling-fe` | 1.17.1 | [PGX]:65-68 | In | new (manifest 200, 760 MB compressed) |
| edc-connector-adapter | `.../connector/edc-connector-adapter-be` | 1.19.2 | provider-data1 1.9.7 values.yaml:32-35 | In | real |
| simpl-files | `development/data1/simpl-files` | 1.4.0 | [PD1]:48-51 | In | real |
| schema-sync-adapter | `.../schema-management/schema-manager/schema-sync-adapter-be` | 1.8.1 | [PD1]:64-67 | In | real |
| sd-tooling-be | `.../resource-description-tooling/sd-tooling-be` | 1.31.0 | [PD1]:80-83 | In | real |
| validation-be | `R/governance/resource-management/metadata-description/validation/validation-be` | 1.21.1 | [PD1]:96-99 | In | real |
| xfsc-advsearch-be (catalogue-client-be) | `.../catalogue-search/catalogue-client-be` | 1.27.0 | [PD1]:112-115 | In | real (consumer side) |
| contract-billing, infrastructure (crossplane, gitea, argo cd, argo workflows), orchestration platform (dagster, superset, gitea), S3 | | | [P agent chart]:53-79 | Out, NOT requested by Barry (not monitoring or logging). Open question 4 in section 5 | |

### 1.5 Consumer agent (consumer-agent-chart v4.1.4)

| Service | Tag | Source | In / Out | Status |
|---|---|---|---|---|
| keycloak, plugin, users-roles-be and fe, authentication-provider-be and fe, tier-1, tier-2 gateway, tier-2 proxy, consent management be and fe, redis | same pins as the provider, but consumer-iaa 1.9.26 | [C]:28-180 | In (consent opt) | new |
| edc 1.1.3, catalogue-ui 2.10.1 | | consumer-gaia-x-edc 1.2.6 values.yaml:32-35, 49-52 | In | real |
| contract-consumption-be 1.25.1 | | consumer-data1 1.9.12 values.yaml:32-35 | In | real |
| edc-connector-adapter 1.19.2, schema-sync-adapter 1.8.1, validation-be 1.21.1, xfsc-advsearch-be 1.27.0 | | [CD1]:41-44, 57-60, 73-76, 89-92 | In | real (today shared with the provider side, see lever L2) |
| contract-billing, monitoring | | consumer-agent-chart:47-66 | Out | |

### 1.6 Off-boarding (new)

| Service | Image | Source | Status |
|---|---|---|---|
| offboarding-be | `offb-factory-run5-backend:local` (Spring, built by the factory) | `/Users/barrynauta/src/spec-factory-runs/simpl-open-offboarding-run5/build/work/docker-compose.yml:253-271` (cap 1 GB, ports 8486/8487) | new |
| offboarding ui | `offb-factory-run5-ui:local` | same file :305-313 | new |
| offboarding shim (glue) | our python, pattern of `glue/registry.py` | section 5.3 | new |
| wiremock for the neighbours R4.1 cannot answer | wiremock/wiremock:3.13.2 | run5 compose :147-165 | new (drop in lever L4) |
| own postgres database and kafka topic `notifications` | shared postgres and kafka | run5 compose env :4-31 | new |
| Not taken over: run5 keycloak 26.5, its own postgres, kafka 4.1.1, agents-tls, backend-short, backend-storedown (test variants) | | | Out, replaced by the authority realm and shared infrastructure |

### 1.7 Count

About 75 long-running containers: infra 9 (3 redis), authority IAA 16 (6 front ends), authority catalogue 8, provider 20 (IAA 11, apps 9), consumer 18 (IAA 11, apps 7), Off-boarding 4. 67 core and 8 optional (mailpit, apprise, vocabulary manager and UI, consent management be and fe on two agents). One-shots: certgen, realm patch, ejbca kubectl shim run, authority init, participant credential flow, front end init (can be one service), schema bootstrap.

## 2. The hard parts

### 2.1 Hostnames, TLS and the token issuer (phase B problem)

Problem in phase B (iaa/PHASE-B-LOG.md item 1): the Tier 1 gateway builds issuer and JWKS URLs from its own public URL, containers cannot reach `localhost`, so it was fixed by a shared published port and `KC_HOSTNAME=http://localhost:51100/auth`. That cannot work with three agents and Tier 2 mTLS.

Solution: use the FQDN patterns the charts themselves use and make every container resolve them.
- Suffix `simpl.test`, namespace tags `auth`, `prov`, `cons`. Names (patterns from [AY]:94, 265, 463 and the README DNS tables of the three agent charts):
  - authority: `authority.be.auth.simpl.test` (Tier 1 gateway, also `/auth` for Keycloak), `authority.fe.auth.simpl.test` (front ends and landing), `tls.authority.auth.simpl.test` (Tier 2), `schema-manager-fe.auth...`, `schema-manager-be.auth...`, `vocabulary-manager.auth...`.
  - provider: `participant.be.prov.simpl.test`, `participant.fe.prov...`, `tls.participant.prov...`, `catalogue-ui.prov...`, `sd-ui.prov...`, `files.prov...`.
  - consumer: `participant.be.cons...`, `participant.fe.cons...`, `tls.participant.cons...`, `catalogue-ui.cons...`.
- A wildcard certificate is not enough (names go three labels deep). The certgen job makes a local CA and one server certificate with an explicit SAN list of about 20 names, for the proxy. The CA certificate is added to every JVM (`-Djavax.net.ssl.trustStore` with a copy of the JDK cacerts plus the CA) and to the Node front ends (`NODE_EXTRA_CA_CERTS`).
- Containers reach the names through Docker network aliases on the proxy container (Tier 1 and front end names). Browsers and curl on the Mac reach them through DNS to 127.0.0.1 and the proxy published on 443. Mac side one-time steps need sudo and are Barry's: a `/etc/resolver/test` file plus dnsmasq (or `/etc/hosts` lines), and trusting the local CA in the login keychain. (`*.localhost` would work in Chrome without these steps, but it is unverified for curl and for the AP strict FQDN check, so it is the fallback, not the plan.)
- Keycloak: `KC_HOSTNAME=https://authority.be.auth.simpl.test/auth`, `KC_HOSTNAME_ADMIN` the same, `--proxy-headers xforwarded` as in the chart ([AY]:82-88, 108-111). Token issuer is then the same string for the browser, the gateway, the backends and the plugin. We keep `start-dev` plus `KC_HTTP_ENABLED` for memory (as in phase B; the chart runs `start`).
- Authentication Provider checks hostnames: `simpl.fqdn-strict-validation` defaults to true (authentication-provider-be v3.0.7 `documents/installation-guide/PROPERTIES.md`), so names need a dot and no bare `localhost`. `simpl.test` passes this.
- Tier 2 hosts are different. The Tier 2 gateway terminates TLS itself, builds its server key manager from the agent's active credential (`KeyManagerCache.java`, tier-2-gateway v3.0.7) and runs the filters X509CertificateChain, EphemeralProof, Ocsp, Headers, Abac (`application.yml` :61-69 at v3.0.7). The proxy must not terminate it. Put an alias `tls.authority.auth.simpl.test` straight on the Tier 2 gateway container. The gateway listens on 9443 (`server.port` application.yml:56) and the chart service maps 443 to it (values.yaml `server-port: &server-port 443`, service.yaml `targetPort: https`), so in Compose set `SERVER_PORT=443` (non-root bind works in Docker's default netns sysctls; unverified) or add a 3 line TCP forwarder.
- Port 443 on the Mac: Docker Desktop publishes it for non-root users, unverified here. Fallback: publish 8443 and put `:8443` in every FQDN URL, consistently, including inside containers (the proxy listens on 8443 on its alias too).
- Fallback for the whole section if TLS eats more than 6 hours: keep phase B plain HTTP for Tier 1 and front ends, and do mTLS only for Tier 2 with the certificate chain from EJBCA (the Tier 2 part cannot be plain anyway).

### 2.2 EJBCA

- Image and init: the chart runs the EJBCA community helm chart 1.0.7 ([A]:53-66, 1024Mi limit) with an init container `development/iaa/ejbca-preconfig:1.0.3` ([AY]:216-239). The image is `keyfactor/ejbca-ce:8.2.0.1` plus `/entrypoint.sh` and four profile XMLs (Dockerfile at ejbca-preconfig v1.0.3; README compatibility table). The helm chart's main image tag is not in any repo we have, so 8.2.0.1 is the assumption.
- What the script does (entrypoint.sh v1.0.3 lines 45-266): starts `start.sh` in the background, waits for `ejbca.ear.deployed`, enables the REST protocols (72-73), imports the four profiles (87), creates crypto tokens and `SimplCA` (99-149, ECDSA secp256r1), `OnBoardingCA` signed by SimplCA with CRL, OCSP and CA issuer URLs `https://${T1_GATEWAY}/crl|ocsp|ca/OnBoardingCA` (185-209), then a SuperAdmin end entity, a P12 and a truststore (219-248), and finally `kubectl create secret generic ejbca-rest-api-secret` (261-263). It is idempotent (62-66, 214).
- Compose way: run the same image as the long-running EJBCA container with a wrapper command `./entrypoint.sh; tail -f /opt/keyfactor/starting-ejbca.log` (the background `start.sh` keeps running after the script ends while PID 1 stays alive). Bind a `/bin/kubectl` shim: `get secret` exits 1 (so the branch runs), `create secret ... --from-file=client-cert=X --from-file=ca-truststore=Y` copies X and Y to a shared volume `ejbca-out` as `keystore.p12` and `truststore.jks`. Env: `HTTPSERVER_HOSTNAME`, `DATABASE_JDBC_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` (ejbca database in the shared postgres), `TLS_SETUP_ENABLED=true`, `T1_GATEWAY=authority.be.auth.simpl.test`, `NAMESPACE=auth`, `MANAGEMENT_END_ENTITY_USERNAME=SuperAdmin`, `MANAGEMENT_END_ENTITY_PASSWORD` from the OpenBao seed ([AY]:222-237).
- What other services call: the Identity Provider calls EJBCA REST over mutual TLS using the `ejbca` SSL bundle (keystore alias `superadmin`, truststore password `changeit`; app-values/identity-provider/values.yaml:4-18 at [A]; `ClientConfig.java` v3.0.5:32-46). Calls: `POST ejbca/ejbca-rest-api/v1/certificate/pkcs10enroll`, `PUT .../v1/certificate/{issuer_dn}/{serial}/revoke`, `GET .../revocationstatus`, `GET .../v1/ca/{dn}/certificate/download`, `POST .../v2/certificate/search` (`EjbcaExchangeV1.java`, `EjbcaExchangeV2.java` v3.0.5), with `ejbca.profile-name "Onboarding TLS Profile"`, `end-entity-name "Onboarding End Entity"`, `ca-name OnBoardingCA` (values.yaml:24-27). `identity-provider-be` url in the chart: `https://ejbca-community-helm.<ns>.svc.cluster.local:30443` ([AY]:996). We use our own FQDN (alias `ejbca-community-helm.auth.simpl.test`) and port 8443, the same name as `HTTPSERVER_HOSTNAME` so the EJBCA server certificate matches.
- Tier 1 gateway routes `/ocsp`, `/ca/*`, `/crl/*` to EJBCA plain HTTP (`ejbcaUrl ...:30080` [AY]:274; routes in tier-1-gateway v3.0.5 `application-authority.yml:58-75`, `RewritePath` to `/ejbca/publicweb/...`). We point `EJBCA_URL` at `http://ejbca:8080` (container port, assumption).
- Revocation matters for Off-boarding: the Tier 2 gateway has an `OcspFilter`, and the OCSP URL in each issued certificate is `https://authority.be.auth.simpl.test/ocsp`. Whether EJBCA answers OCSP out of the box after this preconfig is unverified (settle in phase 1, smoke step 4).
- Risks: amd64 only under emulation (start time of WildFly may be 3 to 6 minutes, unverified); `curl` call inside the script at line 248 downloads the truststore from `https://localhost:8443` (works inside the container).

### 2.3 OpenBao

- What the charts read from it: the pod annotation `vault.security.banzaicloud.io/vault-addr` plus env values written as `vault:<engine>/data/<ns>-<name>#<key>` are resolved by the bank-vaults webhook at pod start. Keys seen in the three IAA charts: `<ns>-keycloak#admin`, `<ns>-keycloak#onboarding_sa` ([AY]:99, 801), `<ns>-postgres-passwords#<ns>-<service>` (one per database: keycloak, onboarding, identityprovider, securityattributesprovider, usersroles, authenticationprovider, ejbca), `<ns>-ejbca#keystorepass` ([AY]:227, 985), `<common>-kafka-credentials#<ns>_<user>` (usersroles, onboarding, authprovider, tier2gw), and the Kubernetes secret `redis-secrets` key `redis`. openbao-config 1.5.5 creates the matching secrets (`charts/templates/secrets.yaml` at openbao-chart v1.5.5: pg-admin, redpanda, kafka-users, redis, mailpit, keycloak, gitea, `ejbca-secret` with `keystorepass`, schema-manager).
- Compose has no mutating webhook, so no Simpl image reads OpenBao by itself. Plan: run `openbao` in dev mode, seed the KV paths above with one script (`bao kv put secret/auth-keycloak admin=...`), and have a small resolver in our compose generator read the paths and write the env files. Every `vault:` value in our compose carries the path as a comment. That keeps the layout visible and testable. It does not give runtime fidelity (deviation D7).
- Authentication Provider, optional vault mode: `VaultConfiguration` is `@ConditionalOnProperty(vault.uri)` (authentication-provider-be v3.0.7 `VaultConfiguration.java:28`); it uses AppRole (`config/vault.yml`: path approle, roleId, secretId, secretEngine, basePath). The chart default is database (`appConfig.security.secret.location: database`, `vaultConfig: {}`, values.yaml:98-99 and 118-135, cipher secret `aes-key` generated by `db-cipher-secret-job.yaml` as `openssl rand -base64 32`, injected as `CRYPTO_SECRETKEYBASE64`). Plan: run database mode first; as a stretch test in phase 1, switch one agent to vault mode with the AppRole policy from `documents/installation-guide/VAULT.md` to exercise OpenBao for real.
- Config import caveat: the jar's own `application.yml` imports `classpath:config/vault.yml` which contains a literal `[VAULT_URI]`. The chart replaces the import list with `/config/kafka.yml` and `/config/vault.yml` (values.yaml:124-128). Set `SPRING_CONFIG_IMPORT` the same way (phase A did this for Users and Roles) or the vault bean activates with a bad URI.

### 2.4 Keycloak plugin and the Authentication Provider

- The plugin (`keycloak-authenticator` 2.9.2) is configured only by env: `USERS_ROLES_BASE_URL`, `AUTHENTICATION_PROVIDER_BASE_URL`, `ROLES_USER_SESSION_NOTE` and friends (`src/main/resources/application.conf` at v2.9.2; chart env [AY]:112-117, `.../tier1/v2` URLs of the in-cluster services). It sits in the authority realm flows `Custom direct grant` and `Custom forms` (used by `Custom browser`), REQUIRED, after username and password (checked in `charts/data/keycloak/authority.json`). The participant realms use the same flow names (`participant.yaml` lines 16-17).
- What it calls on each login (`UserSessionServiceImpl.java` v2.9.2:53-118 and the adapter classes):
  1. Users and Roles: search users by the Keycloak user's e-mail (must return exactly one), user roles, identity attributes of each role code.
  2. Authentication Provider of the same agent: `GET /participant/identityAttributes` (`getAgentParticipantIdentityAttributes`), `GET /participant` (`getAgentParticipant`), `GET /credentials/active` (`downloadActiveCredential`) (openapi `authenticationprovider-tier1-v2.yaml` v3.0.7 lines 937, 976, 1277).
  3. Intersects role attributes with participant attributes, stores session notes (roles, attributes, participant id, credential id), which the realm's `dsRoles`, `dsAttributes`, `dsParticipantId` mappers turn into claims. A failure of step 1 or the attributes call ends the login with GENERIC_AUTHENTICATION_ERROR (`AttributeAuthenticator.java:33-42`). A missing credential or participant id only logs a warning, but `getAgentParticipant` failing with non-200 throws too, so the agent must be initialised.
- It needs no OpenBao. It needs the Authentication Provider and Users and Roles to be up, a user known in Users and Roles under the same e-mail, and an initialised agent.
- Users and Roles must know the realm users. The seeded users (`m.t` NOTARY, `e.j` T2IAA_M, `ga.manager` and more, from `authority.json`) come from the realm import, not from Users and Roles. The documented Keycloak user sync is switched on with `appConfig.spring.liquibase.contexts: test` (users-roles-be v3.0.4 `documents/deployment-guide/README.md:131-148`); the chart does not set it in `values.yaml` (only `values-test.yaml` for oid4vp). Phase 1 sets it and proves with `GET /tier1/v2/users?email=m.t@email.com`.
- Authority initialisation (no token needed, internal URLs; it is the chart's own job `charts/templates/init-authority/job.yaml` v1.9.25, enabled by `development.enableAutomaticInitialization`, off by default so the real clusters use a manual procedure): 1. `HEAD /tier1/v2/keypairs/active` on the AP (already initialised?), 2. `POST /tier1/v2/keypairs {"name":...}`, 3. `PUT /tier1/v2/identity/dataspace {"name","contactEmail"}`, 4. `POST /tier1/v2/keypairs/{id}/csr {commonName: tls.authority..., country, organization, organizationalUnit}`, 5. `POST /tier1/v2/participants {"organization", "isAuthority": true}` on the IdP, 6. `PUT /tier1/v2/participants/{id}/csr`, 7. `POST /tier1/v2/participants/{id}/credentials {"reason"}` (this calls EJBCA), 8. `POST /tier1/v2/credentials {"reason","content"}` on the AP (job.yaml lines 128-400). We run exactly this from a one-shot after EJBCA, IdP, AP are healthy. The AP needs `CLIENT_AUTHORITY_URL`, `authority.tier-one-url`, `simpl.gateway.tier-one-url`, `tier-two-url`, `certificate.san`, `openid-connect.certsEndpoint`, `microservice.identity-provider.url`, `microservice.security-attributes-provider.url`, redis, Kafka producer ([AY]:1040-1108).
- Per agent: the Tier 2 proxy "will not operate correctly until the agent is initialised" (governance-authority-agent-chart README.md:97). So order is fixed.

### 2.5 Credential issuance to a participant after onboarding

Documented sequence (provider-iaa-chart v1.9.25 `documents/user-manual/ONBOARD.md:12-23`): a Tier 2 manager (`e.j`) creates a procedure template per participant type; applicant obtains the Tier 1 login (onboarding realm), submits the request, the NOTARY (`m.t`) approves, the participant generates a key pair and CSR in its own Authentication Provider, uploads the CSR to the authority, downloads the credential, uploads it to its agent.

As API calls (all names from the pinned openapi and the authority init job):
1. Onboarding approve (already working in simpl-iaa, phase A).
2. Participant AP: `POST /tier1/v2/keypairs`; `POST /tier1/v2/keypairs/{id}/csr` with `commonName` equal to the participant's Tier 2 FQDN (`simpl.certificate.san` = `tls.participant.<tag>.<suffix>` [P agent chart AP config]).
3. Authority IdP: `PUT /tier1/v2/participants/{participantId}/csr` (APPLICANT may do it for its own participant, `identityprovider-tier1-v2.yaml` v3.0.5 lines 790-791, 1447-1455).
4. Authority IdP: `POST /tier1/v2/participants/{participantId}/credentials` (EJBCA `pkcs10enroll` through `IdentityAdapterImpl.java:43`), the response carries `content`.
5. Participant AP: `POST /tier1/v2/credentials {"reason","content"}`. From then `GET /credentials/active`, `/participant`, `/participant/identityAttributes` answer, the Tier 2 gateway builds its TLS key manager, the plugin login works, the EDC can read identity attributes from the AP.
The same steps exist as buttons (participant AP UI: key pair detail, generate CSR, install credential; authority notary UI: upload CSR and download credential). Phase 3 scripts the API path and verifies once through the UI.
Attributes: the participant's identity attributes come from the onboarding template (SAP). A provider must hold what the authority Tier 2 ABAC asks for the catalogue routes (for example `DATA_PROVIDER_PUBLISHER`, `CATALOGUE_SEARCHER` for adapter search; `values-routes-authority.yaml` in authority-iaa-chart v1.9.25). The real onboarding allows one template per participant type (iaa/README.md findings), so templates are planned in phase 3.

### 2.6 Tier 2 mTLS and replacing `stubs.py`

How the clients get their mTLS identity: the Simpl HTTP client library (used by schema-sync, sd-tooling, catalogue-client, contract-consumption) asks the agent's Authentication Provider for the active credential, key pair, ephemeral proof and trustor authorities, and builds a keystore. `stubs.py` answers those four calls (README.md of real-stack, "What the stubs answer"). The EDC takes another path: it runs with `-Dhttps.proxyHost/Port` set to the Tier 2 proxy, imports the proxy's certificate from `<proxy>/cert` at start (an init container), and reads attributes from `client.authenticationprovider.url` instead of `mocked.agent.identity.attributes` (connector-be v1.1.3 `charts/templates/deployment.yaml:133-183`, `local/provider-config.properties:54-58`).

Replacement map:

| Stub endpoint (stubs.py) | Real service | Real endpoint |
|---|---|---|
| `GET /tier1/v2/credentials/active` | AP of the same agent | same path, AP v3.0.7 openapi:1277 |
| `GET /tier1/v2/keypairs/active` | AP | openapi:292 |
| `GET /tier1/v2/ephemeralProof` | AP (fetches from authority Tier 2) | openapi:1603 |
| `GET /tier1/v2/trustorAuthorities` | AP | openapi:80 |
| `GET /tier1/v2/participant`, `/identityAttributes` | AP | openapi:937, 976 |
| `POST /qualityscoring/validate` (from fc-service) | quality-scoring-service 1.0.0, reached by FC internally; the authority Tier 1 route `/qss/**` exists too ([AY]:311-316) | |
| `POST /vcIssuerService/v1/credentials/issue` (sd-tooling) | no VC issuer or signer in any R4.1 agent chart read (sd-tooling default `http://simpl-vc-issuer-service:8080`, chart `vcIssuer.service.url`; the signer chart is `security/credential-management/signing/signer/signer-chart` and the SD UI points to `/signer`, but no agent chart deploys it) | stays a stub (deviation D12, unverified whether a deployed signer exists) |
| `POST/DELETE /v1/workflowDefinitions` (template 13, asset orchestrator) | belongs to the provider orchestration platform (Out) | stays a stub (D13) |
| EDC `mocked.agent.identity.attributes` and `glue/registry.py` | AP `/participant/identityAttributes` of each agent | registry.py disappears; the Off-boarding status gate moves into the shim (5.3) |

The data1 services call the authority over Tier 2: `tier2Gateway.url = https://tls.authority.<tag>.<authorityDomainSuffix>` with path prefixes `/fc`, `/adapter`, `/schema-manager` (provider-data1 1.9.7 `templates/application.yaml:130-136, 165-170, 277-289`; authority Tier 2 routes and ABAC in `values-routes-authority.yaml`). Provider Tier 2 routes: `/edc`, `/edc-connector-adapter`, `/schema-sync-adapter` (provider-iaa-chart `app-values/dataprovider/tier2-gateway/values-routes.yaml:4-19`). Webhook registration of schema sync uses the provider's Tier 2 URL (`targetUrl .../schema-sync-adapter`, line 136).

### 2.7 The UIs

- Images: nginx based, one per component, listening on 3000 ([A] onboarding-fe chart `_docker/nginx.conf.template`). They are not self-contained: the chart runs three init steps ([onboarding-fe v3.0.5 `charts/templates/deployment.yaml:35-100`]): copy `/usr/share/nginx/html` and `/nginx.conf.template` out of the image into two volumes, then in an `nginx:alpine` container run `envsubst` over `assets/env.template.js` to produce `assets/env.js`, patch `<base href>` in `index.html`, substitute `DATASPACE_NAME` in language JSON, and render `nginx.conf` with `APP_BASE_PATH`. The main container then runs the image with those volumes and `/etc/nginx/nginx.conf` mounted. In Compose: one init service per FE image (or one shared script service run per FE) writing to a named volume, then the FE container with the same volume. The FE images use a `dhi.io/nginx:1-alpine` base (Dockerfile v3.0.5), which may have no shell, so the copy step needs a throwaway `busybox` mounting the image filesystem is not possible; use `docker create` plus `docker cp` in the init script or run the copy with the image's own `cp` as the chart does (`command: sh -c cp -a ...` works in the chart, so a shell exists; unverified for the dhi base, settle in phase 2 step 1).
- Config (env, all the same for the five authority FEs, from [AY]:468-475, 498-508, 530-542, 565-572, 594-601): `API_URL=https://authority.be.auth.simpl.test`, `KEYCLOAK_URL=https://authority.be.auth.simpl.test/auth`, `KEYCLOAK_REALM` = `authority` (users-roles, identity-provider, security-attribute-provider, authentication-provider) or `onboarding` (onboarding-fe), `KEYCLOAK_CLIENT_ID=frontend-cli` (public client, `redirectUris ["*"]`, `webOrigins ["*"]` in both realm files, so no client change is needed), `EIDAS_ENABLED=false`, `EIDAS_IDP=eidas-demo` (onboarding), `TRANSLATION_ASSETS_URL` (empty is assumed OK, unverified), `DATASPACE_NAME`, `APPLICATION`, `APP_BASE_PATH`.
- Hostnames and paths: all authority front ends share one host `authority.fe.auth.simpl.test` and are told apart by path: `/onboarding` (onboarding-fe values `path`), `/identity-provider`, `/sap`, `/users-roles`, `/participant-utility` (authentication-provider-fe) (each repo's `charts/values.yaml:94`). `/` is the landing page. Provider and consumer: `participant.fe.<tag>.simpl.test` with `/users-roles`, `/participant-utility`, the consent UI path (unverified), landing `simpl.<tag>.simpl.test`.
- Proxy: Caddy routes by Host and path prefix to the FE containers (strip nothing: the FE nginx rewrites its own base path). Host `authority.be...` goes to the Tier 1 gateway (which itself serves `/auth` to Keycloak). Hosts `catalogue-ui.<tag>`, `sd-ui.<tag>`, `schema-manager-fe.auth`, `vocabulary-manager.auth` go to their containers. The Astro catalogue UI keeps its network trick from simpl-real (it was needed because the UI server and the browser must see the same URL; with real FQDNs this trick is no longer needed).
- CORS: the T1 gateway has `cors.allowOrigin` with the FE and BE hosts ([AY]:266-267); set it to the new hostnames. Same for the Tier 2 gateway `global.cors` ([AY]:888-889).
- Notary UI is the Identity Provider FE; the applicant uses the Onboarding FE (FEASIBILITY-REAL-ONBOARDING.md R11).

### 2.8 Kafka

Charts configure SASL_PLAINTEXT PLAIN with users `<ns>_usersroles`, `_onboarding`, `_authprovider`, `_tier2gw` ([AY]:726-760, 798-846, 880-916, 1085-1108). Phase A already overrides users-roles to PLAINTEXT on Redpanda (config/users-roles-kafka.yml). Same override for the Authentication Provider (`/config/kafka.yml`), onboarding and the Tier 2 gateway (`kafkaConfig`). The Tier 2 proxy takes `kafka.consumer.bootstrap.servers`, `kafka.user`, `KAFKA_PASSWORD` ([AY]:946-951) as plain properties; whether it boots with PLAINTEXT is unverified. Fallback: `apache/kafka:4.1.1` (as the Off-boarding run5 compose uses, lines 99-125) with a SASL_PLAINTEXT PLAIN listener and the four users, about 0.5 GiB more.

## 3. Memory estimate

Basis: measured numbers (docker stats, phase B and C logs): Spring service with `-Xmx256m` 570 to 605 MiB, gateway 399, Keycloak start-dev 514, postgres 108, redis 4, redpanda 73; simpl-real 19 containers 5.3 GB. Unmeasured services take the closest analogue and are marked "est". Caps are container limits, not reservations; the Docker VM is 42 GB (iaa FEASIBILITY note), so caps do not need to sum under the budget.

| Group (containers) | Expected | Cap sum |
|---|---|---|
| Infra: postgres 350, redpanda 150, redis x3 15, openbao 80, caddy 40 (mailpit 25 and apprise 120 optional) | 0.76 GiB | 2.12 |
| Authority IAA (16): keycloak 650, ejbca 1100 (chart limit 1024Mi, [A]:58-64), onboarding 605, idp 585, sap 571, users-roles 575, AP 600 est, T1 400, T2 gateway 480 est, T2 proxy 420 est, 6 FEs about 15 each | 5.93 | 8.50 |
| Authority catalogue (8): fuseki 400, schema-manager 450, schema-manager-fe 15, fc 700, adapter 450, quality-scoring 500 est, vocabulary-manager 500 est and fe 15 (opt) | 2.96 | 3.62 |
| Provider (20): IAA 11 (keycloak 550, users-roles 575, AP 600, T1 400, T2 480, proxy 420, consent-be 550 opt, 3 FEs, consent-fe opt) 4.7; apps 9 (edc 540, adapter 540, sd-tooling 540, validation 600, schema-sync 600, files 10, advsearch 480, catalogue-ui 200, sd-ui 200) 3.6 | 7.17 | 9.38 |
| Consumer (18): IAA 11 as provider 4.7; apps 7 (edc 540, adapter 540, contract-consumption 480, advsearch 480, schema-sync 600, validation 600, catalogue-ui 200) 2.7 | 6.91 | 9.00 |
| Off-boarding (4): backend 600 (run5 cap 1g), ui 15, shim 40, wiremock 300 | 0.93 | 1.69 |
| Total, everything | 24.7 GiB | 34.3 |
| Total, without the 8 optional containers | 22.9 GiB | 31.7 |

Over the 20 GiB budget by about 3 GiB. Levers, in the order to pull them:
- L1 drop the optional parts (mailpit, apprise, vocabulary manager and UI, consent management): minus 1.75 GiB (mail is lost, so notary and applicant e-mails are not shown).
- L2 consumer reuses the provider's schema-sync-adapter and validation-be, as simpl-real does today: minus 1.17 GiB. Deviation from the chart, which deploys both per agent ([CD1]:57-60, 73-76).
- L3 `-Xmx192m` on the plain Spring services (about 30 containers): minus up to 1.5 GiB, unverified (RSS does not always follow heap, docker counts page cache).
- L4 fold WireMock into the shim: minus 0.3 GiB.
Expected with L1 to L4: about 19.9 GiB. Caps to use: 640m for Spring with `-Xmx256m -Xss512k` (as phases 1 to 3), 768m for fc-service, authentication-provider and the IAA services that already use it, 1.5g for EJBCA, 1g for Keycloak, 64m for FEs, 256m for Node UIs. Set `mem_limit` in Compose, never `mem_reservation`.

CPU and start time are the larger worry than memory: the images are amd64 under emulation (use Rosetta in Docker Desktop, unverified setting). A cold start with `depends_on` health gating is estimated at 12 to 20 minutes; phase B alone took 4 minutes for 9 containers. Start per agent (`docker compose --profile authority up`, then `provider`, `consumer`) and keep the three agents' states in volumes so a restart does not repeat the initialisation. Disk: layers about 6 GB compressed for the new images, plus about 8 GB already pulled.

## 4. Phases, hours and smoke tests

One compose project `simpl-full` replaces `simpl-iaa` and absorbs `simpl-real` (the current projects keep their smoke tests until phase 4 passes). Files go under `simpl-demo/real-stack/full/`. Sudo steps are Barry's, per his rule to hand over commands for the local Simpl install.

| Phase | Work | Hours | Smoke test (must print ALL CHECKS PASSED) |
|---|---|---|---|
| 0 Foundations | certgen CA and cert, Caddy with aliases, shared postgres init (22 databases), redpanda, redis x3, openbao dev plus seed script, `/etc/resolver` and keychain steps for Barry, compose generator with `vault:` path comments | 3 (2 to 5) | `curl https://authority.be.auth.simpl.test/` from the Mac and from a container; a JVM container fetches that URL with the CA; `bao kv get` returns a seeded key; `tls.authority.auth.simpl.test` resolves to a container, not the proxy |
| 1 Authority full IAA | EJBCA with kubectl shim and CA check, AP, Keycloak 26.4.7 with the REAL realm files and the plugin jar, UR with user sync, onboarding, IdP, SAP, T1, T2 gateway, T2 proxy, the authority init one-shot, then the old phase A and B smoke on the new hostnames | 12 (8 to 18) | 1. `ejbca.sh ca listcas` shows SimplCA and OnBoardingCA. 2. AP `GET /tier1/v2/participant` returns the authority, `/credentials/active` returns a credential. 3. IdP lists the authority participant with a VALID credential, whose issuer is OnBoardingCA. 4. OCSP request to `https://authority.be.auth.simpl.test/ocsp` answers good. 5. Password-grant token for `m.t` through the real plugin has `client-roles`, `identity_attributes`, a participant id claim and issuer `https://authority.be.auth.simpl.test/auth/realms/authority`. 6. Tier 2 gateway answers TLS with a chain to SimplCA and refuses a client without certificate. 7. Phase B checks (57) pass on the new names. 8. Stretch: AP in vault mode against OpenBao |
| 2 UIs behind the proxy | FE init service and FE containers for onboarding, identity provider, SAP, users and roles, authentication provider, landing; mailpit and apprise if kept | 6 (4 to 9) | Chrome, one login per UI (m.t at identity-provider, e.j templates, applicant at onboarding with registration page), a full onboarding in the UI with `ValidDoc.pdf`, approve, participant visible in the notary list; mail in mailpit; scripted with Playwright where `/private/tmp/pwvenv` exists, else a checklist run by Barry in Chrome |
| 3 Provider and consumer agent IAA with credentials | two agents with keycloak (realm `participant`), UR, AP, T1, T2 gateway, T2 proxy, FEs, consent (opt); onboarding of two participants (templates, attributes), the credential flow of 2.5 scripted and once through the UI; agent init order | 12 (8 to 18) | For each agent: AP `/participant` returns the org, `/credentials/active` is valid, plugin login of `d.c` gives the claims; mTLS call provider to `https://tls.authority.auth.simpl.test/fc/health` (or `/authApi/v1/info/version` with attribute `CONSUMER`) answers 200; the same call without client certificate and with a participant lacking the ABAC attribute are refused (401 or 403, record which); tier-2-proxy `GET /cert` works |
| 4 Catalogue and EDC with real credentials, stubs removed | authority catalogue behind T1 and T2 routes, quality-scoring, schema-manager-fe, optional vocabulary manager; point schema-sync, sd-tooling, catalogue-client, contract-consumption at the real AP; EDC through the Tier 2 proxy (`https.proxyHost`, proxy cert import) and `client.authenticationprovider.url`; keep only the VC issuer and workflow stub (renamed `stubs-min`); registry glue removed; SD UI and catalogue UI | 16 (10 to 24) | The 44 simpl-real checks adapted (publish, advanced search, UI search, negotiation FINALIZED, transfer COMPLETED) now over real mTLS; assert that `stubs-min` log shows no call to `/tier1/v2/credentials/active`, `/keypairs/active`, `/ephemeralProof`, `/trustorAuthorities`, `/participant`, `/qualityscoring/validate`; a gated offering (policy needs `CONSUMER`) is refused for a participant without it |
| 5 Off-boarding wired | realm client and role for `offboarding-be` in the authority realm, shim, Off-boarding config to the real Identity Provider, Users and Roles, catalogue, Kafka; OFFB-31 EDC patch reads its status URL from the shim | 10 (6 to 16) | Off-board the provider: credentials listed, suspended, then revoked in the REAL IdP and EJBCA (`PATCH /tier1/v2/credentials/{id}` status REVOKED, certificate revoked in EJBCA); the provider's Keycloak user is disabled through the REAL Users and Roles; the provider's SDs are revoked in the REAL fc-service (issuers and statuses filters, catalogue-be v1.1.1 `t2-fc-openapi.yaml:391,411`); a later Tier 2 call from the provider is refused; repeat attempt answers 409; story script of phase 3 passes |
| Total | | 59 (45 to 75) | |

Order rule: do not start phase 3 before phase 1 steps 2 and 5 pass (an agent without an active credential cannot log in or open Tier 2). Stop points: after phase 1 step 1 and 2 (about 6 hours) decide on EJBCA; if the shim approach does not work in 3 hours, fall back to a hand-run of ejbca.sh from the admin container and keep the rest.

## 5. Risks, open questions, what R4.1 cannot do

### 5.1 Risks, ranked

| # | Risk | How to settle it fast |
|---|---|---|
| 1 | Memory and CPU: 75 containers under amd64 emulation, expected 22.9 GiB core, cold start 12 to 20 min, JVM boot contention while the local model job runs | Measure `docker stats` at the end of every phase (not now); pull levers L1 to L4; start per agent with profiles; check Docker Desktop for Rosetta |
| 2 | EJBCA: kubectl shim, the 8.2.0.1 assumption, emulated WildFly start, SuperAdmin keystore alias and truststore as the IdP expects them (`superadmin`, `changeit`), OCSP answers | First 3 hours of phase 1: run only EJBCA plus postgres and read `ejbca.sh ca listcas`, fetch the keystore from the shared volume, call `pkcs10enroll` with curl and the P12, fetch `/ejbca/publicweb/status/ocsp` |
| 3 | TLS and names: JVM and Node trust of the local CA, T2 gateway port 9443 vs 443, SNI bypass of the proxy, AP FQDN strictness, port 443 on the Mac | Phase 0 echo tests listed in the smoke column; fallbacks in 2.1 |
| 4 | Plugin login chain: requires UR user sync (`liquibase.contexts: test`), exactly one UR user per e-mail, initialised AP; failure is a bare GENERIC_AUTHENTICATION_ERROR | Phase 1 step 5 with the Keycloak log of the plugin at DEBUG (`LOGGING_LEVEL`), check each of the three calls with curl first |
| 5 | Tier 2 outbound path untested locally: tier-2-proxy needs Kafka and init, EDC proxy certificate import, simpl-http-client keystore building against the real AP (it was only ever stubbed) | Phase 3 does a plain curl mTLS call with the key pair and certificate from the AP first, then the proxy `/cert`, only then the services |
| 6 | Unreadable or missing R4.1 parts: VC issuer or signer not in any agent chart, asset orchestrator (template 13) is in the Out orchestration platform | Keep `stubs-min` for these two, list as deviations D12, D13; ask Barry whether to add the orchestration platform or pick another template |
| 7 | FE hosting: three-step init, `dhi.io/nginx` base with unknown shell, base path per FE, microfrontend assumptions | Phase 2 step 1: open one FE (onboarding-fe) alone, then replicate |
| 8 | Seeding: one onboarding template per participant type, attributes needed by Tier 2 ABAC for the provider and consumer, the `Simpl-demo` passwords of seeded users (hashes only in the realm) | Reuse `iaa/seed.sh` ideas; password reset through Keycloak admin API as in phase A |
| 9 | Image drift and unverified tags: QSS tag equals chart version, helm image tags of EJBCA, openbao, apprise, mailpit, consent UI path | Read the chart packages (anonymous) in phase 0, pin by digest into `PINS.md` |
| 10 | Off-boarding neighbours missing in R4.1 (5.2) make parts of the story shim-based, not real | State it in the video script as the existing phase 3 does; keep the table in 5.3 current |

### 5.2 What the real R4.1 code cannot do (for Off-boarding)

Found 7 Dec: the Identity Provider has no participant status (iaa/README.md row 17, `models/Participant.java:20-36`); status exists only per credential (VALID, EXPIRED, REVOKED, SUSPENDED; `identityprovider-tier1-v2.yaml` v3.0.5 enum near line 6224). Also missing in R4.1 (from the Off-boarding architecture interface list I1 to I15, `/Users/barrynauta/wt-offb/simpl-offboarding/02-architecture/ARCHITECTURE.md:366-380`):
- I3 `agents` with Tier 2 FQDN and `participantRoles` in the participant read, I4 `PUT .../participants/{id}/status`, I9 status-only read, and the rule that the IdP refuses CSR and credential issuance for a non-Active participant (M4).
- I8 `activeResourceDescriptionSummary` in the catalogue and the publish refusal for an offboarded issuer (M10). The fc-service does have the `issuers` and `statuses` filters on the self-description list (v1.1.1).
- I10, I11 active contract summary on each participant's Contract Manager (not in any agent chart we deploy: contract-billing is Out) and the negotiation query through the adapter.
- I14 `tier1Users` on Onboarding, `user:disable` scope on Users and Roles, a governance authority attribute in SAP.
- Real and usable: credential list with status filter, suspend and revoke through `PATCH /tier1/v2/credentials/{id}` (the IdP revokes at EJBCA through `EjbcaClient.changeStatus`), user search by e-mail, user read and update, self-description list by issuer and status.

### 5.3 How Off-boarding deals with it (design for phase 5)

The shim is Off-boarding glue, not Simpl code (same status as `glue/registry.py`). It exposes the neighbour contracts the factory build expects and maps them:

| Off-boarding call | Served by |
|---|---|
| I3/I4/I9 status, agents, roles | the shim keeps `status` (ACTIVE, OFFBOARDING, OFFBOARDED) in its own table keyed by the real participant id; agents come from the credential's CN of the real IdP credential list; roles from the real SAP attributes through the mapping table of ARCHITECTURE.md. The patched EDC reads the status URL from the shim (as `real-stack/offb31` does today) |
| I5, I6 credentials | passed through to the real IdP (list with `status=VALID` and `SUSPENDED`, `PATCH` SUSPENDED then REVOKED) |
| I8 catalogue summary | shim counts self-descriptions per issuer and status in the real fc-service |
| I10, I11 contract manager | WireMock (or shim answers) per agent, programmed by the glue as in phase 3 |
| I13 users | the participant's Tier 1 account at the governance authority, as OFFB-10 says: the applicant's login in the authority Keycloak realm `onboarding`. R4.1 has no Users and Roles for that realm (the authority's Users and Roles manages realm `authority`), so the shim reads the account and sets `enabled: false` through the Keycloak admin API (deviation D15). Never the users of the participant's own agent: the authority has no control there (review 15 Dec 2026; until then the shim wrongly used the provider agent's Users and Roles) |
| I14 tier1 users | shim searches the authority realm `onboarding` by the participant's `applicantEmail`, which is what the Off-boarding backfill does (F5) |
| I12 notification | kafka topic `notifications`; consumer unverified, optional apprise bridge |
| Tokens | Off-boarding validates JWTs from the authority realm (`OFFBOARDING_JWT_ISSUER`, `OFFBOARDING_JWK_SET_URI`, `OFFBOARDING_TOKEN_URL` env of run5 compose :15-17 pointed at the authority issuer). Needs a client `offboarding-be` with service account and the operator role mapped in the realm import (small patch of `authority.json`) |

Open questions for Barry: 1. Is a sudo step on the Mac (resolver and keychain trust) acceptable? 2. Port 443 free on the Mac? 3. Keep mail (mailpit, apprise) in? 4. Provider extras not named (orchestration, infrastructure, contract-billing, S3): confirm Out. 5. One Keycloak per agent as in the charts (plan) or a single Keycloak with three realms to save 1.2 GiB? 6. Is the VC issuer stub acceptable as a stated deviation?

## 6. Deviations (template, pre-filled)

| # | Real deployment | Here | Reason | Status |
|---|---|---|---|---|
| D1 | Kubernetes, ArgoCD, helm, nginx-ingress, cert-manager | Docker Compose, Caddy, a local CA | scope | planned |
| D2 | Public DNS and trusted certificates | `*.simpl.test` via resolver, local CA trusted by Mac keychain and JVMs | no public domain | planned |
| D3 | Postgres by Zalando operator, one cluster for all agents | one postgres 16 instance with per agent databases | memory | planned |
| D4 | Kafka (strimzi) with SASL_PLAINTEXT per service user | Redpanda PLAINTEXT, config overridden per service | feasibility R4, phase A | planned |
| D5 | Keycloak `start` through the bitnami chart, 3 instances | `start-dev` plus `KC_HTTP_ENABLED`, still 3 instances | memory | planned |
| D6 | OpenBao HA, 3 replicas, bank-vaults webhook injects `vault:` env | one dev node, seed script, our generator resolves paths | no webhook in Compose | planned |
| D7 | EJBCA init container with in-cluster `kubectl create secret` | `kubectl` shim writing a volume, same image otherwise | no Kubernetes API | planned |
| D8 | EJBCA as helm chart 1.0.7 with its own image tag | `ejbca-preconfig` image used as the server (tag assumption 8.2.0.1) | simpler, one start | planned, unverified |
| D9 | FE init containers (copy, process, run) | one init service per FE writing a volume | no pods | planned |
| D10 | Tier 2 gateway as LoadBalancer on 443 | alias on the gateway container, `SERVER_PORT=443` | no load balancer | planned |
| D11 | Monitoring, logging, OTLP | Out, tracing probability 0 | Barry's scope | decided |
| D12 | VC issuer service for sd-tooling | stub only for this call | not in any agent chart read | planned |
| D13 | Asset orchestrator (provider orchestration platform) | stub for template 13 workflow calls | platform Out | planned |
| D14 | Consumer has its own validation-be and schema-sync | consumer reuses the provider's (lever L2) | memory | optional |
| D15 | Off-boarding service token scope `user:disable` on Users and Roles (validation decision 2: a narrow service scope, the service calls with its own token and passes the operator id for the record; operators keep IATTR_M only) | the shim disables the applicant's account with the Keycloak admin API of the authority, realm `onboarding` | no such scope in R4.1 Users and Roles, and no Users and Roles manages the onboarding realm. Applies to the authority only: the off-boarding never changes users in a participant's agent (corrected 15 Dec 2026). Open question for the design: which component owns the applicant accounts (I13) | planned |
| D16 | IdP participant status, agents, roles; catalogue summary; Contract Manager summary | shim and WireMock | R4.1 lacks them (5.2) | decided |
| D17 | EDC 1.1.3 as published | `simpl-demo/connector-be:1.1.3-offb31` (Off-boarding patch, `real-stack/offb31`) | OFFB-31 | existing |
| D18 | Keycloak realms imported by keycloak-config-cli (participant) and import dir (authority) | realm JSON files, real ones, plus a small patch for the Off-boarding client; no `patch-realms.py` any more | real plugin now works | planned |
| D19 | Consent management, vocabulary manager, mail | optional, first to cut | memory | optional |
| D20 | Image platform | linux/amd64 forced | images are amd64 | existing |
| (blank) | | | | |

## Appendix A. Unverified list

EJBCA main image tag and arch (8.2.0.1 assumed); EJBCA public port 8080 and mutual TLS port 8443 inside the CE image; OCSP answers after preconfig; WildFly start time under emulation; whether `dhi.io/nginx` FE images have a shell for the chart's copy step; Tier 2 gateway `SERVER_PORT=443` as non-root; port 443 on the Mac; `*.localhost` fallback; Tier 2 proxy boot with PLAINTEXT Kafka; consent UI path; consumer and provider FE `TRANSLATION_ASSETS_URL` empty; users-roles `enabled` field for disable; quality-scoring image tag equals chart version; openbao, mailpit, apprise image tags; whether any signer or VC issuer runs in a real R4.1 agent; Keycloak 26.4.7 with plugin 2.9.2 (plugin states 26.4 compatibility only); eidas jar absence at Keycloak start; image architectures of the new Simpl images; Docker Desktop Rosetta setting; the savings of lever L3.

## Appendix B. What was read

authority-iaa-chart v1.9.25 (values, application.yaml, init-authority job and keycloak script, app-values, docs EJBCA.md, HOW-TO-SECURED-TIER2-COMMUNICATION.md, realms); provider-iaa-chart v1.9.25 and consumer-iaa-chart v1.9.26 (values, application templates, ONBOARD.md, tier routes); governance-authority-agent-chart v4.1.3, data-provider-agent-chart and consumer-agent-chart v4.1.4 (values, CHANGELOG, README DNS tables); common-components-chart v4.1.2 and openbao-chart v1.5.5; authentication-provider-be v3.0.7 (application.yml, vault.yml, kafka.yml, chart, PROPERTIES.md, VAULT.md, openapi); keycloak-extension v2.9.2; identity-provider-be v3.0.5 (EJBCA client and exchanges, openapi); tier-1-gateway v3.0.5 and tier-2-gateway v3.0.7 (application yml, charts); tier-2-proxy v1.7.2 README; ejbca-preconfig v1.0.3 (Dockerfile, entrypoint.sh, README); onboarding-fe v3.0.5 and the other FE values; users-roles-be v3.0.4 deployment guide; connector-be v1.1.3 chart and local config; sd-tooling-be v1.31.0; catalogue-be v1.1.1 openapi; the five published agent sub-chart packages; the existing real-stack README, iaa README and phase logs, FEASIBILITY-REAL-ONBOARDING.md, glue/registry.py, offb31 README; the Off-boarding run5 compose, DEVIATIONS.md and ARCHITECTURE.md.
