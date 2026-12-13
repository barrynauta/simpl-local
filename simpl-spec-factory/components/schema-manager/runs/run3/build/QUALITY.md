# Quality

Results of 13 December 2026, on the code as delivered.

## Backend (`cd backend && ./mvnw verify`)

- BUILD SUCCESS, 47 tests, 0 failures, 0 skipped.
- JaCoCo line coverage 93.4 percent (1368 of 1464 lines); the build fails below 80 percent. Report:
  `backend/target/site/jacoco/index.html`.
- Spotless (Palantir Java Format) check passes at `verify`.
- Layers covered by tests:
  - API: MockMvc against the whole application (SchemaApiIntegrationTest, WebhookApiIntegrationTest), every
    in-scope operation with happy path and error paths (400, 401, 403, 404 both types, 405, 406, 409, 415).
  - Services: ConcurrencyIntegrationTest (D54: 20 parallel creates, same name, SEARCH, versions and revokes).
  - Store: FusekiRepositoryIntegrationTest against Fuseki 6.3.0 in Testcontainers (escaping, prefixes, blank
    nodes, conditional writes, webhook failure counts, unreachable store).
  - Store failures: StoreFailureIntegrationTest (failure at the write after successful reads: 503, nothing
    stored) and StoreDownIntegrationTest (every operation 503, readiness DOWN).
  - Jobs: WebhookEventDispatcherTest (retries, parallel delivery, deletion after the failure limit, reset on
    success, counters at 0), EmailProviderNotifierTest (paging, Provider filter, invalid addresses,
    created-as-REVOKED sends two mails, failures counted).
  - Config: JwtValidationIntegrationTest with real RS256 tokens (audience, issuer, expiry, unknown key, realm
    roles).
  - Validation and domain: ValidationTest, DomainTest.

## Frontend (`cd frontend && npm ci && npm test && npm run lint`)

- 84 tests in 10 files pass (Vitest 4), line coverage 97.6 percent, branches 93.8 percent. WCAG 2.1 AA (axe-core 4.11.0, `e2e/axe_check.py`): no violations on the list and details pages.
- One component test per problem type shows its decided text (`tests/unit/problem-texts.spec.ts`).
- Prettier check and `vue-tsc --noEmit` clean.
- E2e on the running stack: `e2e/check.sh` (curl through the UI's nginx: 401, 403, 400 file and syntax, 409,
  404, Location) and `e2e/ui_check.py` (Playwright: login, list, create errors, revoke popup, downloads). See
  BUILD-LOG.md for the last results.

## Stack checks

- `bash stack.sh up` from a clean state (after `stack.sh down -v`): all services healthy in about 40 seconds
  with cached images.
- `bash smoke.sh`: all checks PASS.
- `bash stack.sh store-down-up`: the second backend on 8299 answers 503 on every operation.

## Fuzzing (Schemathesis 4.35.3, input OpenAPI, ga-admin, 30 examples, seed 1, 300 s)

- No 5xx responses.
- First run: 19 findings; fixed: TRACE answered 400 instead of 405 (9 operations), an encoded `%` in a
  version gave 400 instead of 404, very large page sizes gave 400. Also found by the UI e2e: sequential
  webhook delivery to many dead subscriptions made writes slow; delivery is now parallel.
- Second run: 10 findings left, all decided behaviour or out of scope: SEARCH with resourceType 400 (D4),
  `.ttl` and text-type rule 400 (D22), 415 without multipart (D15), `next` null on the last page (D31, the
  frozen schema lacks nullable), GET advertised on /schemas/{schemaName} (D16), 404 on the out-of-scope
  vocabulary operations (D2), 400 for a path with an encoded semicolon (kept for security).

## Security

Trivy: see SECURITY-SCAN.md. Containers run as non-root (backend, Fuseki, stubs, UI), with memory and CPU
limits, no published ports beyond the build profile.
