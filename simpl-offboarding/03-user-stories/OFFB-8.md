# OFFB-8: [API] Off-boarding stops and reports every failed check without changing anything
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

when any applicable check is FAILED or NOT_POSSIBLE, receive 201 with result STOPPED and the outcome of every check (all applicable checks run, also after the first failure), while the participant stays Active and no credential is touched

**So that**

I see in one go which checks failed, and the participant can prepare its exit further before I try again.

Traces to: OB-R04, OB-R08, OB-R13, BP-OB.04, AD-03, AD-10, I1, offboardParticipant

Acceptance criteria: to be written in step 4.
