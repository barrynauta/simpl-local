# OFFB-8: [API] Off-boarding stops and reports every failed check without changing anything
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to see all failed checks at once when the off-boarding stops, with nothing changed,  
**so that** I know what the participant still has to end before I try again.

Traces to: OB-R04, OB-R08, OB-R13, BP-OB.04, AD-03, AD-10, I1, offboardParticipant

### How

Receive, when any applicable check is FAILED or NOT_POSSIBLE, 201 with result STOPPED and the outcome of every check (all applicable checks run, also after the first failure), while the participant stays Active and no credential is touched.

Acceptance criteria: to be written in step 4.
