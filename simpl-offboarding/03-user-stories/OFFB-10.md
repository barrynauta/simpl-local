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

Acceptance criteria: to be written in step 4.
