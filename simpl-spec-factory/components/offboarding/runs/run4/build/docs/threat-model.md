# Threat model (STRIDE, OWASP-05, SEC-01)

Assets: participant status and credentials at the Identity Provider, Tier 1 accounts, the audit trail of attempts, the e-mail notice.

| Threat | Where | Control in the build |
|---|---|---|
| Spoofing a GA operator | API | JWT validated on every call: signature (JWKS), issuer realm simpl only, audience offboarding-be, exp required, zero clock skew (D122); role IATTR_M from realm or client role (E114) |
| Spoofing an agent | contract check | mTLS with the test CA; the server certificate's public key must give the credentialId of a VALID agent of the participant (D119, D135); untrusted certificate gives NOT_POSSIBLE |
| SSRF through tier2Fqdn | agent calls | allow list of suffixes (.example), IP literals and localhost refused, resolved address checked against blocked and own ranges, the connection pinned to the checked address (AD-25, OWA-API7) |
| Tampering with the audit trail | store | application role has INSERT and SELECT only on attempt tables (E104); retention runs as a separate role through a SECURITY DEFINER function (D123) |
| Repudiation | attempts | requestedBy, confirmedBy from the token subject; structured log per attempt with correlation id |
| Information disclosure | errors, logs | problem details without stack traces or hosts; the reason text and e-mail addresses are not logged in call lines; outbox body cleared once sent |
| Denial of service | API, neighbours | body limit 16 KiB (413), bounded thread pools (AbortPolicy), call and checks deadlines, circuit breaker per agent host, one attempt per participant (lock) |
| Elevation of privilege | service tokens | one scope per service token; operator token exchanged to audience identity-provider for credential changes (AD-11) |
| Replay of e-mail notice | Kafka | eventId header, one QUEUED or SENT outbox row per participant |
| Injection | SQL, e-mail | JdbcClient with parameters only; e-mail placeholders filled in one pass with control characters removed |

Residual risks in the test stack: HTTP without TLS on the host ports (E106), test secrets in the compose file, private keys readable in the certs volume, the management port published for the tests (E117).
