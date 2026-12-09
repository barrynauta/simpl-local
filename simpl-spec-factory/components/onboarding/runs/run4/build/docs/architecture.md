# Onboarding: architecture overview

Run 4 build of the Simpl-Open Onboarding component, 9 Dec 2026. It replicates upstream behaviour where the
decisions say so (input/decisions, 78 settled decisions) and runs behind the real Tier 1 gateway with the two
upstream realms (IAA slice, build profile E1 and E2).

## 1. Context

```
 Browser (applicant, notary, T2IAA_M)
    |  UI: http://localhost:4633 (Angular + EUI, nginx)        Keycloak realms onboarding + authority (/auth)
    v                                                            ^
 Tier 1 gateway :8396  -- token signature, audience, role per method and path (routes-authority)
    |  /onboardingApplicantApi/** and /onboardingManagementApi/** (prefix stripped)
    v
 onboarding-be :8080 (published only on 127.0.0.1:8397)
    |-- PostgreSQL 16 (requests, templates, rules, document content)
    |-- Identity Provider tier 1 v2 (participant creation, CSR, credentials)      } WireMock stubs
    |-- Security Attributes Provider (identity attributes on approval)            } in the
    |-- Document Validation API v1 (content rules, client-credentials token)     } local stack
    |-- eIDAS user-info endpoint (EIDAS_DEMO envelope 'smssp_response')            }
    |-- Keycloak admin API (NOTARY e-mail addresses, applicant account deletion)
    '-- Apprise API -> Mailpit (notification e-mails)
```

Boundaries (threat model): 1 internet to gateway, 2 gateway to backend, 3 backend to other services, 4 backend
to database.

## 2. Building blocks

| Block | Package or path | Responsibility |
|---|---|---|
| Web layer | `eu.simpl.onboarding.web` | Controllers for the published contract (`/v1/**`) and the tier 1 operations (`/tier1/v2/**`); `Caller` decodes the bearer token claims (roles from `client-roles`, eIDAS login from `idp`) without a signature check, as upstream (E2) |
| Reference data | `service.ReferenceService` | Participant types, statuses and their labels, MIME types (Tika registry), eIDAS attribute catalogue |
| Templates and rules | `service.TemplateService`, `service.RuleService` | One template per participant type, document templates, identity attributes, validation rule trees (presence, content, eIDAS, composite) |
| Requests | `service.RequestService` | Life cycle IN_PROGRESS, EVALUATING, IN_REVIEW, APPROVED, REJECTED; documents, comments, access rules, approval, credential steps (D78) |
| Evaluation | `service.EvaluationService` | Rule evaluation after submit, in three phases (prepare in a transaction, evaluate without one, finish in a transaction); decision order of D8; automatic approval with fallback to review |
| Jobs | `service.Jobs` | Expiry, stuck evaluations, retention, applicant account deletion; each run under a PostgreSQL advisory lock so that only one instance works |
| Clients | `eu.simpl.onboarding.client` | RestClient calls with timeouts, no redirects, W3C traceparent; cached client-credentials token (`ServiceToken`); `DependencyException` maps failures to 503 or the dependency's status |
| Notifications | `client.Notifier`, `service.Mails` | Mails after commit, through Apprise, with retries |
| Errors | `eu.simpl.onboarding.error` | RFC 9457 problem+json with type `urn:problem-type:simpl:<name>`, never internals (D4, D62) |
| Logging | `eu.simpl.onboarding.logging` | One JSON object per line; key-value pairs become top-level members; business log on logger `business` |
| Store | `db/migration` (Flyway), JPA | Schema owned by Flyway, Hibernate validates it |
| UI | `ui/` | Applicant, notary and management pages, API clients generated from the published OpenAPI, tokens in memory only |

## 3. Main flows

1. **Create and submit.** The applicant creates a request (POST `/tier1/v2/onboardingRequests` or `/v1/onboardingRequests`). The backend snapshots the template's document slots and one execution per active top-level rule. The applicant uploads documents (content checked against the slot's MIME type with Tika), then submits.
2. **Evaluate.** Submit moves the request to EVALUATING and starts the evaluation after commit on a worker thread. Results decide the next status in the D8 order: REJECTED, IN_PROGRESS (revision), APPROVED (automatic) or IN_REVIEW.
3. **Review.** A NOTARY approves, rejects, asks for a revision, adds comments or an additional document, or re-runs FAULT rules.
4. **Approve.** The backend creates the participant at the Identity Provider, assigns the identity attributes at the Security Attributes Provider, then sets APPROVED and sends the mail.
5. **Credential (D78).** On an approved request the applicant uploads a CSR through the Identity Provider and downloads `certificate.pem`; the credentialId is stored on the request and a second download issues no new credential.
6. **Background jobs.** Expiry closes requests that pass their deadline ("Closed due to inactivity"), retention purges final requests, a job finishes evaluations that got stuck, and applicant accounts marked for deletion are removed from Keycloak.

## 3a. Logical data model

