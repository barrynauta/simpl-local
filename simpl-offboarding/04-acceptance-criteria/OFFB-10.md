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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R05, OB-R06, AD-05, AD-21, I13, I14, getParticipantTier1Users, updateUserById, C10, decisions 1 and 2, getUserById, M1, m30  
**Given** participant P is ACTIVE with organization "ACME Corp", a consumer only, with agent agent-a.example whose Contract Manager reports 0 agreements and 0 negotiations, and P holds one VALID credential  
**And** Onboarding has recorded the Tier 1 user ids U1 and U2 for P, both enabled in Users and Roles  
**And** Users and Roles also holds an enabled account U3 with organisation "ACME Corp" that Onboarding did not record for P  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service reads U1 and U2 with GET /v1/participants/{participantId}/tier1Users (service token, scope tier1Users:read)  
**And** for U1 and for U2 it reads the user with getUserById and calls updateUserById with the user as read and enabled false, with its own token with scope user:disable, passing my user id in the request header X-Simpl-Operator-Id (A27)  
**And** after the attempt U1 and U2 are disabled and U3 is still enabled  
**And** the result is COMPLETED, disabledAccounts is 2, disabledUserIds is [U1, U2] and failedAccounts is 0

**AC2 (main)**  
Traces to: OB-R05, AD-03, AD-05  
**Given** participant P has recorded Tier 1 accounts on the governance authority agent  
**When** the off-boarding of P runs  
**Then** every recorded account of P is disabled before the Offboarding service sets P to OFFBOARDED

**AC3 (main)**  
Traces to: OB-R07, AD-05, AD-21, S1, decision 8  
**Given** the checks of participant P pass, every revocation succeeds, Onboarding has recorded U1 and U2, and updateUserById fails for U2 (for example 503)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Offboarding service still calls updateUserById for U1 and U2  
**And** I receive a 201 Created response with result INTERRUPTED and participant.status OFFBOARDING  
**And** disabledAccounts is 1, disabledUserIds is [U1] and failedAccounts is 1  
**And** P is not set to OFFBOARDED and no EmailNotification is written

**AC4 (main)**  
Traces to: OB-R07, AD-04, AD-05  
**Given** participant P is OFFBOARDING after the attempt of AC3, with U2 still enabled  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again  
**Then** U2 is disabled  
**And** I receive result COMPLETED, disabledUserIds is [U2] and P is OFFBOARDED

**AC5 (main)**  
Traces to: OB-R07, AD-21, I14, getParticipantTier1Users  
**Given** the checks of participant P pass, every revocation succeeds, and Onboarding answers 503 to the read of the recorded user ids  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive result INTERRUPTED and participant.status OFFBOARDING  
**And** no updateUserById call is made and disabledAccounts is 0

**AC6 (corner)**  
Traces to: AD-21, getParticipantTier1Users  
**Given** the checks of participant P pass and Onboarding has recorded no Tier 1 user id for P  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** no call is made to Users and Roles  
**And** this does not make the attempt INTERRUPTED: it ends COMPLETED with disabledAccounts 0 and disabledUserIds empty

**AC7 (corner)**  
Traces to: AD-21, I13, decision 1  
**Given** participant P has organization "ACME Corp", and Users and Roles holds account U3 with organisation "ACME Corp" and account U4 with organisation "acme corp", neither recorded for P  
**When** the off-boarding of P completes  
**Then** U3 and U4 are still enabled  
**And** the Offboarding service makes no searchUsers call: accounts are never matched by organisation name

**AC8 (corner)**  
Traces to: AD-04, AD-05, M1  
**Given** a recorded account of participant P is already disabled  
**When** the off-boarding of P runs  
**Then** the Offboarding service reads it, sends no updateUserById for it, and it stays disabled  
**And** it is not listed in disabledUserIds, and this does not make the attempt INTERRUPTED

**AC9 (corner)**  
Traces to: AD-05, OB-R15  
**Given** the off-boarding of participant P has completed  
**When** Users and Roles is read for the recorded accounts of P  
**Then** the accounts still exist with enabled false and are not deleted

**AC10 (corner)**  
Traces to: AD-21, updateUserById  
**Given** Onboarding has recorded a user id U5 for participant P that Users and Roles no longer knows (it answers 404)  
**When** the off-boarding of P runs  
**Then** U5 counts as done: it is not listed in disabledUserIds, it is not counted in failedAccounts, and it does not make the attempt INTERRUPTED

**AC11 (corner)**  
Traces to: OB-R05, AD-21, I13, getUserById, updateUserById, M1  
**Given** Onboarding has recorded user id U1 for participant P, and in Users and Roles U1 is enabled with roles R1 and R2, first name, last name, user name and e-mail set  
**When** the off-boarding of P completes  
**Then** U1 has enabled false and still has roles R1 and R2 and the same first name, last name, user name and e-mail
