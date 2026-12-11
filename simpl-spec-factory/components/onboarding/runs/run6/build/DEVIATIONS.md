# Deviations, open items and spec gaps

## 1. Threat model rows with status gap or owner

From `input/specs/security/THREAT-MODEL-DRAFT.md`. The full table with every row is in `docs/ARCHITECTURE.md`, section Security.

| # | Threat | Status | What is missing | Who |
|---|---|---|---|---|
| S2 | Stolen NOTARY account | owner | MFA for the authority realm. Brute-force protection is on (temporary lockout after 30 failures) | Security owner, realm configuration |
| S3 | Fake eIDAS identity | gap | The eIDAS userinfo answer is parsed, not verified (no signature check), as upstream | Escalate as a missing requirement |
| T3 | Malicious file | gap | No malware scan. Size and content type are checked | Escalated 8 Dec 2026 |
| T4 | Templates or rules changed to let anyone pass | owner | Template and rule changes are not in the business log; D29 lists four events only | Product owner: add admin events or not |
| R2 | Business log lost or tampered | owner | Logs go to stdout only; no shipping to a central store | Operations |
| I2 | Documents read by others | owner | No encryption at rest of document content | Security owner, platform |
| I4 | Traffic read inside the cluster | owner | Plain HTTP in the test stack (E5) | Platform |
| I6 | Over-wide CORS | owner | The test stack allows 4633 and 4634 at the gateway. The production origin list is a gateway setting | Gateway owner |
| D1 | Flooding | owner | No rate limit and no JSON body size cap in the backend. Page size and file size are capped | Gateway owner (rate and body limits) |
| E2 | Approval half done | gap | No outbox. The Identity Provider call happens inside the transaction (D17, as upstream). If the commit fails afterwards, the participant exists at the Identity Provider while the request stays IN_REVIEW. StoreDownTest drives exactly this path (answer 503) | Escalate: needs an outbox or a compensating call |
| E3 | Wrong credential linked | owner | credentialId format is checked; ownership of the credential is not checked by the Identity Provider | Identity Provider owner |

## 2. Deviations of this build

| What | Why |
|---|---|
| TRACE through the gateway answers 400, not 405 | The Spring Security firewall in the gateway refuses TRACE before routing. The backend answers 405 directly. The gateway image may not be changed (build profile). Schemathesis reports these 25 cases |
| Fix round 1: the separate management port is removed again | The build profile says 8397 is the backend's API and actuator port (E5: one port). The suite sends API calls to 8397. Actuator exposes health and info only |
| Fix round 1: the Identity Provider create body also carries `participantType` (the value, for example CONSUMER) | E6 lists it in the create body; the published ParticipantRequest schema does not list it but does not forbid extra fields |
| The backend behind the gateway sends no CORS headers; the gateway's CORS list is 4633 and 4634 | Both added `Access-Control-Allow-Origin`, and browsers refused the answer (found by the UI e2e tests). Only the eIDAS-off variant (called directly by the 4634 UI) has its own CORS origin |
| Apprise 2.4.0 instead of 1.5.0, and derived images for Apprise, Mailpit and WireMock with OS upgrades | Trivy findings (SECURITY-SCAN.md). Apprise 2.x refuses chunked request bodies, so all outgoing requests are buffered and carry a Content-Length |
| Validation URI allow list (`DOCUMENT_VALIDATOR_ALLOWED_PREFIXES`, set to `http://stubs:8080/` in the stack) | OWA-API7 and OWASP-11: a rule's URI is a client-given target. Outside the list, or not http or https, the execution is FAULT without a call. Not in the specs |
| Notary e-mail addresses: list `roles/NOTARY/users`; on 403, list users and check their composite realm roles | The notary client of the realm (`test-client`) may list users but not role members |
| Rule DELETE never answers 409 for a rule in use | D52 and SIMPL-24263 (allow deletion even if used) over the general 409 of D5 |
| Defaults for a new rule: `required` false, `active` true | Not fixed by the specs |
| Expiry hour length PT1S, job intervals of seconds (expiry 2 s, stuck 5 s, retention 1 min, account deletion 5 s) in the stack | Test timing knob of decision E6. Defaults without the knob: hour length 1 h, expiry and stuck jobs every 5 min, retention P30D every hour, account deletion every minute |
| eIDAS userinfo: the parser accepts `smssp_response` as an object or as a JSON string, attributes as a list (`friendlyName`, `name` or `uri`; `values` or `value`) or as a map; the first value counts (D24) | The EIDAS_DEMO envelope is not fully specified; an answer that is not a JSON object is a 503 |
| No token signature check in the backend | E2, as upstream: the gateway validates tokens. OWT-A07 is met at the gateway, not in the backend |
| No CI pipeline (OPS-06, OPS-33, OPS-35, OPS-37) | Out of scope for a local build. `mvn verify` runs tests, JaCoCo and the Spotless check (Palantir format, CODE-01). The UI runs unit and e2e tests |
| No ESLint for the UI (CODE-03, CODE-04 not met) | angular-eslint with the `all` configuration was not set up in this run. The UI is type-checked by the Angular build in strict mode only |
| No metrics endpoint | D56. The job counters are registered in Micrometer at 0 but not served |

## 3. New spec gaps found in this run

1. **A MIME type value can be changed while templates use it.** The fuzzer renamed the seeded `application/pdf` to `image/png`. Every template slot that pointed to it changed its accepted type without notice. D63 only covers uniqueness. Proposal: 409 when the value of a MIME type in use changes.
2. **No rule for the validation URI target** (SSRF). This build added an allow list (section 2).
3. **The template `description` is required by the API, but no UI story has an input for it.** The UI sends "Onboarding procedure for &lt;participant type&gt;" (ui/UI-NOTES.md).
4. **The gateway answers 400 to TRACE.** This conflicts with "an undeclared method answers 405" through the gateway.
5. **The Keycloak client permissions needed for the notary mail are not specified.** `view-users` on the realm-management client would be enough to list role members.
6. **Apprise 2.x needs a Content-Length.** Worth a line in the notification decision (D20) for other components.
7. **UI:** the MIME type of the eIDAS document slot, the "requested by the NOTARY" indicator and the wording of the "linked document" message are assumptions (ui/UI-NOTES.md).

## 4. Not implemented

- Outbox or compensation for the approval saga (E2 above).
- Malware scan (T3) and eIDAS verification (S3).
- CSR generation in the browser: the applicant uploads or pastes a CSR (UI).
- A nesting limit for composite rules (D8 sets none).
- Languages other than English (UI).
- Monetisation (D19, out of scope by decision).
