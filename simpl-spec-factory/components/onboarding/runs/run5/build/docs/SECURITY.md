# Security

This section takes over `input/specs/security/THREAT-MODEL-DRAFT.md` (draft of 9 December 2026) as the build's threat model and keeps its status column current for run 5. Assets, actors and boundaries are as in the draft: requests and status, documents, identity attributes, templates and rules, the credential link, comments and audit trail. The four boundaries are internet to gateway, gateway to backend, backend to other services, and backend to database.

Status values:

- **done:** a control is in place in this build, with evidence.
- **accepted:** the build follows upstream on purpose.
- **gap:** neither upstream nor the requirements have a control; escalate.
- **owner:** needs a decision or a setting outside this component.

Every gap and owner row is repeated in `DEVIATIONS.md`.

| # | Threat | Control in this build | Evidence | Status |
|---|---|---|---|---|
| S1 | Call the backend directly, skipping the gateway, with a forged or no token | Backend ports (8397, 8394, 8399) are published on 127.0.0.1 only. In compose, only the gateway reaches `backend:8080`. The backend checks no signature (as upstream, E2), so the network rule is the control. A network policy for a real cluster is a platform task | `smoke.sh` check "backend port not reachable from outside" (LAN address refused, loopback 200) | done (test stack); network policy in a deployment: owner (platform) |
| S2 | Stolen NOTARY account approves requests | Brute-force protection switched on in the authority realm by `setup-onboarding-extras.py` (temporary lockout, Keycloak defaults: 30 failures, wait up to 15 min). Session lifetimes are the realm export's (access token 5 min, idle 30 min). MFA is not enforced | Script output "authority: brute-force protection on" | done (brute force); owner (MFA for the authority realm) |
| S3 | Fake eIDAS identity: a crafted envelope gives false attributes | None. The `smssp_response` envelope is read without a signature check, as upstream EIDAS_DEMO (D69 dropped). Parsing is bounded (1 MiB, depth 6) and lenient, so it never fails with a 5xx | `PureLogicTest.eidasParserUnwrapsEveryEncoding` | gap (escalate) |
| T1 | Change another applicant's request, comment or document | Every applicant operation loads the request through an owner check; a foreign request answers 404 (no existence leak) | `ApiIntegrationTest.applicantSeesOnlyOwnRequests` | done |
| T2 | Change a request in a state where it must be frozen | Status rules per operation as settled: illegal move 400, comment/upload/document delete/eIDAS fetch in the wrong status 409, D13 delete rules. Where upstream allows more, the build follows upstream (R18, R22, R29, R30) | `submitEvaluatesReviewRevisionAndReject`, `commentsFollowStatusRules`, `uploadChecksSignatureSizeAndStatus` | done; upstream latitude accepted |
| T3 | Malicious file, or content that does not match the declared type | Content checked against the slot type for every type (`ContentTypeCheck`): exact signature for PDF, PNG and JPEG; Tika detection for the rest, refusing binary in text slots, text in binary slots and other known formats. Size limit (`max-document-bytes`, 413). No malware scan | `ContentTypeCheckTest`, `uploadChecksSignatureSizeAndStatus` | done (type check); gap (malware scan, escalated 8 Dec) |
| T4 | Change templates or rules to let anyone pass | T2IAA_M role enforced by the gateway's route table. Every change (POST, PUT, PATCH, DELETE) to templates, rules, MIME types and status labels is written to logger `audit` with actor (preferred_username and sub), method, path, status and outcome (`AdminAuditInterceptor`). The `business` logger keeps only the four D29 request operations | `ApiIntegrationTest.adminChangesAreAudited` | done |
| R1 | A notary denies an approval or rejection | Every status change is written to logger `business` (`onboarding_request_status_change`, from, to, actor id and type, traceId) | Business log lines in the backend log; `Transitions` | done |
| R2 | Business log tampered with or lost | JSON lines on stdout, ready for shipping. Shipping to ELK and retention are operations tasks | n/a | owner (operations) |
| I1 | Database or SQL details leak in error bodies | One problem handler; unknown errors answer a generic 500 body. Never a class name, stack trace or SQL. Database errors map to 409/503 with fixed texts | `ApiIntegrationTest.assertProblem` (body never contains "Exception" or a stack frame); Schemathesis 5,826 cases, 0 server errors | done |
| I2 | Documents read by someone who is not the owner or a notary | Owner check (T1), roles at the gateway. Documents are not encrypted at rest | T1 evidence | done (access); owner (encryption at rest) |
| I3 | Tokens stolen from the browser | keycloak-js tokens kept in memory only; nothing in sessionStorage or localStorage | `ui/UI-NOTES.md`, UI unit tests | done |
| I4 | Traffic read inside the cluster | Test stack runs plain HTTP (E5). Outbound clients never follow redirects | n/a | owner (platform TLS), test stack excepted |
| I5 | SAP catalogue reached without authentication through a UI proxy | The UI image proxies nothing. The UI calls `/sapApi` on the gateway with the user's token | `ui/docker/nginx.conf` (no `proxy_pass`) | done |
| I6 | Over-wide CORS lets another site call the API | The backend sends no CORS headers unless origins are configured (only the eIDAS-off backend, for UI 4634). The gateway is started with `CORS_ALLOWED_ORIGINS=http://localhost:4633`; a preflight from another origin gets 403 | Manual preflight check, BUILD-LOG.md | done (test stack); owner (gateway config per deployment) |
| D1 | Flooding: many requests, big bodies, deep rules | Body limit (`max-body-bytes`, 413 before parsing), document limit, page size capped at 100, rule nesting bounded by the composite structure, eIDAS parse depth 6. No rate limit | `problemTypes` (413) | done (limits); owner (gateway rate limits) |
| D2 | Identity Provider or validator down blocks approvals | Unreachable dependency gives 503 with no local change. A validator failure gives a FAULT execution (request goes to IN_REVIEW) that a notary can re-run (`evaluateFaultRules`) | `dependencyFailureAnswers503`, `faultRulesCanBeReEvaluated` | done |
| E1 | Applicant gets NOTARY or T2IAA_M rights | Roles come from the token issued by the realm the gateway route expects; the gateway's role table per path is unchanged | `smoke.sh`: other1 403, no token 401 | done |
| E2 | Approval half done: participant created at the IdP but the request is not APPROVED | One local transaction (D17): if the SAP assign or the commit fails after createParticipant, the request stays IN_REVIEW and the error is returned. There is no outbox and no compensation call, so the remote participant can remain; a retried approve calls createParticipant again | `dependencyFailureAnswers503` (local side) | gap: no outbox/compensation (see DEVIATIONS) |
| E3 | Wrong credential linked to a request | Only the owning applicant (others get 404) or a notary can PATCH `credentialId`; the value must be base58 of 48 bytes (D18). No check that the credential belongs to the participant | `manualApprovalAndCredentialId`, `PureLogicTest.credentialIdMustDecodeTo48Bytes` | done (format, ownership); owner (Identity Provider check) |

## Other hardening in this build

- **Response headers:** `X-Content-Type-Options: nosniff` and `Cache-Control: no-store` on every API response.
- **Outbound HTTP:** the JDK client never follows redirects and has connect and read timeouts.
- **Containers:** both run as non-root users (backend uid 10001, UI uid 101). Base images are pinned by digest. The UI image applies Alpine security updates at build time.
- **Secrets:** read from the environment only. `.env` holds test values only.
- **Scans:** dependency and image scans in `SECURITY-SCAN.md`; SBOMs in `sbom/`.
