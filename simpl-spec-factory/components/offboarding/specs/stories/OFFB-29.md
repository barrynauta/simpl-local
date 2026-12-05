# OFFB-29: [API] Users and Roles lets the Offboarding service disable accounts with a narrow scope
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: simpl-offboarding/04-acceptance-criteria/OFFB-29.md at commit e9fc2ce7 (step 3 story with its step 4 criteria); criteria markup converted for the spec factory on 5 Dec 2026, words unchanged

## Description and acceptance criteria

**As**

the Offboarding service

**I want** to

call getUserById, searchUsers by email and updateUserById of Users and Roles with my own service token carrying the new scope user:disable, which allows only reading a user and setting enabled to false, passing the operator's user id for the record

**So that**

operators can off-board with role IATTR_M alone, without the full user and role administration that T1UAR_M grants.

Note: a change in the Users and Roles component (decision 2, AD-21, I13). Operators keep IATTR_M only. The name of the field that carries the operator's user id is to agree with the Users and Roles owners.

Note (validation round 2, M1): updateUserById replaces the whole user (username, firstName, lastName, email and enabled are required), so the Offboarding service reads the user with getUserById and sends it back whole with enabled false and the roles unchanged; with scope user:disable, any other difference is refused with 403 (AC2).

Traces to: OB-R05, OB-R11, BP-OB.05, AD-21, I13, getUserById, updateUserById, searchUsers

Acceptance Criteria:

**AC1 (main)**
Traces to: OB-R05, AD-21, I13, updateUserById, decision 2, getUserById, M1
**Given** the Offboarding service holds a service token with scope user:disable, and account U1 is enabled
**When** it reads U1 and invokes PUT /users/{userId} for U1 with enabled false and every other member unchanged, passing the operator's user id
**Then** it receives 200 OK and U1 is disabled
**And** Users and Roles records the operator's user id with the change

**AC2 (main)**
Traces to: AD-21, updateUserById, decision 2, M1
**Given** the Offboarding service holds a service token with scope user:disable
**When** it invokes PUT /users/{userId} with a body that changes anything other than enabled to false (for example enabled true, another e-mail or other roles)
**Then** it receives 403 Forbidden and the account does not change

**AC3 (main)**
Traces to: AD-21, I13, searchUsers, decision 2
**Given** a caller with a service token with scope user:disable only
**When** it reads one user or calls searchUsers with the email filter
**Then** it receives 200 OK
**And** any other operation of Users and Roles (creating or deleting a user, assigning roles) gives 403 Forbidden

**AC4 (corner)**
Traces to: OB-R11, A7, updateUserById
**Given** an operator with role IATTR_M and without role T1UAR_M
**When** the operator calls updateUserById with the operator's own token
**Then** the answer is 403 Forbidden, as today: the new scope does not widen what operators may do

**AC5 (corner)**
Traces to: AD-04, updateUserById
**Given** account U1 is already disabled
**When** the Offboarding service sets enabled false for U1 again with scope user:disable
**Then** it receives 200 OK and nothing changes
