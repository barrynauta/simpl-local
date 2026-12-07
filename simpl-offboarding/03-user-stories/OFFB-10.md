# OFFB-10: [API] Offboarding service disables the participant's Tier 1 accounts on the governance authority agent
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** to disable the participant's accounts on the governance authority's screens before it is set to Offboarded,  
**so that** an offboarded participant can no longer log in or act in the data space.

Traces to: OB-R05, OB-R06, OB-R07, BP-OB.05, AD-05, AD-21, I13, I14, getParticipantTier1Users, getUserById, updateUserById

### How

As part of the revocation, disable exactly the Tier 1 accounts that Onboarding recorded for the participant (for example the onboarding applicant account) through Users and Roles, with my own token and the narrow scope user:disable, record their user ids in the attempt, and do so before the participant is set to Offboarded.

### Notes

- Interface I13 of step 2 (added after S1): the accounts are found with searchUsers by the participant's organisation and disabled with updateUserById (enabled false). A failure makes the attempt Interrupted, and the off-boarding is repeated.
- *Step 4, C10, C11:* searchUsers and updateUserById carry the operator's token, as the revocation does, and the organisation match is exact and case-sensitive. The attempt records how many accounts were disabled (disabledAccounts).
- *Validation, decisions 1, 2 and 8:* replaces the search by organisation of S1 and C11. The Offboarding service reads the recorded Tier 1 user ids from Onboarding (I14, OFFB-28) and disables each one with updateUserById (enabled false) using its own token with scope user:disable and passing the operator's user id for the record (I13, OFFB-29). Each recorded id is tried; if any failed, the participant is not set to Offboarded and the attempt is INTERRUPTED with disabledAccounts, disabledUserIds and failedAccounts exact. The account step runs only when every revocation succeeded. Never match by organisation name (AD-21).
- *Validation round 2, M1, m26:* updateUserById replaces the whole user, so for each recorded id the Offboarding service reads the user (getUserById) and writes it back with every member as read, roles included, and enabled false. A user that is already disabled counts as done and gets no PUT. With scope user:disable, Users and Roles refuses a PUT that changes anything else (OFFB-29). Disabling an account does not end its sessions: access tokens already issued stay valid until they expire (known limit, step 2 §9).
- *Factory run 1, A27, 5 Dec 2026:* the operator's user id travels in the request header X-Simpl-Operator-Id on getUserById and updateUserById, for the audit trail only; it grants nothing.

Acceptance criteria: to be written in step 4.
