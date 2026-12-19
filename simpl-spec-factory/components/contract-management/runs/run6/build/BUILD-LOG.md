# Build log

What was built, in order, with the gaps found in the inputs and the choice made for each.

## Steps

1. Read the decisions (D1 to D57, E1 to E9, Q1 to Q7), the glossary, the stories, the CDMs and the two published OpenAPI files.
2. Maven multi-module build (`backend/`): `contract-manager`, `contract-ui`, shared code in `backend/common` compiled into both. Java 21, Spring Boot 4.0.9, versions pinned in `backend/pom.xml`.
3. Contract Manager: domain (state rules of D6, D7, D17), JDBC store with Flyway, neighbour clients, services per flow, controllers, scheduler.
4. Contract UI backend: offer copy, decisions through the Contract Manager first, offer timeout scheduler.
5. Stubs for all neighbours (E6) in one Python service; Keycloak realm; PostgreSQL init; Docker Compose stack; `stack.sh`, `smoke.sh`.
6. Tests: unit, integration with Testcontainers (PostgreSQL, MinIO), job tests with backlogs larger than a page, store paused mid-operation. JaCoCo, PIT, Spotless, SpotBugs, PMD gate the build.
7. OpenAPI 2.0.0 for both services and AsyncAPI 3.0 for the email message, served by the services.
8. Live checks on the stack: smoke, Kafka email message, store-down instance, upload to MinIO, fuzzing, load, backup and restore.
9. Trivy scans of the file system and of every image; fixes; rescans. SBOM per service.

## Fix iterations (14)

1. Compile errors after the first build (OkHttp 5 split for MinIO, MinIO versioning constructor, removed Spring media type sort).
2. MinIO health check used `grep`, absent in the Chainguard image.
3. Smoke failed with 400: participant ids with dots (DEVIATIONS 1).
4. A unique index on (side, agreement id) would have answered 500 for repeated Consumer agreements; made non-unique.
5. Establishment timeout keyset position was read after the record changed; captured first.
6. Surefire skipped the `*IT` classes; includes added.
7. `traceparent` was not sent: `management.tracing.export.enabled=false` also switched off propagation. Only the OTLP exporter is off now.
8. A paused store made requests hang forever (no JDBC socket timeout). Added `socketTimeout` 5 s, `connectTimeout` and `loginTimeout` 2 s.
9. The establishment timeout did not record `ESTABLISHMENT_TIMEOUT` as the rejection reason.
10. The stub did not decode percent-encoded path ids, so participant lookups failed.
11. Trivy: lz4-java CVE through kafka-clients; pinned 1.11.4.
12. Image hardening: `gnupg` (and sqlite) removed from the service images, `pip` from the stub image; newer MinIO and Keycloak digests.
13. Four methods above cyclomatic complexity 10 (Q6) refactored.
14. Overload: a full notification queue answered 500 after the change had committed. The executor now runs the task on the caller (backpressure); the MDC decorator restores the caller's context.

## Black-box round 1 fixes

- **Expired token (D26, E2)**: Spring allows 60 s clock skew by default, so a token stayed valid for a minute after expiry. Both services now build their own JWT decoder with zero skew, issuer and audience checks.
- **API key operations (D24, D26, D28, D50)**: a request without a valid API key, also one that sends a user token instead, now answers 401 in the filter, before validation. A valid key of another caller stays 403. On an API key operation a token sent along is ignored; the key decides.
- **Offer receipt (D12)**: any failed UI backend call, a 409 or 404 included, now stores nothing and answers 500. Only the Contract Manager's own record answers 409.
- **INITIATED record by agreement (D6, D11, D18)**: the existence check stores the optional `contractAgreementId` and `contractDefinitionId` on the new INITIATED record (not when an active contract was found), so PATCH .../status and POST .../issue reach it and answer 200 or 409 instead of 404.
- **Trace context (Q7)**: connector notifications run on the executor thread and started a new trace. The task decorator now carries the caller's span, so the connector sees the incoming trace id.
- **Circuit breaker (D32)**: the breaker counted every 5xx answer, so a few deliberate 500 and 507 answers from the wallet opened it for 30 s and a retry that should succeed failed. It now counts only timeouts, connection failures and 502, 503, 504 (a neighbour that is slow or down). The caller still gets 500 for each failed call.
- **Logging**: a 400 problem line now names the invalid fields (names only, no values).

## Black-box round 2 fixes

- **Wrong method on the UI backend (D28)**: on /contractOffers/{id} only POST is an API key operation. Every other method there is now a user call, so a user with a wrong method gets 405 instead of 401.
- **Body without a Content-Type (D11, D16, D29)**: a JSON operation that gets a body without any Content-Type now reads it as JSON, so a body that is not JSON answers 400. A declared type other than application/json still answers 415.
- **Circuit breaker (D32)**: the round 1 change (count only 502, 503, 504) is undone. Every 5xx answer, timeout and connection failure counts as a failure again, as D32 says, so ten failing calls open the breaker.

## Black-box round 3 fixes

- **Order of checks (D60, API-X01)**: a new filter checks the role or API key scope of every operation right after the credentials. A caller without it gets 403 before 404 path, 405, 406, 415, 413 and 400. On a path that exists with another method, 403 is answered only when the caller may use no operation of that path; otherwise 405.
- **Body without a Content-Type (D61, D29)**: the round 2 leniency is undone; such a body answers 415 again. Content-Type application/json with a body that is not JSON answers 400.
- **Wallet failure rows (D14, D15, E5)**: not changed. The offer copy was older than OFFER_TIMEOUT PT20S when the retry came, so the timeout job had correctly terminated it.

## Gaps in the inputs and the choices made

- **Participant id pattern** excludes `did:web` ids (DEVIATIONS 1).
- **VC Issuer request shape**: E6 says the stub issues a VC; the body is not given. Sent `{type, credentialSubject}`.
- **Consent Management answer** may be an object, an array or `{items: [...]}`; all three are read. 404 means no assertion.
- **Stub `GET /__calls` path**: recorded relative to the stub prefix, with `fullPath` as well.
- **D17 Consumer comparison**: the Consumer compares the Provider's VC with the `offerHash` of its own signed offer, because that signed offer is the record of what the Consumer agreed to. Both hashes are equal in every normal flow.
- **Offer timeout for an offer the Contract Manager already decided**: the Contract Manager answers 409 and the UI copy stays CREATED; the job tries again every round and logs a WARN. No decision says whether the copy should then follow the Contract Manager state.
- **Contract Clause download**: no operation; `documentReference` is an identifier (DEVIATIONS 8).
- **Wallet failure messages (D19)**: 503, timeout or no connection mean "unavailable"; 507 means "full"; any other failure means "corrupted".
- **Q2 duration** shortened (DEVIATIONS 4).
- **MinIO daily copy (Q4)**: the tool is not decided; QUALITY.md gives the `mc mirror` procedure.
