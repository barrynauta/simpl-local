# Full Simpl-Open R4.1 stack, phases 0 to 4 (foundations, authority full IAA, all authority UIs and mail, provider and consumer agent IAA, catalogue chain and data parts), compose project `simpl-full`

Built from `../FULL-STACK-PLAN.md` (8 Dec 2026). This folder holds phase 0 (proxy, local CA, shared infrastructure, OpenBao) and phase 1
(the authority agent with its full IAA: EJBCA, Authentication Provider, Keycloak with the real realms and the real Simpl plugin,
Users and Roles with user sync, Onboarding, Identity Provider, Security Attributes Provider, Tier 1 gateway, Tier 2 gateway, Tier 2 proxy).
Phase 2 adds the five authority front ends with the chart's three step init, the landing page, mailpit and apprise (mail is on), and a Playwright smoke test that runs a full onboarding through the UIs. The local CA is name constrained to `simpl.test`.
Phase 3 adds the provider agent and the consumer agent (IAA part: Keycloak realm `participant` with the real realm files and plugin, Authentication Provider,
Users and Roles, Tier 1 gateway, Tier 2 gateway, Tier 2 proxy, the two participant front ends), both onboarded through the real authority onboarding and given a
credential issued by EJBCA. Kafka is now apache/kafka with SASL (D23 closed). Consent management is not deployed (D43). Details in `PHASE-3-LOG.md`.
Phase 4 adds the authority catalogue chain (adapter, federated catalogue, quality scoring, schema manager with its UI) and the data parts of both agents
(schema-sync, SD tooling and UI, catalogue client and UI, EDC connector and adapter, contract consumption, files), all on the real Authentication Providers and real mTLS.
Only the VC issuer and the workflow call remain stubbed (`stubs-min`). Details in `PHASE-4-LOG.md`.
`../iaa` (simpl-iaa) and `../` (simpl-real) are untouched and keep working; the files here are copies, adapted.

Paths in comments are relative to `/Users/barrynauta/src/gitlab`. "application.yaml" means
`cross-cutting/agents/agent-iaa/authority-iaa-chart` `charts/templates/application.yaml` at tag v1.9.25.
Nothing in a Simpl image was changed. Nothing was pushed or committed.

## Run

    cd simpl-demo/real-stack/full
    ./up.sh                    # certgen, postgres, kafka, redis x3, openbao, proxy, then the authority IAA (clean start about 7 minutes, EJBCA is the slow part)
    ./smoke-phase0.sh          # prints ALL CHECKS PASSED
    ./smoke-phase1.sh          # prints ALL CHECKS PASSED (runs phase-b/smoke-b.sh inside, 57 checks)
    ./smoke-phase2.sh          # prints ALL CHECKS PASSED (CA constraint, UIs, mail, 16 Playwright steps, screenshots in screens/phase2/; needs /private/tmp/pwvenv or PWVENV=...)
    ./smoke-phase3.sh          # prints ALL CHECKS PASSED (47 checks: both agents, plugin login, mTLS towards the authority Tier 2, credential flow through the UIs, screenshots in screens/phase3/)
    ./smoke-phase4.sh          # prints ALL CHECKS PASSED (84 checks: catalogue chain, schema flow, publish, search, negotiation FINALIZED, transfer COMPLETED over real mTLS, stubs-min log, gated offering, 5 Playwright steps, screenshots in screens/phase4/)
    ./smoke-phase5.sh          # prints ALL CHECKS PASSED (49 checks, about 13 minutes: Off-boarding run 5 on the real stack, the provider is off-boarded three times (API, UI, forced) plus a recovery test (P4), axe on the UI, a fresh provider is onboarded before each, screenshots in screens/phase5/)
    ./offboarding/reonboard-provider.sh   # onboards a fresh provider (about 2 minutes); ./offboarding/ensure-provider.sh does it only when the provider is not ACTIVE (smoke-phase3.sh and smoke-phase4.sh call it)
    ./offboarding/build-images.sh         # builds simpl-full-offboarding-be:run5 and -ui:run5 from the run 5 source, writes state/offboarding-build.txt
    ./catalogue/set-ids.sh     # sets the EDC participant ids to the AP ids (smoke-phase4.sh calls it; needed after smoke-phase3.sh onboarded a new consumer, D50)
    ./agents-init.sh prov|cons # onboards the participant and runs the credential flow over the API (up.sh does it for both; idempotent; NO_AGENTS=1 ./up.sh skips it)
    ./reset.sh                 # wipes only simpl-full (containers, volumes, state/ejbca-out, state/agents); keeps certs/
    python3 catalogue/gen.py   # regenerates docker-compose.catalogue.yml and proxy/catalogue.Caddyfile
    python3 agents/gen.py      # regenerates docker-compose.agents.yml, config/{prov,cons}-*, proxy/agents.Caddyfile (merged through .env: COMPOSE_FILE)

Needs code.europa.eu:4567 (public, no login), quay.io and Docker Hub. The Simpl images are linux/amd64 and run emulated.
The host is OrbStack (Docker Desktop is not used). Before starting more containers check `memory_pressure | tail -1`.

Reach it from the Mac without any sudo step:

    curl --resolve authority.be.auth.simpl.test:8443:127.0.0.1 --cacert certs/ca.crt https://authority.be.auth.simpl.test:8443/auth/realms/authority/.well-known/openid-configuration

For plain `curl` and Chrome do the two steps in `BARRY-SUDO-STEPS.md` (hosts line, trust the CA). The CA can only vouch for `simpl.test` names, so trusting it is safe.

## The UIs (all `https://...:8443`, after Barry's two steps)

