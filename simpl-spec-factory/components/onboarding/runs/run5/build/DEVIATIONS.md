# Deviations

Everything where this build departs from the specs, the decisions or the build profile, or leaves something open. Part A lists every threat-model row with status **gap** or **owner**, as the profile asks. Full rows are in `docs/SECURITY.md`.

## A. Threat model: gap and owner rows

| # | Status | What is open | Who / next step |
|---|---|---|---|
| S1 | owner | The test stack binds the backend to 127.0.0.1 (checked in `smoke.sh`). A real deployment needs a network policy that lets only the gateway reach the backend, because the backend checks no token signature (as upstream) | Platform |
| S2 | owner | MFA for the authority realm (NOTARY, T2IAA_M) is not enforced. Brute-force protection is on | IAA / security owner |
| S3 | **gap** | eIDAS envelopes (`smssp_response`) are read with no signature or origin check, in upstream and in the requirements. A crafted envelope gives false attributes | Escalate as a missing requirement |
| T3 | **gap** | No malware scan of uploaded documents. The content-type check is in place for every type | Escalated by Barry on 8 Dec; still a missing requirement |
| R2 | owner | Business and audit logs go to stdout only. Shipping to the central log store (ELK), retention and tamper protection are not set up | Operations |
| I2 | owner | Document content is stored unencrypted in PostgreSQL (no encryption at rest) | Security owner / platform |
| I4 | owner | The test stack uses plain HTTP on every hop (E5). TLS in a deployment | Platform |
| I6 | owner | CORS is decided by the gateway config. The test stack sets `CORS_ALLOWED_ORIGINS=http://localhost:4633` (other origins get 403). Production origins must be set per deployment | Gateway owner |
| D1 | owner | No rate limiting. Body, document and page limits are in place | Gateway owner |
| E2 | **gap** | Approval is one local transaction (D17). If the SAP assign or the commit fails after the Identity Provider created the participant, the request stays IN_REVIEW but the participant exists remotely; a retry calls createParticipant again. No outbox or compensation (the draft asked to check upstream first, and upstream code is out of bounds for this build) | Decide: outbox + compensation, or an idempotent createParticipant at the IdP |
| E3 | owner | No check that the linked credential belongs to the participant. Format (base58, 48 bytes) and ownership of the request are checked | Identity Provider owner |

## B. Spec and decision deviations

| Item | Deviation | Why |
|---|---|---|
| Roles | Roles are read from `client-roles` (profile) **and** `realm_access.roles` | NOTARY is a realm role in the upstream authority realm export, so `client-roles` alone would not see it for notary1 |
| Keycloak client `onboarding-notifier` | Extra confidential client in realm `authority` with view-users, query-users and view-realm. Added by `scripts/setup-onboarding-extras.py`; the realm exports are unchanged | D20 mails the NOTARY users; the backend needs their e-mail addresses. `onboarding-sa` lives in the other realm |
| Brute-force protection | Switched on in realm `authority` by the extras script | Threat S2 ("run 4: realm settings"). Keycloak defaults: temporary lockout after 30 failures |
| Admin audit log | New logger `audit` (`operation: admin_change`) for every change to templates, rules, MIME types and status labels | Threat T4. Kept out of logger `business` so D29's four operations stay exact |
| Content check | Every MIME type is checked: exact signature for PDF, PNG and JPEG, Tika detection for the others. Unidentifiable binary content passes | Threat T3 / R16. Conservative, so a valid but unusual file is not refused |
| Multipart | `spring.servlet.multipart.enabled=false` | The API takes JSON only. A multipart Content-Type without a boundary gave a 500 (Schemathesis) |
| Very large `page` | Clamped so that the store offset fits an int; answers an empty page | Gave a 500 (Schemathesis); D64 says past-the-end is 200 with an empty list |
| Liquibase replaced by Flyway | Schema migrations run with Flyway (Apache-2.0) instead of Liquibase | Liquibase 5.x, the version Spring Boot 4.1 manages, is under FSL-1.1-ALv2, a source-available licence that does not fit an EUPL component. The profile allows either |
| Own base58 decoder | `service/Base58` (20 lines) instead of novacrypto Base58 | novacrypto Base58 is GPL-3.0 |
| Schema | `rule_snapshot.document_id` is nullable | A COMPOSITE rule has no document of its own |
| Hibernate | `hibernate.enable_lazy_load_no_trans: true` | Asynchronous evaluation and mail composition read lazy collections outside the request transaction. Known cost: extra queries; see QUALITY.md |
| eIDAS fetch source | The fetch first uses an `smssp_response` claim in the caller's token; without it, the EIDAS_DEMO user-info endpoint (stub) is called with the caller's token | The profile names the user-info endpoint, but upstream's exact call is not in the specs; both shapes are supported |
| Retention job | Interval as ISO-8601 duration (`ONBOARDING_RETENTION_JOB_INTERVAL`), not a cron expression | SIMPL-10115 asks for cron; one scheduling style for all jobs (partial) |
| Event log table | Status changes are in the business log only, not in a table | SIMPL-6620 (partial); the business log (SIMPL-32181) is the settled audit trail |
| eIDAS prefill | `/v1/user/onboardingData` fills names and e-mail from token claims; the eIDAS Legal Person mapping is not built | SIMPL-20636 (partial) |
| Test-only timing | The stack runs expiry every 2 s, stuck evaluations every 5 s and account deletion every 5 s | Profile E6: observable expiry; production defaults are in `application.yml` |
| Stubs | The Identity Provider stub returns one fixed credentialId with a self-signed certificate. The CSR state is a WireMock scenario. The validator stub decides by file name (`reject`, `fault`, `timeout`) | Test doubles per E6; no real PKI |
| Gateway CORS env | `CORS_ALLOWED_ORIGINS` and `CORS_ALLOWED_HEADERS` set on the gateway container | The image is unchanged; only its environment. Without it the browser UI on 4633 cannot call the API |

## C. UI scope not built

See `ui/UI-NOTES.md`:

- Rich-text editing of the application instructions (plain textarea; SIMPL-18234 partial).
- SIMPL-268 credentials archive (replaced by certificate.pem through the IdP, D78), credential renewal, automatic renewal settings, and the D35 items.
- No screens for MIME type administration or status label editing (the APIs exist and are tested).
- No Content-Security-Policy header (API and Keycloak origins are only known at runtime).
- SIMPL-2815 and SIMPL-18603 (registration form fields): superseded by the creation form. SIMPL-18671 belongs to another component.

## D. Security scan leftovers

Six nginx findings (4 CRITICAL, 2 HIGH) remain in the UI image until nginx-unprivileged ships 1.30.7. None is reachable with the UI's nginx config. Third-party images (Keycloak, gateway, postgres, apprise, mailpit, wiremock) keep their findings for the reasons in `SECURITY-SCAN.md`.
