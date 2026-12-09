# Architecture

## Context

One stateless backend process (`onboarding-be`) with its own PostgreSQL database, behind which sit the dependencies
of decision E6: Keycloak (tokens, applicant role, notary mail recipients, account deletion), the Identity Provider
(participant creation), the Security Attributes Provider (identity attribute catalogue and assignment), Users and
Roles (pending role requests), the Tier 1 authentication provider (eIDAS document) and external validation services
(content check rules). Mail goes over SMTP. In the stack every dependency except Keycloak and SMTP is a WireMock stub;
Mailpit receives the mail. The UI is a separate nginx container that serves the Vue build and proxies `/v1` and
`/tier1` to the backend (MACH-04: same public API as any client).

```
browser -> ui (nginx) -> onboarding-be :8080 (API) / :8081 (management)
                            |-> PostgreSQL (all data, documents as bytea, E3)
                            |-> Keycloak admin API (service account, D72)
                            |-> IdP, SAP, Users and Roles, Tier 1 auth (http, resilience per dependency)
                            |-> validation services (https, allow list, no redirects, D22, D60)
                            |-> SMTP (mail outbox job, D71)
```

## Request pipeline

Servlet filters in a fixed order (D5):

1. `TraceContextFilter` (-300): reads or creates the W3C trace id and puts it in the log context (D30).
2. `RouteFilter` (-200): matches the path against the route table built from the decided contract. Unknown path 404,
   undeclared method 405 with `Allow` (D62).
3. Spring Security: bearer token validation with the realm JWKS, issuer, audience `onboarding-be`, expiry and an
   end-user check (no service account tokens). 401 without a valid token, 403 when no role of the route matches
   (D26). The management port has its own open chain.
4. `RequestGuardFilter` (10): 413 above 15 MiB, 415 without JSON on operations with a body, 406 for an Accept header
   without JSON. Buffers the body once, parses query parameters leniently and hides a Content-Type on operations
   without a body, so malformed headers never reach the framework.
5. Controllers parse bodies with `JsonBody` (strict: unknown properties, types, lengths, formats) and call services.

Every error leaves as RFC 9457 problem details (`application/problem+json`) from `ProblemWriter`, `ProblemHandler` and
`ProblemErrorController`. A store that cannot be reached gives 503 (D55); an unexpected error gives 500 without
internals.

## Domain

- `RequestStateMachine` holds the D7 transition table once; every status change goes through it with an optimistic
  `version` check, so a lost race answers 409.
- `StatusPolicy` lists what each role may do in each status without a status change.
- `RuleOutcomes` holds D8: composite strategies (ALL, AT_LEAST_ONE) and the outcome precedence after evaluation
  (required rule rejected, then fault, then automatic approval, else review).
- `ContentSignature` checks PDF, PNG and JPEG magic bytes on upload (D11).

## Evaluation

On creation the template's rules are copied into `request_rule` (a snapshot). Submit creates one `rule_execution` per
top-level rule with an attempt id and an input fingerprint (hash of the content hashes of the documents involved).
The `Evaluator` runs executions on a bounded pool (8 threads, queue 1,000, Q3). Presence checks run locally; content
checks call the rule's https validation URI (2 s connect, 10 s read, no redirects, host allow list); eIDAS rules read
the stored, verified eIDAS attributes. When the last execution ends `WorkflowService.completeIfDone` applies the
outcome. Automatic approval runs the approval saga; if the saga fails the request goes to IN_REVIEW. A stuck job moves
requests that stay in EVALUATING longer than the evaluation timeout to IN_REVIEW (SIMPL-12206).

## Approval saga (D17, D70)

1. Create the participant at the Identity Provider with an `Idempotency-Key` equal to the request id.
2. Assign the selected identity attributes at the Security Attributes Provider.
3. In one transaction, with the version check, set APPROVED and store the participant id, write the business log and
   the mail outbox entry.

If step 2 or 3 fails, compensation resets the attributes and deletes the participant; the caller gets the error (503
or 409). There is no distributed transaction (MSV-08).

## eIDAS (D69)

The Tier 1 authentication provider returns a JAdES signed JSON document (flattened JSON serialisation, payload with
person type and attributes). `EidasVerifier` uses EU DSS 6.5 to check that the signature is intact, valid and made by
a certificate on the configured trust list (`ONBOARDING_EIDAS_TRUST_LIST_FILE`). The result is stored with the
document (`signatureVerified`) and shown to the notary. eIDAS operations need `ONBOARDING_EIDAS_ENABLED=true` for
template changes.

## Background jobs

Spring scheduling with ShedLock (`JdbcTemplateLockProvider`, database time) so each run happens once across replicas
(E7, Q5): expiry (D12, one HOUR = `ONBOARDING_EXPIRY_HOUR_LENGTH`), stuck evaluations, retention of rejected
requests, account deletion and the mail outbox. Each job counts runs, items and failures in Micrometer
(`onboarding.job.*`).

## Mail outbox (D71)

Mails are written to `mail_outbox` in the same transaction as the status change. The job sends them with up to 4
attempts, then marks them FAILED. Notary mails are addressed to `ROLE:NOTARY` and expanded at send time through the
Keycloak admin API (users with the realm role NOTARY). Links point to the UI routes of the digest.

## Resilience (MSV-06)

Every outgoing call goes through `Dependency`: JDK HttpClient, 2 s connect, 5 s read, no redirects, retry up to 3
attempts with backoff for idempotent calls, a count-based circuit breaker per dependency (window 20, 50 percent,
30 s open). A timeout answers 504, other failures 503.

## Data

Flyway migration `V1__schema.sql`: `mime_type`, `onboarding_template`, `document_template`,
`template_identity_attribute`, `validation_rule` (tree via `parent_id`), `onboarding_request` (unique owner plus
organisation key, `version`), `request_document` (content, hash, verification flag, template snapshot),
`request_comment`, `request_identity_attribute`, `request_rule`, `rule_execution`, `mail_outbox`, `account_deletion`,
`shedlock`. Queries use `JdbcClient` with parameters only (OWASP-04). Additive writes (comments, documents) lock the
request row and touch `updated_at` without a version bump (D61).

## Observability (Q8)

JSON logs (logstash encoder) with the trace id on every line; a `business` logger for business events (status
changes, deletions, access denied) without personal content beyond what the stories ask. Prometheus metrics, health
groups for liveness and readiness on port 8081.

## Deployment

Images: backend on `eclipse-temurin:21-jre-alpine` (pinned digest, packages upgraded, user 10001), UI on
`nginx:alpine-slim` (pinned digest, user 101). Each container is limited to 1 CPU and 1 GiB. Secrets come from the
environment (MACH-07); the compose file holds test values only. Graceful shutdown within 20 s (Q7).

The D60 requirement (reach the https validation stub as `localhost:8443` without a host override in the code) is met
with a socat sidecar per backend: the backend shares the sidecar's network namespace and the sidecar forwards
`127.0.0.1:8443` to `wiremock:8443`. The backend trusts the test CA through `ONBOARDING_EXTRA_TRUSTED_CA_FILE`.
