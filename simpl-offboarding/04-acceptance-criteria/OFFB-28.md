# OFFB-28: [API] Onboarding records the Tier 1 user ids it creates for a participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 1, 4 Dec 2026)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** Onboarding to record which accounts it created for each participant,  
**so that** the off-boarding disables exactly the accounts of the leaving participant, never those of another party.

Traces to: OB-R05, OB-R06, BP-OB.05, AD-21, I14, getParticipantTier1Users, searchUsers

### How

Read, with a service token (scope tier1Users:read), the Tier 1 user ids that Onboarding created for a participant (GET /v1/participants/{participantId}/tier1Users), recorded at onboarding and, for participants onboarded before this change, filled once by a backfill that searches Users and Roles by the email filter with the participant's applicantEmail and never by organisation name.

### Notes

- a change in the Onboarding component (decision 1, AD-21, I14). How the backfill runs is F5 (proposed): a one-time job when the new version is installed; it keeps every account whose e-mail equals the applicantEmail, ignoring case; no match or no address is listed in a backfill report and nothing is recorded.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R05, AD-21, I14, getParticipantTier1Users, decision 1  
**Given** Onboarding approves the onboarding of participant P and creates the Tier 1 account U1 for its applicant  
**When** the Offboarding service, with a service token with scope tier1Users:read, invokes GET /v1/participants/{participantId}/tier1Users for P  
**Then** it receives a 200 OK response with participantId P, userIds [U1] and recordedBy ONBOARDING

**AC2 (main)**  
Traces to: OB-R05, AD-21, searchUsers, F5, decision 1  
**Given** participant P was onboarded before this change, has applicantEmail legal@acme.example and no recorded user ids  
**And** Users and Roles holds U5 with e-mail Legal@ACME.example, U6 with e-mail legal@acme.example.org, and U7 with organisation "ACME Corp" and another e-mail  
**When** the one-time backfill runs  
**Then** it calls searchUsers with the email filter legal@acme.example and never with an organisation  
**And** it records U5 only for P (e-mail equal, case ignored), with recordedBy BACKFILL

**AC3 (main)**  
Traces to: AD-21, F5  
**Given** participant P was onboarded before this change and either has no applicantEmail or no account of Users and Roles has an e-mail equal to it  
**When** the one-time backfill runs  
**Then** no user id is recorded for P  
**And** P is listed in the backfill report with the reason

**AC4 (corner)**  
Traces to: I14, getParticipantTier1Users  
**Given** a caller with a service token without scope tier1Users:read, or no token  
**When** it invokes GET /v1/participants/{participantId}/tier1Users  
**Then** it receives 403 Forbidden, or 401 Unauthorized without a token, and no user id

**AC5 (corner)**  
Traces to: AD-21, getParticipantTier1Users  
**Given** Onboarding has recorded no user id for participant P  
**When** the Offboarding service reads the user ids of P  
**Then** it receives a 200 OK response with userIds empty, not a 404

**AC6 (corner)**  
Traces to: F5  
**Given** the backfill has run once  
**When** it runs again  
**Then** the recorded user ids do not change and no participant gets ids a second time
