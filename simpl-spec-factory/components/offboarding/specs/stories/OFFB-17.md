# OFFB-17: [API] Identity Provider fills in the agents of participants that already hold credentials
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-17.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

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

Acceptance Criteria:

**AC1 (main)**
Traces to: OB-R02, OB-R08, AD-19, getParticipant
**Given** participant P holds a VALID credential C issued before agents were recorded, whose certificate has subjectAltName dNSName agent-a.example
**When** the one-time migration has run
**Then** GET /tier1/v2/participants/{participantId} for P lists in agents an entry with credentialId C and tier2Fqdn agent-a.example

**AC2 (main)**
Traces to: AD-19
**Given** participant P holds two credentials issued before agents were recorded, for agent-a.example and agent-b.example
**When** the one-time migration has run
**Then** agents of P lists both

**AC3 (main)**
Traces to: OB-R02, AD-19, I10
**Given** participant P got its agent from the migration
**When** P is off-boarded
**Then** the contract check calls the Contract Manager at the migrated tier2Fqdn

**AC4 (corner)**
Traces to: AD-19
**Given** the migration has run once
**When** it runs a second time
**Then** no agent entry is added twice and existing entries do not change

**AC5 (corner)**
Traces to: AD-19
**Given** participant P already had agents recorded at issuance before the migration
**When** the migration runs
**Then** the agents of P do not change

**AC6 (corner)**
Traces to: A18, AD-19, C17
**Given** participant P has never been issued a credential
**And** participant Q holds a REVOKED credential for agent-r.example and a VALID credential whose certificate has no dNSName
**When** the migration has run
**Then** agents of P and agents of Q list no entry
**And** the migration report lists Q with its VALID credential without dNSName, and does not list P

**AC7 (corner)**
Traces to: AD-19, AD-25, C17, M16, V4
**Given** participant Q holds a VALID credential whose certificate has dNSName agent-q.other.test, outside the allowed suffixes of the data space
**When** the migration has run
**Then** agents of Q lists no entry for agent-q.other.test
**And** the migration report lists Q with that credential and the reason (host name outside the allowed suffixes)
