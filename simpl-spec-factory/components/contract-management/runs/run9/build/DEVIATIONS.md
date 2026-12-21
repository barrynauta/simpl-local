# Deviations

Where the build departs from a rule, a spec or the brief, and why. Decisions win over the specs, so following a
decision against a story is not listed here (see TRACEABILITY.md).

| # | Rule or source | What the build does | Why |
|---|---|---|---|
| DV1 | Reuse catalogue `http-client` (simpl-http-client) | Spring `RestClient` on the JDK `HttpClient`, with connect and read timeouts, no redirects, Resilience4j breakers | The library is not available to the build (no access to programme source or its artefact repository). Its Simpl TLS and revocation checks are not applied; the neighbour URLs of the stack are plain HTTP to stubs |
| DV2 | Reuse catalogue `secrets-and-keys` (never keep secrets in configuration files) | `docker-compose.yml` holds the test profile's API keys, database and MinIO passwords | Test stack only, values named `test-...`; every value is an environment variable of the services, so a deployment injects them from OpenBao |
| DV3 | Brief: "503" for an unavailable dependency | 500 for every store or dependency failure | Decision D27 (decisions win) |
| DV4 | D17 check 3 vs D66 | D17 check 3 is kept (REJECTED, PAYLOAD_INTEGRITY_MISMATCH); the D66 guard before automatic signing gives FAILED, TECHNICAL_VALIDATION_ERROR | The two decisions overlap on the same mismatch; keeping both keeps D17's outcome on validation and adds D66's guard where only D66 speaks (signing) |
| DV5 | D32 read timeout 5 s | UI backend to Contract Manager read timeout 30 s (CONTRACT_MANAGER_READ_TIMEOUT) | The accept call does five dependency calls in the Contract Manager, each with 5 s; 5 s on the outer call would fail a decision that still completes |
| DV6 | D36 item 3 (`issue` 201 FINALIZED) | 201 FINALIZING | D57 (later, more specific) says FINALIZING |
| DV7 | CloudEvents SDK | The `ce_*` headers of D20 are set by hand on the Kafka record | Six fixed headers; the SDK would add a dependency for no behaviour |
| DV8 | Q4 backup and restore | Not automated (manual `pg_dump` procedure in docs/README.md; MinIO versioning on) | Time; the restore test of step 70 can follow the procedure |
| DV9 | Q1, Q2 performance | No load test written | Time; see QUALITY.md |
| DV10 | Q6 static analysis and complexity limits | Not measured with a tool | Time; see QUALITY.md |
| DV11 | Official images | Kafka and Postgres run as thin local derivatives (`infra/`), Postgres with gosu replaced by su-exec and flattened | To clear HIGH and CRITICAL findings (SECURITY-SCAN.md). Product versions are unchanged (Postgres 16.16) or the newest release (Kafka 4.3.1) |
| DV12 | Identity provider plugin | Keycloak without the Simpl-Open custom authenticator | Not available to the build; password grant is enough for the criteria |
| DV13 | MinIO image | `cgr.dev/chainguard/minio` (pinned digest) | `minio/minio` is not on Docker Hub any more and the quay image needs credentials |

## Spec gaps found in this run (new)

| # | Gap | Choice made |
|---|---|---|
| G1 | One instance holding both sides (D2) of the same agreement: the Consumer-side SUCCESS wants to store the VC's contractAgreementId, which the Provider record already holds (unique) | Adopt the agreement id on the Consumer record only when it is a UUID and no other record has it |
| G2 | The Consumer record has no contractDefinitionId (the offer receipt does not carry it) | Left empty; `GET /agreements/{id}` on the Consumer side answers without it |
| G3 | `issue` body: D53 makes the fields optional but does not say what to do with a body | A body, when present, is checked with the create rules except that humanReadable and hash are optional |
| G4 | Offer receipt when the UI backend already has the offer (409) | Treated as success, so that a retried receipt converges |
| G5 | Trust check (D17 check 5) for a VC without `id` | Fails closed: trust issue |
| G6 | A replaced store container: services keep the old address for the JVM DNS cache time | `-Dsun.net.inetaddr.ttl=5` in the image; requests answer 500 until the store is back |
| G7 | Build profile lists `OFFER_TIMEOUT_SECONDS`, `ESTABLISHMENT_TIMEOUT_SECONDS` for the tests; the services read ISO durations `OFFER_TIMEOUT`, `ESTABLISHMENT_TIMEOUT` | Compose sets the same values (PT20S, PT30S) in the services' own names |
| G8 | A malformed query string (`?=x`) and NUL characters were not covered by any decision | 400 with a problem body (found by fuzzing) |
