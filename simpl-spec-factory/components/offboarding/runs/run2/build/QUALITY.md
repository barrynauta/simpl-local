# Quality

## Backend (`backend/`, `mvn verify`)

- 25 tests, all green: `DomainTest` (10), `ClientRulesTest` (2), `FiltersTest` (2), `OffboardingApiTest` (11, Spring
  context with Testcontainers Postgres 16 and WireMock neighbours).
- JaCoCo: line coverage 80.7 % (1279 of 1584), branch coverage 65.4 %; the build fails below 80 % lines. Report:
  `backend/target/site/jacoco/index.html`.
- PIT on `eu.simpl.offboarding.domain.*`: 109 mutations, 91 killed (83 %), test strength 88 %, threshold 60 %.
  Run with `mvn org.pitest:pitest-maven:mutationCoverage` (not bound to verify, to keep verify fast).
- SpotBugs (threshold High): 0 bugs. Run with `mvn com.github.spotbugs:spotbugs-maven-plugin:check`.
- Weakest covered parts: `AgentClient` TLS path (the successful mTLS call is covered by the stack smoke test, not by
  unit tests), `OutboxRelay` publish path (covered on the stack), and some 503 branches of `OffboardingService`.

## UI (`ui/`)

- Vitest: 23 tests in `tests/problems.test.ts`, one per problem type (and the context variants of invalidState and
  resourceInUse), each checking the decided text from `texts.json`; plus URN parsing.
- End-to-end on the running stack (`node e2e/offboard.e2e.mjs`, Playwright): PKCE login, read-only view for
  notary1, D1 confirmation with disabled submit until a valid reason, completed result and status. 6 of 6 passed.

## Stack checks

- `smoke.sh`: 201 COMPLETED, 403 for other1, 401 without token. Passed after the last change.
- Token cases by hand: 5 second token client 200 then expiry, other audience 401, other realm 401.
- Store-down backend (8489): 503 dependencyUnavailable.

## Fuzzing

Schemathesis 4 (`uvx --from 'schemathesis==4.*'`) against `http://localhost:8486/v1` with an operator1 token, all
checks, phases examples, coverage, fuzzing and stateful. First run: 5 failures (500 for a multipart Content-Type
without boundary, and for an empty query parameter name, both Tomcat `InvalidParameterException`). Fixed by mapping
unreadable requests to 400 invalidInput. Rerun: 810 test cases, 0 failures, no 5xx. A method sweep over every
declared path (GET, POST, PUT, PATCH, DELETE, OPTIONS, HEAD, TRACE) gives 405 for every undeclared method.
Report: `reports/junit-*.xml`.

## Known gaps

- Audit retention deletion (m24) is not implemented: the app role may not delete attempt entries (see DEVIATIONS.md).
- No load test was run by the build; the 10ad0000- default mappings for it are in place.
