# Threat model (STRIDE per interface)

Interfaces as in ARCHITECTURE section 7. S spoofing, T tampering, R repudiation, I information disclosure, D denial of service, E elevation of privilege. "Built" names the control in this build.

| Id | Interface | Main threats | Controls built |
|---|---|---|---|
| I1 | UI to Offboarding, POST offboardings and forced requests | S: stolen or forged token. E: caller without IATTR_M. T: oversized or malformed body. R: operator denies the action. D: flood. | JWT signature, issuer, audience offboarding-be, expiry with zero skew (D122), `sub` required; IATTR_M only as realm role or offboarding-be client role (D154); request order 401, 403, 404, 405, 415, 413, 406, 400 (D153); body at most 16 KiB; reason 20 to 2000 characters; attempt record with operator subject, reason, correlation id (m27); per-participant lock; second operator for forced requests (sameOperator 409). |
| I2 | UI to Offboarding, GET attempt and forced request list | I: attempts of other participants. E: no role. | Same token rules; attempt read only under its participant id (404 otherwise); problem bodies carry no internal detail. |
| I3 | Offboarding to Identity Provider, read participant | S: fake IdP. I: participant data in logs. D: IdP slow. | Service token by client credentials with scope `participant:read`; call timeout 10 s, retries 1 s and 2 s, deadline; failure gives 503, never a guess. |
| I4 | Offboarding to IdP, set status | T: status not applied. R: who changed it. | Read back after each write (STILL_ACTIVE gives 503 and a void attempt); attempt record. |
| I5 | Offboarding to IdP, list credentials | D: unbounded lists. | Pages of 100, response size limit, max items. |
| I6 | Offboarding to IdP, suspend and revoke | T: partial revocation. | Status read before each revoke (REVOKED is skipped); every failure logged with credential id and reason (CODE-20); counts in the record; repeat of the attempt finishes the work. |
| I7 | Participant and operator to IdP (renew, issue) | E: offboarding participant gets new credentials. | IdP refuses while OFFBOARDING or OFFBOARDED (OFFB-15, neighbour, stubbed here). |
| I8 | Offboarding to Catalogue, active resource descriptions | S, D as I3. | Service token, timeout, retries; only for providers. |
| I9 | Catalogue and connectors read participant status | E: offboarded participant still trades. | Neighbour change (OFFB-22, OFFB-31), not part of this build. |
| I10 | Offboarding to Contract Manager on each agent | S: participant runs a fake agent that reports 0 contracts. I: SSRF to internal hosts. D: slow or many agents. | mTLS with the GA client certificate and the test CA; server certificate bound to the agent's credentialId (D119); host suffix allow list; DNS answers checked against blocked and own address ranges before connecting (fail closed); at most 20 agents; per-agent circuit breaker (5 failures, 60 s); response size limit; no redirects; no Tier 1 token sent. |
| I11 | Contract Manager to EDC adapter | Inside the agent. | Not part of this build (OFFB-23, stubbed). |
| I12 | Offboarding to Notification Service over Kafka | I: personal data kept after sending. T: duplicate e-mails. | Outbox with one e-mail per participant (unique index); event id header for idempotence; recipient and body erased after SENT; control characters stripped from names. |
| I13 | Offboarding to Users and Roles, disable Tier 1 accounts | E: wide token scope. T: wrong users. | Narrow scope `user:disable`; ids only from Onboarding's record (I14); `X-Simpl-Operator-Id` header; at most 100 ids, the rest counted as failed. |

Cross-cutting: the management port 8081 serves only health, metrics and (test stack only) the test clock; it is not published outside the cluster. Secrets come only from the environment (MACH-07). The database application role cannot update or delete audit rows; retention runs through a SECURITY DEFINER function (D123). Logs carry ids, never tokens or e-mail bodies.
