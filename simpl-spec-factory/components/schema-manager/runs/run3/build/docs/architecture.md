# Architecture

## Context

```
 Browser ──> UI (nginx :4533) ──/v1──┐
 Tests / clients ─────────────────── > Backend (:8296 -> 8080) ──SPARQL──> Fuseki (dataset schemas, TDB2)
                                       │  │  │  └─HTTP──> Vocabulary Manager stub (SDK searches, D42)
                                       │  │  └────HTTP──> Identity Provider stub, Authentication Provider stub (D41)
                                       │  └───────HTTP──> Apprise ──SMTP──> Mailpit (:8295)
                                       └──────────HTTP──> webhook receivers (subscriptions, D24)
 Keycloak (:8293, realm simpl) issues the tokens; the backend reads its JWK set.
```

Every box is its own container in the compose project `sm-factory-run2`. Only the build-profile ports are
published, on 127.0.0.1. Fuseki, the stubs and Apprise are reachable inside the stack network only.

## Backend

Layers: `api` (HTTP, request checks, RFC 9457 problems) -> `application` (use cases) -> `domain` (lifecycle) and
`validation` -> `store` (Fuseki). Side effects after a successful write: `events` (webhooks, synchronous, D24)
and `notification` (e-mails, asynchronous, D25). See `backend/documents/design-notes.md` for the patterns.

Order of checks on writes (D55): token and role (Spring Security) -> media type 415 / Accept 406 -> parameters
400 -> resource type rules, `.ttl` and text type, name 409, published SEARCH 409 (or 404 for versions) ->
Turtle syntax, semantic validation (simpl-semantic-validation-sdk), default property check or SHACL shapes
check (400 with issues) -> atomic store step (409 when a parallel request won).

Lifecycle (D7 to D13): a new RESOURCE schema is PUBLISHED when no schema of its resource type is published,
else REVOKED (with SchemaRevoked event and both e-mails). One published SEARCH schema at a time (409). Revoke
only from PUBLISHED (409 otherwise). A new version republishes a REVOKED schema when its scope has no
published schema; for SEARCH with another published one it is 409.

## Security

Spring Security OAuth 2.0 resource server validates the Keycloak JWT (signature from the JWK set, issuer,
expiry, audience `schema-manager`). Roles come from `realm_access.roles`: reads need GA_SCHEMA_VIEWER or
GA_SCHEMA_ADMIN, schema writes GA_SCHEMA_ADMIN, POST /webhooks any authenticated user, GET and DELETE
/webhooks GA_SCHEMA_ADMIN (D26 to D28). 401 and 403 are problem details. The management port 8081 (health,
metrics) is not published. Outgoing webhook calls do not follow redirects.

## Store

Apache Jena Fuseki 6.3.0 with a persistent TDB2 dataset, basic authentication with a generated password
(`.env`, written by stack.sh). Each version is a named graph; metadata sits in a catalogue graph. Writes are
single conditional SPARQL updates (D54). Any store error, also in the middle of an operation, maps to 503
`urn:problem-type:simpl:serviceUnavailable`; readiness turns DOWN.

## Observability

- Logs: JSON lines (logstash-logback-encoder) with timestamp, level, logger, message, `correlationId` (from
  `X-Correlation-ID`) and `user` (preferred_username of the token) as fields.
- Metrics (Prometheus, port 8081): `schema_manager_webhook_deliveries_total{event_type,outcome}` and
  `schema_manager_provider_emails_total{subject,outcome}`, registered at 0 for every label value, plus the
  Spring Boot HTTP and JVM metrics.
- Health: liveness, readiness (includes the store).

## UI

Vue 3 single-page application served by nginx, which also proxies `/v1` to the backend (same public API as any
client, MACH-04). Login with Keycloak (authorization code with PKCE, client `schema-manager-ui`). See
`frontend/README.md` and `frontend/documents/NOTES.md`.

## Further reading

- `backend/documents/design-notes.md`: patterns, store model diagram, concurrency.
- `backend/documents/security.md`: threat model.
- `backend/documents/operations.md`: availability, RPO and RTO, backup and restore, design load.
- UI runtime settings: the UI container renders its nginx config and `/config.json` from `BACKEND_URL`,
  `KEYCLOAK_URL`, `KEYCLOAK_REALM` and `KEYCLOAK_CLIENT_ID` at start; one image serves every environment.
