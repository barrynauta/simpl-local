# OFFB-10: [API] Offboarding service disables the participant's Tier 1 accounts on the governance authority agent
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

as part of the revocation, disable the participant's Tier 1 accounts on the governance authority agent (for example the onboarding applicant account) through Users and Roles, before the participant is set to Offboarded

**So that**

an offboarded participant can no longer log in to the governance authority's screens and cannot act in the data space.

Note: Interface I13 of step 2 (added after S1): the accounts are found with searchUsers by the participant's organisation and disabled with updateUserById (enabled false). A failure makes the attempt Interrupted, and the off-boarding is repeated.

Note (step 4, C10, C11): searchUsers and updateUserById carry the operator's token, as the revocation does, and the organisation match is exact and case-sensitive. The attempt records how many accounts were disabled (disabledAccounts).

Traces to: OB-R05, OB-R06, OB-R07, BP-OB.05, AD-05, I13, searchUsers, updateUserById

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R05, OB-R06, AD-05, I13, searchUsers, updateUserById, C10, C11
# GIVEN participant P is ACTIVE with organization "ACME Corp", every applicable check passes\
**And** Users and Roles holds two enabled accounts U1 and U2 with organisation "ACME Corp"\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** the Offboarding service finds U1 and U2 through searchUsers by organisation and calls updateUserById with enabled false for each, both calls with my bearer token\
**And** after the attempt U1 and U2 are disabled, the result is COMPLETED and disabledAccounts is 2

**AC2** (main)
Traces to: OB-R05, AD-03, AD-05
# GIVEN participant P has Tier 1 accounts on the governance authority agent\
**When** the off-boarding of P runs\
**Then** every account of P is disabled before the Offboarding service sets P to OFFBOARDED

**AC3** (main)
Traces to: OB-R07, AD-05, S1
# GIVEN the checks of participant P pass and updateUserById fails for U2 (for example 503)\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING\
**And** P is not set to OFFBOARDED and no EmailNotification is written

**AC4** (main)
Traces to: OB-R07, AD-04, AD-05
# GIVEN participant P is OFFBOARDING after the attempt of AC3, with U2 still enabled\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again\
**Then** U2 is disabled\
**And** I receive result COMPLETED and P is OFFBOARDED

**AC5** (corner)
Traces to: OB-R07, AD-05, searchUsers
# GIVEN the checks of participant P pass and searchUsers fails (for example 503)\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** I receive result INTERRUPTED and participant.status OFFBOARDING

**AC6** (corner)
Traces to: AD-05, searchUsers
# GIVEN the checks of participant P pass and searchUsers finds no account with the organisation of P\
**When** I invoke POST /v1/participants/{participantId}/offboardings for P\
**Then** this does not make the attempt INTERRUPTED and the attempt can end COMPLETED

**AC7** (corner)
Traces to: AD-05, updateUserById, C11
# GIVEN participant P has organization "ACME Corp", and Users and Roles holds account U3 with another organisation and account U4 with organisation "acme corp"\
**When** the off-boarding of P completes\
**Then** U3 and U4 are still enabled, because the organisation must match exactly, case included

**AC8** (corner)
Traces to: AD-04, AD-05
# GIVEN an account of participant P is already disabled\
**When** the off-boarding of P runs\
**Then** that account stays disabled and this does not make the attempt INTERRUPTED

**AC9** (corner)
Traces to: AD-05, OB-R15
# GIVEN the off-boarding of participant P has completed\
**When** Users and Roles is searched for the accounts of P\
**Then** the accounts still exist with enabled false and are not deleted
