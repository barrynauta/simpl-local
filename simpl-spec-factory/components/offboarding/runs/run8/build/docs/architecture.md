# Architecture of offboarding-be

One Spring Boot 4 service (Java 21, Simpl parent 3.3.0), stateless (MACH-06). State, the per-participant lock, the
forced requests and the e-mail outbox live in PostgreSQL. Two Tomcat connectors: the API port (8080) and the
management port (8081).

## Layers (package eu.europa.ec.simpl.offboarding)

| Package | Role |
|---|---|
| web | Filters and controllers. CorrelationFilter (D127, D139) runs first. Spring Security checks the token (401) and the role (403). RequestGateFilter then applies 404, 405 with Allow, 415, 413, 406 and 400 in that order (D120, D153, D142, D143, D161). Controllers only call services. ProblemWriter and ApiExceptionHandler answer every refusal as application/problem+json and count it (D113, D144). |
| service | OffboardingService (offboardParticipant, confirmForcedOffboardingRequest, getOffboarding), ForcedRequestService (create, list, cancel), CheckRunner (parallel checks, D152), ChangeRunner (suspend all, then revoke, then accounts, then OFFBOARDED; D130, D136, D149), AttemptLogger (record as nested JSON object under "offboarding"), OffboardingMetrics. |
| domain | Pure rules: CheckEvaluator, ForcedRequestExpiry (working days, D112), CredentialIdFunction (D104, D119), CircuitBreaker (D126, D147), AddressGuard (A34), ReasonRule, TextSanitizer (D138), EmailRenderer, Deadline. |
| client | Neighbours. RestIdentityProviderClient, RestCatalogueClient, RestOnboardingClient, RestUsersRolesClient over a bounded JDK HTTP client with RetryPolicy (D133). KeycloakTokenService: client-credentials tokens per scope and the standard token exchange (D150). AgentContractClient (adapter SimplHttpClientAdapter): Apache HttpClient 5 with mTLS (SSL bundle "agents"), host suffix and address checks, DNS pinning, retries, breaker, server certificate bound to a VALID agent credential of P (D135). |
| store | JDBC stores with explicit SQL: attempts (start and end entries, insert only), participant lock (lease with expiry), forced requests, outbox, retention (purge_attempts through its own role, D123). Every store failure becomes StoreUnavailableException and a 503. |
| job | Expiry, recovery (keyset paging over all open attempts, REG-005), outbox relay to Kafka (headers eventId, correlationId, traceparent; D140), retention. ShedLock with lockAtMostFor PT30S at most the lock TTL. |
| config | OffboardingProperties (validated), security, Tomcat connectors, beans, DomainClock (test clock, micro precision, D159). |

## Flow of offboardParticipant

Read P (404, 503). OFFBOARDED or the authority answers 409 invalidState before anything else (D148, D132). Take the
lock (409 resourceInUse). Read P again. A repeat in status Offboarding skips the checks only when an earlier attempt
passed them (m22). Run the checks in parallel within 30 s. Not all passed: write STOPPED in one transaction. Else
exchange the operator token, write the start entry with the held outbox entry, set OFFBOARDING (on failure read the
status back, A38), suspend every VALID credential, revoke VALID plus SUSPENDED with a read before each, disable the
recorded Tier 1 accounts, set OFFBOARDED, write the end entry and release the outbox entry in one transaction. A
second completion of the same participant ends INTERRUPTED with ANOTHER_ATTEMPT_COMPLETED (A39, A42). The lock is
released in a finally block; the recovery job closes what a crash left open (AD-24).

## Stack

docker-compose.yml in stack/: postgres, kafka (KRaft), keycloak (realms simpl and other, token exchange), stubs
(WireMock with the StubState extension that keeps participant and credential state, E113, E116, E124), agents
(WireMock) behind agents-tls (nginx, one certificate per agent host by SNI, client certificate required, 60 hosts plus
agent-default.example on the participants network) and agents-untrusted (foreign CA), certs (one-shot test PKI and
fixture mappings /test-fixtures/agent-credential-id/{host}), backend, backend-short, backend-store-down (profile) and
ui.
