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

Acceptance criteria: to be written in step 4.
