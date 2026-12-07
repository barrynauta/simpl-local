# Quality

Results of the finish line and the quality targets (Q1 to Q8), 4 Dec 2026.

## Finish line

| Check | Result |
|---|---|
| `bash stack.sh up` from a clean state (no containers, no volume) | Pass, all health checks green in 53 s |
| `bash smoke.sh` on the fresh stack (applicant1 creates, uploads a real PDF, submits; notary1 lists and approves; other1 403; no token 401) | Pass, 8 of 8 checks |
| `mvn verify` | Green: 47 tests, 0 failures; JaCoCo report in `backend/target/site/jacoco/`; Spotless check passes |
| Trivy fs and image scans | HIGH/CRITICAL in the running stack 122/5 before, 5/0 after; see `SECURITY-SCAN.md` |
| Schemathesis, decided `onboarding-v1.yaml`, base `http://localhost:8396/v1`, manager1, 30 examples, seed 1 | No 5xx; undeclared methods answer 405; 9 "schema-valid request rejected" cases, all decided rejections (below) |
| Stack left running | Yes |

## Own tests

| Measure | Value | Target |
|---|---|---|
| Line coverage (JaCoCo) | 81.9% | at least 80% (Q6) |
| Branch coverage | 58.3% | none set |
| Instruction coverage | 82.6% | |
| Mutation score, domain package (PIT) | 86.6% (97 killed, 1 timed out, 9 survived, 5 not covered of 112) | at least 60% (Q6) |

Tests: `DomainRulesTest` (state machine, D8 outcomes, status policy, content signatures, Base58 credential ids,
plain text, time units), `WebHelpersTest` (strict JSON body, paging and sorting, guard filter helpers, route table,
trace context), `EidasTest` (DSS verification of the signed and tampered test documents, parsing, catalogue), and
the integration tests `ProtocolIT` (401, 403, 404, 405, 406, 413, 415, malformed headers and query strings),
`RequestLifecycleIT`, `ManagementIT` and `EidasAndJobsIT` (eIDAS fetch and verification, expiry, stuck, retention,
mail outbox, account deletion), on PostgreSQL in Testcontainers with an in-process WireMock and signed test tokens.

## Contract conformance (Schemathesis 4.35.0)

| User | Generated cases | 5xx | Other failures |
|---|---|---|---|
| manager1 | 68,045 | 0 | 9 ST202 |
| applicant1 | 73,389 | 0 | 3 ST202 |
| notary1 | 69,825 | 0 | 5 ST202 |

The ST202 cases are bodies or parameters that match the schema but break a decided rule: an unknown property
(D31), unknown identity attribute codes (D73), a reference that does not exist (participant type, template, MIME
type, eIDAS attribute), a credential id that is not base58btc of 48 bytes, `validTo` equal to `validSince`, a body id that differs from the path id, or a `sort` property that
does not exist. The one "schema error" is in the contract (`PUT .../validationRules` example array). Operations on
requests answer 403 for manager1 by design (the role may not read requests).

## Quality targets

| Target | Status |
|---|---|
| Q1 response times, Q2 throughput | Not measured by the code writer; the load test (D76) is the test writer's. Design choices for it: indexed queries, batch view assembly (no N+1), pool 20, bounded evaluation pool. |
| Q3 limits | Enforced: body 15 MiB and document 10 MiB (413), page size 100, D16 text and array limits, 10 requests per applicant and 20 submits (409), evaluation pool 8 threads and queue 1,000, container 1 CPU and 1 GiB. |
| Q4 availability and backup | Targets: 99.5% in working hours, RTO 4 h, RPO 24 h, daily dump kept 30 days. `scripts/backup-restore.sh test` passed: dump, drop, restore, then the request count and the documents of one request match. |
| Q5 scaling | Stateless; jobs use ShedLock with database time; optimistic versioning on status changes. |
| Q6 maintainability | Coverage and mutation targets met. Formatter enforced (Spotless Palantir, Prettier). Complexity limits were not measured by a tool. |
| Q7 shutdown and recovery | Graceful shutdown 20 s; evaluations cut off by a restart are recovered by the stuck job. |
| Q8 observability | JSON logs with trace id on every line, business log, Prometheus metrics with job counters on 8397. |

## Rules (`rules.json`)

399 rules apply to the build step (132 MUST, 263 SHOULD, 4 MAY). The ones the build does not meet are listed with a
reason in `DEVIATIONS.md`. Rules that only concern the API specification (185) are met by building against the
decided contract; rules on events and Kafka do not apply (E4).
