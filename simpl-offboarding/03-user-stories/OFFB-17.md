# OFFB-17: [API] Identity Provider fills in the agents of participants that already hold credentials
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

have a one-time migration in the Identity Provider record the agents, with their Tier 2 FQDN, of every participant whose credentials were issued before agents were recorded, taken from the issued certificates

**So that**

participants onboarded before this change can be off-boarded too, instead of stopping on a contract check that has no agent to ask.

Note (step 4, C17): the migration reads VALID and SUSPENDED credentials only; a certificate without a dNSName gives no agent and is listed in a migration report, so the participant can be asked to install a new credential before it is off-boarded.

Note (validation round 2, M16, m15): the migration applies the host name rules of AD-25: a dNSName outside the allowed suffixes, or one already recorded for another participant, gives no agent and goes into the migration report. Each recorded agent carries the status of its latest credential.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-19, I3, getParticipant

Acceptance criteria: to be written in step 4.
