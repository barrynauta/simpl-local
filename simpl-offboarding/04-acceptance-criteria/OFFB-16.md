# OFFB-16: [API] Identity Provider records each agent of a participant with its Tier 2 FQDN
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

have the Identity Provider record, when it issues a credential, the agent it is for with the Tier 2 FQDN taken from the subjectAltName (dNSName) of the CSR, refuse a CSR without one with 400, and return the agents with the participant (property agents)

**So that**

I know every agent of the participant and can ask each one for its active contracts.

Note: The CSR operation updateParticipantCSR is now in the step 2 changes file with its 400 for a CSR without a dNSName (added after S6).

Note (step 4, C4, C16): the CSR must carry exactly one dNSName that is a valid host name, else 400. There is one agent entry per Tier 2 FQDN, pointing to the latest credential; a renewal or a new credential for the same FQDN updates the entry instead of adding one.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-19, I3, I7, getParticipant, updateParticipantCSR

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R02, AD-19, updateParticipantCSR, getParticipant
# GIVEN participant P is ACTIVE and uploads a CSR with subjectAltName dNSName agent-a.example\
**When** the Identity Provider issues credential C for that CSR\
**Then** GET /tier1/v2/participants/{participantId} for P lists in agents an entry with credentialId C, tier2Fqdn agent-a.example and a registrationTimestamp

**AC2** (main)
Traces to: AD-19, updateParticipantCSR, C16
# GIVEN participant P is ACTIVE\
**When** a CSR without a subjectAltName of type dNSName (for example only an IP address or URI entry, or no subjectAltName at all), with more than one dNSName, or with a dNSName that is not a valid host name is uploaded through PUT /tier1/v2/participants/{participantId}/csr\
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput\
**And** no credential is issued and no agent is recorded

**AC3** (main)
Traces to: OB-R14, AD-19, getParticipant
# GIVEN participant P runs two agents and holds one credential issued for agent-a.example and one for agent-b.example\
**When** I read P through GET /tier1/v2/participants/{participantId}\
**Then** agents lists two entries, one per tier2Fqdn, each with the credentialId issued for it

**AC4** (main)
Traces to: A18, AD-19, getParticipant
# GIVEN participant P has never been issued a credential\
**When** I read P through GET /tier1/v2/participants/{participantId}\
**Then** agents lists no entry

**AC5** (corner)
Traces to: AD-19, C4
# GIVEN participant P has an agent entry for agent-a.example with credential C1\
**When** a new credential C2 is issued for a CSR with subjectAltName dNSName agent-a.example (a renewal or a replacement)\
**Then** agents of P still lists one entry for agent-a.example, now with credentialId C2\
**And** tier2Fqdn is exactly agent-a.example, unchanged from the CSR
