# OFFB-17: [API] Identity Provider fills in the agents of participants that already hold credentials
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** the agents of participants onboarded before this change to be filled in once,  
**so that** those participants can be off-boarded too.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-19, I3, getParticipant

### How

Have a one-time migration in the Identity Provider record the agents, with their Tier 2 FQDN, of every participant whose credentials were issued before agents were recorded, taken from the issued certificates.

### Notes

- *Step 4, C17:* the migration reads VALID and SUSPENDED credentials only; a certificate without a dNSName gives no agent and is listed in a migration report, so the participant can be asked to install a new credential before it is off-boarded.
- *Validation round 2, M16, m15:* the migration applies the host name rules of AD-25: a dNSName outside the allowed suffixes, or one already recorded for another participant, gives no agent and goes into the migration report. Each recorded agent carries the status of its latest credential.
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance criteria: to be written in step 4.
