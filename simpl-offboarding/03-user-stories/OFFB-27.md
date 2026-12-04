# OFFB-27: [UI] Governance Authority requests and confirms a forced off-boarding in the participant list
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 3, 4 Dec 2026)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M, viewing the result of a stopped off-boarding or a participant with a pending forced request

**I want** to

via UI, from a stopped result whose checks are only NOT_POSSIBLE, request a forced off-boarding with a reason I must type; see on the participant's detail page that a forced request waits for a second operator; as another operator, review the request (requester, time, reason, expiry) and confirm or cancel it; as the requester, be told that someone else must confirm; and see the result FORCED

**So that**

the second operator decides on the reason given, and nobody can force an off-boarding alone by mistake.

Note: screens, texts and wireframes are step 5 (D2 in SCREENS.md).

Traces to: OB-R16, OB-R13, BP-OB.08, BP-OB.09, AD-20, I15, createForcedOffboardingRequest, listForcedOffboardingRequests, confirmForcedOffboardingRequest, cancelForcedOffboardingRequest

Acceptance criteria: to be written in step 4.
