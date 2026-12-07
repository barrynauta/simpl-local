# OFFB-20: [UI] Participant list shows the status of each participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

user who may read the participant list (the Governance Authority Representative with role IATTR_M, or a read-only role such as NOTARY), viewing the participant list

**I want** to

via UI, see a status column (Active, Offboarding, Offboarded) in the participant list and the status on the participant's detail page, and filter the list on status; offboarded participants stay in the list; and, with role IATTR_M, see the existing credential actions follow the status: for a participant in Offboarding Revoke stays available and Suspend, Re-activate and Renew are disabled with a reason, for an Offboarded participant all four are disabled with a reason

**So that**

I can see at a glance who is still active, whose off-boarding is unfinished and who has left the data space, and am not offered actions that can only fail.

Note (step 4, C15): the filter uses the parameter statuses of listParticipants, which allows several values.

Note (step 5, U8, U13): the status is information, not an action, so every user who can read the list sees it (U13). The existing actions are disabled, not hidden, following the house pattern; the Identity Provider already refuses re-activation and renewal for a participant that is not Active (AD-06), and an Offboarded participant has no credential left to revoke or suspend (U8).

Note (validation round 2, m11, m33, U20): the detail page status is shown to read-only roles too (m11); the repeat off-boarding action is for role IATTR_M only. The list's padlock (suspend or re-activate, as in the public user manual) follows the same disabled rule as the detail page (U20 proposed, CF19). The status filter lives in the page address (U9); a status in the address that is not known is dropped with a note, so a stale link does not fail (m33).

Note (factory run 1, A32, U22, U23, 5 Dec 2026): the list shows a pager under the table (Previous, Next and "Page n of m", 10 participants per page, the published page size); the page number is kept in the page address with the filter, and changing the filter returns to page 1 (U22). The read-only view is for every user who can read the list but does not hold IATTR_M; NOTARY is an example (U23).

Traces to: OB-R06, OB-R07, OB-R15, AD-02, AD-06, I3, getParticipant, listParticipants

Acceptance criteria: to be written in step 4.
