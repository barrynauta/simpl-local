# Simpl-Open R4.1 Onboarding backends and Tier 1 gateway (phases A and B), compose project `simpl-iaa`

The real Onboarding, Identity Provider, Security Attributes Provider and Users and Roles backends of Simpl-Open R4.1,
published images, not rebuilt. No UIs. A full onboarding runs with curl: applicant request, document, notary approval,
participant with an id and identity attributes, read back from the real Identity Provider and Security Attributes Provider.
Since phase B the Tier 1 gateway 3.0.5 sits in front and verifies token signatures. Phase C (`../demo/run-story-iaa.sh`) lets the real stack read its identity from here.

Pins come from Governance Authority agent chart v4.1.3, which pins `authority-iaa-chart` v1.9.25
(`git show v1.9.25:charts/values.yaml` in `cross-cutting/agents/agent-iaa/authority-iaa-chart`, see FEASIBILITY-REAL-ONBOARDING.md).
Paths below are relative to `/Users/barrynauta/src/gitlab`. "chart application.yaml" means
`cross-cutting/agents/agent-iaa/authority-iaa-chart` `charts/templates/application.yaml` at v1.9.25.

## Run

    cd simpl-demo/real-stack/iaa
    bash certs/gen-dummy-certs.sh        # once: dummy EJBCA keystore and truststore for the Identity Provider
    docker compose -p simpl-iaa up -d
    bash smoke.sh                        # waits for the stack, runs seed.sh, walks one onboarding, ends with ALL CHECKS PASSED
    docker compose -p simpl-iaa down     # add -v to wipe data

Needs code.europa.eu:4567 (public, no login), quay.io (Keycloak 26.4.7) and Docker Hub. The Simpl images are linux/amd64
and run under emulation on Apple silicon (`platform: linux/amd64`). Clean start with the gateway (down -v, up, smoke to ALL CHECKS PASSED) took about 4 minutes on this machine (images already pulled; the smoke waits for the emulated Java services).

If the realm files in `keycloak/` are missing, regenerate them:

    G=/Users/barrynauta/src/gitlab/cross-cutting/agents/agent-iaa/authority-iaa-chart
    git -C $G show v1.9.25:charts/data/keycloak/authority.json  > /tmp/authority.json
    git -C $G show v1.9.25:charts/data/keycloak/onboarding.json > /tmp/onboarding.json
    python3 keycloak/patch-realms.py /tmp/authority.json /tmp/onboarding.json keycloak

## What runs

| Service | Image (under `code.europa.eu:4567/simpl/simpl-open/` unless noted) | Tag | Host port |
|---|---|---|---|
| onboarding-be | governance/participant-management/onboarding/onboarding/onboarding-be | 3.0.4 | 51101 |
| identity-provider-be | security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-be | 3.0.5 | 51102 |
| security-attributes-provider-be | security/access-control-and-trust/security-attribute-provider-federation/security-attributes-provider/security-attributes-provider-be | 3.0.5 | 51103 |
| users-roles-be | governance/participant-management/user-roles/user-roles/users-roles-be | 3.0.4 | 51104 |
| tier1-gateway | tier-1-gateway (see compose) | 3.0.5 | 51100 (also serves Keycloak under `/auth`) |
| keycloak (realms `authority` and `onboarding`) | quay.io/keycloak/keycloak | 26.4.7 | 51180 (root path, for admin calls only) |
| postgres (5 databases, one per service) | postgres | 16-alpine | 51432 |
| redis (Identity Provider, SAP, Users and Roles) | redis | 7.2-alpine | 51379 |
| kafka (Redpanda, for Users and Roles only) | redpandadata/redpanda | v24.2.7 | none |

Health endpoint on all four backends: `/actuator/health`. Not deployed: the three front ends, Authentication Provider, OpenBao, EJBCA, mail.

Users, set by `seed.sh` (password `Simpl-demo-1`, applicant `Simpl-demo-Applicant-1`):
`m.t` (NOTARY) and `e.j` (T2IAA_M, creates templates) in realm authority; applicant `aliza.clay@example.com` in realm onboarding.
Tokens come from the public client `frontend-cli` with the password grant, for example
`curl -d client_id=frontend-cli -d username=m.t -d password=Simpl-demo-1 -d grant_type=password http://localhost:51100/auth/realms/authority/protocol/openid-connect/token` (through the gateway, so the issuer matches).
The role claim the backends read is `client-roles`.

## The curl onboarding (what smoke.sh does)

