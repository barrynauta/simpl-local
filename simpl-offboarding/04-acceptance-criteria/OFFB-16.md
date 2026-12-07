# OFFB-16: [API] Identity Provider records each agent of a participant with its Tier 2 FQDN
- Status: Deferred (ADR-002, proposed 7 Dec 2026)
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As** the Offboarding service,  
**I want** the Identity Provider to record each agent of a participant, with its Tier 2 address, when it issues a credential,  
**so that** I know every agent of the participant and can ask each one about active contracts.

Traces to: OB-R02, OB-R08, BP-OB.02, AD-19, AD-25, I3, I7, getParticipant, updateParticipantCSR, storeCSRFromParticipant

### How

Have the Identity Provider record, when it issues a credential, the agent it is for with the Tier 2 FQDN taken from the subjectAltName (dNSName) of the CSR, refuse a CSR without one with 400, and return the agents with the participant (property agents)

### Notes

- The CSR operation updateParticipantCSR is now in the step 2 changes file with its 400 for a CSR without a dNSName (added after S6).
- *Step 4, C4, C16:* the CSR must carry exactly one dNSName that is a valid host name, else 400. There is one agent entry per Tier 2 FQDN, pointing to the latest credential; a renewal or a new credential for the same FQDN updates the entry instead of adding one.
- *Validation round 2, M4, M16, m9:* the dNSName rule of C16 is refined (V5 proposed): with one dNSName that one is recorded; with several, the one equal to the subject's common name (CN); no dNSName, or several with none equal to the CN, gives 400. The host name must be under an allowed suffix of the data space, not an IP literal and not localhost (400), and not recorded for another participant (409 resourceInUse, V4 proposed, OWASP-11). The same rules apply to the Tier 2 operations storeCSRFromParticipant and requestCredentialsRenewalForParticipant. Host names are compared without regard to case (C27 proposed).
- *ADR-002, proposed 7 Dec 2026:* deferred. Off-boarding moves into the participant life cycle of the Identity Provider and the Governance Authority does the pre-checks by hand, as requested in May 2026; this story comes back only with option C of ADR-002 (an event-fed read model). Its criteria are kept and retired by ADR-002.

## Acceptance criteria

All criteria below are retired by ADR-002 (proposed 7 Dec 2026): kept for option C, not live.

**AC1 (main)**  
Traces to: OB-R02, AD-19, updateParticipantCSR, getParticipant  
**Given** participant P is ACTIVE and uploads a CSR with subjectAltName dNSName agent-a.example  
**When** the Identity Provider issues credential C for that CSR  
**Then** GET /tier1/v2/participants/{participantId} for P lists in agents an entry with credentialId C, tier2Fqdn agent-a.example and a registrationTimestamp

**AC2 (main)**  
Traces to: AD-19, updateParticipantCSR, C16, m9, V5  
**Given** participant P is ACTIVE  
**When** a CSR without a subjectAltName of type dNSName (for example only an IP address or URI entry, or no subjectAltName at all), with more than one dNSName none of which equals the subject's CN, or with a dNSName that is not a valid host name is uploaded through PUT /tier1/v2/participants/{participantId}/csr  
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput  
**And** no credential is issued and no agent is recorded

**AC3 (main)**  
Traces to: OB-R14, AD-19, getParticipant  
**Given** participant P runs two agents and holds one credential issued for agent-a.example and one for agent-b.example  
**When** I read P through GET /tier1/v2/participants/{participantId}  
**Then** agents lists two entries, one per tier2Fqdn, each with the credentialId issued for it

**AC4 (main)**  
Traces to: A18, AD-19, getParticipant  
**Given** participant P has never been issued a credential  
**When** I read P through GET /tier1/v2/participants/{participantId}  
**Then** agents lists no entry

**AC5 (corner)**  
Traces to: AD-19, C4  
**Given** participant P has an agent entry for agent-a.example with credential C1  
**When** a new credential C2 is issued for a CSR with subjectAltName dNSName agent-a.example (a renewal or a replacement)  
**Then** agents of P still lists one entry for agent-a.example, now with credentialId C2  
**And** tier2Fqdn is exactly agent-a.example, unchanged from the CSR

**AC6 (main)**  
Traces to: AD-19, updateParticipantCSR, getParticipant, m9, V5  
**Given** participant P is ACTIVE  
**When** a CSR with subject CN agent-a.example and the dNSNames agent-a.example and www.agent-a.example is uploaded and a credential is issued for it  
**Then** agents of P lists one entry with tier2Fqdn agent-a.example, the dNSName equal to the CN

**AC7 (main)**  
Traces to: AD-19, AD-25, updateParticipantCSR, OWASP-11, M16, V4  
**Given** participant P is ACTIVE and the allowed suffixes of the data space are .example  
**When** a CSR is uploaded whose dNSName is agent-a.other.test (outside the allowed suffixes), 10.0.0.5 written as a host name, or localhost  
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput  
**And** no credential is issued and no agent is recorded

**AC8 (main)**  
Traces to: AD-19, AD-25, updateParticipantCSR, M16, V4  
**Given** participant Q has an agent entry for agent-q.example, and participant P is ACTIVE  
**When** a CSR for P with dNSName agent-q.example is uploaded  
**Then** the answer is 409 Conflict with problem type urn:problem-type:simpl:identityProvider:resourceInUse  
**And** no credential is issued and the agent entry of Q is unchanged

**AC9 (corner)**  
Traces to: AD-19, I7, storeCSRFromParticipant, M4, M16  
**Given** participant P is ACTIVE  
**When** the agent of P stores, over Tier 2 (PUT /csr, storeCSRFromParticipant), a CSR without a dNSName, or with one outside the allowed suffixes  
**Then** the answer is 400 Bad Request with problem type urn:problem-type:simpl:identityProvider:invalidInput and no agent is recorded

**AC10 (corner)**  
Traces to: AD-19, C4, C27, m31  
**Given** participant P has an agent entry for agent-a.example  
**When** a new credential is issued for a CSR whose dNSName is Agent-A.Example  
**Then** agents of P still lists one entry, with tier2Fqdn agent-a.example, now pointing to the new credential
