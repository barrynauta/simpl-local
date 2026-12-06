# Quality

| Measure | Target | Result | How |
|---|---|---|---|
| Backend tests | green | 108 tests, 0 failures | `cd backend && mvn -B verify` |
| Line coverage (JaCoCo, whole backend) | 80% | 82.3% (1435 of 1743 lines) | jacoco check in `mvn verify`; report in backend/target/site/jacoco |
| Mutation score (pitest, domain package) | 60% | 99% (142 of 144 killed) | `mvn test-compile org.pitest:pitest-maven:mutationCoverage` |
| Static analysis HIGH | 0 | 0 | SpotBugs 4.9.3.0, threshold High |
| UI tests | green | 101 vitest tests, 91.5% line coverage; one test per problem type (13 types) | `cd ui && npm test` |
| Smoke | pass | pass after a clean start and again after recreating the agents container (E119) | `bash smoke.sh` |
| Fuzz robustness | no 5xx, 405 for undeclared methods | 0 of 39 malformed requests gave 5xx (400, 404, 413); PUT, DELETE, PATCH, OPTIONS, HEAD, TRACE give 405 | manual probes, see BUILD-LOG.md |
| Vulnerabilities | HIGH and CRITICAL fixed or listed | own code and images 0; third-party images listed | SECURITY-SCAN.md |

Test layout: `backend/src/test/java/eu/simpl/offboarding/` (domain, web, clients unit tests; `it` with Testcontainers PostgreSQL, WireMock and signed JWTs, including the database grant checks). Not covered by own tests: the agent mTLS call end to end (covered by smoke.sh against the stack).
