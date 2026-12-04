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

Acceptance criteria: to be written in step 4.
