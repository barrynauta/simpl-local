# Architecture overview

## Context

```
 browser (UI 4633)                       browser (UI 4634, eIDAS off)
      |                                          |
      v                                          v
 Tier 1 gateway (8396) --------------> backend-eidas-off (8394, test variant)
  | checks token signature, audience and the role per path
  | strips /onboardingApplicantApi, /onboardingManagementApi; routes /identityApplicantApi to the Identity Provider
  v
 backend (8080, API and actuator on one port, published on 127.0.0.1:8397)
  |-- PostgreSQL 16 (requests, templates, rules, document content, ShedLock)
  |-- Identity Provider (participant creation on approval; CSR and credential through the gateway)   [stub]
  |-- Security Attributes Provider (identity attribute codes and assignment)                         [stub]
  |-- Document Validation API v1 (content check rules, client-credentials token)                     [stub]
  |-- eIDAS userinfo (attributes of an eIDAS login)                                                   [stub]
  |-- Keycloak admin API (notary e-mail addresses, applicant account deletion)
  '-- Apprise -> SMTP (Mailpit) for status mails
```

## Backend

Java 21, Spring Boot 4.1.3, Maven. One deployable, package `eu.europa.ec.simpl.onboarding`.

| Package | Role |
|---|---|
| `api` | REST controllers for the three contracts (onboarding v1, tier1 v2, applicationinfo v1) and the served OpenAPI files |
| `security` | Decodes the gateway-checked token into a `Caller` (roles from `client-roles`, falling back to `realm_access.roles`; eIDAS when `idp` is `eidas`) |
| `service` | Use cases: requests, templates, reference data, evaluation, approval, eIDAS documents, notifications, business log |
| `domain` | JPA entities and enums; the state machine lives in `service/Lifecycle` |
| `repo` | Spring Data repositories; document content is read and written with JdbcTemplate so lists never load it |
| `client` | Outgoing calls with the JDK HTTP client: no redirects, fixed timeouts, buffered bodies; a dependency failure becomes 503 or the dependency's status |
| `jobs` | Scheduled jobs (expiry, stuck evaluation, retention, account deletion) with ShedLock, walking the backlog page by page |
| `error` | One problem+json format (D4): `urn:problem-type:simpl:<type>`, `instance` (urn:uuid) and `traceId` |
| `config` | Properties from the environment, CORS, security headers, executors, scheduler lock |

### Request life cycle (D7, D8)

IN_PROGRESS -> (submit) -> EVALUATING -> IN_REVIEW or IN_PROGRESS (a required rule REJECTED) or APPROVED (all SUCCESS and a rule marked for approval). From IN_REVIEW the notary approves, rejects or asks for a revision. Expiry rejects IN_PROGRESS requests whose timeframe ran out with the cause "Closed due to inactivity".

Evaluation runs asynchronously after the submit transaction commits. Each rule execution is stored as it ends; the request settles once all are done. A stuck evaluation (older than the evaluation timeout) is moved to IN_REVIEW by a job, with the open executions set to FAULT.

### Jobs

Each job takes a database lock (ShedLock, `lockAtMostFor` 30 s in the stack) so one replica runs it. Each item runs in its own transaction. A failing item is logged, counted and skipped, so it never blocks the rest. The keyset starts at the nil UUID because PostgreSQL orders uuid values as unsigned bytes. Counters `onboarding.job.items{job,outcome}` are registered at 0 at start. They are not served over HTTP (D56).

### Failure behaviour

- Store unreachable or failing (DataAccessException, TransactionException, SQLException, or any exception caused by one): 503 problem. Overall health is DOWN (D30).
- Dependency unreachable: 503. A dependency that answers with an error: its own status code.
- Validator: only 204 is SUCCESS, 400 with errors is REJECTED, anything else (a 200, a timeout, a target outside the allow list) is FAULT.
- Mail: sent after commit, 3 retries with backoff, then logged as an error. A mail failure never changes a request.

### Logs

Structured JSON (Logstash encoder) on stdout. The fields are timestamp, level, logger, thread, message, traceId, spanId and application. Record fields of business events are top-level fields. Business events use the logger `business` and are `onboarding_request_created`, `onboarding_request_status_changed`, `onboarding_request_deleted` and `applicant_account_deleted`. The trace id comes from the W3C `traceparent` header passed by the gateway, and is passed on to outgoing calls.

## UI

