# OFFB-6: [API] Offboarding service checks a provider for active resource descriptions
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

for a participant that is a provider, or whose role is unclear, ask the Catalogue for the number of its active resource descriptions; the check is PASSED for 0 and FAILED with the count otherwise; for a participant that is only a consumer the check is NOT_APPLICABLE and the Catalogue is not called

**So that**

no offer of the participant is left in the catalogue that nobody can deliver, while a consumer gets only the contract check.

Note: The roles come from participantRoles on the participant read (getParticipant, I3), added to step 2 after S2.

Traces to: OB-R03, OB-R09, OB-R14, BP-OB.03, AD-08, I3, I8, offboardParticipant, getActiveResourceDescriptionSummary

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R03, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary
# GIVEN participant P is ACTIVE with participantRoles PROVIDER\
**And** the Catalogue reports active 0 for P\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service calls GET /v1/participants/{participantId}/activeResourceDescriptionSummary for P\
**And** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome PASSED and no activeCount

**AC2** (main)
Traces to: OB-R03, OB-R09, AD-08, getActiveResourceDescriptionSummary
# GIVEN participant P is ACTIVE with participantRoles PROVIDER\
**And** the Catalogue reports active 3 for P\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome FAILED and activeCount 3\
**And** result is STOPPED

**AC3** (main)
Traces to: OB-R14, Q9, AD-08
# GIVEN participant P is ACTIVE with participantRoles CONSUMER only\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Catalogue is not called\
**And** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_APPLICABLE

**AC4** (main)
Traces to: OB-R14, Q9, AD-07, AD-08
# GIVEN participant P is ACTIVE with participantRoles PROVIDER and CONSUMER\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** both the contract check and the resource description check run\
**And** checks holds one entry for ACTIVE_CONTRACTS and one for ACTIVE_RESOURCE_DESCRIPTIONS

**AC5** (corner)
Traces to: A4, S2, I3
# GIVEN participant P is ACTIVE and the participant read of the Identity Provider carries no participantRoles\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service treats P as provider and consumer\
**And** the Catalogue is called

**AC6** (corner)
Traces to: AD-08, A3, I8
# GIVEN participant P is a provider\
**When** the Offboarding service calls the Catalogue\
**Then** the path carries the Identity Provider id of P, not a catalogue issuer id\
**And** the call carries a service token with scope resourceDescription:read
