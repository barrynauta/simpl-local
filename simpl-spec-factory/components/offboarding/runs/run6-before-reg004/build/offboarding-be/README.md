# offboarding-be

Backend of the Simpl-Open Offboarding component. A governance authority operator (role IATTR_M) uses it to off-board a participant: the service checks that the participant has no active contracts and, for a provider, no active resource descriptions; then it suspends and revokes the participant's credentials, disables its Tier 1 accounts, sets its status to OFFBOARDED, records the attempt and queues an e-mail notice.

- Java 21, Spring Boot 4.1.2 (parent eu.europa.ec.simpl:simpl-parent 3.3.0), package `eu.europa.ec.simpl.offboarding`.
- Data access with Spring `JdbcClient`; schema by Liquibase (`src/main/resources/db/changelog/001-schema.sql`).
- PostgreSQL 16, Apache Kafka (topic `notifications`), Keycloak for tokens.

## Build and test

```
./mvnw verify
```

The jar lands in `target/offboarding-be.jar`. The Dockerfile runs it as user 10001 and exposes 8080 (API) and 8081 (management).

## Run

Configuration is by environment variables `OFFBOARDING_*`; see [../docs/operations.md](../docs/operations.md). To run it with all neighbours, use the test stack one level up: `bash stack.sh up`, then `bash smoke.sh`.

## Contents

| Path | What |
|---|---|
| `src/` | Code and tests |
| `openapi/offboarding-v1.yaml` | The API contract (copy of the decided spec) |
| `charts/offboarding-be/` | Helm chart values |
| `documents/` | Pointer to the component docs |
| `LICENSE`, `NOTICE` | EUPL-1.2 and third-party notices |
| `sonar-project.properties`, `pipeline.variables.sh` | CI settings |

## Licence

EUPL-1.2, see [LICENSE](LICENSE).
