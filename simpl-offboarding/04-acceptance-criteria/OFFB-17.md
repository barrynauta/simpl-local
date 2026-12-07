# OFFB-17: [API] Identity Provider fills in the agents of participants that already hold credentials
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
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

Note (ADR-002, proposed 7 Dec 2026): deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

Acceptance Criteria:

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1** (main)
Traces to: OB-R02, OB-R08, AD-19, getParticipant
# GIVEN participant P holds a VALID credential C issued before agents were recorded, whose certificate has subjectAltName dNSName agent-a.example\
**When** the one-time migration has run\
**Then** GET /tier1/v2/participants/{participantId} for P lists in agents an entry with credentialId C and tier2Fqdn agent-a.example

**AC2** (main)
Traces to: AD-19
# GIVEN participant P holds two credentials issued before agents were recorded, for agent-a.example and agent-b.example\
**When** the one-time migration has run\
**Then** agents of P lists both

**AC3** (main)
Traces to: OB-R02, AD-19, I10
# GIVEN participant P got its agent from the migration\
**When** P is off-boarded\
**Then** the contract check calls the Contract Manager at the migrated tier2Fqdn

**AC4** (corner)
Traces to: AD-19
# GIVEN the migration has run once\
**When** it runs a second time\
**Then** no agent entry is added twice and existing entries do not change

**AC5** (corner)
Traces to: AD-19
# GIVEN participant P already had agents recorded at issuance before the migration\
**When** the migration runs\
**Then** the agents of P do not change

**AC6** (corner)
Traces to: A18, AD-19, C17
# GIVEN participant P has never been issued a credential\
**And** participant Q holds a REVOKED credential for agent-r.example and a VALID credential whose certificate has no dNSName\
**When** the migration has run\
**Then** agents of P and agents of Q list no entry\
**And** the migration report lists Q with its VALID credential without dNSName, and does not list P

**AC7** (corner)
Traces to: AD-19, AD-25, C17, M16, V4
# GIVEN participant Q holds a VALID credential whose certificate has dNSName agent-q.other.test, outside the allowed suffixes of the data space\
**When** the migration has run\
**Then** agents of Q lists no entry for agent-q.other.test\
**And** the migration report lists Q with that credential and the reason (host name outside the allowed suffixes)
