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

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R11, AD-11, A7, offboardParticipant, m29, m30  
**Given** I am an authenticated user whose token carries IATTR_M in realm_access.roles  
**And** participant P is ACTIVE  
**When** I invoke POST /v1/participants/{participantId}/offboardings for P through the Tier 1 gateway  
**Then** the gateway's route rule for IATTR_M lets the call through to the Offboarding service  
**And** the Offboarding service checks the role again and does not refuse the call with 401 or 403

**AC2 (main)**  
Traces to: OB-R11, AD-11, A19, offboardParticipant  
**Given** I am an authenticated user without role IATTR_M (for example with role NOTARY only)  
**When** I invoke POST /v1/participants/{participantId}/offboardings for an ACTIVE participant P  
**Then** I receive a 403 Forbidden response with problem type urn:problem-type:simpl:offboarding:accessDenied  
**And** the Offboarding service makes no call to the Identity Provider, the Catalogue, any Contract Manager or Users and Roles  
**And** no attempt is recorded and P stays ACTIVE

**AC3 (main)**  
Traces to: OB-R11, AD-11, offboardParticipant, m30  
**Given** I am not authenticated (no Authorization header)  
**When** I invoke POST /v1/participants/{participantId}/offboardings through the Tier 1 gateway  
**Then** I receive a 401 Unauthorized response (from the gateway; the problem type of the service is checked in AC6, where the call reaches it directly)  
**And** nothing is checked or changed and no attempt is recorded

**AC4 (corner)**  
Traces to: AD-11, D26, offboardParticipant  
**Given** I present a bearer token that is expired, or has an invalid signature, or a wrong issuer, or a wrong audience  
**When** I invoke POST /v1/participants/{participantId}/offboardings  
**Then** I receive a 401 Unauthorized response with problem type urn:problem-type:simpl:offboarding:authenticationRequired  
**And** nothing is checked or changed

**AC5 (corner)**  
Traces to: AD-11, offboardParticipant  
**Given** I present a valid token in which IATTR_M appears only as a client role and not in realm_access.roles  
**When** I invoke POST /v1/participants/{participantId}/offboardings  
**Then** I receive a 403 Forbidden response with problem type urn:problem-type:simpl:offboarding:accessDenied

**AC6 (corner)**  
Traces to: AD-11, ARCH-31, offboardParticipant  
**Given** a request reaches the Offboarding service directly, without passing the Tier 1 gateway, and carries no valid token  
**When** it invokes POST /v1/participants/{participantId}/offboardings  
**Then** the Offboarding service answers 401 Unauthorized itself, with problem type urn:problem-type:simpl:offboarding:authenticationRequired  
**And** nothing is checked or changed

**AC7 (corner)**  
Traces to: AD-15, D5, offboardParticipant  
**Given** I am an authenticated user without role IATTR_M  
**When** I invoke POST /v1/participants/{participantId}/offboardings with a participantId that is not a UUID, or of a participant that does not exist  
**Then** I receive 403 Forbidden, not 400 or 404, because the role check comes first (D5 order)

**AC8 (corner)**  
Traces to: OB-R11, AD-11, SEC-12, OWASP-10, m29  
**Given** I am an authenticated user whose token does not carry IATTR_M  
**When** I invoke POST /v1/participants/{participantId}/offboardings through the Tier 1 gateway  
**Then** the gateway refuses the call with 403 and the Offboarding service receives no call  
**And** when such refusals for the Offboarding API reach the threshold of the alert rule configured for the route, an alert is raised in central monitoring
