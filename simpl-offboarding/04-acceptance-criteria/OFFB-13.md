# OFFB-13: [API] Participant record carries a life-cycle status
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** to see the life-cycle status of every participant: Active, Offboarding or Offboarded,  
**so that** every component can tell whether a participant may still act, and an offboarded participant stays visible instead of being deleted.

Traces to: OB-R06, OB-R15, AD-02, AD-22, I3, I9, getParticipant, listParticipants, getParticipantStatus

### How

Via API, see the status of a participant (ACTIVE, OFFBOARDING, OFFBOARDED) and when it last changed in the participant detail and in the participant list, filter the list on status, and let the Offboarding service read a participant with a service token (scope participant:read) and the Catalogue read only its status (getParticipantStatus, scope participantStatus:read, refined by m23); participants that exist today start as ACTIVE.

### Notes

- *Step 4, C15:* the list is the published listParticipants, now in the step 2 changes file with the filter statuses (several values allowed, an unknown value gives 400). Participants that existed before the change get the time of the migration as statusChangeTimestamp.
- *Validation, decisions 7 and 10:* participantRoles is derived from the participant's identity attributes in the Security Attributes Provider through the mapping table of step 2 (AD-22). The answers getParticipant already has (400, 401, 403, 404, 500) keep the published error form; only the answers this change adds use the D4 form (schema D4Problem).
- *Validation round 2, m8, m14, m15, m23:* participantRoles and agents are always present in the answer; an empty agents list means no agent is recorded, and each agent carries the status of its latest credential (credentialStatus). A user with role APPLICANT reads only the participant it onboarded; any other participant answers 403. The scope participant:read is given to the Offboarding service only; the Catalogue uses the new getParticipantStatus, which answers id and status only (V6 proposed). The answer keeps the published required members (tierOnePublicKey, and credential on list items). The list keeps its published 401, 403 and 500 answers.
- *Factory run 1, A32, C31, 5 Dec 2026:* listParticipants keeps its published paging parameters (page from 0, pageSize 10 by default and at most 100) next to the new filter statuses (A32). AC18 checks the 406 answer of getParticipantStatus (C31).

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R15, AD-02, I3, getParticipant  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke GET /tier1/v2/participants/{participantId} for an existing participant  
**Then** I receive a 200 OK response with status (ACTIVE, OFFBOARDING or OFFBOARDED) and statusChangeTimestamp

**AC2 (main)**  
Traces to: OB-R15, Q10, AD-02, getParticipant  
**Given** participant P has status OFFBOARDED  
**When** I invoke GET /tier1/v2/participants/{participantId} for P  
**Then** I receive a 200 OK response with status OFFBOARDED, not a 404

**AC3 (main)**  
Traces to: OB-R15, AD-02, listParticipants, C15, m6  
**Given** the data space has participants with status ACTIVE, OFFBOARDING and OFFBOARDED  
**When** I invoke GET /tier1/v2/participants without a status filter  
**Then** every participant is listed with its status, the OFFBOARDED ones included

**AC4 (main)**  
Traces to: OB-R15, AD-02, listParticipants, C15  
**Given** the data space has participants with status ACTIVE, OFFBOARDING and OFFBOARDED  
**When** I invoke GET /tier1/v2/participants with the filter statuses set to OFFBOARDED  
**Then** only the OFFBOARDED participants are listed  
**And** with statuses set to ACTIVE and OFFBOARDING, the participants of both statuses are listed and no OFFBOARDED one  
**And** with a statuses value that is not ACTIVE, OFFBOARDING or OFFBOARDED, the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput

**AC5 (main)**  
Traces to: AD-02, C15  
**Given** participants that existed before the status was introduced  
**When** the new Identity Provider version is installed and I read them  
**Then** each of them has status ACTIVE  
**And** statusChangeTimestamp is the time of the migration

**AC6 (main)**  
Traces to: AD-02, I3, I9, getParticipant, m23  
**Given** a caller with a service token with scope participant:read (the Offboarding service)  
**When** it invokes GET /tier1/v2/participants/{participantId}  
**Then** it receives a 200 OK response with the status of the participant

