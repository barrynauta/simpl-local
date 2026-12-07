# OFFB-6: [API] Offboarding service checks a provider for active resource descriptions
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to ask the Catalogue whether a provider still has active resource descriptions,  
**so that** no offer is left in the catalogue that nobody can deliver.

Traces to: OB-R03, OB-R09, OB-R14, BP-OB.03, AD-08, AD-22, I3, I8, offboardParticipant, getParticipant, getActiveResourceDescriptionSummary

### How

For a participant that is a provider, or whose role is unclear, ask the Catalogue for the number of its active resource descriptions; the check is PASSED for 0 and FAILED with the count otherwise; for a participant that is only a consumer the check is NOT_APPLICABLE and the Catalogue is not called.

### Notes

- The roles come from participantRoles on the participant read (getParticipant, I3), added to step 2 after S2.
- *Validation, decisions 9 and 10:* participantRoles comes from the participant's identity attributes through the mapping table of step 2 (AD-22): DATA_PROVIDER, SERVICE_PROVIDER, APPLICATION_PROVIDER and INFRASTRUCTURE_PROVIDER give PROVIDER, DATA_CONSUMER gives CONSUMER, any other attribute or none gives both. A Catalogue answer 409 (no issuer id) makes the check NOT_POSSIBLE; for a participant that never held a credential (A18) the check is NOT_APPLICABLE and the Catalogue is not called (F6).

Acceptance criteria: to be written in step 4.
