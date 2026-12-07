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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R04, BP-OB.04, AD-03, AD-10, A11, offboardParticipant, C10, m6  
**Given** I am an authenticated user with role IATTR_M  
**And** participant P is an ACTIVE provider whose Contract Manager reports active contracts and whose Catalogue count is 0  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 201 Created response with result STOPPED  
**And** checks holds ACTIVE_CONTRACTS with outcome FAILED and its activeCount, and ACTIVE_RESOURCE_DESCRIPTIONS with outcome PASSED  
**And** participant.status is ACTIVE, revokedCredentials and disabledAccounts are 0 and notification is NOT_APPLICABLE

**AC2 (main)**  
Traces to: OB-R04, AD-03, I4, I6, I12, I13  
**Given** an off-boarding attempt for participant P ends with result STOPPED  
**When** I look at the effects of the attempt  
**Then** the Offboarding service has made no call to PUT /tier1/v2/participants/{participantId}/status  
**And** no credential of P was revoked and no Tier 1 account of P was disabled  
**And** no EmailNotification was written for P  
**And** the Identity Provider still shows P with status ACTIVE

**AC3 (main)**  
Traces to: OB-R04, AD-03  
**Given** participant P is an ACTIVE provider whose contract check is FAILED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** the Catalogue is still called  
**And** the attempt shows the outcome of ACTIVE_RESOURCE_DESCRIPTIONS next to that of ACTIVE_CONTRACTS

**AC4 (main)**  
Traces to: OB-R04, AD-03  
**Given** participant P is an ACTIVE provider with 2 active contracts and 3 active resource descriptions  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 201 Created response with result STOPPED  
**And** checks holds ACTIVE_CONTRACTS with outcome FAILED and activeCount 2, and ACTIVE_RESOURCE_DESCRIPTIONS with outcome FAILED and activeCount 3

**AC5 (main)**  
Traces to: OB-R08, OB-R04, AD-09  
**Given** participant P is an ACTIVE provider whose contract check is NOT_POSSIBLE and whose resource description check is PASSED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** I receive a 201 Created response with result STOPPED and participant.status ACTIVE

**AC6 (main)**  
Traces to: OB-R13, BP-OB.04, AD-12, getOffboarding  
**Given** an off-boarding attempt for participant P has answered 201 with result STOPPED  
**When** I invoke GET on the URL in its Location header  
**Then** I receive a 200 OK response with result STOPPED and the same outcome per check

**AC7 (main)**  
Traces to: BP-OB.04, AD-03  
**Given** an earlier attempt for participant P ended with result STOPPED, and P has since ended its contracts and withdrawn its resource descriptions  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P again  
**Then** every applicable check is run again  
**And** the attempt can end with result COMPLETED

**AC8 (corner)**  
Traces to: OB-R14, OB-R04  
**Given** participant P is ACTIVE with participantRoles CONSUMER only and its contract check is FAILED  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P  
**Then** checks holds ACTIVE_CONTRACTS with outcome FAILED and ACTIVE_RESOURCE_DESCRIPTIONS with outcome NOT_APPLICABLE  
**And** result is STOPPED

**AC9 (corner)**  
Traces to: offboardParticipant (CheckOutcome)  
**Given** any recorded attempt  
**When** I read its checks  
**Then** activeCount is present, and at least 1, exactly when outcome is FAILED  
**And** activeCount is absent when outcome is PASSED, NOT_POSSIBLE or NOT_APPLICABLE
