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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R05, BP-OB.05, AD-10, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result COMPLETED  
**Then** I see the completed text  
**And** P is shown with status Offboarded

**AC2 (main)**  
Traces to: OB-R04, BP-OB.04, AD-10, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result STOPPED and the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2  
**Then** I see the stopped text  
**And** I see that the contract check failed with 2 active items  
**And** P is shown with status Active

**AC3 (main)**  
Traces to: OB-R04, OB-R08, BP-OB.04  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result STOPPED and a check has outcome NOT_POSSIBLE  
**Then** I see that this check could not be performed, distinct from a check that failed with active items

**AC4 (main)**  
Traces to: OB-R04, AD-03  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result STOPPED and both checks have outcome FAILED  
**Then** I see both failed checks with their activeCount at the same time

**AC5 (main)**  
Traces to: OB-R07, BP-OB.05, AD-04  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result INTERRUPTED  
**Then** I see the interrupted text  
**And** P is shown with status Offboarding and the repeat off-boarding action

**AC6 (main)**  
Traces to: OB-R01, OB-R07, AD-04, offboardParticipant, C20  
**Given** participant P is shown with status Offboarding and the repeat off-boarding action  
**When** I choose repeat off-boarding  
**Then** I see the confirmation dialog first, and no call is made before I confirm  
**And** once I confirm, the UI sends POST /v1/participants/{participantId}/offboardings for P  
**And** I see the result of the new attempt

**AC7 (corner)**  
Traces to: OB-R14  
**Given** the answer is 201 with a check of outcome NOT_APPLICABLE  
**When** I see the result  
**Then** that check is not shown as failed or as not possible

**AC8 (corner)**  
Traces to: OB-R15, AD-17, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 409 with problem type urn:problem-type:simpl:offboarding:invalidState  
**Then** I see an error text that the off-boarding is not allowed for P  
**And** P is shown with its status as read from the Identity Provider

**AC9 (corner)**  
Traces to: AD-16, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 409 with problem type urn:problem-type:simpl:offboarding:resourceInUse  
**Then** I see an error text that another off-boarding of P is running  
**And** the UI does not send the call again by itself

**AC10 (corner)**  
Traces to: OB-R11, offboardParticipant, getParticipant, U14  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 403 accessDenied, 404 resourceNotFound, 500 internalError or 503 dependencyUnavailable  
**Then** I see an error text matching the answer  
**And** for 403, 500 and 503, P is shown with its status as read again from the Identity Provider  
**And** for 404, P is no longer shown in the participant list, and when I started from P's detail page, closing the error takes me to the participant list

**AC11 (corner)**  
Traces to: OB-R15, AD-02  
**Given** an off-boarding attempt for participant P has ended with any result  
**When** I return to the participant list  
**Then** P is shown with its current status as read from the Identity Provider, not with the status from before the attempt

**AC12 (corner)**  
Traces to: OB-R12, OB-R05, AD-13, C10, C12, U7, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result COMPLETED and notification NO_ADDRESS  
**Then** I see that no e-mail was sent to P and that I must inform P another way  
**And** I see how many credentials were revoked and how many accounts were disabled in this attempt

**AC13 (corner)**  
Traces to: OB-R11, AD-11, U17, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 401 authenticationRequired  
**Then** I see the text that my session has ended, without a status line for P  
**And** closing it leads to the existing login of the frontend  
**And** the UI does not send the call again by itself

**AC14 (corner)**  
Traces to: AD-10, U17, offboardParticipant, getParticipant, C29  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 400, 406, or an answer the UI does not know (another status code, another problem type, or no problem body)  
**Then** I see the error text for invalid input only for a 400 with problem type invalidInput, and the text for a format that cannot be answered only for a 406 with problem type notAcceptable  
**And** for a 400 or 406 with another problem type, and for every other answer the UI does not know, I see the text for an unexpected answer (C29)  
**And** P is shown with its status as read again from the Identity Provider  
**And** the UI does not send the call again by itself

**AC15 (corner)**  
Traces to: AD-10, A22, U4, U17, offboardParticipant, getParticipant, m20  
**Given** I have confirmed the off-boarding of participant P  
**When** no answer arrives within 75 seconds, or the connection fails  
**Then** I see the text that no answer was received, that the off-boarding may still be running or may have run, and that I should wait a minute before checking the status  
**And** P is shown with its status as read again from the Identity Provider  
**And** the UI does not send the call again by itself

**AC16 (corner)**  
Traces to: OB-R15, AD-17, U5, m31, offboardParticipant, getParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 409 invalidState and reading P again gives status OFFBOARDED, or isAuthority true, or neither  
**Then** I see the text that P is already offboarded, the text that P is the governance authority, or the general text that the off-boarding is not allowed in its current status, as matches what was read  
**And** the text is never taken from the detail of the problem answer

**AC17 (corner)**  
Traces to: OB-R07, AD-04, m33, offboardParticipant, getParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is an error and reading P again gives status OFFBOARDING  
**Then** the error state shows P with status Offboarding and offers repeat off-boarding  
**And** choosing it opens the repeat confirmation; no call is made before I confirm

**AC18 (corner)**  
Traces to: OB-R04, BP-OB.04, m33, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 STOPPED with only FAILED checks, with only NOT_POSSIBLE and NOT_APPLICABLE checks, or with one FAILED and one NOT_POSSIBLE check  
**Then** I see only the text that tells me to inform the participant of what was found, only the text that tells me to wait and try again, or both texts, as matches the outcomes
