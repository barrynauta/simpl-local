# Quality

## Results

| Check | Result | Evidence |
|---|---|---|
| `mvn verify` (backend) | Green. 68 tests: 51 unit, 17 integration (Testcontainers PostgreSQL, WireMock over https, real signed tokens). | `backend/target/site/jacoco/`, `reports/jacoco.csv` |
| JaCoCo coverage | Lines 83.6 %, instructions 84.2 %, methods 87.2 %, branches 59.6 %. | `reports/jacoco.csv` |
| UI build | `vue-tsc` type check and `vite build` pass inside the image build. | `ui/Dockerfile` |
| smoke.sh | Passes on a clean start: tokens per role, template, create, upload, submit, evaluation, notary list, approve, delete, 409 on a wrong state, 403 for other1, 401 with a D4 problem body. The 405 check is covered by Schemathesis and the integration tests. | `smoke.sh` |
| Schemathesis 4.34.4 | `onboarding-v1.yaml` at `http://localhost:8396/v1` as manager1, notary1 and applicant1: no 5xx, responses match the contract, undeclared methods answer 405. All phases pass. The first run found 6 defects, all fixed (BUILD-LOG.md). | `reports/schemathesis/` |
| Browser check | Playwright: landing per role (D67), access denied for other1 and for applicant1 on admin pages, notary detail buttons, template rule menu. | BUILD-LOG.md |
| Trivy | fs and every image: 90 HIGH and CRITICAL before, 5 after (all in the pinned Keycloak image, no fix available in it). | SECURITY-SCAN.md |
| SBOM | CycloneDX 1.6 for backend (196 components) and UI. | `sbom/` |

## Quality goals (Q1 to Q8)

| Goal | Status |
|---|---|
| Q1, Q2 response times and throughput under load | Not measured. The D76 seed and load test are not built (DEVIATIONS.md B15). |
| Q3 security | Token validation, route table, strict bodies, allow list for validation URIs, non-root images, CSP. Residual: wider Keycloak rights than D72 (DEVIATIONS.md B1). |
| Q4 backup and restore | `stack.sh backup` and `stack.sh restore FILE` tested: 5 requests restored, document checksum equal. |
| Q5 several replicas | Stateless backend; jobs use ShedLock on the database. Not run with two replicas. |
| Q6 maintainability | Package layout in docs/architecture.md. Mutation score and static analysis not measured. |
| Q7 degraded dependencies | Timeouts, retries and circuit breakers; database down answers 503 in about 2 s (`stack.sh store-down-up`). |
| Q8 observability | JSON logs with trace ids, Prometheus metrics with job counters, liveness and readiness probes. Checked by JobsIntegrationTest. |

## Known gaps

- Branch coverage is lower than line coverage, mostly in error mapping and client fallbacks.
- The approval compensation path (D70) is checked by reading the code, not by a test.
- No UI unit tests; the UI is checked by build-time type checking and the browser run.
