# Build log (run 1, 5 Dec 2026)

## What was done
- Read decisions, glossary, the Offboarding OpenAPI, the four changes files (compact), ARCHITECTURE.md sections 3 to 8 and the criteria of OFFB-1 to 12, 25 and 26. rules.json (405 rules) was not read rule by rule.
- Built offboarding-be (Spring Boot 4.1.3, Java 21), the compose stack, the test CA, the Keycloak realm, default stub mappings, stack.sh, smoke.sh, own tests.
- Fix iterations: 3 on the stack (management port behind security gave 401 on health; then green), 2 on the tests (method name clash, relay initial delay), 1 on the scan (lz4, snappy, pip in the certs image).

## Gaps and choices (new findings)
1. Smoke and load default mappings need an agent, but D108 says an agent host without an answer set returns 404. A default answer on agent-a would break that. I put the default contract answer on **agent-r.example** only, at low priority (10), and the default participant lists agent-r. Tests that rely on agent-r answering 404 by default would see 0/0 instead.
2. "Passing the operator's user id for the record" (I13) names no header. I send `X-Simpl-Operator-Id`.
3. How the Identity Provider reports "already revoked" (OFFB-9/AC6) is not specified. On a failed PATCH REVOKED I read the credential back; REVOKED or EXPIRED counts neither as revoked nor failed.
4. If the read back after a failed OFFBOARDING mark also fails, the state is unknown: I answer 503 and leave the start entry open, so the recovery job closes it from the status read later (never "nothing changed" when unknown).
5. If the end entry cannot be written after changes (store lost mid-attempt), the answer is still 201 with the result; the recovery job writes the record later as recovered.
6. If two attempts both reach COMPLETED (one outlived its lock), the unique index refuses the second end entry; that attempt is recorded INTERRUPTED with status OFFBOARDED and no e-mail.
7. listForcedOffboardingRequests reads only the store and does not call the Identity Provider, so it never answers 404 for an unknown participant (empty list instead).
8. For confirm, sameOperator is checked before the request state (the sequence of section 4.9 lists it first).
9. A forced request whose expiry has passed but the job has not run yet is set to EXPIRED on read, list, cancel and confirm.
10. A participant with more than 20 VALID agents: the first 20 are asked and the contract check is NOT_POSSIBLE (Q103 caps the parallel calls; the spec does not say what happens above 20).
11. The participant's credentials in any status are read only when it has no agent (to tell NOT_APPLICABLE from NOT_POSSIBLE, A18); this read uses the exchanged operator token.
12. 405 has no problem type in the contract; I use `methodNotAllowed`.
13. Keycloak issuer: KC_HOSTNAME=http://localhost:8483 so tokens fetched by tests and the token exchange done inside the stack share one issuer.

## What does not work or is missing at the end
- UI: D1.5 to D1.8, the D1.7 errors, the 75 s limit and the forced flow D2 are built but not checked in a browser.
- No load test, no mutation test, no restore drill; coverage 75.6 percent (target 80).
- No own concurrency test for the lock across two instances, no own test of the recovery job or the circuit breaker against real TLS.
- Third-party images keep HIGH and CRITICAL findings (SECURITY-SCAN.md).
- The cyclonedx Maven plugin did not write a file; `sbom.cdx.json` is produced by Trivy from the Maven project instead.

## UI pass (5 Dec 2026, second budget)
- Built `ui/` (OFFB-18, 19, 20, 27; E109, D111): Vue 3.5, Vite 8, TypeScript, PrimeVue 5 unstyled, Tailwind 4, oidc-client-ts 3.5 (authorization code with PKCE, client offboarding-ui). Routes SC1 `/identity-provider/participants` and SC2 `/identity-provider/participants/{participantId}`, dialogs D1 and D2 as one state machine. Every text comes from a copy of specs/ux/texts.json by key.
- nginx (nginx-unprivileged 1.31 alpine, pinned) serves the app on host port 4733, proxies `/v1/` to backend:8080 and `/tier1/v2/` to stubs:8080/idp/tier1/v2/, and writes `config.json` (issuer, client, API bases) at container start.
- Added the `ui` service to compose.yaml and `ui-up` to stack.sh. `./stack.sh up` now starts only the UI (no-deps) when the backend is already healthy. The UI was started this way; no backend service was stopped. The backend code was not changed.
- Added demo participants to the Identity Provider stub (certs/gen.py, files `ui-*.json`): a list mapping for every statuses combination and fixed details for one ACTIVE, one OFFBOARDING, one OFFBOARDED participant and the governance authority. On the running stack they were loaded through the WireMock admin API.
- Fix iterations: 2 on the browser check (focus timing on open, a test locator), 1 on the scan (27 HIGH/CRITICAL in the nginx base: `apk upgrade`, curl removed; now 0).
- Checks: `node ui/e2e/ui-check.mjs` (Playwright, headless Chromium) 6 of 6 PASS: UI loads; operator1 logs in through Keycloak and sees the list with the five columns and actions; operator1 off-boards a fresh participant through D1 (201 COMPLETED, "is offboarded", Status now Offboarded); detail action rules for OFFBOARDING and Escape cancels D1; the filter lives in the page address and an unknown value is dropped; notary1 sees the status column and filter and no action. `./smoke.sh` still passes.
- Choices: credential id for the row actions from `credential` or the first agent of the list item; Re-activate replaces Suspend when the credential is SUSPENDED (U20); a disabled action stays focusable (`aria-disabled`) and shows its reason on hover and focus (P2); 400 with a detail naming the reason returns to the confirmation with the reason kept.
- One slip: a temporary mapping file was written to /tmp outside the build folder and deleted right after.
