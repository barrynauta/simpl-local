# Onboarding threat model (draft for run 4)

Status: DRAFT, 9 December 2026, written by Claude for Barry from the run 3 design review (`runs/run3/report/design-review.md`), the upstream comparison (`experiments/upstream/REPORT.md`) and the upstream code. Not reviewed by a security owner. Closes the gap SEC-01 / OWASP-05 (no threat model) as an input: run 4's design step must take it over and keep it current, so that the build owns it.

Scope: the Onboarding component as run 4 will build it, replicating upstream (journal O41, O44, O45): backend and applicant UI, behind the real Tier 1 gateway.

## 1. What we protect

| Asset | Why it matters |
|---|---|
| Onboarding requests and their status | The status decides who becomes a participant of the data space |
| Uploaded documents (statutes, eIDAS documents) | Personal and company data; basis of the notary's decision |
| Identity attributes chosen on approval | Become the participant's rights in the data space |
| Templates and validation rules | Decide what any applicant must prove |
| Credential link (credentialId) and the CSR step | Ties the approved request to the participant's credential |
| Comments and audit trail | Evidence of who decided what |

## 2. Actors and trust boundaries

- **Applicant** (onboarding realm, APPLICANT): untrusted, internet facing, may log in with eIDAS.
- **NOTARY and T2IAA_M** (authority realm): trusted staff, but their accounts can be stolen.
- **Tier 1 gateway**: checks token signature, audience and the role per method and path (upstream `routes-authority.yml`). The backend trusts it: upstream onboarding-be only decodes the token claims and checks no signature and no role (direct run: 135 role checks and 38 missing-token checks passed through).
- **Backend to other services**: Identity Provider (participant creation on approval, CSR and credential), Document Validation API v1 (external validator), notification service (Apprise), eIDAS assertion source.
- **PostgreSQL**: requests, rules and document content.

Boundary 1: internet to gateway. Boundary 2: gateway to backend (internal network only). Boundary 3: backend to other Simpl services. Boundary 4: backend to database.

## 3. Threats (STRIDE)

Status: **ok** = control in place in run 3 and kept in run 4; **run 4** = to be built or set in run 4; **gap** = neither upstream nor the build has a control, escalate as a missing requirement; **owner** = needs an owner decision.

| # | Threat | Where | Control | Upstream | Status |
|---|---|---|---|---|---|
| S1 | Call the backend directly and skip the gateway, with a forged or no token | Boundary 2 | Backend port not published outside the internal network; network policy allows only the gateway. Optional: backend also checks the token signature | Same design, backend trusts the gateway | run 4 (deployment rule, test it) |
| S2 | Stolen NOTARY account approves requests | Authority realm | Keycloak brute-force protection on, MFA for the authority realm, short sessions | Keycloak config, not checked | run 4 (realm settings) + owner (MFA) |
| S3 | Fake eIDAS identity: a crafted eIDAS envelope gives false attributes | eIDAS upload and login | None: upstream reads the JSON envelope (EIDAS_DEMO parser) and checks no signature. The build's DSS check (D69) was dropped as beyond upstream | No verification | gap: escalate (like the malware scan) |
| T1 | Change another applicant's request, comment or document | API | Owner check on every applicant operation (D6: 404) | Owner check, answers 403 | ok |
| T2 | Change a request in a state where it must be frozen | API | State rules per operation | Upstream allows more (R18, R22, R29, R30); run 4 follows upstream | run 4, accepted as upstream |
| T3 | Malicious file: malware, or content that does not match the declared type | Document upload | Content checked against the slot type for every type (upstream Tika validators, R16); size limit | Same content check; no malware scan | run 4 (follow R16) + gap (malware scan, escalated 8 Dec) |
| T4 | Change templates or rules to let anyone pass | Admin API | T2IAA_M role at the gateway; changes written to the business log | Role at gateway; business log from 3.2.0 | run 4 |
| R1 | A notary denies an approval or rejection | Status changes | Business log of every status change with actor (SIMPL-32181) | From 3.2.0 | run 4 |
| R2 | Business log tampered with or lost | Logs | Ship JSON logs to the central log store (ELK), not only stdout | Not checked | owner (operations) |
| I1 | Database or SQL details leak in error bodies | Error handling | Problem handler never returns internals (run 3 met OWT-A02) | Leaks SQL text in 409s (R09, R32, R39; also NUL in a comment) | ok in the build; upstream bugs to Jira |
| I2 | Documents read by someone who is not the owner or a notary | API, database | Owner and role checks; documents encrypted at rest | No encryption at rest, not checked further | owner (encryption at rest) |
| I3 | Tokens stolen from the browser | UIs | Tokens in memory only, not sessionStorage (run 3 kept the refresh token in sessionStorage) | Not checked | run 4 |
| I4 | Traffic read inside the cluster | All boundaries | TLS on every hop in a real deployment (the test stack runs plain HTTP, E5) | Platform matter | owner (platform), test stack excepted |
| I5 | The SAP catalogue reached without authentication through the UI proxy | nginx in the UI image | Proxy only with the user's token, or remove the proxy if upstream has none | Not checked | run 4 (check upstream, then decide) |
| I6 | Over-wide CORS lets another site call the API | Gateway | No CORS origin by default (D26); the Tier 1 gateway answered `*` in the test stack (R02) | Gateway config | owner (gateway config) |
| D1 | Flooding: many requests, big bodies, deep rules | API | Body size limit; page size bound; rate limit at the gateway. The build's own caps (D15, D16) were dropped as beyond upstream | Page size kept at 100, no caps | owner (gateway rate limits) |
| D2 | Identity Provider or validator down blocks approvals | Boundary 3 | Clear 503, no partial state | Answers 503 (D23, D55 as upstream) | run 4 |
| E1 | Applicant gets NOTARY or T2IAA_M rights | Realms, gateway | Roles only from the authority realm; gateway role table per path | Gateway role table | ok (test with the real gateway, E2) |
| E2 | Approval half done: the participant exists at the Identity Provider but the request is not APPROVED (failed compensation) | Approval saga | Outbox row and retry, not only a log line (run 3: log line only) | Not checked | run 4 (check upstream first) |
| E3 | Wrong credential linked to a request | credentialId PATCH, CSR step | Only the owner or a notary may set it; Identity Provider checks that the credential belongs to the participant | PATCH stores in any status (R29) | run 4 + owner (Identity Provider check) |

## 4. What run 4 must do with this

1. The design step (23 or 50) takes over this table as the security section of the design documents and keeps the status column honest.
2. Settings and code: S1 (backend not reachable without the gateway, with a test), S2 (brute force on in the realm), T3 (content check for every type, as upstream), R1 (business log), I3 (tokens in memory), I5 (proxy), E2 (outbox), D2.
3. Tests: run with the real Tier 1 gateway (E2), plus one test that calls the backend port from outside and must fail.
4. DEVIATIONS.md lists every row with status gap or owner.

## 5. Escalate (missing requirements, like the malware scan)

- S3: no verification of eIDAS documents or envelopes, in upstream or in the requirements.
- T3: no malware scan of uploaded documents (escalated by Barry on 8 December).
- I2: no encryption at rest of document content.

## 6. Settled since the design review

- eIDAS revocation (OWT-A08, "OCSP and CRL off in code"): gone with D69. Run 4 does not verify eIDAS signatures at all, like upstream, so there is no revocation setting. The real risk moves to S3.
