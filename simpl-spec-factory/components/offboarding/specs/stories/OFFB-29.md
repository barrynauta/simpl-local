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

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R05, AD-21, I13, updateUserById, decision 2, getUserById, M1, A27
# GIVEN the Offboarding service holds a service token with scope user:disable, and account U1 is enabled\
**When** it reads U1 and invokes PUT /users/{userId} for U1 with enabled false and every other member unchanged, passing the operator's user id in the request header X-Simpl-Operator-Id (A27)\
**Then** it receives 200 OK and U1 is disabled\
**And** Users and Roles records the operator's user id with the change

**AC2** (main)
Traces to: AD-21, updateUserById, decision 2, M1
# GIVEN the Offboarding service holds a service token with scope user:disable\
**When** it invokes PUT /users/{userId} with a body that changes anything other than enabled to false (for example enabled true, another e-mail or other roles)\
**Then** it receives 403 Forbidden and the account does not change

**AC3** (main)
Traces to: AD-21, I13, searchUsers, decision 2
# GIVEN a caller with a service token with scope user:disable only\
**When** it reads one user or calls searchUsers with the email filter\
**Then** it receives 200 OK\
**And** any other operation of Users and Roles (creating or deleting a user, assigning roles) gives 403 Forbidden

**AC4** (corner)
Traces to: OB-R11, A7, updateUserById
# GIVEN an operator with role IATTR_M and without role T1UAR_M\
**When** the operator calls updateUserById with the operator's own token\
**Then** the answer is 403 Forbidden, as today: the new scope does not widen what operators may do

**AC5** (corner)
Traces to: AD-04, updateUserById
# GIVEN account U1 is already disabled\
**When** the Offboarding service sets enabled false for U1 again with scope user:disable\
**Then** it receives 200 OK and nothing changes
