# OFFB-7: [API] A check that cannot be performed stops the off-boarding
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to count a check that cannot be done as NOT_POSSIBLE, after a few short retries,  
**so that** the off-boarding fails closed: a participant whose contracts or publications could not be verified is never revoked.

Traces to: OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, AD-25, I8, I10, offboardParticipant

### How

Treat a check as NOT_POSSIBLE when its call gets any answer other than 200 with a body that matches the schema (a timeout, a 4xx or 5xx answer, a malformed body, a TLS failure, an open circuit breaker), when an agent of the participant cannot be reached, or when an agent's host name, address or server certificate fails the checks of AD-25, after a bounded retry for transient errors within the time limits (A22, refined by M6: 10 seconds per call, two retries after waits of 1 and 2 seconds, a circuit breaker per agent, checks ended after 30 seconds, at most 60 seconds for the whole off-boarding)

### Notes

- *Step 4, C5, C6, C7:* any answer other than 200 with a valid body makes the check NOT_POSSIBLE, a 4xx answer and a malformed body included. Only a timeout, a connection failure and the answers 502, 503 and 504 are retried. All agents and the Catalogue are called in parallel; a check still without an answer when the 60 seconds are reached is NOT_POSSIBLE and the attempt ends STOPPED.
- *Validation, decision 9:* the Catalogue's 409 for a participant id it cannot translate to an issuer id is one more answer that makes the resource description check NOT_POSSIBLE.
- *Validation round 2, M6, M16, m12:* the story text above was reworded to say what C5, C6, C7 and M6 decided (V3 proposed). The tier2Fqdn values come from participants' CSRs, so the host name is checked against the allowed suffixes, the resolved address must not be loopback, link-local, private or the governance authority's own, and the answering agent's server certificate must be one of the participant's own credentials; a failure is NOT_POSSIBLE and is not retried (AD-25, V4 proposed, OWASP-11). The Catalogue gets the same time limit and retries as an agent call (A22, M6).
- *Factory run 1, A34, O8, 5 Dec 2026:* each agent host has its own certificate and credentialId; agents and the circuit breaker are keyed by tier2Fqdn, and the credentialId is only the binding check of AD-25. AC4, AC12 and AC14 are not verifiable black box (a test stack offers no host outside .example and no endpoint behind a private address); the service's own tests cover them. The credentialId function is assumed until the Identity Provider owners answer (O8): the published limit of 64 characters stays.

Acceptance criteria: to be written in step 4.
