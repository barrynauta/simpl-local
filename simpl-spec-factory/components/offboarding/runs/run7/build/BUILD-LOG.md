# Build log (run 7, code writer)

## Steps
1. Read the inputs: build.yaml, decisions (D101 to D161, E101 to E125, Q101 to Q108), technology stack, reuse catalogue, REGRESSIONS.md, offboarding-v1.yaml, the stories in scope (OFFB-1 to 12, 18 to 20, 25 to 27), architecture sections 6 and 7, texts.json.
2. Test stack (compose project offb-factory-run7): Keycloak 26.8.2 with realms simpl and other, PostgreSQL 16 with three roles, Kafka 4.1.0, WireMock neighbours with a stateful extension, nginx agents with mTLS and a certificate fixture, certs init container, backend, backend-short, backend-store-down, UI. Images pinned by digest.
3. UI (Angular 21, @eui/deps-base 21.4.4, Jest): 148 tests, line coverage 98.44 %, axe checks.
4. Backend: domain, service, client, store, web, jobs, observability, config; Liquibase schema; own log4j2 JSON template.
5. Stack up, smoke, edge probes, store-down check, performance probe, Trivy, docs, own tests (see QUALITY.md).

## Fix iterations after the first full start (7)
1. Compile: a multi-catch with related exception types (RequestGuard).
2. Start: AuthServiceAutoConfiguration of the Simpl starter needs a StringCodec bean; excluded.
3. Start: `management.server.port` started a child context on 8081 next to the own 8081 connector; the property was removed.
4. Smoke 503: Keycloak 26 tokens had no `sub` (realm without the `basic` scope), so `requested_by` was null; realm fixed, and the backend now refuses tokens without `sub`.
5. TRACE gave 400: the Spring Security firewall rejected the method before the 405 rule; the firewall now lets any method through.
6. `stack.sh store-down-up` probed a management path on the API port; it now probes the API for 401.
7. Trivy: OS packages upgraded and unused packages removed in the four own images.

## Spec gaps found (new in this run)
- **Keycloak `basic` scope (E101).** The realm description lists scopes but not `basic`; Keycloak 26 then issues tokens without `sub`, and every operator id would be empty. The decision should name it.
- **build.yaml `tests.environment`** names containers `offb-factory-run6-*` while the compose project of run 7 is `offb-factory-run7`. The suite must follow the project name.
- **Onboarding path (D105 vs E102):** `/v1/participants/{id}/tier1Users` on a base that already ends in `/v1`. Taken as base + `/participants/{id}/tier1Users`; the stub answers both.
- **AC15 vs OFFB-4/AC4:** "lock expired" after a failure against "not refused after a 503". Taken: a 503 releases the lock.
- **D120** says "the three POST operations with a body" while the contract declares a body on two. The rules are applied per operation.
- **Notice values:** the helper's compose used example values that differ from the E107 test values; E107 values are used.
- **Stub latency for Q101:** Q101 measures with stubs answering in 100 ms; the stack stubs answer at once, so the measured times are lower bounds.

## Assumptions (no one could be asked)
- 503 cases release the lock; recovery treats an attempt without a live owned lock as open.
- Agent path `/contract/v1/activeContractSummary` (E103); X-Correlation-Id is also sent to agents (D127 over AD-18).
- More than 100 Tier 1 ids: the rest count as failed accounts.
- Readiness includes the database; the store-down backend uses liveness as its container health.
