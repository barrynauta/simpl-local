# Architecture of the build

One Spring Boot 4 process, `offboarding-be` (D102). Java 21. API on port 8080 under /v1, management on 8081 (E106).

## Packages

| Package | Role |
|---|---|
| web | RequestGateFilter (route match, 404, 405 with Allow, then the D5 and D120 order: 415, 413, 406, query (D143), path ids, body), CorrelationFilter (X-Correlation-Id, one structured `call` log line, refused-call metric), OffboardingController, ErrorHandling (problem details for every error, DataAccessException gives 503) |
| config | SecurityConfig (JWT resource server: issuer, audience, exp present, zero clock skew D122, IATTR_M from realm or client role E114), TomcatConfig (problem JSON from the error valve), AppConfig (bounded executors, e-mail renderer, metric tag `operation`), DomainClock (test clock E117, E120) |
| domain | Pure rules: CheckRules (agent selection max 20 A28, outcomes), ForcedRequestExpiry (working days A36, D112), CredentialIds (D119), Reasons (V1), HostPolicy (allow list, blocked and own ranges, AD-25), EmailRenderer |
| clients | NeighbourHttp (timeouts 10 s, waits 1 s and 2 s, retry 502/503/504 for checks C7 and 503/504 for writes D133), TokenService (client credentials per scope, token exchange to audience identity-provider), IdpClient, CatalogueClient, AccountClients, AgentClient (mTLS, pinned address, certificate binding to credentialId D135, circuit breaker per host D126) |
| service | OffboardingService (lock, checks, plan, change), ChecksRunner (agents and Catalogue in parallel within 2 s of the request, OFFB-7/AC10), ChangeSteps (exchange, suspend all, then revoke all D130, disable accounts, set OFFBOARDED with read back), Recorder (start and end entries, outbox, logs, metrics), ForcedRequestService |
| store | JdbcClient stores for attempts, lock, outbox and forced requests |
| jobs | Expiry, recovery, outbox relay, retention; each under pg_try_advisory_xact_lock or SKIP LOCKED (D140) |
| management (eu.simpl.management) | Test clock endpoints on the management port, only with OFFBOARDING_TEST_CLOCK=true |

## Flow of offboardParticipant

1. Gate and token checks. Read the participant (Identity Provider, scope participant:read). OFFBOARDED gives 409.
2. Take the per-participant lock (AD-16). Run the two checks in parallel with the 30 s checks deadline.
3. Write the start entry (with the HELD outbox row). If a check is not PASSED or NOT_APPLICABLE, end STOPPED.
4. Otherwise set OFFBOARDING, exchange the operator token, suspend every VALID credential, then revoke every credential that is not REVOKED (A25: a credential read as REVOKED is skipped and not counted), disable the Tier 1 accounts, set OFFBOARDED and read it back.
5. Write the end entry (COMPLETED, INTERRUPTED, FORCED), release the e-mail, unlock, answer 201 with a Location path (D137).

A crash between start and end leaves an open attempt; the recovery job closes it from the status it reads back.

## Stack

`docker-compose.yml`: postgres, keycloak (realms simpl and other), kafka (KRaft), stubs (WireMock with the state extension in `stack/stubs`), agents (WireMock), agents-tls (nginx, one server per SNI host, client certificate required), agent-untrusted (nginx with a self-signed certificate, also agent-private.example), certgen (test CA and fixtures), backend, backend-short (PT20S expiry), backend-store-down (profile), ui. Networks: internal 172.31.84.0/24 and participants 198.18.4.0/24 (E118).
