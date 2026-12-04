# Architecture overview

## Context

```
 browser ──> ui (nginx, Vue SPA) ──proxy /v1, /tier1──> backend (Spring Boot) ──> PostgreSQL 16
                 │                                          │
                 └── login (OIDC code + PKCE) ──> Keycloak <─┤ admin API: assign APPLICANT, list NOTARY users, delete account
                                                            ├─> Identity Provider        (create / delete participant)
                                                            ├─> Security Attributes Prov. (catalogue, assign attributes)
                                                            ├─> Users and Roles          (pending role requests)
                                                            ├─> Tier 1 auth provider     (eIDAS document)
                                                            ├─> validation services      (content check rules, allow list)
                                                            └─> SMTP (Mailpit in the build)
```

In the build all HTTP dependencies other than Keycloak are WireMock stubs (E6). No gateway runs (E2); the backend
validates every token itself (signature from the realm JWKS, issuer, audience `onboarding-be`, expiry, end-user token).

## Backend modules (package `eu.simpl.onboarding`)

| Package | Responsibility |
|---|---|
| `api` | REST controllers for /v1, /tier1/v2 and /v1/info/version; request bodies (`Bodies`) and representations (`Dtos`) named as in the OpenAPI |
| `security` | filter chain, role matrix per operation (D26), token validators, `CurrentUser` from the token |
| `common` | RFC 9457 problems (D4), `GlobalExceptionHandler`, container error controller, request size limit (413), Accept check (406) |
| `domain` | pure domain rules: `RequestStateMachine` (D7, D10), `EvaluationOutcome` and `CompositeStrategy` (D8), `ExpiryPolicy` (D12), `CredentialIdPolicy` (D18), `ContentSignature` (D11), `PlainText` (D25), `ValidationUriPolicy` (D22) |
| `request` | onboarding request use cases: create, search, documents, comments, submit, review actions, approval saga (D17), deletion |
| `template` | onboarding procedure templates, document templates, validation rules, template identity attributes |
| `evaluation` | rule snapshot evaluation on a bounded worker pool, rule engine, external validation client, eIDAS document parsing |
| `integration` | clients of the dependencies with timeouts, retries and circuit breakers (D23) |
| `jobs` | expiry, stuck evaluation, retention and account deletion jobs, each under a PostgreSQL advisory lock (Q5) |
| `notification` | e-mails after commit, retried 3 times (D20) |
| `logging` | JSON log lines, business log with logger `business` (D29), trace id in every line (D30) |
| `persistence` | JPA entities and repositories; Flyway schema `db/migration/V1__schema.sql` |
| `reference` | the eIDAS attribute catalogue shipped with the component (D24) |

## Data

PostgreSQL holds templates, document templates, validation rules, mime types, onboarding requests with their
documents (content as `bytea` in a separate table), comments, identity attributes, rule executions (each with a JSON
copy of the rule taken at creation, D8) and pending account deletions. The logical model traces to the CDM in
`input/cdm/onboarding-be-6b7b9d1.md`: OnboardingRequest, OnboardingDocument, OnboardingComment, OnboardingTemplate,
OnboardingDocumentTemplate, ValidationRule (with the four rule types), OnboardingValidationRuleExecution and
ApplicantUser (a snapshot of the Keycloak user taken at creation, D14). MimeType and EidasAttribute are not CDM classes
yet (D24 asks to add them).

## Patterns

Stateless service, state in PostgreSQL and Keycloak (MACH-06); saga with compensation for approval (D17); circuit
breaker, retry with exponential backoff and timeouts per dependency (D23); state machine defined once (DDD-12);
optimistic locking on requests; transactional outbox is not needed because no events are published (D20, E4); e-mails
are sent after commit; jobs take a database advisory lock so one replica runs each run; defence in depth (own token
validation behind the gateway); least privilege (role matrix, owner check with 404).

## Threat model (short)

| Threat | Where | Control |
|---|---|---|
| Forged or replayed token | every API call | JWT signature from the realm JWKS, issuer, audience `onboarding-be` and expiry checked on every call; no session state |
| A user reaches another user's request | request and document paths | ownership check in one place (`RequestAccess`); not owned answers 404, so ids cannot be probed |
| Role escalation | approve, reject, templates, rules | role checks per method and path in `SecurityConfig`, then the state machine (D5, D7) |
| Mass assignment | every body | request records list only settable fields; unknown properties fail (`fail-on-unknown-properties`) |
| Server-side request forgery through `validationUri` | content check rules | https only, no user information, host on `ONBOARDING_VALIDATION_ALLOWED_HOSTS`; no redirects followed |
| Large or many uploads | documents | body limit 15 MiB, document 10 MiB, mime type checked against the slot, request and submit limits (Q3) |
| Script or markup injection | names, descriptions, comments | plain text check on input; the UI renders text only, no `v-html` |
| Information leak in errors | all errors | RFC 9457 problems with fixed details; no stack traces, SQL or upstream bodies |
| Lost or half-done approval | approve saga | compensation on failure (D17); jobs under a database lock |
| Unknown methods or malformed requests | servlet layer | 405 with Allow, 400 for malformed input, firewall kept on for paths and headers |
| Secrets in the image | containers | secrets come from the environment; images run as non-root users |

Not covered in this build: TLS (terminated in front of the component, E5), encryption at rest (left to the database platform), and limiting repeated failures (left to the gateway, E2).
