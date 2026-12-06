# Build log

Date: 6 Dec 2026. Builder: code writer of the spec factory, run 3.

## Steps

1. Read input/ (requirements, architecture, decisions, OpenAPI, AsyncAPI, UX texts and wireframes).
2. Built the backend (Java 21, Spring Boot 4.1.3) with domain, client, api, web, jobs and config packages.
3. Infrastructure and UI were built by helper agents from a written brief, then checked and adjusted by me (healthchecks on 127.0.0.1, stub mappings).
4. Own tests: 38 backend tests (unit and Testcontainers integration), 106 UI vitest tests.
5. Stack: `./stack.sh up` (docker compose up -d --build --wait). All services healthy.
6. Finish line: smoke.sh ALL PASSED, e2e/probe.py ALL PASSED, store-down profile gives 503 dependencyUnavailable and readiness 503.
7. Trivy before and after fixes. See SECURITY-SCAN.md.

## Results

- Backend line coverage 85.7% (JaCoCo, `backend/target/site/jacoco/`). Gate at 80% in the pom.
- UI line coverage 91.9%.
- PIT mutation score on the domain package: 130 of 142 mutants killed (91.5%). Report in `backend/target/pit-reports/`.
- SBOM: `sbom/backend.cdx.json` (CycloneDX Maven plugin), `sbom/ui.cdx.json` (Trivy, CycloneDX).

## Fix iterations (5)

1. Integration test: repeat on an OFFBOARDED participant failed because the stub still said ACTIVE. Re-stubbed.
2. Coverage 79.9%, under the gate. Added AgentAdapterTest.
3. Lock expiry used the test clock, so a past test date broke locks. Lock expiry now uses real time. DuplicateKeyException was mapped to 503 and is now rethrown. Added ProblemErrorController so `/error` answers in the problem format.
4. Smoke second run gave revokedCredentials 0. The stub credential id was built from the first 8 characters of the participant id, the same for all smoke participants. It now uses the whole id.
5. Scan fixes (pom overrides, OS upgrades, gosu removal, Kafka 4.0.2). After the Kafka swap the first probe saw a queued mail while Kafka restarted. The relay sent it on the next run.

## Spec gaps found

1. The D119 binding check says the client certificate must match "an agent credential of P". It does not say which one when P has more than one. We accept any active agent credentialId of P.
2. A failed credential read before revocation is not covered. We treat that credential as not revoked.
3. The Location header form is not fixed. We return the path only: `/v1/participants/{pid}/offboardings/{id}`.

## Not implemented

- UI Playwright tests against the stack.
- Static analysis and complexity reports.
