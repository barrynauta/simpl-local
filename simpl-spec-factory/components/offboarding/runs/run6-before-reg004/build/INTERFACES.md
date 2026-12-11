# Internal interfaces of the build (shared by backend, stack and UI)

Root: `work/`. Compose project `offb-factory-run6`, one file `work/docker-compose.yml`, started by `work/stack.sh up`
(`docker compose -p offb-factory-run6 up -d --build --wait`).

## Repositories (upstream layout, technology-stack.yaml)

- `work/offboarding-be/`: Spring Boot backend (Maven, Dockerfile, charts/, documents/, openapi/, LICENSE, NOTICE, CHANGELOG.md, README.md, sonar-project.properties, pipeline.variables.sh).
- `work/offboarding-fe/`: Angular micro-frontend (same layout without openapi/), image served by nginx.
- `work/stack/`: everything else of the test stack (keycloak realm, postgres init, wiremock stubs and extension, agents, certs, kafka).

## Compose services (names are fixed; tests use container names offb-factory-run6-<service>-1)

| service | image | inside port | host port |
|---|---|---|---|
| postgres | postgres:16-alpine (digest pinned) | 5432 | none |
| keycloak | quay.io/keycloak/keycloak:26.x | 8180 (KC_HTTP_PORT) | 8483 -> 8180 |
| kafka | apache/kafka (KRaft, one broker) | 9092 internal listener `kafka:9092`; external listener advertised `localhost:8485` | 8485 |
| stubs | WireMock 3 + own extension | 8080 | 8480 -> 8080 |
| agents | WireMock 3 (agents behind TLS) | 8080 (admin + plain http behind nginx) | 8481 -> 8080 |
| agents-tls | nginx, TLS with SNI per host, client cert required, proxies to agents:8080 passing Host | 443 | none |
| agent-untrusted | nginx with a cert NOT from the test CA | 443 | none |
| agent-private | nginx (or the same as agents-tls) with a private address on the internal network | 443 | none |
| certs | one-shot init container generating the test CA and all certs into volume `certs` | - | - |
| backend | build `./offboarding-be` | 8080 api, 8081 management | 8486 -> 8080, 8487 -> 8081 |
| backend-short | same image | 8080, 8081 | 8484 -> 8080 |
| ui | build `./offboarding-fe` | 80 (nginx) | 4733 -> 80 |

Networks: `internal` (default bridge, private range), `participants` (subnet `${PARTICIPANTS_SUBNET:-198.18.0.0/24}`).
agents-tls carries aliases `agent-01.example` ... `agent-60.example` and `agent-default.example` on `participants`;
agent-untrusted carries `agent-untrusted.example` on `participants`; agent-private carries `agent-private.example` on
`internal` only. backend and backend-short join both networks.

## Keycloak

- Issuer seen by everybody: `http://localhost:8483/realms/simpl` (set `KC_HOSTNAME=http://localhost:8483`,
  `KC_HOSTNAME_BACKCHANNEL_DYNAMIC=true`), so tokens from the host and from inside carry the same `iss`.
- Backend reaches Keycloak inside at `http://keycloak:8180` (JWKS and token endpoint).
- Realm `simpl`; realm roles IATTR_M, NOTARY, T1UAR_M, SD_PUBLISHER; clients and users of decisions E101, E111, E114, D154.
  User tokens: roles in `realm_access.roles`, `aud` contains `offboarding-be`, `sub` = the user id.
- `offboarding-be`: confidential, secret `offboarding-be-secret` (env), service account, client scopes
  participant:read, participant:offboard, resourceDescription:read, user:disable, tier1Users:read (as default scopes so the
  client credentials token carries them in `scope`); standard token exchange enabled; an exchanged token gets
  audience `identity-provider`.
- `offboarding-ui`: public, PKCE, redirect `http://localhost:4733/*`, web origin `http://localhost:4733`; its tokens must also
  carry `aud` `offboarding-be` (audience mapper) so the backend accepts them.
- Realm `other`: same users and roles, client `offboarding-tests`.

## Backend configuration (environment variables the compose file sets)