Angular on EUI, built and served by nginx (unprivileged) in its own image. It calls the API through the gateway. Tokens are kept in memory (keycloak-js with PKCE), and nothing is written to web storage. The UI parses the problem type by splitting the URN on ":". Details: `ui/README.md`, `ui/UI-NOTES.md`.

## Deployment rules shown by the stack

- The backend API port (8080) is not published. Only the gateway reaches it on the compose network. The same port is published on loopback only (8397), as the build profile asks (E5: one port).
- CORS belongs to the gateway (origins 4633 and 4634). The backend behind the gateway adds no CORS headers. Only the eIDAS-off test variant, called directly by the 4634 UI, has its own CORS origin.
- Images are pinned by digest. The backend runs as a non-root user on `eclipse-temurin:21-jre-alpine` with `apk upgrade`. Apprise, Mailpit and WireMock run from small derived images in `infra/` that only upgrade OS packages of the pinned base.

## Security (taken over from specs/security/THREAT-MODEL-DRAFT.md)

Status words: **done** = control built and tested in this build; **as upstream** = behaviour follows upstream by decision; **gap** = no control in upstream or in the requirements, escalated; **owner** = needs a decision outside this build. Every gap and owner row is also in DEVIATIONS.md.

| # | Threat | Control in this build | Status |
|---|---|---|---|
| S1 | Call the backend directly, skipping the gateway | API port not published; 8397 serves actuator only (smoke.sh checks a 404 there). The test variants on 8394 and 8399 publish their API by the build profile; they are test-only | done (test variants excepted) |
| S2 | Stolen NOTARY account | Brute-force protection on in both realms (temporary lockout after 30 failures). MFA for the authority realm not set | done (brute force) + owner (MFA) |
| S3 | Fake eIDAS identity | None: the eIDAS userinfo answer is parsed, not verified | gap |
| T1 | Change another applicant's objects | Owner check on every applicant operation, 404 (D6) | done |
| T2 | Change a request in a frozen state | Per-status rules of D10, 409 | done (as decided, stricter than upstream) |
| T3 | Malicious file | Size 1 B to 10 MiB (413), Tika content check for types with a signature, unknown slot 400. No malware scan | done + gap (malware scan) |
| T4 | Change templates or rules to let anyone pass | T2IAA_M role at the gateway. Template and rule changes are not in the business log (D29 has four events) | done (role) + owner (audit of admin changes) |
| R1 | A notary denies a decision | Business log of every status change with actor type and user name | done |
| R2 | Business log lost or tampered | JSON on stdout only; shipping to a central store is not set up | owner |
| I1 | Internals in error bodies | Problem handler returns fixed texts; fuzzing found no leak and no 5xx | done |
| I2 | Documents read by others | Owner and role checks done; no encryption at rest | done (access) + owner (encryption at rest) |
| I3 | Tokens stolen from the browser | Tokens in memory only (keycloak-js, PKCE) | done |
| I4 | Traffic read inside the cluster | Plain HTTP in the test stack (E5) | owner |
| I5 | SAP catalogue through a UI proxy | The UI nginx has no proxy, only static files and config.json | done |
| I6 | Over-wide CORS | Gateway allows 4633 and 4634 only; backend adds none | done (test stack) + owner (production gateway config) |
| D1 | Flooding | Page size capped at 100; file size 10 MiB; no rate limit and no JSON body size cap in the backend | owner (gateway rate and body limits) |
| D2 | Dependency down blocks approvals | Clear 503, request unchanged | done |
| E1 | Applicant gets staff rights | Roles from the authority realm only; real gateway role table | done |
| E2 | Approval half done | No outbox. If the commit fails after the Identity Provider created the participant, the participant exists while the request is not APPROVED (StoreDownTest shows this path answers 503) | gap (as upstream, D17) |
| E3 | Wrong credential linked | credentialId format check (base58btc, 48 bytes), settable by owner or notary in any status (D18); the Identity Provider does not check ownership | as upstream + owner (Identity Provider check) |
| extra | Server-side request forgery through a rule's validation URI | http and https only, no user info, no redirects, allow list `DOCUMENT_VALIDATOR_ALLOWED_PREFIXES` checked before every call (FAULT outside it) | done |
| extra | Actuator reachable through the gateway | Fix round 1: back to one port as the build profile asks (E5). Actuator exposes health and info only, no details | accepted |
