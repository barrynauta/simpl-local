# Threat model (STRIDE per interface)

| Interface | S Spoofing | T Tampering | R Repudiation | I Information disclosure | D Denial of service | E Elevation of privilege |
|---|---|---|---|---|---|---|
| I1 Operator to API (Tier 1, bearer token) | JWT signature, issuer, audience offboarding-be, zero skew | TLS at the gateway (platform); strict body schema | requestedBy, confirmedBy and correlationId in the record and log | problems carry no internals; no token or e-mail in logs | 16 KiB body, bounded threads, 413 | role IATTR_M only; four eyes for forced (sameOperator) |
| I2 Service to Keycloak (tokens, exchange) | client secret from the environment | TLS in production | token requests logged by Keycloak | tokens never logged | token cache per scope | narrow scopes per call (participant:read, user:disable, ...) |
| I3 to I4 Service to Identity Provider (participant, status, credentials) | service token and exchanged operator token | read-back after a failed mark (A38) | reason on every credential PATCH names the attempt | only ids and statuses read | retries bounded by the call deadline | exchanged token keeps the operator as subject |
| I5 Service to agents (Tier 2, mTLS) | client certificate of the GA; server certificate must match a VALID agent credential of P (D135) | strict ActiveContractSummary schema, 64 KiB | correlation header | no Authorization header sent | breaker per agent (5 failures, 60 s), at most 20 agents | host suffix allow list, private ranges blocked, DNS pinned (no rebinding) |
| I6 Service to Catalogue | service token | strict schema; any doubt is NOT_POSSIBLE | correlation header | participant id only | timeouts and retries | resourceDescription:read only |
| I7 to I8 Service to Onboarding and Users and Roles | service tokens | user written back as read, only enabled false | X-Simpl-Operator-Id header | no user data logged | per-call timeout | tier1Users:read, user:disable |
| I9 Service to Kafka (notifications) | network isolation (SASL in production) | outbox: content fixed at release | eventId header, at least once | recipient only in the message | max.block 5 s, relay batch | topic notifications only |
| I10 Service to PostgreSQL | role passwords from the environment | attempt tables insert-only for the app role | records never change | least-privilege roles | pool of 10, 3 s connection timeout, 503 | purge only through SECURITY DEFINER function (D123) |
| I11 Management port | not exposed outside the host | test clock only when enabled | n/a | no details in health | n/a | test clock moves domain time only (E120) |
| I12 UI to API (browser) | PKCE public client | same as I1 | same as I1 | CSP, no token storage in local storage | n/a | UI hides actions, API enforces |
| I13 E-mail content | n/a | placeholders stripped of control characters and cut at 255 (D138, D151) | reference line carries the attempt id | only organisation, ids and dates | one e-mail per attempt | n/a |
