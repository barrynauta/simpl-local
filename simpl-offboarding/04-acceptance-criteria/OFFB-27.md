# OFFB-27: [UI] Governance Authority requests and confirms a forced off-boarding in the participant list
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 3, 4 Dec 2026)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to request, review, confirm or cancel a forced off-boarding in the participant list,  
**so that** the second operator decides on the reason given, and nobody forces an off-boarding alone by mistake.

Traces to: OB-R16, OB-R13, BP-OB.08, BP-OB.09, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest

### How

Via UI, from a stopped result whose checks are only NOT_POSSIBLE, request a forced off-boarding with a reason I must type; see on the participant's detail page that a forced request waits for a second operator; as another operator, review the request (requester, time, reason, expiry) and confirm or cancel it; as the requester, be told that someone else must confirm; and see the result FORCED.

### Notes

- screens, texts and wireframes are step 5 (D2 in SCREENS.md).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R16, AD-20, F2, offboardParticipant  
**Given** I have confirmed the off-boarding of participant P  
**When** the answer is 201 with result STOPPED, at least one check NOT_POSSIBLE and no check FAILED  
**Then** the stopped result offers the action Request forced off-boarding next to Close  
**And** when any check is FAILED, the action is not shown

**AC2 (main)**  
Traces to: OB-R16, AD-20, createForcedOffboardingRequest, decision 3  
**Given** I chose Request forced off-boarding for participant P  
**When** the request dialog opens  
**Then** it shows which checks could not be performed, that a second operator must confirm, and a mandatory reason field with its rule (20 to 2000 characters)  
**And** Send request stays disabled until the reason is valid, Cancel closes the dialog without a call, and Send request sends createForcedOffboardingRequest once  
**And** after a 201 answer I see that the request waits for a second operator, until when

**AC3 (main)**  
Traces to: OB-R16, AD-20, listForcedOffboardingRequests  
**Given** a forced request for participant P is PENDING  
**When** a user with role IATTR_M opens the detail page of P  
**Then** the status field shows that a forced off-boarding waits for confirmation  
**And** the action Review forced off-boarding replaces Off-board (the participant list shows no marker, U18)

**AC4 (main)**  
Traces to: OB-R16, AD-20, F1, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest  
**Given** I am operator O2, not the requester, and I chose Review forced off-boarding for participant P  
**When** the review dialog opens  
**Then** it shows the requester, when it was asked, the reason, the expiry and the checks that could not be performed  
**And** Confirm forced off-boarding sends confirmForcedOffboardingRequest once and moves to the running state; Cancel request sends cancelForcedOffboardingRequest; Close sends nothing

**AC5 (main)**  
Traces to: OB-R16, AD-20, F1  
**Given** I am operator O1, the requester, and I chose Review forced off-boarding for participant P  
**When** the review dialog opens  
**Then** it says that another operator must confirm the request, and it has no confirm button  
**And** I can cancel my request or close the dialog

**AC6 (main)**  
Traces to: OB-R13, OB-R16, AD-20, confirmForcedOffboardingRequest  
**Given** operator O2 confirmed a forced request for participant P  
**When** the answer is 201 with result FORCED  
**Then** I see the forced text, the reason, who asked and who confirmed, the checks with their outcome, the counts of revoked credentials and disabled accounts, and the e-mail state  
**And** P is shown with status Offboarded

**AC7 (corner)**  
Traces to: AD-20, U17, confirmForcedOffboardingRequest, getParticipant  
**Given** I confirm or cancel a forced request for participant P  
**When** the answer is 409 sameOperator, 409 invalidState (the request is no longer pending, for example expired) or 409 resourceInUse  
**Then** I see the error text for that answer, the status of P read again, and the UI does not send the call again by itself
