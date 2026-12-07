# OFFB-24: [API] Only the governance authority may ask a Contract Manager for its active contracts
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** participant of the data space,  
**I want** only the governance authority of my data space to see how many active contracts I have,  
**so that** other participants cannot learn it.

Traces to: OB-R02, BP-OB.02, AD-07, AD-18, I10, getActiveContractSummary

### How

Have my Contract Manager answer the active contract check only to the governance authority of my data space, identified over Tier 2 mTLS with the ephemeral proof (ABAC on the participant side), and refuse every other caller.

### Notes

- *Step 4, C23:* the governance authority is recognised by the participant type GOVERNANCE_AUTHORITY that its own Tier 2 credential carries (step 2 AD-07).
- *Validation, decision 11, refines C23:* the governance authority is recognised by GOVERNANCE_AUTHORITY, a built-in identity attribute of the Security Attributes Provider that only the governance authority holds and that cannot be assigned to anyone else. That the ephemeral proof carries it is assumed (O2, 5 Dec 2026); it is to be checked with the IAA owners before go-live.
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
