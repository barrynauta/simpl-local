# OFFB-20: [UI] Participant list shows the status of each participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** user who may read the participant list (role IATTR_M, or a read-only role such as NOTARY),  
**I want** to see the status of each participant in the list and filter on it,  
**so that** I see at a glance who is active, who is leaving and who has left, and I am not offered actions that can only fail.

Traces to: OB-R06, OB-R07, OB-R15, AD-02, AD-06, I3, getParticipant, listParticipants

### How

Via UI, see a status column (Active, Offboarding, Offboarded) in the participant list and the status on the participant's detail page, and filter the list on status; offboarded participants stay in the list; and, with role IATTR_M, see the existing credential actions follow the status: for a participant in Offboarding Revoke stays available and Suspend, Re-activate and Renew are disabled with a reason, for an Offboarded participant all four are disabled with a reason.

### Notes

- *Step 4, C15:* the filter uses the parameter statuses of listParticipants, which allows several values.
- *Step 5, U8, U13:* the status is information, not an action, so every user who can read the list sees it (U13). The existing actions are disabled, not hidden, following the house pattern; the Identity Provider already refuses re-activation and renewal for a participant that is not Active (AD-06), and an Offboarded participant has no credential left to revoke or suspend (U8).
- *Validation round 2, m11, m33, U20:* the detail page status is shown to read-only roles too (m11); the repeat off-boarding action is for role IATTR_M only. The list's padlock (suspend or re-activate, as in the public user manual) follows the same disabled rule as the detail page (U20 proposed, CF19). The status filter lives in the page address (U9); a status in the address that is not known is dropped with a note, so a stale link does not fail (m33).
- *Factory run 1, A32, U22, U23, 5 Dec 2026:* the list shows a pager under the table (Previous, Next and "Page n of m", 10 participants per page, the published page size); the page number is kept in the page address with the filter, and changing the filter returns to page 1 (U22). The read-only view is for every user who can read the list but does not hold IATTR_M; NOTARY is an example (U23).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R15, AD-02, listParticipants, U13, U23  
**Given** I am logged in with a role that may read the participant list (IATTR_M, or any role without IATTR_M that may read it, for example NOTARY, U23)  
**When** I view the participant list  
**Then** I see a status column with Active, Offboarding or Offboarded for every participant

**AC2 (main)**  
Traces to: OB-R15, AD-02, getParticipant, U13, m11  
**Given** I am logged in with a role that may read the participant list (IATTR_M, or a read-only role such as NOTARY)  
**When** I open the detail page of a participant  
**Then** I see its status

**AC3 (main)**  
Traces to: OB-R15, Q10, listParticipants, U13  
**Given** participant P has status OFFBOARDED  
**When** I view the participant list without a filter  
**Then** P is listed with status Offboarded

**AC4 (main)**  
Traces to: OB-R15, AD-02  
**Given** the list holds participants with status Active, Offboarding and Offboarded  
**When** I filter the list on status Offboarded  
**Then** only the Offboarded participants are shown

**AC5 (main)**  
Traces to: OB-R07, m11  
**Given** I am logged in with role IATTR_M  
**And** participant P has status OFFBOARDING  
**When** I view the participant list  
**Then** P is shown with status Offboarding, which the list does not present as a final state, together with the repeat off-boarding action  
**And** a user with a read-only role such as NOTARY sees the same status without the repeat off-boarding action

**AC6 (corner)**  
Traces to: AD-02  
**Given** the list is filtered on status Offboarded  
**When** I clear the filter  
**Then** participants of every status are shown again

**AC7 (corner)**  
Traces to: AD-02  
**Given** the list holds participants with status Active, Offboarding and Offboarded  
**When** I filter on Active and Offboarding together  
**Then** the participants of both statuses are shown and no Offboarded one

**AC8 (main)**  
Traces to: OB-R07, AD-06, U8, U20  
**Given** I am logged in with role IATTR_M  
**When** I view participant P with status OFFBOARDING in the list or on its detail page  
**Then** Revoke is available for P  
**And** Suspend and Re-activate (also the padlock in the list, U20), and on the detail page Renew, are shown disabled, with the reason that they are not available while the off-boarding is not finished, readable on hover and on keyboard focus

**AC9 (main)**  
Traces to: OB-R06, OB-R15, AD-06, U8, U20  
**Given** I am logged in with role IATTR_M  
**When** I view participant P with status OFFBOARDED in the list or on its detail page  
**Then** Revoke, Suspend and Re-activate (also the padlock in the list, U20), and on the detail page Renew, are shown disabled, with the reason that the participant is offboarded, readable on hover and on keyboard focus

**AC10 (corner)**  
Traces to: AD-02, U9, m31, listParticipants, A32, U22  
**Given** the participant list is filtered on Offboarding and Offboarded and shows its second page  
**When** I open a participant's detail page and go back, or close the off-boarding dialog, or reload the page  
**Then** the list is shown with the same filter on its second page, read again with statuses OFFBOARDING and OFFBOARDED and that page, as kept in the page address (U22)  
**And** the pager under the table shows "Page 2 of" the number of pages, with Previous and Next  
**And** when I then change the filter, the list shows its first page

**AC11 (corner)**  
Traces to: AD-02, C15, m33, listParticipants  
**Given** I open the participant list from a link whose page address holds a status that is not known (for example statuses=SUSPENDED)  
**When** the list is loaded  
**Then** the unknown status is dropped before the list is read, so the list loads with the known statuses only  
**And** I see a note that a status in the page address was not known and has been ignored