| UI | URL | Log in as |
|---|---|---|
| Landing page | https://authority.fe.auth.simpl.test:8443/ | none |
| Onboarding, applicant (realm onboarding, has a registration page) | https://authority.fe.auth.simpl.test:8443/onboarding/application/onboarding-requests | register yourself, or `aliza.clay@example.com` / `Simpl-demo-Applicant-1` |
| Identity provider, notary request list | https://authority.fe.auth.simpl.test:8443/identity-provider/onboarding-requests | `m.t` (NOTARY) |
| Identity provider, onboarding template management | https://authority.fe.auth.simpl.test:8443/identity-provider/onboarding-templates | `e.j` (T2IAA_M) |
| Identity provider, participant list | https://authority.fe.auth.simpl.test:8443/identity-provider/participants | `m.m` (IATTR_M); the notary gets "Role Restricted Access" there |
| Security attributes provider | https://authority.fe.auth.simpl.test:8443/sap/identity-attributes | `m.m` (IATTR_M) |
| Users and roles | https://authority.fe.auth.simpl.test:8443/users-roles/users | `m.f` (T1UAR_M) |
| Authentication provider (participant utility) | https://authority.fe.auth.simpl.test:8443/participant-utility | `e.j` or any authority user |
| Mailpit (all mail the stack sends) | https://mailpit.simpl.test:8443/ | no login |
| Keycloak admin | http://localhost:52180/ | `admin` / `admin` |

All authority users (realm authority) use the password `Simpl-demo-1`. `m.t`, `e.j`, `m.m` and `m.f` get it from `smoke-phase1.sh` and `smoke-phase2.sh` (the realm file holds only hashes); the other realm users (`f.a`, `d.c`, ...) keep their unknown hashes until you reset them in the Keycloak admin console.
Onboarding by hand: register at the onboarding URL, Create request (Consumer), upload a PDF, Submit; then log in as `m.t`, filter by the applicant's e-mail, open the request, Approve; both mails appear in Mailpit. A test PDF is `test-data/ValidDoc.pdf`.

Users (password `Simpl-demo-1`, set by the smoke test through the Keycloak admin API; the realm file has only hashes):
`m.t` (NOTARY) and `e.j` (T2IAA_M) in realm `authority`; the applicant `aliza.clay@example.com` (`Simpl-demo-Applicant-1`) in realm `onboarding`.
Token: `curl -d client_id=frontend-cli -d username=m.t -d password=Simpl-demo-1 -d grant_type=password https://authority.be.auth.simpl.test:8443/auth/realms/authority/protocol/openid-connect/token`
(with the `--resolve` and `--cacert` flags above).

## The two agents (phase 3, all `https://...:8443`)

| What | Provider (`prov`) | Consumer (`cons`) |
|---|---|---|
| Landing page | https://simpl.prov.simpl.test:8443/ | https://simpl.cons.simpl.test:8443/ |
| Users and roles UI | https://participant.fe.prov.simpl.test:8443/users-roles | https://participant.fe.cons.simpl.test:8443/users-roles |
| Agent settings and utilities (keypairs, install credential, echo, ping) | https://participant.fe.prov.simpl.test:8443/participant-utility | https://participant.fe.cons.simpl.test:8443/participant-utility |
| Tier 1 gateway and Keycloak (realm `participant`) | https://participant.be.prov.simpl.test:8443 (`/auth`, `/tier1/v2/...`) | https://participant.be.cons.simpl.test:8443 |
| Tier 2 gateway (mTLS, on the compose network only) | `tls.participant.prov.simpl.test:8443` | `tls.participant.cons.simpl.test:8443` |
| Tier 2 proxy (compose network) | `tier2-proxy-prov`: 3000 `/cert`, 3001 HTTP CONNECT, 3002 SOCKS | `tier2-proxy-cons`, same ports |
| Debug ports on 127.0.0.1 (Tier 1 gateway, Users and Roles, Authentication Provider, Keycloak) | 52200, 52204, 52205, 52280 | 52300, 52304, 52305, 52380 |
| Participant | "Phase3 Data Provider <epoch>", type DATA_PROVIDER, attributes DATA_PROVIDER, DATA_PROVIDER_PUBLISHER, CATALOGUE_SEARCHER | "Phase3 Consumer <epoch>", attributes CONSUMER, DATA_SEARCHER, CATALOGUE_SEARCHER (after `smoke-phase3.sh` the consumer is the participant the UI flow created) |

