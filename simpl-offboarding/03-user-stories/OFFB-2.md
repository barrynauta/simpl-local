# OFFB-2: [API] Only the Governance Authority role IATTR_M may off-board a participant
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** only operators with role IATTR_M to be able to off-board a participant,  
**so that** only the role that may revoke credentials can remove a participant from the data space.

Traces to: OB-R11, OB-R13, BP-OB.01, AD-11, I1, offboardParticipant

### How

Have the Offboarding service accept an off-boarding only from a caller with role IATTR_M, validated again behind the Tier 1 gateway, and to refuse every other caller (401 without a valid token, 403 accessDenied without the role) before anything is checked or changed.

### Notes

- *Validation, decision 2:* operators keep role IATTR_M only; they do not need the Users and Roles role T1UAR_M, because the Offboarding service disables the Tier 1 accounts with its own narrow scope (AD-21).
- *Validation round 2, m29:* the Tier 1 gateway route for the Offboarding API requires role IATTR_M as well, and repeated 403 answers raise an alert (AD-11).
- *Factory run 1, O9, 5 Dec 2026; assumed until the IAA owners answer:* AC4 needs an expired token and tokens with another audience and another issuer. The production realm keeps an access-token lifespan of 5 minutes; the test realm has a second client with a lifespan of 5 seconds that can issue such tokens. The criterion stays as it is.

Acceptance criteria: to be written in step 4.
