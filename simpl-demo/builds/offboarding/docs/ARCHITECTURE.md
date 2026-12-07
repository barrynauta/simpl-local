# Architecture overview

One Spring Boot 4.1.3 process (Java 21), stateless (MACH-06); all state in PostgreSQL 16.

Packages:
- `web`: ApiController (five operations), RequestGuardFilter (413, 415, 406 after the security chain), SecurityConfig (JWT: signature, issuer, audience offboarding-be, role IATTR_M from realm_access.roles), ErrorHandling and Problems (RFC 9457 bodies, refusal log line, counter `offboarding_refused_requests_total`).
- `service`: OffboardingService (the flow of AD-03, repeat rule AD-04, forced confirmation AD-20), CheckRunner (parallel checks, 30 s checks deadline, retries 1 s and 2 s on transient failures, per-agent circuit breaker), ForcedRequestService (create, list, cancel, D112 expiry), EmailRenderer (offb.email.* texts, GA time zone, placeholder cleaning), Jobs (expiry, recovery, outbox relay; each run under a PostgreSQL advisory lock).
- `client`: Http (JDK client), TokenService (client credentials per scope, RFC 8693 token exchange), Neighbours (Identity Provider, Catalogue, Onboarding, Users and Roles), AgentClient (Apache HttpClient 5 over mTLS, address check and pinned resolution, server certificate bound to the participant's credentialIds, D104).
- `store`: Store (JdbcClient). Tables: `offboarding_entry` (append only: START, END, VOID; the app role has SELECT and INSERT only), `participant_lock` (owner token, expiry), `email_outbox` (HELD, QUEUED, SENT), `forced_request`. Unique indexes: one COMPLETED or FORCED end per participant, one released e-mail per participant, one PENDING request per participant.

Flow of offboardParticipant: token and role, 413/415/406, body and path (400), participant read (404, 503), authority or OFFBOARDED (409 invalidState), lock (409 resourceInUse), checks (skipped on a repeat after a recorded passed attempt), STOPPED written in one go, else start entry and held outbox entry, OFFBOARDING (read back on failure), suspend VALID, revoke VALID and SUSPENDED (each tried; already revoked counts neither way), Tier 1 accounts (read and write back whole with enabled false), OFFBOARDED (read back), end entry and outbox release in one transaction, lock released by its owner. Whole call bounded by 60 s.

Stack (compose project offb-factory-run1): certs (test CA, generated at start), postgres, keycloak, kafka (KRaft), stubs (WireMock), agents (WireMock, https 443 with client certificate, network `participants` 198.18.0.0/24, aliases agent-a/b/c/q/r.example, agent-private.example on the internal network), agent-untrusted (certificate not from the test CA), backend, backend-short (forced expiry PT20S), backend-store-down (profile store-down).

Conceptual model: names of ARCHITECTURE.md section 7 (Offboarding, CheckOutcome, ForcedOffboardingRequest, Participant, ParticipantAgent, Credential), see `domain/Domain.java`.
