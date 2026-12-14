# Build log

Run 5, code writer, 9 December 2026. Work area: `work/`. Inputs read from `input/` only.

## Sequence

1. **Read the inputs:** `build.yaml`, the specs, the decisions and the stories. I condensed the stories into `docs/ob5_digest_{A,B,C}.md` (141 stories) and kept the settled decisions as a working list.
2. **Backend skeleton:**
   - Spring Boot 4.1.3, Java 21, Jackson 3, Hibernate 7. Schema first with Liquibase, later replaced by Flyway (step 12).
   - Entities, repositories, the problem handler (D4), the claims-only caller resolver (E2) and the JSON log formatter.
3. **Services:**
   - Templates, rules and MIME types; requests, documents and comments.
   - Workflow, the asynchronous evaluation engine (D8), approval (D17), the expiry, retention, account-deletion and stuck-evaluation jobs (ShedLock), and mail through Apprise (D20).
4. **Stack:** `compose.yaml` with PostgreSQL, Keycloak 26.4.7 and tier-1-gateway 3.0.5 from the IAA slice (unchanged), WireMock stubs, Apprise and Mailpit; `stack.sh` and `smoke.sh`.
5. **UI:** built by a separate agent in `work/ui`: Angular 21, EUI 21.5, clients generated from the OpenAPI, nginx-unprivileged. Its compose environment names were then aligned with the UI's config entrypoint (`KEYCLOAK_REALM`, `KEYCLOAK_MANAGEMENT_REALM`, `API_URL` = applicant API).
6. **Backend tests:** `ApiIntegrationTest` (Testcontainers PostgreSQL plus in-process WireMock), `EidasDisabledTest`, `StoreDownTest`, and unit tests.
7. **Clean start:** `stack.sh down && stack.sh up` from scratch, including `setup-realm.py`, then `smoke.sh`.
8. **Fuzzing:** `scripts/fuzz.py`, then Schemathesis with the profile's settings.
9. **Trivy:** filesystem and image scans before and after; SBOMs.
10. **Threat model work:**
    - T3: content check for every type.
    - T4: admin audit log.
    - S1: port check in smoke.
    - S2: brute-force protection.
11. **Documents:** README, architecture, API notes, security, plus TRACEABILITY.md (written by a forked agent and checked against the code), REUSE, QUALITY, DEVIATIONS, this log and SECURITY-SCAN.
12. **Licence review:**
    - Liquibase 5.0.4 (FSL-1.1) replaced by Flyway.
    - novacrypto Base58 (GPL-3.0) replaced by our own decoder.
    - Then a clean restart, smoke, fuzz, Schemathesis and rescans again.

## Problems met and fixes

| Problem | Fix |
|---|---|
| `JsonNode.isContainerNode()` does not exist in Jackson 3 | `isContainer()` |
| `nimbus-jose-jwt` without version not managed by Boot 4.1 | Pinned 10.11 |
| Docker build: `cp target/onboarding-be-*.jar` matched nothing (jar is `onboarding-be.jar`) | Fixed the glob |
| WireMock rejected `newState` | `newScenarioState`; CSR stub split into Started and CSR_INSTALLED states |
| Keycloak 403 on `/roles/NOTARY/users` for the notifier client | Added `view-realm`; a token cached from before the grant explained the remaining 403s until restart |
| `rulesCrudAndBulkReplace` wiped the forApproval rule that `automaticApprovalCreatesParticipant` needed (order dependence) | The bulk PUT now keeps the existing rules and drops a throwaway one |
| One full `mvn verify` failed in `ApiIntegrationTest` setup (first GET returned no `content`); passed alone and in the four later full runs | Added a status assertion with the body in setup so a repeat would show the cause; not reproduced (QUALITY.md) |
| Compose UI env names did not match the UI entrypoint (`APPLICANT_REALM`, `MANAGEMENT_REALM`, `API_URL` pointing at management) | Renamed to the entrypoint's names |
| UI image: 96 HIGH / 9 CRITICAL in nginx-unprivileged `1.28-alpine` (a stale tag on Alpine 3.23.3) | Moved to `1.30-alpine` by digest plus `apk upgrade`: 2 HIGH / 4 CRITICAL left, all in nginx 1.30.6 features the config does not use |
| UI containers exited: `/tmp/nginx.pid` permission denied | `RUN nginx -t` ran as root after `USER root`; switched back to `USER 101` right after `apk upgrade` |
| Schemathesis: 500 on `page=162700685` (store offset above int) | `Paging` clamps the page so the offset fits; answers an empty page (D64) |
| Schemathesis: 500 on `Content-Type: multipart/form-data` without boundary (23 operations) | `spring.servlet.multipart.enabled=false` (JSON-only API) |
| Upload content check covered only PDF, PNG and JPEG (T3, R16) | `ContentTypeCheck`: Tika detection for every other type, conservative |
| Tika 4 changed `MimeTypes.detect` to `(TikaInputStream, Metadata, ParseContext)` | Adapted |
| SECURITY.md first claimed admin changes were logged; they were not | Built `AdminAuditInterceptor` (logger `audit`) with a test, then corrected the row |
| Liquibase 5 licence (FSL-1.1) and Base58 (GPL-3.0) | Flyway and an own decoder; the stack store was recreated for Flyway |
| Tooling: `sleep` is blocked in this environment; `ls` is broken (eza) | Polling loops with a timeout; `/bin/ls` |

## Manual checks recorded

- **Backend port from outside (S1):** `http://<LAN address>:8397` refused, `127.0.0.1:8397` answers 200. This is now a smoke check.
- **Gateway CORS (I6):** a preflight from `http://evil.example` gets 403; from `http://localhost:4633`, 200 with `Access-Control-Allow-Origin: http://localhost:4633`.
- **Store-down backend:** `stack.sh store-down-up` starts it on 8399. The API answers 503 `serviceUnavailable` and `/actuator/health` answers DOWN. It was taken down again with `store-down-down`.
- **Keycloak through the gateway:** `http://localhost:8396/auth/realms/onboarding/.well-known/openid-configuration` answers 200 (the UI's `keycloakUrl`).

## Final state

The stack runs (`bash stack.sh status`):

- postgres, keycloak, tier1-gateway, backend, backend-eidas-off, stubs, apprise, mailpit, ui and ui-eidas-off are up and healthy;
- backend-store-down is stopped (start it with `stack.sh store-down-up`).

Nothing was committed to git.