Tables of `db/migration/V1__schema.sql`, traced to CDM `onboarding-be-6b7b9d1` (class names in
`docs/glossary.md`). Arrows point from the referencing table.

```mermaid
erDiagram
  participant_type ||--o| onboarding_template : "one template per type"
  onboarding_template ||--o{ document_template : has
  mime_type ||--o{ document_template : "expected type"
  onboarding_template ||--o{ template_identity_attribute : has
  onboarding_template ||--o{ validation_rule : "rule trees (JSON)"
  participant_type ||--o{ onboarding_request : for
  onboarding_template |o--o{ onboarding_request : "created from"
  onboarding_request ||--o{ request_document : "document slots (snapshot)"
  request_document ||--o| document_content : "content (bytes)"
  request_document ||--o| eidas_document : "eIDAS attributes"
  onboarding_request ||--o{ request_comment : has
  onboarding_request ||--o{ rule_execution : "one per active top-level rule"
  request_document |o--o{ rule_execution : "attached to"
  onboarding_request ||--o{ request_identity_attribute : "chosen on approval"
  onboarding_status ||..|| onboarding_request : "label of status value"
```

| Table | CDM class | Notes |
|---|---|---|
| participant_type, onboarding_status | OnboardingRequest.ParticipantType, OnboardingRequest.Status | seeded reference data; status labels can be changed (D28) |
| mime_type | MimeType (to add in the CDM) | only types the Tika registry knows (D30) |
| onboarding_template, document_template, template_identity_attribute | OnboardingTemplate, OnboardingDocumentTemplate, IdentityAttribute (external) | one template per participant type |
| validation_rule | ValidationRule | rule tree stored as JSON with its position |
| onboarding_request | OnboardingRequest | status, timestamps, applicant data from the token, credentialId, participantId |
| request_document, document_content, eidas_document | OnboardingDocument | content kept apart so lists never load bytes |
| request_comment | OnboardingComment | plain text |
| rule_execution | OnboardingValidationRuleExecution | snapshot of the rule, status, remarks as JSON |
| request_identity_attribute | IdentityAttribute (external) | codes chosen on approval |
| account_deletion | none | applicant accounts marked for deletion in Keycloak (job) |

## 4. Patterns used (REUSE-06)

| Pattern | Where |
|---|---|
| Layered architecture (controller, service, repository) | backend packages |
| API gateway, trusted subsystem | Tier 1 gateway does authentication and roles; the backend trusts it (E2) |
| Transaction script per use case | `RequestService`, `TemplateService` |
| Snapshot (copy on create) | documents and rule executions are copied from the template at creation |
| Composite | validation rule trees (`RuleDef`, composite rules with precedence) |
| Strategy | rule evaluation per rule type in `EvaluationService` |
| Transactional after-commit hook | evaluation start and mails run only after the transaction commits |
| Retry with backoff | `Notifier` (Apprise) |
| Timeout and fail fast, graceful degradation | RestClient timeouts; dependency down gives 503, no partial state (D2); store down gives 503 |
| Leader election by advisory lock | `Jobs.locked()` with `pg_try_advisory_lock` |
| Problem details (RFC 9457) | `GlobalExceptionHandler` |
| Externalised configuration (12-factor) | every setting from environment variables |
| Structured logging | `JsonLineFormatter`, business log |
| Health check API | actuator liveness and readiness, used by Docker health checks |
| Backend for the UI through the gateway, runtime configuration | UI `runtime-config.json` written at container start |

## 5. Deployment (local stack)

`bash stack.sh up` builds and starts compose project `ob-factory-run4`: postgres, keycloak, tier1-gateway, stubs
(WireMock), mailpit, apprise, backend, backend-eidas-off (8394), ui (4633), ui-eidas-off (4634), and on demand
backend-store-down (8399). Every published port is bound to 127.0.0.1. Images are pinned by digest; helper images
are thin derived images with OS patches (`images/`). See README.md.

## 6. Security

This section takes over `specs/security/THREAT-MODEL-DRAFT.md` (draft of 9 Dec 2026) and owns it from now on.

### 6.1 Assets

Onboarding requests and their status; uploaded documents (personal and company data); identity attributes chosen
on approval; templates and validation rules; the credential link (credentialId) and the CSR step; comments and the
audit trail.

### 6.2 Actors and trust

- Applicant (realm onboarding, APPLICANT): untrusted, internet facing, may log in with eIDAS.
- NOTARY and T2IAA_M (realm authority): trusted staff whose accounts can be stolen.
- Tier 1 gateway: checks token signature, audience and the role per method and path. The backend trusts it and checks no signature and no role, as upstream (build profile E2).
- Other services: Identity Provider, Security Attributes Provider, Document Validation API, Apprise, eIDAS user-info.
- PostgreSQL: requests, rules and document content.

### 6.3 Threats and status in this build

Status words: **done** = control built and tested in this build; **ok** = control in place as upstream; **partial**
= part built, rest listed; **gap** = no control in upstream or in the requirements, escalate; **owner** = needs an
owner decision outside this component. Every gap, owner and partial row is also in DEVIATIONS.md.

