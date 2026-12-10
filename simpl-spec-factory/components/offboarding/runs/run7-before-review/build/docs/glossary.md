# Glossary

| Term | Meaning |
|---|---|
| GA, Governance Authority | The authority that runs the data space; its operators off-board participants. |
| IATTR_M | The GA role that may revoke credentials; the only role that may off-board (OB-R11, D154). |
| Participant | A member of the data space, owned by the Identity Provider; type CONSUMER, PROVIDER or both. |
| Participant status | ACTIVE, OFFBOARDING (flow running, no new credentials) or OFFBOARDED (final). |
| Agent | A participant's connector host; each runs a Contract Manager that answers the active contract check over mTLS. |
| Credential | A participant agent certificate in the Identity Provider; VALID, SUSPENDED or REVOKED. |
| credentialId | The binding of an agent's TLS certificate to its credential: base58 of a SHA-256 multihash of the SPKI, prefixed with z (D119). |
| Check | ACTIVE_CONTRACTS (every agent) and ACTIVE_RESOURCE_DESCRIPTIONS (providers); outcome PASSED, FAILED, NOT_PERFORMED or NOT_APPLICABLE. |
| Attempt | One off-boarding call and its record; result COMPLETED, STOPPED, INTERRUPTED or FORCED. |
| Forced off-boarding request | A request to off-board although a check could not be performed; a second operator must confirm it within 3 working days. |
| Lock | The per-participant row that keeps one attempt at a time (409 resourceInUse). |
| Outbox | The e-mail held with the attempt and relayed to Kafka after the participant is OFFBOARDED. |
| Recovery | The job that closes open attempts left by a crash or a 503. |
| Tier 1 | User-facing access through the Tier 1 gateway and Keycloak realm simpl. |
| Problem | The error body of RFC 9457 with exactly type, title, status, detail and instance. |
