# Architecture

## Context

```
 browser (UI 4633) ──► Tier 1 gateway 8396 ──► backend :8080 ──► PostgreSQL 16
        │                 │  checks token,                │
        │                 │  role per path                ├─► Identity Provider (stub)  participants, CSR, credentials
        └─► Keycloak /auth (realms onboarding, authority) ├─► Security Attributes Provider (stub)
                                                          ├─► Document Validation API v1 (stub, client-credentials token)
                                                          ├─► eIDAS user info, EIDAS_DEMO (stub)
                                                          ├─► Keycloak admin API (NOTARY e-mails, applicant deletion)
                                                          └─► Apprise ──► Mailpit (SMTP)
```

The backend trusts the gateway, as upstream does (E2). It decodes the bearer token's claims with Nimbus but checks no signature. Roles come from `client-roles`, plus `realm_access.roles` because NOTARY is a realm role in the authority realm. eIDAS login is `idp=eidas`, and the comment author is `preferred_username` (D77). The gateway enforces the roles per method and path using its own route table (routes-authority 3.0.5, unchanged). The backend adds only the business rules that depend on data: request ownership, status rules, and the D13 delete rules.

## Backend modules (package `eu.europa.ec.simpl.onboarding`)

| Package | Responsibility |
|---|---|
| `web` | Controllers (`ReferenceController`, `MimeTypeController`, `TemplateController`, `RequestController`, `Tier1Controller`), `CallerResolver` (claims to `Caller`), `GlobalExceptionHandler` + `ProblemWriter` (problem+json, D4), `ResponseHeadersFilter` (nosniff, no-store, 413 on large bodies), DTO records and `ApiMapper` |
| `service` | `RequestService` (create, search, documents, comments, eIDAS fetch, identity attributes, delete), `WorkflowService` (submit, revision, reject, approve, evaluateFaultRules), `EvaluationEngine` (D8), `ApprovalService` (D17), `Transitions` (status moves, business log, mail events), `TemplateService`, `RuleService`, `MimeTypeService`, `ReferenceDataService`, `AccountService`, `Paging`, `ContentTypeCheck` |
| `domain` | JPA entities and repositories; `RequestStatus`, `DocumentType`, rule types |
| `client` | RestClient wrappers on the JDK HttpClient (redirects never followed, HTTP/1.1, timeouts): Identity Provider, SAP, Document Validation, eIDAS user info, Keycloak admin, Apprise; `ServiceTokenProvider` (cached client-credentials tokens); `DependencyCalls` maps failures (unreachable gives 503, an HTTP error passes its status on) |
| `eidas` | Attribute catalogue (18 eIDAS attributes, stable name-based UUIDs) and the lenient `smssp_response` parser |
| `notification` | `MailEvent`, `MailComposer` (D20 subjects and plain-text bodies, D28 labels), `NotificationService` (after commit, asynchronous, retry with backoff) |
| `jobs` | `Jobs`: expiry (D12), release of stuck evaluations, retention, account deletion; ShedLock on the database clock so only one instance runs each job |
| `logging` | `JsonLogFormatter` (structured JSON on stdout with `traceId`/`spanId` from Micrometer tracing), `BusinessLog` (logger `business`, D29) |
| `config` | `OnboardingProperties`, client beans, scheduling, CORS |

## Request life cycle

```
IN_PROGRESS ──submit──► EVALUATING ──(engine)──► IN_REVIEW ──approve──► APPROVED
     ▲                        │                     │   └──reject────► REJECTED
     └──────(required rule REJECTED)────────────────┘
     └──────────────── requestRevision ─────────────┘
 expiry job: a non-final request past its timeframe ─► REJECTED "Closed due to inactivity"
```

- **Submit** checks the mandatory documents (400 "Missing mandatory documents"). It moves the request to EVALUATING and publishes `EvaluationRequested`.
- **The evaluation engine** runs after commit, asynchronously, in its own transaction. Each active rule of the request's snapshot gives an execution: SUCCESS, REJECTED or FAULT. Presence and eIDAS rules are evaluated locally; content checks call the Document Validation API (204 gives SUCCESS, 400 with errors gives REJECTED, anything else or a timeout gives FAULT). The outcome follows D8, first match wins (see the decision list in `TRACEABILITY.md`). A request stuck in EVALUATING (for example after a restart) is released by a job.
- **Approve** (manual or automatic) calls the Identity Provider's createParticipant, then the SAP assign (skipped when no attributes are chosen), then sets APPROVED and stores the participantId, in one transaction (D17). If a dependency fails, nothing is written locally; see `SECURITY.md` E2 for the remote side.
- **Templates are copied** into the request at creation (document slots and a JSON snapshot of the rules), so later template changes do not affect open requests.

## Data

PostgreSQL 16, schema by Flyway (`db/migration/V1__schema.sql`, reference data in `V2__reference_data.sql`). Document content is stored in the database (`bytea`), as the profile asks (E3). Hibernate validates the schema at start (`ddl-auto: validate`).

## Cross-cutting

- **Errors:** every error is `application/problem+json` with `type urn:problem-type:simpl:<kind>`, `title`, `status`, `detail`, `instance urn:uuid:...` and `traceId`. No stack trace, SQL or class name ever reaches the body. Spring answers 405 and 406 (D62).
- **Logs:** JSON lines on stdout, read with `docker compose -p ob-factory-run5 logs --no-log-prefix backend`. Business events use logger `business` with `operation` set to `onboarding_request_created`, `onboarding_request_status_change`, `onboarding_request_deleted` or `applicant_account_deleted`.
- **Health:** `/actuator/health` (with the DB), plus `/liveness` (process only) and `/readiness`. With the store down, health is DOWN and the API answers 503.
- **Store down:** the backend starts without a database (Hikari `initialization-fail-timeout -1`, Flyway off and `ddl-auto none` in the store-down service). Every data access then answers 503 `serviceUnavailable`.

## UI

Angular 21 (standalone, signals) with EUI 21.5. Its API clients are generated from the OpenAPI files at build time. It is served by nginx-unprivileged on 8080 with an SPA fallback and `/healthz`. `/config.json` is written at container start from environment variables (D68). The keycloak-js tokens live in memory only (threat I3), and the UI proxies nothing (I5). CSR upload and credential download go straight to the Identity Provider through the gateway (D78). Details are in `ui/UI-NOTES.md`.