**AC7 (main)**  
Traces to: OB-R14, A4, S2, AD-22, getParticipant, decision 10  
**Given** participant P holds, in the Security Attributes Provider, the identity attributes of one row below  
**When** I read P through GET /tier1/v2/participants/{participantId}  
**Then** participantRoles is as in that row:  
DATA_PROVIDER only: [PROVIDER]; SERVICE_PROVIDER only: [PROVIDER]; APPLICATION_PROVIDER only: [PROVIDER]; INFRASTRUCTURE_PROVIDER only: [PROVIDER]; DATA_CONSUMER only: [CONSUMER]; DATA_PROVIDER and DATA_CONSUMER: [PROVIDER, CONSUMER]  
**And** when P holds an attribute that is not in the mapping table (for example DATA_ACCESS_LEVL1, alone or next to DATA_CONSUMER), or no identity attribute at all, participantRoles is [PROVIDER, CONSUMER]

**AC8 (corner)**  
Traces to: getParticipant, decision 7  
**Given** a caller with a service token without scope participant:read  
**When** it invokes GET /tier1/v2/participants/{participantId}  
**Then** it receives a 403 Forbidden response (status only: an existing answer keeps the published error form, decision 7)

**AC9 (corner)**  
Traces to: getParticipant, decision 7  
**Given** no token  
**When** GET /tier1/v2/participants/{participantId} is invoked  
**Then** the answer is 401 Unauthorized (status only, decision 7)

**AC10 (corner)**  
Traces to: getParticipant, decision 7  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke GET /tier1/v2/participants/{participantId} with a participantId that is not a UUID  
**Then** I receive a 400 Bad Request response (status only, decision 7)

**AC11 (corner)**  
Traces to: getParticipant, decision 7  
**Given** I am an authenticated user with role IATTR_M  
**When** I invoke GET /tier1/v2/participants/{participantId} for a participantId that does not exist  
**Then** I receive a 404 Not Found response (status only, decision 7)

**AC12 (corner)**  
Traces to: getParticipant, decision 7  
**Given** an unexpected error occurs in the Identity Provider  
**When** I invoke GET /tier1/v2/participants/{participantId}  
**Then** I receive a 500 Internal Server Error response (status only, decision 7)

**AC13 (main)**  
Traces to: OB-R10, AD-14, I9, getParticipantStatus, m23, V6  
**Given** a caller with a service token with scope participantStatus:read (the Catalogue), and participant P with status OFFBOARDED  
**When** it invokes GET /tier1/v2/participants/{participantId}/status for P  
**Then** it receives a 200 OK response whose body has exactly the members id and status, with status OFFBOARDED

**AC14 (corner)**  
Traces to: getParticipant, getParticipantStatus, m23, V6  
**Given** a caller with a service token with scope participantStatus:read only  
**When** it invokes GET /tier1/v2/participants/{participantId}  
**Then** it receives a 403 Forbidden response and no participant data

**AC15 (corner)**  
Traces to: getParticipant, OWASP-02, m23, V6  
**Given** I am an authenticated user with role APPLICANT who onboarded participant P, and Q is another participant  
**When** I invoke GET /tier1/v2/participants/{participantId} for Q  
**Then** I receive a 403 Forbidden response (published form, status only)  
**And** reading P answers 200

**AC16 (corner)**  
Traces to: AD-19, getParticipant, m8, m15  
**Given** participant P has never held a credential, and participant Q has agent agent-a.example whose latest credential is SUSPENDED  
**When** each is read through GET /tier1/v2/participants/{participantId} by the Offboarding service  
**Then** the answer for P holds participantRoles and an empty agents list, never a missing agents member  
**And** the answer for Q holds an agent with tier2Fqdn agent-a.example, credentialStatus SUSPENDED and a credentialId of the published form (a base58btc string of at most 64 characters, not a UUID)

**AC17 (corner)**  
Traces to: listParticipants, decision 7, m14  
**Given** a call to GET /tier1/v2/participants without a token, with a token without NOTARY or IATTR_M, or meeting an unexpected error  
**When** the Identity Provider answers  
**Then** the status is 401, 403 or 500 as published, in the published error form (status checked only)

**AC18 (corner)**  
Traces to: getParticipantStatus, D4, C31  
**Given** a caller with a service token with scope participantStatus:read, and participant P  
**When** it invokes GET /tier1/v2/participants/{participantId}/status for P with an Accept header that allows neither application/json nor application/problem+json  
**Then** it receives a 406 Not Acceptable response with problem type urn:problem-type:simpl:identityProvider:notAcceptable in the D4 form (application/problem+json with exactly type, title, status, detail and instance)  
**And** nothing changes
