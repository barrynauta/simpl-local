# Quality

State on 9 Dec 2026, after the last fix iteration.

## Tests

| Suite | Where | Count | Result |
|---|---|---|---|
| Backend unit tests (surefire, `*Test`) | `backend/src/test/java/.../service`, `.../web` | 12 | all pass |
| Backend integration tests (failsafe, `*IT`, Testcontainers PostgreSQL 16, MockMvc, mocked outgoing clients) | `backend/src/test/java/.../it` | 23 | all pass |
| UI unit tests (vitest) | `ui/src/**/*.spec.ts` | 79 | all pass |
| UI end-to-end tests (Playwright, Chromium, live stack) | `ui/e2e/*.spec.ts` | 38 | all pass |
| Smoke through the gateway | `smoke.sh` | 25 checks on a clean store (23 on reruns) | all pass |

No Gherkin: the build's own tests are JUnit, vitest, Playwright and a shell smoke test.

The UI e2e suite has one test per problem type the backend can answer (badRequest, unauthorized, forbidden,
notFound, methodNotAllowed, notAcceptable, conflict, payloadTooLarge, unsupportedMediaType, unprocessableEntity,
internalServerError, badGateway, serviceUnavailable, gatewayTimeout), plus detail shown when present, the URL form
of `type`, an empty body, a network error, a 503 HTML page from the gateway and a slow answer.

## Coverage (JaCoCo, backend, unit plus integration tests)

| Counter | Covered |
|---|---|
| Lines | 80.2% |
| Branches | 62.9% |
| Instructions | 81.7% |
| Methods | 87.6% |

Gate: `mvn verify` fails below 70% line coverage. Report: `backend/target/site/jacoco/index.html`. The UI has no
coverage measure (DEVIATIONS.md, CODE-10).

## API robustness (Schemathesis 4.35.2, seed 1, 30 examples per operation)

| Target | User | Cases | Failures |
|---|---|---|---|
| Backend direct, `http://localhost:8397/v1` | manager1 token | 5,826 | 0 |
| Gateway, `/onboardingManagementApi/v1` | manager1 | 4,734 | 25, all "TRACE answers 400" from the gateway |
| Gateway, `/onboardingManagementApi/v1` | notary1 | 4,774 | 25, same |

Checks: `not_a_server_error` and `unsupported_method`. No 5xx anywhere. Undeclared methods answer 405 on the
backend (the gateway answers TRACE itself with 400, see DEVIATIONS.md section 6). Two fuzz findings were fixed: a
500 for a huge page number (offset overflow) and a 500 for a query part without a name (Tomcat 11); and PUT or
DELETE on `/mimeTypes/supported` now answers 405 instead of 400.

## Rules

`docs/rules-audit.md`: of 405 rules, 162 followed, 109 not followed (31 MUST), 71 not applicable, 63 overridden by
a decision. The main open groups: no CI pipeline and no formatter or linter gates (CODE-01, CODE-03, CODE-04,
OPS-*), API lint rules without a linter, OWASP rules that depend on platform controls.

## Security

- `SECURITY-SCAN.md`: own images and `work/` have no HIGH or CRITICAL findings; 164 remain in third-party images (Keycloak and the gateway as fixed by the build profile, Apprise without Debian fixes).
- Threat model with status per threat in `docs/architecture.md` section 6.

## Logs

JSON lines with the log call's key-value pairs as top-level members; business log on logger `business` with the
fields of SIMPL-32181. smoke.sh reads the business log record of the approval.
