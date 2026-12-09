# Build log

Onboarding run 4, steps 40 to 70, 9 Dec 2026. Role: code writer. Inputs read from `build/input/` only; no
upstream code, no other run and no test suite of the pipeline were read. No questions could be asked, so every
open point was decided and recorded (DEVIATIONS.md section 5).

## Steps

1. Read the build profile, decisions (78), stories (141), contract and CORRECTIONS, consumed APIs, the IAA slice, rules and reuse catalogue.
2. Backend: Spring Boot 4.1.3 on Java 21; Flyway schema traced to the CDM; services for reference data, templates, rules, requests, evaluation and jobs; RestClient clients for the Identity Provider, the Security Attributes Provider, the Document Validation API, eIDAS user-info and the Keycloak admin API; Apprise notifications; RFC 9457 problems; JSON logs and the business log.
3. Stack: compose project `ob-factory-run4` with the IAA slice (Keycloak 26.4.7, tier-1-gateway 3.0.5), PostgreSQL 16, WireMock stubs, Apprise and Mailpit, the backend three times (main, eIDAS off, store down) and the UI twice. `stack.sh` with up, down, images, store-down-up and store-down-down. `smoke.sh` through the gateway.
4. UI: Angular 21 with EUI, API clients generated from the published OpenAPI, keycloak-js with PKCE and tokens in memory, nginx unprivileged with CSP and runtime configuration. Built by a helper agent from the same inputs.
5. Tests: unit and integration tests with Testcontainers; JaCoCo gate 70%; Playwright e2e against the live stack.
6. Fuzzing with Schemathesis, Trivy scans, SBOMs, documents.

## Fix iterations (21)

| # | Found by | Problem | Fix |
|---|---|---|---|
| 1 | compile | JSON log formatter did not compile against the Boot 4 `JsonWriter` API | `members.add()` with pairs |
| 2 | startup log | Hibernate dialect deprecation warning | dialect removed from the main config |
| 3 | smoke | NOTARY e-mail lookup answered 403 | `iaa/setup-extra.py` gives the service account view-users, query-users, view-realm |
| 4 | compile (tests) | static imports clashed with helper names | fully qualified builders |
| 5 | docker build | the image build compiled the tests | `-Dmaven.test.skip=true`, `src/test` in `.dockerignore` |
| 6 | IT | MockMvc double-encoded a query | plain query values |
| 7 | fuzz | 500 on a very large page number (offset overflow) | offset guard: empty page |
| 8 | smoke | after the backend was recreated, the gateway routed to the old address | `stack.sh up` restarts the gateway and waits for JSON |
| 9 | store-down backend | exited because schema validation needs the store | `ddl-auto=none` for that instance |
| 10 | e2e (15 of 37 passed) | DELETE from the UI got 406: the generated client sends only `Accept: application/problem+json`; plus four test faults (API regex, filter race, unsupported MIME value, cross-realm redirect) | backend also produces problem+json; tests corrected |
| 11 | e2e | MIME edit row locator lost its text in edit mode | locate the single edit row |
| 12 | fuzz direct | 500 for a query part without a name; 400 instead of 405 for PUT/DELETE on `/mimeTypes/supported` | 400 for `InvalidParameterException`; explicit 405 mapping |
| 13 | Trivy | UI image 71 HIGH/CRITICAL; postgres, wiremock, mailpit, apprise findings | `apk upgrade` in the UI; thin derived images with OS patches; gosu and pebble removed |
| 14 | threat model | S1 not tested, S2 brute force off; ports open on all interfaces | loopback binding of every port, smoke S1 check, brute-force protection in both realms |
| 15 | e2e after fuzz | the fuzz run renamed status labels and added templates in the live store | stack reset with `down --volumes`; no fuzzing against the final store |
| 16 | review | no UI test for badGateway (502) | e2e case added |
| 17 | traceability | D6 (applicant may set only credentialId) and D34 (e-mail filter on applicant e-mail only) were partial | fixed with IT assertions |
| 18 | rules audit | REUSE-01 hand-written JWT parsing; CODE-29 exceptions logged without stack trace | Nimbus JOSE+JWT 10.10 (no signature check, E2); `setCause(e)` on warnings |
| 19 | traceability | stuck-evaluation job, mails and business log not covered by own tests | JobsIT case; smoke reads Mailpit and the business log |
| 20 | SBOM | the extra CycloneDX plugin block wrote nothing during `verify` | rely on the Spring Boot parent's SBOM, copied to `sbom/` |
| 21 | final check | UI and gateway containers had no health check | compose health checks (UI runtime config, gateway actuator) |

## Final state

- `bash stack.sh up` from a clean state (volumes dropped), including `setup-realm.py` and `setup-extra.py`: succeeds.
- `smoke.sh`: 25 passed, 0 failed on the clean start (23 on later runs: the set-up checks run only when the MIME type and template are missing).
- `mvn verify`: 12 unit and 23 integration tests pass; JaCoCo line 80.2%, branch 62.9%.
- UI: 79 unit tests and 38 Playwright tests pass.
- Fuzz: 0 failures on the backend directly; through the gateway only TRACE answers 400 (gateway).
- Trivy: HIGH/CRITICAL 293/11 before, 155/9 after; own images and `work/` at 0.
- All 10 services report healthy (`docker compose -p ob-factory-run4 ps`). The stack is left running.
