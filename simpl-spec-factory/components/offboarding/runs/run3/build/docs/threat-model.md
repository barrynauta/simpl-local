# Threat model (STRIDE per interface I1 to I13)

Interfaces as in ARCHITECTURE.md section 5. I15 (forced requests) is added because it shares I1's entry point. S = spoofing, T = tampering, R = repudiation, I = information disclosure, D = denial of service, E = elevation of privilege. "Outside" means the control belongs to a neighbour or the platform, not to this build.

## I1, I2, I15: UI to Offboarding service (operator token)

| | Threat | Control in the build |
|---|---|---|
| S | Forged or replayed token | JWT signature by JWKS, issuer, audience offboarding-be, expiry with zero skew (D122). `SecurityConfig`. |
| T | Crafted body or path | Contract paths only (`Operations`), 405 for other methods, D120 body checks, 16 KiB limit, reason 20 to 2000 characters, control characters removed (`RequestGate`, `TextRules`). |
| R | Operator denies an off-boarding | Attempt record with operator, time, reason and result, insert only (D123), and logged as JSON under `offboarding` (`RecordLog`). |
| I | Problem bodies leak internals | D4 problem bodies with fixed titles; stack traces never returned (`Problems`, `ProblemErrorController`). |
| D | Floods or slow neighbours | Bounded Tomcat threads, call deadline 60 s, checks deadline 30 s, one attempt per participant (lock), container limits 1 CPU and 1 GiB. |
| E | Non-GA caller off-boards | IATTR_M required (realm or client role, E114); 403 counted in `offboarding_refused_requests` (D113). Four eyes: confirmer must differ (`sameOperator`). |

## I3, I4: Identity Provider participant read and status change

| | Threat | Control |
|---|---|---|
| S | Fake Identity Provider | Base URL from configuration; TLS in production is outside the build. |
| T | Status write not applied | Read-back after the OFFBOARDING mark; failure leads to INTERRUPTED and a safe repeat (OB-R07). |
| R | Who changed the status | Service token per scope (`participant:read`, `participant:offboard`); attempt record holds the operator. |
| I | Over-broad token | One service token per scope, cached 30 s (`Tokens`). |
| D | Identity Provider slow | Timeouts, retries 1 s and 2 s on transient answers only (`Retrying`), 503 to the caller. |
| E | Scope misuse | Scopes given to the offboarding-be client only (m22); enforcement is outside (Keycloak). |

## I5, I6: credential list, suspend and revoke

| | Threat | Control |
|---|---|---|
| S | Service acts as itself, not the operator | Token exchange (RFC 8693) keeps the operator as subject (A12); the operator token is never forwarded. |
| T | Partial revocation | Every credential tried; read before revoke, REVOKED skipped (A25); failures counted and the attempt INTERRUPTED. |
| R | Revocation without trace | Reason text with the attempt id on every PATCH (M3). |
| I | Credential data in logs | Only ids and counts are logged. |
| D | Large credential lists | Paged reads, pageSize 100 until short page. |
| E | Revoking another participant's credentials | Only ids from the participant's own lists are patched. |

## I7, I9: credential requests and status reads by others

Outside the build (Identity Provider and Catalogue). The build's part is to set OFFBOARDING before any change so new credentials are refused (OB-R07).

## I8: Catalogue active resource descriptions

| | Threat | Control |
|---|---|---|
| S, T | Wrong count | Answer parsed against the summary schema only; any other shape is NOT_POSSIBLE (fail closed). |
| D | Catalogue down | NOT_POSSIBLE, attempt STOPPED, forced path available (OB-R16). |
| E | Scope | Service token `resourceDescription:read`. |

## I10: Contract Manager on participant agents (mTLS)

| | Threat | Control |
|---|---|---|
| S | Agent impersonated | Server certificate must map to one of the participant's credentialIds (D119, AD-25); GA client certificate. |
| T | Agent lies about zero contracts | Accepted risk of the design; any unclear answer is NOT_POSSIBLE. |
| I | SSRF towards internal hosts | Host must end in an allowed suffix; resolved address checked against blocked ranges and own ranges; DNS answer pinned (`AddressPolicy`, `SimplHttpClientAdapter`). No Authorization header sent (m4). |
| D | Slow or dead agents | At most 20 agents in parallel, per-agent circuit breaker (D126), checks deadline 30 s. |
| R, E | | Not applicable to a read-only count. |

## I11: Contract Manager to EDC adapter

Outside the build (stubbed agents).

## I12: Kafka e-mail notice

| | Threat | Control |
|---|---|---|
| T | Mail to wrong address | Recipient is the `applicantEmail` read from the Identity Provider; texts rendered from fixed templates with cleaned values (`EmailRenderer`). |
| R | Mail lost | Transactional outbox; at least once; state SENT recorded. |
| D | Kafka down | Row stays QUEUED; relay retries (`Jobs`, `MailPublisher`). |
| I | Kafka without TLS | Plain listener in the test stack; TLS and ACLs are platform configuration. |

## I13 (with I14): Tier 1 accounts

| | Threat | Control |
|---|---|---|
| S | Accounts found by name | Only user ids recorded by Onboarding (I14), never a search by organisation (AD-21). |
| T | Overwriting user data | Read the user, write it back whole with only `enabled` false (M1). |
| R | Who disabled | `X-Simpl-Operator-Id` header, record of `disabledUserIds`. |
| E | Broad user admin right | Narrow scope `user:disable`; enforcement in Users and Roles is outside. |
