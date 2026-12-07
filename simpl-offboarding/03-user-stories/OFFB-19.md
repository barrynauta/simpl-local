# OFFB-19: [UI] Governance Authority sees the result of an off-boarding attempt
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M) who started an off-boarding,  
**I want** to see the result of the attempt and what I have to do next,  
**so that** I know whether the participant is gone, what it still has to end, or that I must repeat the off-boarding.

Traces to: OB-R04, OB-R07, OB-R08, BP-OB.04, BP-OB.05, AD-10, I1, I2, offboardParticipant, getOffboarding

### How

Via UI, see the result of the attempt: Offboarded when it completed; when it stopped, which checks failed or could not be performed and how many active items were found; when it was interrupted, that the participant is in Offboarding with a "repeat off-boarding" action.

### Notes

- Whether an earlier attempt can be found again after leaving the page is out of the minimum scope: only the attempt just made is shown (S7).
- *Step 4, C20:* repeat off-boarding asks for confirmation again, as the first off-boarding does.
- *Step 5, U4, U7, U14, U17:* the result also shows the e-mail state (NO_ADDRESS: inform the participant another way) and how many credentials were revoked and accounts disabled. Every answer the UI can get has a defined screen: a participant that no longer exists (404) is removed from the list; an ended session (401) leads to the existing login; no answer within 75 seconds shows that no answer came and reads the status again.
- *Validation, decision 3:* a stopped result whose checks are only NOT_POSSIBLE (none FAILED) also offers "Request forced off-boarding"; the forced path itself is OFFB-27.
- *Validation round 2, m20, m33, m35:* the what-next text of a stopped result depends on the outcomes (FAILED: tell the participant what was found; NOT_POSSIBLE: wait and try again, see the help). The 409 invalidState text is chosen from the participant read again (U5). An error state whose re-read status is Offboarding also offers repeat off-boarding. The no-answer text asks to wait a minute, because the attempt may still run and its result cannot be read back (m20). The e-mail state SENT means handed over for sending (m35).

Acceptance criteria: to be written in step 4.
