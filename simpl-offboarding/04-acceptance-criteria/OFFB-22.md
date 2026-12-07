# OFFB-22: [API] Catalogue refuses to publish or approve a resource description of a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a** Governance Authority Representative (role IATTR_M),  
**I want** the Catalogue to refuse to publish or approve resource descriptions of a participant that is not Active,  
**so that** drafts of an offboarded participant can never go live.

Traces to: OB-R06, OB-R10, BP-OB.05, AD-14, I9, getParticipantStatus, addSelfDescription, addResource

### How

Have the Catalogue read the issuer's status from the Identity Provider when a resource description, or a new version of one, is published through its existing operations addSelfDescription and addResource, and, if the proposed approval step of BP05B (5B.5.13) is built, when one is approved, and refuse with 409 invalidState when the issuer is not ACTIVE; and refuse to make a description of an issuer that is not ACTIVE active again.

### Notes

- The Catalogue finds the Identity Provider id of an issuer through the issuer's credential subject, the reverse of the A3 mapping (step 2 I9, added after S8).
- *Step 4, C22:* fail closed. The Catalogue refuses with 503 dependencyUnavailable when the issuer's status cannot be read from the Identity Provider, and with 409 invalidState when the issuer maps to no participant.
- *Validation round 2, M10, m21, m23:* fc-service has no approval step today, so the approval criteria apply only if 5B.5.13 is built. The refusal lives in the existing operations addSelfDescription and addResource (listed in the catalogue OpenAPI file with their new 409 and 503). The status is read with the status-only getParticipantStatus (scope participantStatus:read, V6 proposed). An offboarded agent is normally refused earlier by its revoked certificate; the Catalogue's refusal matters while the governance authority's Tier 2 gateway still holds a validated proof for that certificate (A15) and for descriptions already submitted.

## Acceptance criteria

**AC1 (main)**  
Traces to: OB-R06, OB-R10, BP-OB.05, AD-14, A15, A16, I9, addResource, M10  
**Given** participant P has status OFFBOARDED  
**And** the governance authority's Tier 2 gateway still holds a validated ephemeral proof for the revoked credential of P's agent (within the proof lifetime, A15), so the call reaches the Catalogue  
**When** the agent of P publishes a resource description through POST /self-descriptions/resource (addResource)  
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState  
**And** the description is not published

**AC2 (main)**  
Traces to: OB-R06, OB-R10, AD-14, A16, I9, M10  
**Given** the proposed approval step of BP05B (5B.5.13) is built (this criterion applies only then)  
**And** a resource description of participant P was submitted and waits for the governance authority's approval  
**And** P has since become OFFBOARDED  
**When** I approve the description  
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState  
**And** the description is not published and stays waiting

**AC3 (main)**  
Traces to: OB-R06, OB-R07, OB-R10, AD-14, addSelfDescription, addResource, M10  
**Given** participant P has status OFFBOARDING  
**When** a resource description of P is published through addSelfDescription or addResource  
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState

**AC4 (main)**  
Traces to: AD-14  
**Given** participant P has status ACTIVE  
**When** a resource description of P is published through addSelfDescription or addResource  
**Then** the Catalogue handles it as today and does not answer 409 invalidState because of the issuer status

**AC5 (main)**  
Traces to: OB-R10, AD-14, I9, S8, getParticipantStatus, C22, m23, m30  
**Given** participant P became OFFBOARDED one second before a description of P is published through addResource  
**When** the Catalogue handles the publication  
**Then** the Catalogue reads the status of P from the Identity Provider with getParticipantStatus (service token with scope participantStatus:read) at that moment, finding P through the issuer's credential subject, and refuses with 409  
**And** when the Identity Provider cannot be read at that moment, the Catalogue refuses with 503 Service Unavailable and problem type urn:problem-type:simpl:catalogue:dependencyUnavailable  
**And** when the issuer id of the description maps to no participant, the Catalogue refuses with 409 invalidState  
**And** in none of these cases is the description published

**AC6 (corner)**  
Traces to: OB-R10, AD-14, m21  
**Given** participant P has status OFFBOARDED and a resource description of P has status revoked in the Catalogue  
**When** anyone asks the Catalogue to make that description active again (a status change or a new version)  
**Then** the Catalogue refuses with 409 Conflict and problem type urn:problem-type:simpl:catalogue:invalidState, and the description stays revoked
