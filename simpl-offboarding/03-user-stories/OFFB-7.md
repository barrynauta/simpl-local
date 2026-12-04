# OFFB-7: [API] A check that cannot be performed stops the off-boarding
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

treat a check as NOT_POSSIBLE when its call times out, answers 5xx, fails the TLS handshake, hits an open circuit breaker, or when an agent of the participant cannot be reached, after a bounded retry for transient errors within the time limits (proposed in A22: 10 seconds per agent call, two retries, a circuit breaker per agent, at most 60 seconds for the whole off-boarding)

**So that**

the off-boarding fails closed and never revokes a participant whose contracts or publications could not be verified.

Note (step 4, C5, C6, C7): any answer other than 200 with a valid body makes the check NOT_POSSIBLE, a 4xx answer and a malformed body included. Only a timeout, a connection failure and the answers 502, 503 and 504 are retried. All agents and the Catalogue are called in parallel; a check still without an answer when the 60 seconds are reached is NOT_POSSIBLE and the attempt ends STOPPED.

Note (validation, decision 9): the Catalogue's 409 for a participant id it cannot translate to an issuer id is one more answer that makes the resource description check NOT_POSSIBLE.

Traces to: OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, I8, I10, offboardParticipant

Acceptance criteria: to be written in step 4.
