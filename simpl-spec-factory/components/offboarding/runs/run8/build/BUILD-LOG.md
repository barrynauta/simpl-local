# BUILD-LOG (run 8, code writer)

1. Read specs, decisions, stack and build profile. Designed packages, store schema, refusal order, jobs and stack.
2. UI delegated to a parallel writer (offboarding-fe, Angular eUI); delivered with 100 Jest tests, 97.4 % lines.
3. Backend written: domain, store (Liquibase SQL, roles), clients (IdP, Catalogue, Onboarding, Users and Roles,
   Keycloak tokens and exchange, agent mTLS client), services, web layer, jobs, config.
4. Compile fixes (2): HttpClient EntityUtils signature, multi-catch.
5. Boot fixes (4): WireMock Jetty clash (standalone jar), JPA removed, three Simpl auto-configurations excluded.
6. Integration tests (Testcontainers PostgreSQL, WireMock, signed JWTs): 18 pass after 4 fixes (keyset start with
   no previous id, test clock precision, client-side URL check, BootIT count).
7. Unit tests for domain and the agent client: 2 fixes (FAILED wins over NOT_POSSIBLE, A-CW1; TLS session hook).
8. Coverage 84.5 % lines (37 tests); PIT on domain 82 % (138 of 168).
9. Stack: 5 fixes (pipefail and SIGPIPE in stack.sh, WireMock arm64 image, subnet overlap, stale volume).
10. Smoke: 3 fixes (template path segment, grep -q pipe, store-down env binding). Stateful stub extension added
    (E113, E116, E124) with 2 fixes (Java 17 target, first owner keeps state).
11. Trivy: own images to 0 (stub, certs, nginx images patched). Docs and reports written.

Fix iterations in total: about 22.

## Fix round 1 (12 Dec 2026)

- Every failed scenario stopped in a Given step: "no credentialId fixture for agent-NN.example: 404".
- Cause: build.yaml puts the credential id fixture on the agents WireMock (agents_admin, port 8481). The build served it only on stubs (8480).
- Fix: stack/certs/generate.py also writes the fixture mappings to a 'fixtures' directory of the certs volume. The agents service mounts it at /home/wiremock/mappings/fixtures and waits for the certs service. Older volumes get the directory on the next start.
- smoke.sh now checks the fixture on 8481 and 8480 for agent-01, agent-60 and agent-default.
- mvn verify: 37 tests pass, line coverage 84.5%. stack.sh up and smoke.sh pass.