1. Applicant `POST /tier1/v2/onboardingRequests` on onboarding-be with the template id and an organisation name (201, IN_PROGRESS).
2. Applicant `PATCH /v1/onboardingRequests/{id}/documents` with the id of the document slot, file name `ValidDoc.pdf` and base64 content.
3. Applicant `POST /v1/onboardingRequests/{id}/submit` (IN_REVIEW; the template has no validation rules, so no evaluation step).
4. Notary `POST /v1/onboardingRequests/{id}/approve` (APPROVED, response carries `participantId`).
5. `GET http://localhost:51102/tier1/v2/participants/{participantId}` (Identity Provider: id, organization, applicantEmail, isAuthority).
6. `GET http://localhost:51103/tier1/v2/participants/{participantId}/identityAttributes` (SAP: the template's attributes, here CONSUMER and DATA_SEARCHER).

Smoke.sh runs this twice: straight on the backends (51101 to 51104) and through the gateway (`/onboardingApplicantApi`, `/onboardingManagementApi`, `/identityManagementApi`, `/sapApi` on 51100). Direct calls need no token for steps 5 and 6; through the gateway the notary token is required. The applicant token (realm onboarding) is accepted only on `/onboardingApplicantApi`.

## Environment values and where they come from

Config files in `config/` replace the Spring ConfigMap the chart mounts at `/config/application.yml`; each file header cites its chart source.
Env vars below are set in `docker-compose.yml`, which carries the line references next to every value.

| Service | Variables | Source |
|---|---|---|
| onboarding-be | SPRING_DATASOURCE_URL, _USERNAME, _PASSWORD; MICROSERVICE_IDENTITY_PROVIDER_URL, MICROSERVICE_USERS_ROLES_URL, MICROSERVICE_SECURITY_ATTRIBUTES_PROVIDER_URL | onboarding-be charts/templates/configmap.yaml:7-13 at v3.0.4 |
| onboarding-be | KEYCLOAK_SERVICE_ACCOUNT_CLIENT_SECRET | chart application.yaml:800-801 (the secret equals the `onboarding-sa` client secret in `onboarding.json`) |
| onboarding-be | keycloak.url, realm, service-account.client-id, eidas.enabled, email-service, simpl.notification | `config/onboarding.yml`, chart application.yaml:812-846 |
| users-roles-be | SPRING_DATASOURCE_*, SPRING_CONFIG_IMPORT, KEYCLOAK_URL, KEYCLOAK_APP_REALM, KEYCLOAK_MASTER_USER, KEYCLOAK_MASTER_PASSWORD, CLIENT_AUTHORITY_URL, DATABASESEEDING_ROLE_IDENTITY_ATTRIBUTES_MAPPING_ENABLED, MICROSERVICE_AUTHENTICATION_PROVIDER_URL | users-roles-be charts/templates/configmap.yaml:7-26 at v3.0.4; app-values/Users-Roles/values.yaml |
| users-roles-be | Kafka settings | `config/users-roles-kafka.yml`, chart application.yaml:719-745 |
| security-attributes-provider-be | SPRING_DATASOURCE_*, SPRING_DATA_REDIS_PASSWORD, JAVA_TOOL_OPTIONS | chart application.yaml:620-639 |
| security-attributes-provider-be | redis, identity-provider URL, database-seeding, ephemeral-proof | `config/sap.yml`, SAP charts/values.yaml at v3.0.5, app-values/SAP/values.yaml |
| identity-provider-be | SPRING_DATASOURCE_*, SPRING_DATA_REDIS_PASSWORD, SPRING_SSL_BUNDLE_JKS_EJBCA_KEYSTORE_PASSWORD | chart application.yaml:897-911 |
| identity-provider-be | ssl bundle, redis, ejbca, federated-authorities-cache | `config/idp.yml`, IdP charts/values.yaml at v3.0.5, app-values/identity-provider/values.yaml |
| tier1-gateway | SPRING_PROFILES_ACTIVE, SERVER_PORT, GATEWAY_URL, KEYCLOAK_URL, service URLs, CORS, trusted proxies | chart application.yaml and tier-1-gateway charts/values.yaml (line comments in compose); `config/gateway.yml` |
| keycloak | KC_HOSTNAME, KC_PROXY_HEADERS, KC_DB*, KC_BOOTSTRAP_ADMIN_*, JAVA_OPTS_APPEND | chart application.yaml:62-139 |

Database names, users and passwords are the chart defaults (name = user = password), `init/01-databases.sh`.

## Deviations from the real deployment

| # | Real deployment | Here | Reason |
|---|---|---|---|
| 1 | Authority realm: `Custom browser` and `Custom direct grant` flows run the Simpl Keycloak plugin 2.9.2 (`attribute-authenticator`), which needs the Authentication Provider and OpenBao | Patched copy of `authority.json` (`keycloak/patch-realms.py`): built-in `browser` and `direct grant` flows; client `frontend-cli` gets a realm-role mapper to claim `client-roles` instead of the plugin scopes dsRoles, dsAttributes, dsParticipantId, dsPublicKey. Plugin jar not loaded. The realm imports with the unused custom flows inside | Plugin login fails without the Authentication Provider (feasibility R1). Side effect: tokens carry no `identity_attributes` and no `participant_id` claim |
| 2 | Tier 1 gateway in front of every backend does JWT validation and RBAC | Gateway 3.0.5 present since phase B; the backends stay reachable directly on 51101 to 51104 | Direct ports are kept for the seed script and the finding below. The backends decode the JWT and check roles but do NOT verify the signature: a token with the applicant's signature and `client-roles` edited to NOTARY was accepted by `approve` (tested 7 Dec 2026). List and read endpoints on SAP and IdP answer without any token |
| 3 | Authentication Provider, OpenBao, EJBCA present | Not deployed. IdP gets a dummy PKCS12 keystore and JKS truststore (`certs/gen-dummy-certs.sh`) and an unreachable `ejbca.url`; users-roles, SAP and IdP point to a non-existing `authentication-provider-be` | Participant creation does not call them (observed: approval works, feasibility section 2). Credential issuance would need them |
| 4 | Applicant registers in the Keycloak registration page | `seed.sh` creates the applicant with the Keycloak admin API and sets the password in a second call | No UI in phase A. Realm has `registrationEmailAsUsername`, so the user name is the e-mail |
| 5 | Passwords of the preconfigured users unknown (hashes only) | `seed.sh` resets e.j and m.t to `Simpl-demo-1` | Needed to get tokens |
| 6 | Keycloak `start` with TLS proxy and public hostname | `start-dev`, `KC_HOSTNAME=http://localhost:51100/auth` (phase B, see row 14), plain HTTP, heap 384 MB | Local use. Token issuer is `http://localhost:51100/auth/realms/<realm>`, reachable from the host only, which phase B must solve for the gateway (feasibility R2) |
| 7 | Kafka with SASL_PLAINTEXT and OpenBao credentials | Redpanda, `security.protocol: PLAINTEXT`, only for users-roles | Feasibility R4 |
| 8 | Onboarding `SPRING_CONFIG_IMPORT=/config/kafka.yml` | Not set | Onboarding no longer uses Kafka (onboarding-be charts/values.yaml:134-138) |
| 9 | Apprise mail on, OTLP tracing on | `simpl.notification.apprise.enabled=false`, tracing probability 0 | No mail server or collector. Services skip mails |
| 10 | Redis from the bitnami chart, image redis 7.2 | `redis:7.2-alpine` with `--requirepass redis` | Same major version, same password handling |
| 11 | Procedure template and its attributes made by a tier 2 manager in the UI | `seed.sh` makes one template through the API. Identity attributes are set with a second call (`PUT .../identityAttributes`): the create call ignores them | Feasibility R3 |
| 12 | Heap default | `-Xmx256m` on each Spring service, container limit 640 MB | Memory |
| 13 | Images pulled by tag from the registry | Same, platform forced to linux/amd64 | Images are amd64 only |
| 14 | Gateway issuer and JWKS built from the public hostname, Keycloak reached through the gateway | Gateway listens on 51100 (same as the published port), `GATEWAY_URL=http://localhost:51100`, Keycloak `KC_HOSTNAME=http://localhost:51100/auth`, root path, `KC_PROXY_HEADERS=xforwarded`; backends reach Keycloak directly on `keycloak:8080` | Issuer must be identical for the caller, the gateway and the backends. The gateway fetches its own JWKS through itself |
| 15 | Authentication Provider and EJBCA URLs of the gateway | Point to non-deployed hosts | Only used by routes this demo does not call |
| 16 | Onboarding `MICROSERVICE_USERS_ROLES_URL` | Set in compose (configmap.yaml:12) | A clean start showed onboarding crash-loops with a NullPointerException without it (it was missing in the phase A compose) |
| 17 | Registry reads from the real IAA (phase C) | Participant STATUS still comes from the Off-boarding stub | The real R4.1 Identity Provider has no participant status |

Nothing in a Simpl image was changed.

## Findings worth knowing

- All four backends boot without EJBCA, OpenBao, the Authentication Provider and a Kafka-with-auth setup. users-roles boots with Redpanda in PLAINTEXT. Identity Provider boots with dummy keystores and an unreachable EJBCA.
- SAP seeds nine built-in identity attributes itself (CONSUMER, DATA_PROVIDER, APP_PROVIDER, INFRA_PROVIDER, the three PUBLISHER ones, DATA_SEARCHER, CATALOGUE_SEARCHER). No seeding of attributes is needed.
- Approval creates the participant in the Identity Provider and assigns the template's identity attributes in SAP in one step. The Identity Provider participant has no status field.
- The notary is `m.t` (role NOTARY); `e.j` (T2IAA_M) manages templates. Applicant approve is refused with 403 in IN_REVIEW and 400 in IN_PROGRESS.
- On the Tier 1 v2 create path the applicant account must exist in Keycloak already (the call takes the identity from the token and has no password field).
- Backends do not verify the JWT signature. The gateway does: a forged NOTARY token is refused with 401 at the gateway and, as a finding, answered 200 APPROVED when sent straight to onboarding-be. Any claim about secured access needs the gateway in the path; the direct ports must never be exposed.
- The gateway answers 401, not 403, for a valid applicant-realm token on a route that only accepts the authority realm.
- The real Onboarding allows exactly one procedure template per participant type (unique constraint `uc_onboarding_procedure_template_participant_type`).
- A PUT that answers 204 gets 406 from the gateway if the request carries `Accept: application/json`.
