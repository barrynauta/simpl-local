# Quality

## Results

| Check | Result | Where |
|---|---|---|
| `mvn verify` (backend) | Green: 31 tests (23 integration on PostgreSQL 16 via Testcontainers with WireMock dependencies, 8 unit), Spotless check, JaCoCo | `backend/target/site/jacoco/index.html` |
| JaCoCo coverage (backend) | Lines 85.8 %, branches 61.0 %, instructions 85.3 %, methods 89.5 % | as above |
| UI unit tests (Vitest) | 81 passed; 98 % statements, but only of files a test loads | `ui/coverage/` |
| UI e2e (Playwright, Chromium, backend mocked) | 57 passed, axe WCAG 2.1 A/AA on the main pages | `ui/e2e/` |
| UI lint (angular-eslint, typed) | Clean; four rules off with reasons in `ui/UI-NOTES.md` | |
| Smoke through the gateway | `SMOKE OK` (15 checks, 16 on a fresh store, including other1 403, no token 401, the S1 port check, and certificate.pem twice without a second credential) | `bash smoke.sh` |
| Schemathesis (profile settings: onboarding-v1, manager1, seed 1, 30 examples, `not_a_server_error`) | 5,826 cases, 0 failures | `security/schemathesis.log` |
| Own fuzz (`scripts/fuzz.py`) | 392 requests, 0 5xx; undeclared methods give 405 | |
| Trivy | Backend image and dependencies 0 HIGH/CRITICAL; UI image 6 open with reasons | `SECURITY-SCAN.md` |

## One test per problem type

`ApiIntegrationTest.problemTypes` covers 400, 401, 403, 404, 409, 413, 415, 422, 405 and 406. `dependencyFailureAnswers503` covers 503 from a dependency, and `StoreDownTest` covers 503 from the store (with health DOWN). Each problem check (`assertProblem`) asserts:

- the content type, `type`, `status`, `title`, `detail` and `instance`;
- that the body holds no exception name or stack frame.

## Weak spots (honest list)

- **Branch coverage is 61 %.** The least covered classes are `EvaluationEngine` (eIDAS rule conditions, composite strategies beyond the tested paths), `RuleService` and `TemplateService` (validation branches per rule type), and `Jobs` (retention and stuck-evaluation release are not driven by a test).
- **Stories marked done without a targeted test** (from `TRACEABILITY.md`): SIMPL-10821 and SIMPL-20623 (no end-to-end eIDAS rule evaluation), SIMPL-12206, SIMPL-10115 (retention job) and SIMPL-32181 (business log lines are seen in the stack log, but not asserted in a test).
- **`hibernate.enable_lazy_load_no_trans`** is on. It keeps asynchronous evaluation and mail composition simple, but each lazy access outside a transaction opens its own connection. Fine at this load; replace with fetch joins or DTO projections before production.
- **The evaluation engine** runs asynchronously after commit in the same JVM. A crash between commit and evaluation leaves the request in EVALUATING until the stuck-evaluation job releases it (5 minutes by default).
- **Mail** is retried in memory (4 attempts with backoff). A restart drops pending mails; there is no outbox.
- **One flaky observation:** during development one full `mvn verify` run failed in `ApiIntegrationTest` setup on its first request; the next four runs were green. The cause was not found (see BUILD-LOG.md).
- **UI component unit tests** were not written (the e2e suite covers the screens), and there is no CSP header.

## Code conventions

- Java 21. Formatted with Palantir Java Format through Spotless, and the check is part of `verify`.
- One problem handler for all errors. No business logic in controllers. Clients wrap every outbound call, with fixed timeouts and no redirects.
- Structured JSON logs. Business events go to logger `business`, admin changes to logger `audit`.
