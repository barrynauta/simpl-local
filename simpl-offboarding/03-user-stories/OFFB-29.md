# OFFB-29: [API] Users and Roles lets the Offboarding service disable accounts with a narrow scope
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories), added after the validation (decision 2, 4 Dec 2026)

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

call getUserById, searchUsers by email and updateUserById of Users and Roles with my own service token carrying the new scope user:disable, which allows only reading a user and setting enabled to false, passing the operator's user id for the record in the request header X-Simpl-Operator-Id

**So that**

operators can off-board with role IATTR_M alone, without the full user and role administration that T1UAR_M grants.

Note: a change in the Users and Roles component (decision 2, AD-21, I13). Operators keep IATTR_M only. The operator's user id travels in the request header X-Simpl-Operator-Id on getUserById and updateUserById; it is for the audit trail only and grants nothing (A27, factory run 1, 5 Dec 2026).

Note (validation round 2, M1): updateUserById replaces the whole user (username, firstName, lastName, email and enabled are required), so the Offboarding service reads the user with getUserById and sends it back whole with enabled false and the roles unchanged; with scope user:disable, any other difference is refused with 403 (AC2).

Traces to: OB-R05, OB-R11, BP-OB.05, AD-21, I13, getUserById, updateUserById, searchUsers

Acceptance criteria: to be written in step 4.
