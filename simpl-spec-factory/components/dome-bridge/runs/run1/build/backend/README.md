# DOME Marketplace Bridge

The Bridge connects a Simpl-Open data space with the DOME Marketplace. It searches DOME for the Query Mapper Adapter, keeps the onboarding of the data space into DOME, and publishes the AI services of the Governance Authority as DOME offerings. It is a part of the Governance Authority agent and has no user interface.

Stack: Java 25, Spring Boot 4.1.3, Apache Camel 4.22.3, PostgreSQL 16, OpenBao, Keycloak.

## Build and test

```bash
mvn verify                                     # tests with real PostgreSQL and OpenBao containers, coverage, format
mvn org.pitest:pitest-maven:mutationCoverage   # mutation score of the domain
mvn spotbugs:check                             # static analysis
mvn spotless:apply                             # format
```

Java 25 and a container engine are needed. The tests start the stubs from `../stubs` in the same process.

## Settings

Every setting has a default in `src/main/resources/application.yaml`. The Helm chart in `charts/dome-bridge` sets these:

| Environment variable | Meaning | Default |
|---|---|---|
| `DATA_SPACE_ID` | name of the data space, part of the external reference in DOME | `data-space` |
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | the store | `localhost`, `5432`, `domebridge`, `domebridge`, empty |
| `IDP_ISSUER`, `IDP_JWKS_URL` | issuer of the tokens and the address of its keys | realm `simpl` on `localhost:8693` |
| `SCHEMA_MANAGER_URL`, `SCHEMA_MANAGER_TOKEN_URL`, `SCHEMA_MANAGER_CLIENT_ID`, `SCHEMA_MANAGER_CLIENT_SECRET` | the Schema Manager and the service account for it | `localhost`, client `dome-bridge` |
| `OPENBAO_URL`, `OPENBAO_TOKEN` | the secret store | `localhost:8692`, empty |
| `DOME_ENVIRONMENTS_<n>_NAME`, `_BASEURL`, `_TOKENURL` | one DOME environment; leave out `_TOKENURL` when it has no token endpoint | none |
| `DOME_QUICK_SEARCH_ATTRIBUTES` | DOME attributes the free text is matched on | `name,description,category.name,productSpecification.name` |
| `DOME_SEARCH_TIMEOUTMS`, `DOME_SEARCH_RETRIES` | search in DOME | `5000`, `1` |
| `DOME_CIRCUIT_FAILURETHRESHOLD`, `DOME_CIRCUIT_OPENSECONDS` | circuit breaker of DOME | `5`, `30` |
| `DOME_PUBLICATION_RETRYDELAYSSECONDS`, `DOME_PUBLICATION_LEASESECONDS` | retries and lease of the work items | `10,30,90`, `120` |

## Ports

- 8080: the API under `/domeBridge/v1`; the contract is served at `/domeBridge/v1/openapi.yaml`, without a token.
- 8081: `/actuator/health/liveness`, `/actuator/health/readiness` and `/actuator/prometheus`.

More: [architecture](documents/architecture.md), [glossary and data model](documents/glossary.md).
Licence: EUPL 1.2.
