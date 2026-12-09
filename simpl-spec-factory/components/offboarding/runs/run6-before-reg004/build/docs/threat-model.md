# Threat model

STRIDE per trust boundary of the Offboarding component. Interfaces I1 to I15 are those of ARCHITECTURE.md section on interfaces. Code paths are under `offboarding-be/src/main/java/eu/europa/ec/simpl/offboarding/` unless shown otherwise.

STRIDE: S spoofing, T tampering, R repudiation, I information disclosure, D denial of service, E elevation of privilege.

## Trust boundaries

```mermaid
flowchart LR
  B[Browser: offboarding-fe] -- "TB1: user token" --> BE[offboarding-be]
  B -- "TB2: login" --> KC[Keycloak]
  BE -- "TB2: JWKS, tokens" --> KC
  BE -- "TB3: mTLS Tier 2 (I10)" --> AG[Participant agents]
  BE -- "TB4: service tokens (I3 to I8, I13, I14)" --> N[IdP, Catalogue, Onboarding, Users and Roles]
  BE -- "TB5: JDBC" --> PG[(PostgreSQL)]
  BE -- "TB6: Kafka (I12)" --> K[(Kafka)]
  O[Ops network] -- "TB7: port 8081" --> BE
```

## TB1: browser to backend (I1, I2, I15)

| | Threat | Control in code |
|---|---|---|
| S | Forged or replayed user token | `config/SecurityConfig`: signature from the realm JWKS, issuer `OFFBOARDING_ISSUER_URI`, audience `offboarding-be`, expiry with zero clock skew (E101, D122). |
| T | Crafted body, path or query to confuse parsing | `web/ApiGateFilter`: strict JSON with duplicate-key detection, unknown members refused, UUID path ids, allowed `states` only, UTF-8 check, reason 20 to 2000 characters. `web/QueryCheck` for the query string. Tomcat `reject-illegal-header`. |
| R | Operator denies having off-boarded | `service/AttemptLog` writes the attempt record with `requestedBy` (token `sub`); `attempt_start` and `attempt_end` are insert-only for the application role (001-schema.sql grants). Forced attempts carry requester and confirmer. |
| I | Error answers leak internals | `web/ProblemWriter`, `web/ApiExceptionHandler`: fixed titles, `server.error.include-stacktrace: never`, `include-message: never`. Unknown member names are sanitised before echo (`safe(...)`). |
| D | Large or many requests | 16 KiB body limit (413) in `ApiGateFilter` and `max-swallow-size`; 100 Tomcat threads; one attempt per participant via `participant_lock` (409 resourceInUse); one pending forced request per participant (unique index). |
| E | Non-operator starts an off-boarding; one operator forces alone | Role `IATTR_M` required on every `/v1` operation (`SecurityConfig`), 401 before 403 before anything else (D153). Four eyes: confirmer must differ from requester (409 sameOperator, `service/ForcedRequestService`). UI hides actions without the role, but the backend is the control. |

## TB2: Keycloak

| | Threat | Control in code |
|---|---|---|
| S | Fake issuer or key set | Issuer and JWKS URI are configuration, not taken from the token. |
| T | Token claims changed in transit | Signature check on every token. |
| I | Client secret leaks | `OFFBOARDING_CLIENT_SECRET` from the environment (a secret store in deployment, see the chart); never logged. |
| E | Service token used beyond its need | Scopes limited to `participant:read`, `participant:offboard`, `resourceDescription:read`, `user:disable`, `tier1Users:read` (`client/TokenProvider`). Credential changes use the operator's exchanged token with audience `identity-provider`, so the Identity Provider applies the operator's own rights (O6, m4). |

## TB3: backend to participant agents over mTLS (I10)

| | Threat | Control in code |
|---|---|---|
| S | A rogue host answers as the agent | `client/AgentChecker`: server certificate must chain to `OFFBOARDING_TLS_CA` and be bound to a credential of the participant (`domain/CredentialIdFunction`, D119, D135). The test stack has `agent-untrusted` to prove refusal. |
| T | Answer altered | TLS; the body must match the contract, else NOT_POSSIBLE. |
| I | GA token leaks to a participant | No `Authorization` header is sent to agents (m4); the GA proves itself by its client certificate. |
| D | Slow or dead agent blocks the attempt | `client/HttpCaller` time limits and retries within the deadline; `service/CheckRunner` checks deadline; `client/CircuitBreakers` per agent; at most `OFFBOARDING_MAX_AGENTS` in parallel. |
| E | SSRF: the Identity Provider record points an agent at an internal host | `client/AddressGuard`: host name under an allowed suffix, every resolved address checked against blocked and own ranges (AD-25, OWASP-11). The test stack has `agent-private` to prove refusal. |

## TB4: backend to Identity Provider, Catalogue, Onboarding, Users and Roles (I3 to I8, I13, I14)

| | Threat | Control in code |
|---|---|---|
| S | Fake neighbour | Base URLs are configuration; HTTPS in deployment (the test stack uses plain HTTP stubs). |
| T | Wrong or partial answers | `client/Neighbours` checks each answer against the contract (`BadAnswer`), reads status back after a failed change (M5), reads a credential just before revoking it (A25), pages credential lists to the end (M3). |
| R | Neighbour cannot tell who acted | Exchanged operator token for credential changes; `X-Simpl-Operator-Id` on Users and Roles calls (A27); revocation reason names the attempt id. |
| I | Data over-collection | Only the fields needed are read; nothing of the participant is stored but its id. |
| D | Neighbour slow or down | Time limits, retries on 502, 503, 504 and connection errors only, attempt deadline; 503 before the mark with nothing changed. |
| E | Users and Roles misuse of `user:disable` | The service writes back the user as read with only `enabled` false (M1); Users and Roles refuses anything else (its side). |

## TB5: backend to PostgreSQL

| | Threat | Control in code |
|---|---|---|
| T | Audit rows altered or deleted | Application role has SELECT, INSERT only on `attempt_start` and `attempt_end`; schema owner is a separate role used only by Liquibase; deletion only through `purge_attempts` (SECURITY DEFINER, fixed `search_path`) by role `offboarding_retention` (E104, D123). |
| I | SQL injection | `store/Store` uses `JdbcClient` with bound parameters only. |
| D | Store down | Pool of 10 with 3 s timeout; readiness goes down; 503 answers; recovery job closes cut-off attempts (AD-24). |

## TB6: backend to Kafka (I12)

| | Threat | Control in code |
|---|---|---|
| T | Notice lost or duplicated | Transactional outbox (`outbox` table) written with the end entry; relay marks SENT only after `acks=all`; header `eventId` lets the consumer drop duplicates. |
| I | E-mail content exposed | The message holds only the address, subject and text for the participant. Kafka TLS and ACLs are a deployment duty (not in this stack). |
| D | Kafka down | Relay keeps rows QUEUED and retries on its next run; the attempt itself does not wait for Kafka. |

## TB7: management port 8081

| | Threat | Control |
|---|---|---|
| I | Metrics or health reveal internals | Only `health` and `prometheus` are exposed (`application.yaml`); the port is separate from the API and must stay inside the cluster. |

## Residual risks

- No Tier 1 gateway in this stack-only build (D124); the backend checks tokens itself. With a gateway in front, both check.
- Plain HTTP to the neighbour stubs and to Kafka in the test stack; production must use TLS.
- Secrets have defaults in `application.yaml` for the test stack; production must set every password and the client secret from a secret store (OpenBao).
- The UI stores tokens in the browser through keycloak-js; XSS in the shell would expose them.