Users of the realm `participant` (from the chart's realm files, password `password`): `t.w` (T1UAR_M, users and roles UI), `a.w` (ONBOARDER_M, agent settings and participant utility), `j.r` (SD_PUBLISHER, CATALOG_R),
`m.b` (SD_CONSUMER, CATALOG_R), `s.p`, `provider.user`, `s.m`, `s.v`, `participant.user`, `i.a`; the provider realm also has `d.c` (CONSENT_M) and `o.b` (CONTRACT_M), the consumer realm has `k.s k.b k.a` and no `d.c`. Applicants in realm `onboarding` (password `Simpl-demo-Applicant-1`): `prov.applicant@example.com`, `cons.applicant@example.com`, and a new
`cons.ui.<epoch>@example.com` per `smoke-phase3.sh` run. Plugin login: `curl -d client_id=frontend-cli -d username=j.r -d password=password -d grant_type=password https://participant.be.prov.simpl.test:8443/auth/realms/participant/protocol/openid-connect/token`
(with `--resolve` and `--cacert`). The token carries `participant_id`, `client-roles`, `credential_id` and `identity_attributes` (role attributes within the participant attributes).
mTLS test: from a container on the network, `curl --proxy http://tier2-proxy-cons:3001 --cacert <(curl http://tier2-proxy-cons:3000/cert) https://tls.authority.auth.simpl.test:8443/authApi/v1/info/version`:
consumer 200, provider 403 (needs CONSUMER), a direct call without client certificate 403.

## The catalogue chain and the data parts (phase 4, all `https://...:8443`)

| What | URL or place |
|---|---|
| Schema manager UI (authority, Keycloak realm `authority`, user `m.t` with password `Simpl-demo-1`) | https://schema-manager-fe.auth.simpl.test:8443/ |
| Authority Tier 1 external routes (token of an authority user) | https://authority.be.auth.simpl.test:8443/fc/..., `/schema-manager/...`, `/qss/...` |
| Catalogue UI, consumer (login `m.b`, password `password`) | https://catalogue-ui.cons.simpl.test:8443/ |
| Catalogue UI, provider (login `j.r`) | https://catalogue-ui.prov.simpl.test:8443/ |
| SD UI, provider (login `j.r`): list, creation wizard with nine steps | https://sd-ui.prov.simpl.test:8443/ |
| Files service of the provider (contract template, SLA documents) | https://files.prov.simpl.test:8443/static/pdf/SLAAgreement1.pdf |
| APIs through the agent Tier 1 gateways (bearer token of the plugin login) | `/sdtooling-api/v1/...`, `/xfsc-advsearch-be/v1/selfDescriptions`, `/contract-consumption/v1/...` (consumer), `/edc-connector-adapter/...` |
| Debug ports on 127.0.0.1 | fc 52410, adapter 52411, schema manager 52412, quality scoring 52413, stubs-min 52490; provider EDC management 52210, edc adapter 52211, schema-sync 52212, sd-tooling 52213, validation 52214, catalogue-client-be 52216, SD UI 52217, catalogue UI 52218, files 52219; consumer EDC 52310, adapter 52311, schema-sync 52312, validation 52314, contract-consumption 52315, catalogue-client-be 52316, catalogue UI 52318 |

The EDC management API key is `password`. The offering the smoke test publishes is "Demo application offering" (policy: assignee CONSUMER).
Search as the consumer (m.b) finds it; the provider (no CONSUMER attribute) finds nothing.

## Off-boarding (phase 5, all `https://...:8443`)

| What | URL / port |
|---|---|
| Off-boarding service API (run 5 build) | `https://offboarding.simpl.test:8443/v1/participants/{id}/offboardings` (bearer token of an authority operator with IATTR_M: m.m or e.j, password Simpl-demo-1, realm authority, client offboarding-cli) |
| Off-boarding UI (run 5 build, keycloak-js PKCE) | `https://offboarding-ui.simpl.test:8443` |
| Shim (status table, agents, roles, counts, users) | container `offboarding-shim`, no host port; `docker exec simpl-full-offboarding-shim-1 wget -qO- http://127.0.0.1:8080/__shim/log` |
| WireMock admin (contract manager I10 only) | `127.0.0.1:52503` |
| Off-boarding service direct | `127.0.0.1:52500` |

## What runs

| Service | Image | Tag | Source of the tag | Ports |
|---|---|---|---|---|
| certgen (one-shot) | eclipse-temurin | 21-jre | our choice (openssl and keytool in one image) | none |
| proxy (Caddy) | caddy | 2 | our choice, replaces nginx-ingress and cert-manager | 127.0.0.1:8443 |
| postgres | postgres | 16-alpine | as iaa | none |
| kafka (Redpanda, PLAINTEXT) | redpandadata/redpanda | v24.2.7 | as iaa | none |
| redis-auth, redis-prov, redis-cons | redis | 7.2-alpine | authority-iaa-chart v1.9.25 app-values/Redis/values.yaml:22-24 (redis 7.2, password `redis`) | none |
| openbao + openbao-seed | quay.io/openbao/openbao | 2.7.3 | openbao-chart v1.5.5 `charts/values.yaml` line `imageTag: 2.7.3` (`security/access-control-and-trust/encryption/openbao/openbao-chart`) | none |
| ejbca | development/iaa/ejbca-preconfig | 1.0.3 | application.yaml:216-239; its `FROM keyfactor/ejbca-ce:8.2.0.1` (`cross-cutting/samples/ejbca-preconfig` v1.0.3 Dockerfile:1) | none |
| keycloak (realms authority, onboarding) | quay.io/keycloak/keycloak | 26.4.7 | application.yaml:75-77 (chart image 26.4); 26.4.7 as iaa | 127.0.0.1:52180 (admin) |
| Simpl Keycloak plugin (jar) | keycloak-authenticator | 2.9.2 | values.yaml `keycloak_authenticator.targetRevision: 2.9.2`; URL application.yaml:159. sha256 6f3f3a30fdd7fe94606805e6a96693587ae706664b0ba6c878eddc948d421fb8 | none |
| authentication-provider-be | .../authentication-provider-federation/authentication-provider/authentication-provider-be | 3.0.7 | plan 1.2 (registry manifest check 8 Dec 2026) | 127.0.0.1:52105 |
| users-roles-be | .../user-roles/user-roles/users-roles-be | 3.0.4 | values.yaml `users_roles.targetRevision` | 127.0.0.1:52104 |
| security-attributes-provider-be | .../security-attribute-provider-federation/security-attributes-provider/security-attributes-provider-be | 3.0.5 | values.yaml `sap` | 127.0.0.1:52103 |
| identity-provider-be | .../identity-provider-federation/identity-provider/identity-provider-be | 3.0.5 | plan 1.2, [A]:188-201 | 127.0.0.1:52102 |
| onboarding-be | .../onboarding/onboarding/onboarding-be | 3.0.4 | plan 1.2, [A]:161-173 | 127.0.0.1:52101 |
| tier1-gateway | .../supporting-security-services/gateway/tier-1-gateway | 3.0.5 | values.yaml `tier1_gateway` | 127.0.0.1:52100 |
| tier2-gateway | .../gateway/tier-2-gateway | 3.0.7 | plan 1.2, [A]:174-187 | none (aliased as tls.authority.auth.simpl.test) |
| tier2-proxy | .../gateway/tier-2-proxy | 1.7.2 | plan 1.2, [A]:227-239 | none |
| authority-init (one-shot) | python | 3.13-alpine | our choice, runs the chart's job as python | none |
| onboarding-fe, users-roles-fe, identity-provider-fe, authentication-provider-fe, sap-fe | `.../<component>-fe` | 3.0.5, 3.0.4, 3.0.8, 3.0.5, 3.0.2 | authority-iaa-chart v1.9.25 values.yaml `fe_*` targetRevision; registry paths in PHASE-2-LOG.md | none (behind the proxy) |
| `<name>-fe-copy` x5, fe-prep (one-shots) | the FE images, nginx | same, nginx:1.31-alpine | onboarding-fe v3.0.5 charts/templates/deployment.yaml:35-100 | none |
| landing | python | 3.13-alpine | chart `frontend/root/` (chart uses python:3.14.4) | none |
| mailpit | axllent/mailpit | v1.34.0 | common-components-chart v4.1.2, chart jouve/mailpit 0.39.1 appVersion 1.34.0 | none (UI behind the proxy) |
| apprise | caronc/apprise | 1.5.0 | common-components-chart v4.1.2 apprise_notification, chart apprise-notification-service 1.0.2 `appriseVersion` | none |

Registry prefix for the Simpl images: `code.europa.eu:4567/simpl/simpl-open/`. Debug ports bind to 127.0.0.1 only and exist so the smoke test can
call a backend directly (the phase A finding: backends do not verify token signatures, never expose them). The catalogue chain and the provider and consumer agents are not in phases 0 to 2.

## Names, TLS and ports

- Suffix `simpl.test`, namespace tags `auth`, `prov`, `cons`. Tier 1 host: `authority.be.auth.simpl.test` (Tier 1 gateway, Keycloak under `/auth`). Tier 2 host: `tls.authority.auth.simpl.test`.
- `certgen` makes a local CA (`certs/ca.crt`, 10 years) and one server certificate with 19 explicit `simpl.test` names (plan 2.1: a wildcard does not cover three labels). The CA carries a critical nameConstraints extension: permitted `simpl.test` and `.simpl.test` (DNS), e-mail at `simpl.test`, every IP address excluded, so it cannot vouch for any other name (`openssl x509 -in certs/ca.crt -noout -ext nameConstraints`). The server certificate has no `localhost` or IP name for that reason (D36).
- Every container reaches the public names through network aliases on the proxy. The Tier 2 name is an alias on the Tier 2 gateway container itself, so mTLS never passes the proxy.
- JVMs trust the CA through `certs/cacerts` (a copy of the JDK cacerts plus the CA, password `changeit`), set with `-Djavax.net.ssl.trustStore`.
- Port 8443 instead of 443, see D21. The token issuer is therefore `https://authority.be.auth.simpl.test:8443/auth/realms/authority`.

## Environment values and where they come from

Every value in `docker-compose.yml` has its chart file and line in a trailing comment. Spring `application.yml` blocks are in `config/`; each file header cites its source.
Values that the charts read from OpenBao carry the path as `# vault:secret/data/...`; `openbao/seed.sh` writes the same values there (D6).

| Service | Variables and files | Source |
|---|---|---|
| keycloak | KC_HOSTNAME, KC_HOSTNAME_ADMIN, KC_PROXY_HEADERS, KC_DB*, KC_BOOTSTRAP_ADMIN_*, USERS_ROLES_BASE_URL, KEYCLOAK_BASE_URL, AUTHENTICATION_PROVIDER_BASE_URL, REALM, KEYCLOAK_ADMIN* | application.yaml:62-139 |
| keycloak realms | `keycloak/authority-realm.json`, `onboarding-realm.json`: byte copies of `charts/data/keycloak/authority.json` and `onboarding.json` at v1.9.25 (`git show v1.9.25:charts/data/keycloak/authority.json`) | authority-iaa-chart v1.9.25 |
| ejbca | HTTPSERVER_HOSTNAME, MANAGEMENT_END_ENTITY_*, DATABASE_*, TLS_SETUP_ENABLED, T1_GATEWAY, NAMESPACE; `ejbca/kubectl` shim | application.yaml:216-239; app-values/ejbca/values.yaml:4; ejbca-preconfig v1.0.3 entrypoint.sh |
| authentication-provider-be | `config/ap.yml`, `config/ap-kafka.yml`, CRYPTO_SECRETKEYBASE64, SPRING_DATASOURCE_*, SPRING_DATA_REDIS_PASSWORD | application.yaml:1040-1108; authentication-provider-be v3.0.7 charts/values.yaml:60-200 and application.yml |
| users-roles-be | `config/users-roles.yml`, `config/users-roles-kafka.yml`, env | application.yaml:700-745; users-roles-be v3.0.4 charts/templates/configmap.yaml:7-26; documents/deployment-guide/README.md:131-148 (user sync) |
| security-attributes-provider-be | `config/sap.yml` | application.yaml:620-662; app-values/SAP/values.yaml |
| identity-provider-be | `config/idp.yml`, keystore and truststore from `state/ejbca-out` | application.yaml:897-960; app-values/identity-provider/values.yaml |
| onboarding-be | `config/onboarding.yml`, env | application.yaml:785-846; onboarding-be v3.0.4 configmap.yaml:7-13 |
| tier1-gateway | env, `config/gateway.yml` | tier-1-gateway v3.0.5 charts/templates/env-configmap.yaml; application.yaml:252-300, 429-438 |
| tier2-gateway | env, `config/t2gw.yml` (routes and ABAC verbatim from `app-values/tier2-gateway/values-routes-authority.yaml`), `config/t2gw-kafka.yml` | tier-2-gateway v3.0.7 charts/templates/env-configmap.yaml, spring-configmap.yaml; application.yaml:880-924 |
| tier2-proxy | env, `config/t2proxy.properties` | tier-2-proxy v1.7.2 charts/values.yaml; application.yaml:932-951 |
| authority-init | `authority-init/init.py` | init-authority/job.yaml v1.9.25:128-400 |
| postgres | `init/01-databases.sh`, 22 databases | application.yaml:120-135 (`<ns>_<service>`) |

## Findings worth knowing (phase 1)

- EJBCA with the kubectl shim works unchanged: the preconfig script builds ManagementCA, SimplCA and OnBoardingCA and the SuperAdmin keystore by itself. Cold start about 6 minutes emulated.
- The Identity Provider obtains a certificate from EJBCA over mutual TLS (REST `pkcs10enroll`) with the real SuperAdmin keystore and the ManagementCA truststore from the shim. No extra setup.
- OCSP: the Tier 1 gateway route `/ocsp` to EJBCA answers `good` for the authority credential (signed by OnBoardingCA). The route `/ca/<name>` returns PKCS7 (not PEM or DER).
- The plugin login works with the unpatched realm: the m.t token carries `client-roles`, `participant_id` and `identity_attributes`. The authority participant has no identity attributes, so `identity_attributes` is an empty list.
- Keycloak 26.4.7 loads plugin 2.9.2 and the realm without the eidas and oid4vp jars. The Keycloak image is arm64 native, only the Simpl images are emulated.
- With `KC_HOSTNAME_BACKCHANNEL_DYNAMIC` set (as in iaa phase B) the discovery document lists a `token_endpoint` without `/auth`. Removed here, the chart does not set it.
- Users and Roles needs `spring.liquibase.contexts: test` to sync the realm users (15 users); `GET /tier1/v2/users?email=m.t@email.com` returns one user with NOTARY and SIMPL_USER.
- The authority talks to itself over Tier 2: the AP calls `https://tls.authority.auth.simpl.test:8443/...` with its own credential and ephemeral proof, and the Tier 2 gateway answers (chain credential, OnBoardingCA, SimplCA).
- The Tier 2 gateway answers HTTP 403 (not a TLS failure) to a client without certificate.
- Tier 2 proxy 1.7.2 forces SASL PLAIN for its Kafka consumer. Redpanda offers no PLAIN, so its credential-updated consumer loop logs errors and retries. The proxy itself serves (D23).

## Deviations (continues FULL-STACK-PLAN.md section 6, same numbering)

| # | Real deployment | Here | Reason | Status |
|---|---|---|---|---|
| D1 | Kubernetes, ArgoCD, helm, nginx-ingress, cert-manager | Docker Compose on OrbStack, Caddy, a local CA | scope | in place |
| D2 | Public DNS and trusted certificates | `*.simpl.test`, local CA, hosts line and keychain trust by Barry (BARRY-SUDO-STEPS.md); the build itself needs neither | no public domain | in place |
| D3 | Postgres by Zalando operator | one postgres 16, 22 databases | memory | in place |
| D4 | Kafka with SASL_PLAINTEXT per service user | Redpanda PLAINTEXT, overridden in `config/*-kafka.yml` | feasibility R4 | in place, see D23 |
| D5 | Keycloak `start` through the bitnami chart | `start-dev`, one Keycloak (authority) so far | memory | in place |
| D6 | OpenBao HA, bank-vaults webhook injects `vault:` env | one dev node, `openbao/seed.sh` writes the paths, compose values are hand written with the path as a comment (no generator) | no webhook in Compose | in place |
| D7 | EJBCA init container with `kubectl create secret` | shim `ejbca/kubectl` copies the two files to `state/ejbca-out` | no Kubernetes API | in place, works |
| D8 | EJBCA as helm chart 1.0.7 with its own image | the `ejbca-preconfig` image run as the server | simpler | in place, works |
| D9 | FE init containers (three steps in one pod) | one `<fe>-fe-copy` one-shot per FE (in the FE image), one shared `fe-prep` one-shot (`fe/prep.sh`, nginx:1.31-alpine, the chart's process step without `apk add`), then the FE container; a named volume per FE | no pods | in place, works (the `dhi.io/nginx` based images have a shell) |
| D10 | Tier 2 gateway as LoadBalancer on 443 | alias on the container, `SERVER_PORT=8443` (no non-root bind issue) | no load balancer, D21 | in place |
| D11 | Monitoring, logging, OTLP | Out, tracing probability 0 in every config | Barry's scope | in place |
| D12, D13 | VC issuer, asset orchestrator | `stubs-min` (python, logs every request): `POST /vcIssuerService/v1/credentials/issue` (not a signature, a marker proof) and `/v1/workflowDefinitions`; nothing else. No agent chart deploys the signer or the orchestration platform | scope | in place (phase 4: everything else of the old stubs is real) |
| D18 | Realms imported from the chart | REAL realm files, unpatched, plus the real plugin jar; no `patch-realms.py` | real plugin works | in place |
| D20 | Image platform | linux/amd64 forced for Simpl images (Keycloak, Caddy, Redis, Postgres, OpenBao are arm64 native) | images are amd64 | in place |
| D21 | Public port 443 | **8443**, loopback only (`127.0.0.1:8443`); all URLs, the Keycloak issuer, T1 gateway URL, CSR-independent hostnames and the OCSP and CRL URLs in certificates carry `:8443` | OrbStack owns `*:443` on this Mac (found 8 Dec; `lsof` as a normal user cannot see it, `netstat` shows it, and it stays when the proxy is stopped) | in place |
| D22 | tier-2-proxy runs as uid 1001 | `user: "0:0"` | cannot create `/app/certs/_ca` on a fresh named volume | in place |
| D23 | tier-2-proxy consumes Kafka with SASL PLAIN | no SASL in Redpanda, so its credential-updated listener fails and retries | plan 2.8 risk | CLOSED in phase 3 by D39 (original text: apache/kafka 4.1.1 with SASL if the proxy needs events, phase 3 or 4) |
| D24 | Users and Roles user sync not enabled in the chart values | `spring.liquibase.contexts: test` set (documented sync switch) | the realm users must exist in Users and Roles for the plugin login | in place |
| D25 | Authority init as a Kubernetes job (`enableAutomaticInitialization`, off by default) | `authority-init/init.py`, the same eight calls | no job runner | in place |
| D26 | Mail through apprise and mailpit | on in IdP, Onboarding and Users and Roles, to `apprise:8000` and `mailpit:1025` (was off in phase 1) | phase 2 | closed |
| D27 | Debug access | backends published on 127.0.0.1:52100 to 52105 and Keycloak admin on 52180 | smoke test and curl | in place |
| D28 | Per-service secrets from OpenBao | `name = user = password` for databases, `admin` for Keycloak, `changeit` for EJBCA and truststores, fixed AES key for the AP | local use | in place |
| D29 | JVM trust from the image | `-Djavax.net.ssl.trustStore` pointing to `certs/cacerts` on every JVM, `KC_TRUSTSTORE_PATHS` on Keycloak | local CA | in place |
| D31 | The credential install in the authority init is a single call | `authority-init/init.py` retries it (up to 20 times, 15 s apart). On a clean start the Authentication Provider checks the new credential through OCSP and EJBCA answers UNKNOWN for a certificate it issued seconds ago (400 "status is UNKNOWN"); the second attempt succeeds | EJBCA responder warm-up, seen on both clean starts | in place |
| D30 | Tier 1 gateway external routes (catalogue chain) | five routes from application.yaml:300-316 in `config/gateway.yml`; the services carry the chart's names as network aliases | phase 4 | closed (`/adapter` answers 200) |
| D32 | Mailpit with UI and SMTP auth files, SMTP on 587 | no UI login, `MP_SMTP_AUTH_ACCEPT_ANY`, SMTP on the default 1025 (non-root, no privileged port), `mode=insecure` as in the chart URL | local use | in place |
| D33 | Apprise with the image's default worker count | `APPRISE_WORKER_COUNT=2` (default is 2 x CPUs + 1 = 37 on the 18 CPU VM, killed by the 512 MiB limit, mail got 502) | emulation and memory | in place |
| D34 | Apprise behind a service on port 80, 2 replicas, NFS state | one container on port 8000, the chart's patched `nginx.conf` (`proxy_request_buffering on` for `/notify`, `apprise/nginx.conf`), no persistence | no cluster | in place |
| D35 | Browser trusts the real CA | the Playwright smoke test trusts the proxy key by hash (`--ignore-certificate-errors-spki-list`) and maps names with `--host-resolver-rules`; Barry's own Chrome uses the keychain step | Barry's two sudo steps not done yet, Chromium cannot take a CA file on macOS | in place |
| D36 | Certificates for any name | the CA is name constrained to `simpl.test`; server certificate without `localhost` and IP | the CA goes into Barry's login keychain, so it must only vouch for the test names | in place |
| D37 | Spring services 1 GiB each in the chart | 768 MiB (AP 896 MiB) | docker stats showed 92 to 99 percent used at 640 and 768 MiB | in place |
| D38 | Participant list for the notary (plan 4, phase 2) | the page needs role IATTR_M (`m.m`); the notary `m.t` sees the request as APPROVED in the request list | role restriction in the identity provider FE (upstream UI test uses `m.m` too) | plan text corrected, in place |
| D39 | Kafka (closes D23) | `apache/kafka:4.1.1` in KRaft mode instead of Redpanda (plan 2.8 option; the Simpl chart values use SASL_PLAINTEXT with PLAIN for the Authentication Provider, Users and Roles and the Tier 2 proxy). Listeners PLAINTEXT 9092 (existing clients), SASL_PLAINTEXT 9093 (users `{auth,prov,cons}_{usersroles,authprovider,tier2gw}`), controller 9094; heap 384 MiB, limit 768 MiB. The authority proxy and both agent proxies use 9093 with SASL | the proxy's consumer is hard-wired to SASL PLAIN | in place |
| D40 | Agent charts are Kubernetes charts | `agents/gen.py` writes `docker-compose.agents.yml` and the config files per agent from the chart tags (provider-iaa-chart v1.9.25, consumer-iaa-chart v1.9.26, same component versions as the authority); merged by `.env` (`COMPOSE_FILE`) | one template, two agents | in place |
| D41 | Init container `check-authentication-provider` of the Tier 2 gateway and proxy (tier-2-gateway v3.0.7 `charts/templates/deployment.yaml:48-85`) | the entrypoint is wrapped: wait with `wget` for `GET /tier1/v2/credentials/active` = 200, then `exec java -jar /app.jar` | no init containers in compose; same behaviour (they sit in "waiting for the credential installation" until the credential is installed, then start) | in place |
| D42 | Keycloak realm import for the agents | `adorsys/keycloak-config-cli:6.5.1-26` one-shot with the chart's `participant.yaml` (byte copies in `keycloak/participant-realm-*.yaml`, variable substitution as in `keycloak-autoconfigure/job.yaml`), without the chart's first-broker-login pre-step | no eIDAS or broker use here | in place |
| D43 | Consent management | not deployed (optional in the task, costly: another backend, database, Keycloak client). The provider Tier 1 gateway gets `CONSENT_MANAGEMENT_URL=http://consent-management-be-prov:8080` (a host that does not exist) because the data-provider profile route has the placeholder `${consent-management.url}` and the gateway does not start without it (tier-1-gateway v3.0.5 `env-configmap.yaml:15-17`). The role `CONSENT_M` and user `d.c` exist in the realm | phase 4 or later | open |
| D44 | Postgres connections | `max_connections=400`, `shared_buffers=64MB`, limit 768 MiB. The stack with two agents uses about 100 connections; at the default 100 Keycloak logins failed ("remaining connection slots are reserved") and the plugin could not read roles, so tokens had no `credential_id` and the backends answered 401 "Missing required claims" | resource | in place |
| D45 | Onboarding templates | provider: a new template (DATA_PROVIDER; DATA_PROVIDER, DATA_PROVIDER_PUBLISHER, CATALOGUE_SEARCHER). Consumer: the real onboarding allows exactly one template per participant type (second one: HTTP 409 `uc_onboarding_procedure_template_participant_type`), so the phase A template (CONSUMER, DATA_SEARCHER) is reused and `m.m` adds CATALOGUE_SEARCHER at participant level in the SAP (IDENTITY-ATTR.md step 2). `agents-init.sh` also maps attributes to roles in each agent's Users and Roles (SD_PUBLISHER to DATA_PROVIDER_PUBLISHER, CATALOG_R to CATALOGUE_SEARCHER, RESEARCHER to DATA_SEARCHER) so the tokens carry `identity_attributes` | plan 2.5 | in place |
| D46 | Credential flow through the UI | the UI run is on a freshly onboarded consumer participant (`UI_CREDENTIAL=1 ./agents-init.sh cons`), not a renewal: in identity-provider-be v3.0.5 a revoked credential stays the participant's active credential (CSR upload answers 403 "Active credential already present") and onboarding-fe disables "Upload credential request" once the request has a credentialId. After the UI install the consumer agent is that new participant; the Tier 2 gateway and proxy pick up the credential by themselves (Kafka event) | upstream behaviour | in place |
| D47 | Debug ports for the agents | provider 52200 (T1), 52204 (Users and Roles), 52205 (AP), 52280 (Keycloak admin); consumer 52300, 52304, 52305, 52380, all on 127.0.0.1 | smoke test and curl | in place |
| D48 | Identity provider URL in the agent Authentication Providers | left as in the chart (`identity-provider-be` host of the authority namespace, not resolvable here); the agents never call it, the authority Tier 2 does | not needed in phase 3 | in place |
| D49 | Service names in routes | the chart's in-cluster names exist once per agent, and both agents share one compose network: the agent Tier 1 and Tier 2 routes (`agents/gen.py`) point at `sd-tooling-<x>`, `catalogue-client-be-<x>`, `edc-connector-adapter-<x>`, `edc-<x>:19193/19191/19194`, `contract-consumption-<x>`, `schema-sync-<x>`; the authority routes stay verbatim and the authority containers carry the chart names as aliases (`xsfc-service`, `adapter-service`, `schema-manager-service`, `quality-scoring-service`) | one network, two agents | in place |
| D50 | EDC participant id | the chart sets it to the namespace; here it is the participant id of the agent's Authentication Provider (`catalogue/set-ids.sh` writes `PROV_PARTICIPANT_ID` and `CONS_PARTICIPANT_ID` into `.env`). The edc-connector-adapter writes the AP id as `odrl:assigner` into the policy, the provider EDC puts its own id into the agreement, and the consumer EDC refuses "Policy in the contract agreement is not equal to the one in the contract offer" when they differ (found in the first negotiation). After recreating an EDC the Tier 2 gateway of that agent must be restarted (it keeps the old container IP) | found while building | in place |
| D51 | Proxy certificate and truststore | the chart's init container (`curl <proxy>:3000/cert` into a truststore) is a one-shot `edc-trust-<x>` (eclipse-temurin 21: JDK cacerts + local CA + proxy certificate into a volume). EDC and the schema manager use it with `-Dhttps.proxyHost`, `-Dhttps.proxyPort=3001`. The data1 services (sd-tooling-be 1.31.0, schema-sync, catalogue-client-be, edc adapter, contract consumption) do NOT use the proxy: simpl-http-client-lib fetches key pair, credential and ephemeral proof from the AP (`AUTHENTICATION_PROVIDER_SERVICE_URL`) and calls the Tier 2 gateway directly with mTLS (`TIER2_PROXY_*` only exists from sd-tooling v1.34.0); they trust the local CA through `-Djavax.net.ssl.trustStore=/etc/simpl-full/cacerts` | R4.1 behaviour | in place |
| D52 | Schema manager proxy flags | chart: `-Dhttp.proxyHost` and `-Dhttps.proxyHost`; here only https, so the plain http traffic to Fuseki does not go through the authority proxy | Fuseki is on the same network | in place |
| D53 | Vocabulary manager | not deployed (optional in the task); `SEMANTIC_VALIDATION_ENABLED=false`; the two T1 routes to it exist as in the chart and answer 5xx | optional | open |
| D54 | Federated catalogue without Neo4j | as simpl-real: the SD is stored and searched (quick, advanced, by property), the Cypher `/query` endpoint is not available | memory | in place |
| D55 | Authority post-install import | the chart's `import-ttl` job (public GitLab URL) and an authority user uploading the shape are one idempotent one-shot `catalogue-bootstrap`: demo shape to the schema manager, SIMPL ontology to the federated catalogue (files copied from simpl-real into `test-data/catalogue/`) | no outbound dependency | in place |
| D56 | SD UI wizard | opened and step 1 accepted in the browser test; not driven to the last step (the signer of the chart is not deployed, D12). The publication in the smoke test is the API call the wizard makes | scope | open |
| D57 | EDC build | the OFFB-31 patched `connector-be:1.1.3-offb31` as in simpl-real (D17); contract manager, transfer extension and S3 as simpl-real (off, dummy); health check = any HTTP answer on the management port, the build has no `/api/check/health` | asset orchestrator out of scope | in place |
| D58 | Access policy of the demo offering | the EDC access policy has no CONSUMER constraint (the adapter writes action `search` only), so the EDC catalogue lists the dataset for every participant; the refusal is at the federated catalogue (search with a token without CONSUMER: 0 results, quick and advanced). The SD documents are served at `https://files.prov.simpl.test:8443/static/pdf/...` (sd-tooling resolves the address, `files.simpl.test` of simpl-real does not exist) | what the real chain does | in place |
| D59 | Debug ports phase 4 | listed in "The catalogue chain" above, all on 127.0.0.1 | smoke test and curl | in place |
| D60 | Off-boarding images | built from the run 5 source (`spec-factory-runs/simpl-open-offboarding-run5/build/work`) with `offboarding/build-images.sh`, tags `simpl-full-offboarding-be:run5` and `-ui:run5`, source and checksums in `state/offboarding-build.txt`; not the replaced tags | run 5 is under test | in place |
| D61 | Contract manager | WireMock `offboarding-wiremock` answers I10 (`/contract/v1/activeContractSummary`, zero agreements) but it is reached through the REAL Tier 2 gateways: route `/contract/**` in `agents/gen.py`, mTLS with a GA client certificate enrolled at EJBCA (`offboarding/ga-cert.sh`). I11 is not deployed | no real Contract Manager in R4.1 chart set | open |
| D62 | Shim | `offboarding/shim.py` (python, no dependencies) implements the neighbour contracts that the real components do not have: participant status table (D46), agents from the credential CN, roles from SAP through the mapping table, catalogue counts from fc-service, users pass-through to Users and Roles, tier1 users by applicantEmail; test hooks `POST /__shim/fault` | plan 5.3 | in place |
| D63 | Keycloak objects | clients `offboarding-be` (service account, IATTR_M, default scopes incl. the plugin claims dsCredentialId, dsRoles, dsParticipantId, dsAttributes, dsPublicKey, without them the real IdP answers 401 on PATCH), `offboarding-ui`, test client `offboarding-cli` (password grant, audience aud-offboarding-be), second operator e.j with IATTR_M (the realm has only m.m, four eyes needs two) | `offboarding/kc-init.py` | in place |
| D64 | EDC membership guard | OFFB-31 switched on in both EDCs: `simpl.membership.status.url` (shim), `simpl.membership.address.map` (Tier 2 protocol address to AP participant id), written by `catalogue/set-ids.sh` into `.env`, also when only the map changed | OFFB-31 | in place |
| D65 | credentialId | the real IdP id is `z` + base58btc(SHA-384 of the leaf certificate DER); the run 5 build binds the Tier 2 certificate with `z` + base58btc(0x12 0x20 + SHA-256 of the SPKI). The shim reports the build's id in `agents[]` and uses the real id for the credential calls | found by testing against a real credential | open (spec question) |
| D66 | Fresh provider per run | off-boarding destroys the provider, so `offboarding/reonboard-provider.sh` onboards a new one (about 2 minutes, then set-ids); `ensure-provider.sh` runs at the start of smoke-phase3.sh and smoke-phase4.sh; smoke-phase4.sh takes the contract definition of the CURRENT AP id because the EDCs keep old assets | re-runnable smoke | in place |
| D67 | Own database and topic | database `offboarding` in the shared postgres (`offboarding/db-init.sh`), Kafka topic `notifications` on the shared kafka | plan | in place |
| D68 | Users and Roles PUT | the shim sends `Accept: */*` because the real service answers 406 to `Accept: application/json` on PUT `/users/{id}` | found in phase 5 | in place |
| D69 | Catalogue count | counted by issuer `did:demo:stub-issuer`, which every participant shares (stubs-min), so the count is stack wide, not per participant | R4.1 SD carries no participant id filter in fc-service 1.1.1 | open |
| D70 | Phase 2 UI helper | pages up to 60 pages of the participant list (re-onboarding adds participants) | phase 5 | in place |
| D71 | Catalogue and SD UIs | the Astro servers hit their 192 MiB heap after hours and stay unhealthy; `docker compose restart catalogue-ui-prov catalogue-ui-cons sd-ui-prov` fixes it, nothing changed | known | open |

## Findings worth knowing (phase 3)

- The Keycloak plugin needs Users and Roles for every login. When Postgres runs out of connections the login either fails or gives a token without `credential_id`, and the Tier 1 backends then answer 401 "Missing required claims in JWT". `agents-init.sh` retries the login until the claim is there (D44 removes the cause).
- The authority Tier 2 ABAC, as the tier-2-gateway v3.0.7 routes define it: `/authApi/v1/info/version` needs CONSUMER (consumer 200, provider 403); `/adapter/selfDescriptions` and `/fc/selfDescriptions/quickSearch` need one of CATALOGUE_SEARCHER, DATA_PROVIDER_PUBLISHER, APP_PROVIDER_PUBLISHER, INFRA_PROVIDER_PUBLISHER (the call needs a user token as well, the participant attributes alone are not enough); `/adapter/participants/resourceDescriptions` needs one of the three publisher attributes. The adapter service itself is phase 4 (500 "Failed to resolve adapter-service" after the ABAC passes).
- A call to the authority Tier 2 without a client certificate gets HTTP 403 from the gateway (not a TLS error).
- Installing a credential in the Authentication Provider (API or UI) is picked up by the agent's Tier 2 gateway and proxy through the Kafka credential-updated event, no restart needed.
- The credential install is accepted on attempt 1 in this run (D31 retry not needed after a warm authority).

## Findings worth knowing (phase 4)

- Real identity everywhere: the EDC reads the identity attributes of its agent from the AP (`/participant/identityAttributes`), builds its DSP token from them, and the other EDC verifies it (log lines `SimplIdentityService::obtainClientCredentials` and `verifyJwtToken`).
- The real Tier 1 gateways keep `WEB_MVC_BEARER_TOKEN_REQUIRED=true` (the real app-values); every call in the smoke test uses a real plugin-login token and nothing broke, unlike simpl-real which set it to false.
- The real quality scoring service (data-quality-rules 1.0.0) accepts the demo offering and scores it (overallScore 51, classification Good); the stub of simpl-real is gone.
- The catalogue UI and SD UI are Astro SSR servers: they need `NODE_EXTRA_CA_CERTS` (local CA) and `PUBLIC_ALLOWED_DOMAINS=**.simpl.test` (the public host comes from `X-Forwarded-Host`).
- `stubs-min` logs every request; after a full smoke run it holds exactly one VC issue call and one workflow call, no AP and no quality scoring path.

## Findings worth knowing (phase 5)

- A revoked credential is refused by the Tier 2 gateways after the OCSP cache of the Authentication Provider (30 s by default), not at once; the first refusal was seen 23 to 25 s after the revocation (PHASE-5-LOG.md, D46 answer).
- Off-boarding order that works: stop (active SD), the provider revokes its SDs in the real fc-service, off-board again: COMPLETED. A NOT_POSSIBLE check can only be passed with a forced request (four eyes, operators m.m and e.j).
- Run 5 bugs D156 and the a11y defect show against the real stack, the confirmation takes 4.7 s; D134 was not exercised.

## Files

    docker-compose.yml        project simpl-full
    certgen/gen.sh            local CA, server certificate, JVM truststore
    proxy/Caddyfile           routes: authority Tier 1, authority front ends by path, mailpit
    init/01-databases.sh      22 databases
    openbao/seed.sh           KV paths
    ejbca/kubectl             shim
    keycloak/                 real realm files and the plugin jar (providers/)
    config/                   Spring application.yml blocks, Kafka overrides, Tier 2 routes
    authority-init/init.py    authority initialisation
    phase-b/                  seed.sh, smoke-b.sh, lib.sh copied from ../iaa and moved to the new names
    fe/prep.sh, fe/landing/    front end init (process step), landing page from the chart
    apprise/nginx.conf        the chart's patched apprise nginx config
    test-data/ValidDoc.pdf    upstream onboarding test document
    smoke-phase0.sh, smoke-phase1.sh, smoke-phase2.sh, lib.sh, smoke-helpers/Fetch.java, smoke-helpers/phase2_ui.py
    screens/phase2/           screenshots of the last browser run
    agents/gen.py             generator for the two agents; agents-init.sh onboarding and credential flow; docker-compose.agents.yml, .env (generated / glue)
    fe/prep-agent.sh          front end init for the participant UIs; keycloak/participant-realm-*.yaml (real realm files)
    smoke-phase3.sh, smoke-helpers/phase3_ui.py, screens/phase3/, state/agents/*.json
    catalogue/gen.py          generator of docker-compose.catalogue.yml and proxy/catalogue.Caddyfile; catalogue/stubs_min.py, bootstrap.sh, set-ids.sh, schema-manager-fe-env-config.js
    test-data/catalogue/      shape and ontology (copied from ../smoke)
    smoke-phase4.sh, smoke-helpers/phase4_ui.py, screens/phase4/
    offboarding/              phase 5: build-images.sh, kc-init.py, ga-cert.sh, shim.py, db-init.sh, nginx.conf, wiremock/, reonboard-provider.sh, ensure-provider.sh; docker-compose.offboarding.yml, proxy/offboarding.Caddyfile
    smoke-phase5.sh, smoke-helpers/phase5_ui.py, screens/phase5/, state/offboarding/, state/offboarding-build.txt
    up.sh, reset.sh
    PHASE-0-LOG.md, PHASE-1-LOG.md, PHASE-2-LOG.md, PHASE-3-LOG.md, PHASE-4-LOG.md, PHASE-5-LOG.md, BARRY-SUDO-STEPS.md