```
OFFBOARDING_DB_URL=jdbc:postgresql://postgres:5432/offboarding
OFFBOARDING_DB_USER=offboarding            OFFBOARDING_DB_PASSWORD=offboarding-pw
OFFBOARDING_DB_OWNER_USER=offboarding_owner OFFBOARDING_DB_OWNER_PASSWORD=offboarding_owner-pw   (Liquibase runs as owner)
OFFBOARDING_DB_MIGRATE=true                (false for the store-down backend)
OFFBOARDING_ISSUER_URI=http://localhost:8483/realms/simpl
OFFBOARDING_JWKS_URI=http://keycloak:8180/realms/simpl/protocol/openid-connect/certs
OFFBOARDING_TOKEN_URI=http://keycloak:8180/realms/simpl/protocol/openid-connect/token
OFFBOARDING_CLIENT_ID=offboarding-be       OFFBOARDING_CLIENT_SECRET=offboarding-be-secret
OFFBOARDING_AUDIENCE=offboarding-be        OFFBOARDING_IDP_AUDIENCE=identity-provider
OFFBOARDING_IDP_BASE_URL=http://stubs:8080/idp/tier1/v2
OFFBOARDING_CATALOGUE_BASE_URL=http://stubs:8080/catalogue/v1
OFFBOARDING_ONBOARDING_BASE_URL=http://stubs:8080/onboarding/v1
OFFBOARDING_USERSROLES_BASE_URL=http://stubs:8080/usersroles
OFFBOARDING_KAFKA_BOOTSTRAP=kafka:9092     OFFBOARDING_KAFKA_TOPIC=notifications
OFFBOARDING_AGENT_PORT=443
OFFBOARDING_TLS_CA=/certs/ca.crt
OFFBOARDING_TLS_CLIENT_CERT=/certs/ga-client.crt   OFFBOARDING_TLS_CLIENT_KEY=/certs/ga-client.key (PKCS#8 PEM)
OFFBOARDING_ALLOWED_AGENT_SUFFIXES=.example
OFFBOARDING_OWN_ADDRESS_RANGES=<internal network subnet, fixed in compose, e.g. 172.30.86.0/24>
OFFBOARDING_EXPIRY_JOB_INTERVAL=PT2S OFFBOARDING_RECOVERY_JOB_INTERVAL=PT2S OFFBOARDING_OUTBOX_RELAY_INTERVAL=PT2S
OFFBOARDING_TEST_CLOCK=true
OFFBOARDING_DATA_SPACE_NAME=Example Health Data Space
OFFBOARDING_AUTHORITY_NAME=Example Governance Authority
OFFBOARDING_AUTHORITY_CONTACT=support@ga.example
OFFBOARDING_TIME_ZONE=Europe/Brussels
backend-short only: OFFBOARDING_FORCED_REQUEST_EXPIRY=PT20S OFFBOARDING_LOCK_TTL=PT20S
```
Limits: `cpus: 1`, `memory: 1g`, `restart: unless-stopped`, `stop_grace_period: 25s`.
Health check: `wget -qO- http://localhost:8081/health/readiness` (image has busybox wget). Healthy within 60 s.

## Stub URLs the backend calls (bases above; paths from the contracts)

- IdP: GET /participants/{id}, GET /participants (UI), GET+PUT /participants/{id}/status,
  GET /participants/{id}/credentials?status=VALID&page=0&pageSize=100 (published contract paging), PATCH /credentials/{credentialId}.
- Catalogue: GET /participants/{id}/activeResourceDescriptionSummary.
- Onboarding: GET /participants/{id}/tier1Users (D105).
- Users and Roles: GET and PUT /users/{userId} (published usersroles-tier1-v2.yaml), header X-Simpl-Operator-Id.
- Agents: GET https://{tier2Fqdn}/contract/v1/activeContractSummary, mTLS with the GA client certificate.
- Every call carries X-Correlation-Id and traceparent.

## UI

nginx on 80 serves the app and proxies `/v1/` to `http://backend:8080/v1/` and `/tier1/v2/` to
`http://stubs:8080/idp/tier1/v2/` (resolver 127.0.0.11 valid=10s, variable in proxy_pass). Runtime config
`/config.json`: `{ "keycloakUrl": "http://localhost:8483", "realm": "simpl", "clientId": "offboarding-ui",
"apiBase": "/v1", "idpBase": "/tier1/v2" }`.

## Changes by stack

- Subnets: `internal` is 172.30.106.0/24 (so `OFFBOARDING_OWN_ADDRESS_RANGES=172.30.106.0/24`); `participants` defaults to
  198.18.6.0/24 because 198.18.0.0 to 198.18.5.0 are taken by other runs on this machine (E118). Override with PARTICIPANTS_SUBNET.
- Extra compose service `backend-store-down` (profile `store-down`, only started by `stack.sh store-down-up`; container
  offb-factory-run6-backend-store-down-1, host port 8489). `backend-short` has `OFFBOARDING_DB_MIGRATE=false` and starts after `backend` is healthy.
- Users and Roles stub answers PUT /users/{userId} with 204 (the published contract), not 200.
- The `agents` and `stubs` services use one image, `offb-factory-run6-stubs:local`. Postgres superuser password `postgres-pw`;
  `offboarding_retention` password `offboarding_retention-pw`. Keycloak admin `admin` / `admin-pw`.
- The Keycloak realm `other` has the same users and roles but only the client offboarding-tests.
