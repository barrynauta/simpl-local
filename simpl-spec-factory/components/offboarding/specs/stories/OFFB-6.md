# OFFB-6: [API] Offboarding service checks a provider for active resource descriptions
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-6.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

for a participant that is a provider, or whose role is unclear, ask the Catalogue for the number of its active resource descriptions; the check is PASSED for 0 and FAILED with the count otherwise; for a participant that is only a consumer the check is NOT_APPLICABLE and the Catalogue is not called

**So that**

no offer of the participant is left in the catalogue that nobody can deliver, while a consumer gets only the contract check.

Note: The roles come from participantRoles on the participant read (getParticipant, I3), added to step 2 after S2.

Note (validation, decisions 9 and 10): participantRoles comes from the participant's identity attributes through the mapping table of step 2 (AD-22): DATA_PROVIDER, SERVICE_PROVIDER, APPLICATION_PROVIDER and INFRASTRUCTURE_PROVIDER give PROVIDER, DATA_CONSUMER gives CONSUMER, any other attribute or none gives both. A Catalogue answer 409 (no issuer id) makes the check NOT_POSSIBLE; for a participant that never held a credential (A18) the check is NOT_APPLICABLE and the Catalogue is not called (F6).

Traces to: OB-R03, OB-R09, OB-R14, BP-OB.03, AD-08, AD-22, I3, I8, offboardParticipant, getParticipant, getActiveResourceDescriptionSummary

Acceptance Criteria:

**AC1 (main)**
Traces to: OB-R03, BP-OB.03, AD-08, I8, getActiveResourceDescriptionSummary
**Given** participant P is ACTIVE with participantRoles PROVIDER
**And** the Catalogue reports active 0 for P
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** the Offboarding service calls GET /v1/participants/{participantId}/activeResourceDescriptionSummary for P
**And** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome PASSED and no activeCount

**AC2 (main)**
Traces to: OB-R03, OB-R09, AD-08, getActiveResourceDescriptionSummary
**Given** participant P is ACTIVE with participantRoles PROVIDER
**And** the Catalogue reports active 3 for P
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome FAILED and activeCount 3
**And** result is STOPPED

**AC3 (main)**
Traces to: OB-R14, Q9, AD-08
**Given** participant P is ACTIVE with participantRoles CONSUMER only
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** the Catalogue is not called
**And** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_APPLICABLE

**AC4 (main)**
Traces to: OB-R14, Q9, AD-07, AD-08
**Given** participant P is ACTIVE with participantRoles PROVIDER and CONSUMER
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** both the contract check and the resource description check run
**And** checks holds one entry for ACTIVE_CONTRACTS and one for ACTIVE_RESOURCE_DESCRIPTIONS

**AC5 (corner)**
Traces to: A4, S2, I3, AD-22, decision 10
**Given** participant P is ACTIVE and holds the identity attributes DATA_CONSUMER and DATA_ACCESS_LEVL1 (an attribute not in the mapping table), or holds no identity attribute
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** the participant read gives participantRoles PROVIDER and CONSUMER
**And** both the contract check and the resource description check run, so the Catalogue is called
**And** for a participant that holds DATA_CONSUMER only, the Catalogue is not called and ACTIVE_RESOURCE_DESCRIPTIONS is NOT_APPLICABLE

**AC6 (corner)**
Traces to: AD-08, A3, I8
**Given** participant P is a provider
**When** the Offboarding service calls the Catalogue
**Then** the path carries the Identity Provider id of P, not a catalogue issuer id
**And** the call carries a service token with scope resourceDescription:read

**AC7 (corner)**
Traces to: A18, AD-08, AD-09, F6, decision 9
**Given** participant P is ACTIVE with participantRoles PROVIDER, the Identity Provider lists no agent of P and no credential of P in any status
**When** I invoke POST /v1/participants/{participantId}/offboardings for P
**Then** the Catalogue is not called
**And** the attempt shows ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_APPLICABLE, as ACTIVE_CONTRACTS
