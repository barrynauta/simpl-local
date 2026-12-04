# OFFB-19: [UI] Governance Authority sees the result of an off-boarding attempt
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M, having started an off-boarding

**I want** to

via UI, see the result of the attempt: Offboarded when it completed; when it stopped, which checks failed or could not be performed and how many active items were found; when it was interrupted, that the participant is in Offboarding with a "repeat off-boarding" action

**So that**

I know whether the participant is gone, what it still has to end before I try again, or that I must repeat the off-boarding.

Note: Whether an earlier attempt can be found again after leaving the page is out of the minimum scope: only the attempt just made is shown (S7).

Note (step 4, C20): repeat off-boarding asks for confirmation again, as the first off-boarding does.

Note (step 5, U4, U7, U14, U17): the result also shows the e-mail state (NO_ADDRESS: inform the participant another way) and how many credentials were revoked and accounts disabled. Every answer the UI can get has a defined screen: a participant that no longer exists (404) is removed from the list; an ended session (401) leads to the existing login; no answer within 75 seconds shows that no answer came and reads the status again.

Note (validation, decision 3): a stopped result whose checks are only NOT_POSSIBLE (none FAILED) also offers "Request forced off-boarding"; the forced path itself is OFFB-27.

Traces to: OB-R04, OB-R07, OB-R08, BP-OB.04, BP-OB.05, AD-10, I1, I2, offboardParticipant, getOffboarding

Acceptance criteria: to be written in step 4.
