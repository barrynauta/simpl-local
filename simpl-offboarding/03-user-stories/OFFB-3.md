# OFFB-3: [API] Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** the off-boarding to be refused for a participant that does not exist, that is already Offboarded, or that is the governance authority itself,  
**so that** an offboarded participant cannot be off-boarded again or reactivated, and the data space never loses its authority.

Traces to: OB-R01, OB-R06, OB-R15, BP-OB.01, AD-02, AD-17, I1, I3, offboardParticipant, getParticipant

### How

Have the Offboarding service answer 404 resourceNotFound for a participant that does not exist, and 409 invalidState for a participant that is already Offboarded or that is the governance authority itself (isAuthority), without checking or changing anything.

### Notes

- *Validation round 2, M5, m18, V1:* the order is the D5 order: token, role, body (415, 413, 400 for a missing or invalid reason), participant read (404, then 409 invalidState), then the lock (409 resourceInUse, OFFB-4). 503 is given only before any change: when the participant cannot be read, when the start entry cannot be written, or when setting OFFBOARDING fails and the status read back is still ACTIVE (AD-24, V2 proposed). After the Offboarding mark no 503 is given, except in two cases (factory run 1, A38, 5 Dec 2026): the read-back after a failed Offboarding mark also fails (AC15), or the store is lost after changes were made (OFFB-11 AC18); the recovery job then writes the record. A wrong HTTP method on any path of the Offboarding API answers 405 methodNotAllowed (A31, AC16).

Acceptance criteria: to be written in step 4.
