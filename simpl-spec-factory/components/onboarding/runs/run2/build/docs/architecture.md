# Architecture

## Containers

```
 browser ──> onboarding-ui (nginx, :4633) ──/v1, /tier1──> onboarding-be (:8080, mgmt :8081)
    │                                                         │   │   │   │
    └── login (PKCE) ──> keycloak (:8180, realm simpl) <──────┘   │   │   └─ SMTP ─> mailpit
                                                                  │   └── PostgreSQL 16 (all data, documents too)
                                     WireMock (localhost:8090 http, :8443 https)
                                     IdP, SAP, Users and Roles, Tier 1 auth, validation service
```

- The backends share the network namespace of the WireMock container, so the stubs are reached as `localhost`
  (D60). The validation service runs on WireMock's https listener with a certificate from a test CA; the
  backend trusts it through a truststore given to the JVM. The code has no host override.
- There are three backend instances from one image: the main one, one with eIDAS off (D68) and, on demand,
  one whose store is unreachable (D55).
- The UI reads its runtime settings (Keycloak URL, realm, client, eIDAS switch) from `/config.js`, written by
  the container entrypoint at start (D68). nginx proxies `/v1` and `/tier1` to the backend, so the browser
  stays on one origin. It sets a strict Content-Security-Policy.

## Backend packages (`eu.simpl.onboarding`)

| Package | Role |
|---|---|
| `domain` | pure rules: state machine (D7), evaluation outcome and composite strategies (D8), checks (D11, D12, D18, D22), reference data (participant types, statuses, eIDAS attribute catalogue) |
| `web` | strict body reader (D31), route table with roles per operation (D26), problem writer (D4), request checks filter (unknown path 404, 405 with Allow, body size, pending role request) |
| `api` | controllers and DTOs, one per contract area |
| `service` | use cases: requests, documents, lifecycle, evaluation, approval saga, templates, rules, MIME types, mail outbox, paging |
| `client` | outgoing calls: Keycloak admin, IdP, SAP, Users and Roles, Tier 1 authentication, validation service; timeouts, retries and circuit breakers (D23) |
| `eidas` | eIDAS document parsing and signature check with EU DSS against the configured trust list (D69) |
| `jobs` | expiry, stuck evaluation, retention, account deletion, mail outbox; ShedLock so one replica runs each run (Q5) |
| `persistence` | JPA entities and repositories; Flyway migration `V1__schema.sql` |
| `config` | security chains, properties, executors, scheduler lock |

## Main flows

**Create (D14, D15).** The caller's token gives username, names and e-mail. A caller without a Simpl role gets
the APPLICANT role through the Keycloak admin API, and is put in the `applicants` group. The request copies the
template's document slots, identity attributes and a snapshot of every active, valid rule. If the role
assignment fails the new request is deleted and the call answers 503.

**Submit and evaluate (D7, D8, D9).** Submit checks status, the submission limit and mandatory documents.
When an execution must run, the request goes to EVALUATING and the run is scheduled after commit on a bounded
executor. Each execution carries a run token, so a late result of an old run is ignored. The outcome follows
D8: a required rule REJECTED returns the request for correction (IN_PROGRESS, mail to the applicant); a FAULT
goes to IN_REVIEW; all SUCCESS with a forApproval rule and at least one identity attribute approves
automatically; else IN_REVIEW with a mail to the notaries. The stuck job moves requests that evaluate longer
than the timeout to IN_REVIEW.

**Approve (D17, D70).** A saga with compensation. First read a snapshot. Then create the participant at the
IdP (idempotency key = request id), then assign the identity attributes at SAP. Then a final transaction
checks version and status and sets APPROVED. If any step fails the earlier steps are undone (SAP assign of an
empty list, IdP delete) and the call answers 409, 503 or 504.

**eIDAS (D10, D24, D53, D69).** Only a caller who logged in with eIDAS may fetch. The backend reads the
document from the Tier 1 authentication provider, verifies its JAdES signature with DSS against the trust
list, and stores it with `eidasSignatureVerified`. An eIDAS rule on an unverified document is FAULT.

**Mail (D20, D71).** Mails are written to an outbox table in the same transaction as the change. The mail job
sends due rows with four attempts and growing back-off, then marks a row FAILED. A NOTARY row is expanded to
the e-mail addresses of every NOTARY user at send time.

## Data

PostgreSQL 16 holds requests, documents (content as `bytea`), comments, rule executions, templates, document
templates, rules, MIME types, the mail outbox, account deletions and the ShedLock table. Flyway owns the
schema; Hibernate only validates it.

## Security

- Every operation needs a Keycloak bearer token: signature from the realm JWKS, issuer, audience
  `onboarding-be`, expiry (D26). Roles come from `realm_access.roles`.
- A route table maps each operation to the roles allowed (D26, D27). An applicant reaches only its own
  requests; other ids answer 404 (D6).
- Bodies are read strictly: unknown properties are refused, types are never coerced, strings with NUL are
  refused (D31).
- Validation URIs must be https and on an allow list (D22).
- The management port serves health and metrics without a token and is not meant to be exposed.
- Images run as non-root users. The UI sends CSP, X-Frame-Options, nosniff and Referrer-Policy headers.

## Observability (Q8, D29, D30, D56)

JSON logs with trace and span ids; business and security events on the logger `business`. Prometheus metrics
at `/metrics` on the management port, including HTTP metrics per route and `onboarding_job_runs_total`,
`onboarding_job_items_total`, `onboarding_job_failures_total`. Liveness and readiness probes, readiness
includes the database.
