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

Traces to: OB-R08, BP-OB.02, BP-OB.03, BP-OB.04, AD-09, I8, I10, offboardParticipant

Acceptance criteria: to be written in step 4.
