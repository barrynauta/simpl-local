# offboarding-be

Backend of the Simpl-Open Offboarding service. A Governance Authority operator with the role IATTR_M off-boards a participant: the service checks for active contracts (on every agent) and active resource descriptions (providers), and when all checks pass it marks the participant Offboarding, suspends and revokes its credentials, disables its Tier 1 accounts, marks it Offboarded and e-mails it. Every attempt is recorded. A check that cannot be performed may be overridden by a forced off-boarding that a second operator confirms.

## Build and run

```
./mvnw -q spotless:apply
./mvnw verify            # unit and integration tests (Testcontainers PostgreSQL, Docker needed), JaCoCo report in target/site/jacoco
./mvnw org.pitest:pitest-maven:mutationCoverage   # mutation score in target/pit-reports
docker build -t offboarding-be .
```

The full local stack (Keycloak, PostgreSQL, Kafka, neighbour stubs, agents, UI) is started from the parent folder with `./stack.sh up`.

## Configuration

Every setting is an environment variable; see `src/main/resources/application.yaml` and `documents/installation.md`. Secrets have no default and the service does not start without them.

## API

The contract is `openapi/offboarding-v1.yaml`; the running service also serves it at `GET /v1/openapi.yaml`.

## Licence

EUPL-1.2, see LICENSE.
