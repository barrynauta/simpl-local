# Deviations

## Decisions not implemented

None of the decisions in scope is left out. Two points are built in another way:

| Decision | What is different | Why |
|---|---|---|
| E6 | Problems are written by our own `ProblemWriter`, not with Spring's `ProblemDetail`. | See `REUSE.md`. The format on the wire is the same. |
| D22 | When the circuit to DOME is open before a normal try, an order can take up to 30 seconds longer than the bound. The last look-up of a lost create does keep the bound. | A refused call is no try (API-X05), so the work waits until the circuit may close. For the last look-up D22 wins: the result is `FAILED` already. |

## Decisions that override a rule or a specification

| Decision | Overrides |
|---|---|
| D26: 500 when PostgreSQL or OpenBao does not answer | API-12 and API-44 would allow 503, which says better that it is temporary |
| D41: a 404 of DOME on a retire records `WITHDRAWN` | D17, which it refines |
| D40: limits and answers that the draft contract lacked | the first draft of the contract |

## Changes to the contract

The served contract is the decided one plus a 400 on `getOffering` and `withdrawOffering`: an identifier outside the pattern of D28 needs an answer. Not in the document, but done:

- 405 with `Allow` for a method the contract does not have, with the problem type `methodNotAllowed`. The contract mentions 405 in its description only, without a type.
- 400 for text with a null character or half a surrogate pair. PostgreSQL cannot store it.

## Rules not followed

| Rule | What is missing | Why |
|---|---|---|
| OWT-A04, API-25, SEC-08: TLS | The test stack uses HTTP between its containers and on the host. | The build profile gives HTTP addresses. In the agent, TLS is up to the gateway and the platform. DOME addresses with `https` are checked against public authorities. |
| OWT-A07: the audience of a token is not checked | D3 checks signature, issuer and expiry only. | D3 names no audience. |
| OWT-A07: repeated failures are not limited | No rate limit on wrong tokens. | No decision asks for it; it belongs to the gateway. |
| SEC-12, CODE-45: the gateway | The API is called without the Tier 1 gateway. | E6 |
| STD-06: Camel | The REST side uses Spring MVC. Camel does the calls to other systems, the timers and the served contract. `camel-rest-openapi-starter` is on the class path, as the technology stack asks, but unused. | The order of checks (D23, D42) and the 405 answers need filters before the router. |
| API-X05: a circuit breaker for every neighbour | Only DOME has one. Schema Manager, OpenBao and Keycloak have time limits only. | AD-05 names DOME only, and D26 describes the others by time limit and answer. |
| MSV-07 for a slow DOME | A silent DOME keeps up to 100 request threads busy for 10 seconds each. | Twenty searches per second (Q4) could need 200 threads until the circuit opens after 5 failures. |
| CODE-21, CODE-33, CODE-52: the shared logging and exception libraries | Spring Boot's structured logs and one `ProblemException` of our own. | The technology stack does not list these libraries, and their code is upstream code that this build may not read. |
| CODE-39 | `@throws` is not on every public method. | It is there where a caller must act on it. |
| OPS-05 to OPS-08, OPS-23 to OPS-27, OPS-33 to OPS-37: the pipeline | There is no pipeline file, only `pipeline.variables.sh` and `sonar-project.properties`. | The shared pipeline of the programme is not in the input. Every check it would run can be run with the commands in the READMEs. |
| REUSE-08: a licence that fits | Liquibase 5 has the FSL 1.1 licence, which is not an open source licence until two years after a release. | The technology stack asks for Liquibase and Spring Boot 4.1.3 brings version 5. The programme should decide. |
| Technology stack: `simpl-http-client` | `backend/pom.xml` uses `eu.europa.ec.simpl:simpl-http-client-okhttp` 2.14.0, so a check on the exact name finds nothing. | It is the same library. `simpl-http-client` is only its parent POM, without code; the code is in its modules. Importing that POM for its versions was tried: it replaces versions that Spring Boot 4.1.3 sets (Jackson, Jetty, JUnit, handlebars). A person must approve this. |
| DATA-02: a logical data model | The table diagram in `backend/documents/architecture.md` covers both the logical and the physical model. | They would be the same. |
| API-52 | `aiServiceId` is the path parameter, not `id`. | Accepted in section 8 of the architecture. |

## Not proven

- The Helm chart passes `helm lint` and the Trivy check. It was never installed in a cluster.
- The names of the TMF620 attributes for the external reference (O6) and the token endpoint of DOME (O5) are assumptions of the stubs.
- Availability, recovery time and recovery point (Q3) were not measured.