| # | Threat | Control in this build | Evidence | Status |
|---|---|---|---|---|
| S1 | Direct call to the backend that skips the gateway | Backend port published only on 127.0.0.1:8397; in compose only the gateway reaches it on the internal network | smoke.sh "Threat model S1" checks the loopback binding and that the LAN address does not answer | done (test stack); owner: network policy in a real deployment |
| S2 | Stolen NOTARY account | Brute-force protection on in both realms (10 failures, temporary lockout), set by `iaa/setup-extra.py` | realm settings after `stack.sh up` | done (brute force); owner: MFA and session length for realm authority |
| S3 | Fake eIDAS identity from a crafted envelope | None: the EIDAS_DEMO envelope is read without a signature check, as upstream (D69 dropped) | `Clients.eidasAttributes` | gap: escalate |
| T1 | Change another applicant's request, comment or document | Owner check on every applicant operation; a stranger gets 404 (D6) | `RequestService.load`, `RequestFlowIT.createReadAndAccess` | ok |
| T2 | Change a request in a frozen state | State rules per operation as upstream (some states allow more than the spec, R18, R22, R29, R30) | `RequestService` state checks, `RequestFlowIT` | ok (accepted as upstream) |
| T3 | Malicious file or content that does not match the type | Content detected with Tika for every type and compared with the slot type; empty file 400; size limit 413 | `ContentTypes.matches`, `RequestFlowIT` | done (content check); gap: no malware scan (escalated 8 Dec) |
| T4 | Templates or rules changed to let anyone pass | T2IAA_M role at the gateway | gateway route table, smoke and e2e role checks | partial: template and rule changes are not written to the business log (SIMPL-32181 lists only request events) |
| R1 | A notary denies an approval or rejection | Business log record for every status change with actor USER or SYSTEM and user_id | `BusinessLog`, `RequestService.changeStatus`; smoke.sh "Threat model R1" reads the record from the backend log | done |
| R2 | Business log tampered with or lost | JSON lines on stdout only | `JsonLineFormatter` | owner (operations: ship to the central log store) |
| I1 | Internals leak in error bodies | Problem handler returns fixed texts; 500 never carries exception text; fuzzing found no 5xx | `GlobalExceptionHandler`, fuzz runs | ok |
| I2 | Documents read by others | Owner and NOTARY checks on read; no encryption at rest | `RequestService.getDocument` | owner (encryption at rest) and gap (escalated) |
| I3 | Tokens stolen from the browser | Tokens in memory only, not in web storage | UI e2e "tokens are not stored in web storage" | done |
| I4 | Traffic read inside the cluster | Plain HTTP in the test stack (E5) | compose.yml | owner (platform TLS), test stack excepted |
| I5 | SAP catalogue reachable without authentication through a UI proxy | The UI's nginx has no proxy at all; the UI calls the gateway with the user's token | `ui/docker/40-onboarding-ui-config.sh` (no proxy_pass) | done |
| I6 | Over-wide CORS | Gateway allows only the UI origin (403 for other origins); backend allows no origin unless configured (D26) | preflight from another origin answers 403 at the gateway | ok in the test stack; owner: gateway configuration per deployment |
| D1 | Flooding | Page size capped at 100, offset guard, document size limit; no rate limit (D15, D16 dropped) | `ReferenceService`, `RequestService` | owner (gateway rate limits) |
| D2 | Identity Provider or validator down blocks approvals | Clear 503 problem, request stays IN_REVIEW, no partial status | `DependencyException`, `RequestFlowIT` (dependency failure gives 503) | done |
| E1 | Applicant gets NOTARY or T2IAA_M rights | Roles only from realm authority; gateway route table per path | smoke (other1 403), e2e (applicant on management page goes to the authority login) | ok |
| E2 | Approval half done: participant exists at the Identity Provider but the request is not APPROVED | None beyond the transaction: a failure after participant creation rolls back the request (stays IN_REVIEW) and logs the error; no outbox or compensation, because D17 is settled as upstream and the outbox of D70 was dropped | `RequestService.approveNow` | gap (by decision D17, D70); a retry by the notary calls the Identity Provider again |
| E3 | Wrong credential linked to a request | credentialId only accepted as base58 of 48 bytes and only on APPROVED requests; CSR flow through the Identity Provider | `RequestService.update`, smoke D78 checks | partial: owner (the Identity Provider must check that the credential belongs to the participant) |

### 6.4 Other security measures

- Images run as non-root (backend user 10001, UI user 101, postgres user postgres); OS packages patched at build time; Trivy results in SECURITY-SCAN.md.
- Secrets come from environment variables; the local values in compose.yml are for the local stack only.
- Outgoing HTTP calls follow no redirects and have connect and read timeouts.
- Content-Security-Policy on every UI page; tokens never in web storage.
- Undeclared methods answer 405 (backend); TRACE through the gateway answers 400 (gateway behaviour).
