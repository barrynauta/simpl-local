# Threat model

A STRIDE pass over the interfaces of ARCHITECTURE.md section 5, restricted to what the Offboarding
service implements and calls. The service reuses the Tier 1 gateway, Keycloak and the neighbours,
so this file covers the risks the service itself must counter. Mitigations marked with a decision or
answer id are checked by the service's own tests or the build gate.

## I1, I2, I15: the Tier 1 API (operator calls)

| Threat | Countered by |
|---|---|
| Spoofing / tampering: a forged or altered operator token | Keycloak JWT validation with zero clock skew on `exp` and `nbf` (D122); signature, issuer and audience checked (`SecurityConfig`) |
| Elevation: a caller without IATTR_M off-boards | Role check on `realm_access.roles` and `resource_access.offboarding-be.roles` (D154); refused calls are logged and recorded in the refused-request counter, no attempt created (A19) |
| Repudiation: who did the off-boarding | Operator user id (token subject) stored with the attempt, the reason kept, the full record in the structured log (m27) |
| DoS: oversized or malformed requests | Check order of D153 (401, 403, 404, 405, 415, 413, 400); 16 KiB body limit; time limits and the per-participant lock bound concurrent work |
| Tampering with the attempt record after the fact | The application role may insert but not update or delete attempt entries (m27) |

## I3, I4, I5, I6: Identity Provider

| Threat | Countered by |
|---|---|
| Tampering / spoofing: the operator's token forwarded to another component | Token exchange (RFC 8693) so the operator's own token never reaches the Identity Provider (A12, m22) |
| Information disclosure: reading another participant | Service tokens with the narrow scopes `participant:read`, `participant:offboard`; only the participant id the attempt names is read |
| Repudiation / audit: the status change | The `X-Simpl-Operator-Id` header carries the operator's id for the audit trail on Users and Roles, granting nothing (A27) |

## I8: Catalogue

| Threat | Countered by |
|---|---|
| Spoofing: a participant id that cannot be translated to an issuer id | The Catalogue answers `409 invalidState`, never 0 (AD-08, decision 9); the service treats that as a NOT_POSSIBLE check |
| Information disclosure: reading a provider that is not being off-boarded | Service token with scope `resourceDescription:read`; the check only reads the named participant |

## I10: Contract Manager on participant agents (mTLS)

| Threat | Countered by |
|---|---|
| Spoofing: a host that is not the participant's agent | The `tier2Fqdn` is checked against the allowed suffixes and must not be an IP literal or localhost; the server certificate's public key hash must equal one of the participant's credential ids (AD-25, D119) |
| SSRF: calling a private or the GA's own address | `AddressChecker` refuses loopback, link-local, private and site-local ranges, resolves once and connects to the address it checked, so DNS rebinding cannot redirect the call (M16, OWASP-11) |
| DoS: an agent that never answers | 10 second per-call limit, two bounded retries, a per-agent circuit breaker, and the 30 second checks deadline (C6, D126, D147) |
| Information disclosure: a participant reading another's contracts | No participant id and no correlation header is sent (AD-18); the built-in `GOVERNANCE_AUTHORITY` attribute authorises the call (O2) |

## I12: Notification Service (Kafka)

| Threat | Countered by |
|---|---|
| Header or body injection through participant data | Every placeholder is cleaned before rendering: control characters removed and values cut to 255 characters (m25, OWASP-04, D138, D151) |
| Information disclosure after delivery | The outbox recipient and body are deleted once the e-mail is SENT, keeping the attempt id and state (m24) |
| Repudiation of a duplicate e-mail | The attempt id is in the message body so a duplicate can be traced (C13) |

## I13, I14: Users and Roles, Onboarding

| Threat | Countered by |
|---|---|
| Elevation: disabling accounts beyond the recorded ids | The scope `user:disable` accepts only the reads and a PUT whose body equals the user as stored except `enabled: false` (AD-21, decisions 1 and 2) |
| Tampering: dropping roles or changing a user | The user is read back and written whole, roles sent as read, only `enabled` changed (M1) |

## Cross-cutting

| Threat | Countered by |
|---|---|
| Repudiation of a refused call | Written to the log only with a correlation id (A19, C25); refused-call counter incremented (D144) |
| Tampering after a crash | The recovery job reads the participant status back and closes the attempt; the lock owner token stops an outlived attempt from releasing another's lock |
| Information disclosure in errors | Problem details carry a fixed title and a bounded detail; no stack trace leaks (D4) |
| Log injection | Structured JSON logs with the attempt record as a nested object, never a serialised string (A26); the `offboarding` object is a dedicated nested member |
