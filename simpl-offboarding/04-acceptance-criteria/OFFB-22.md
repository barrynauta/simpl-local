# OFFB-22: [API] Catalogue refuses to publish or approve a resource description of a participant that is not Active
- Status: Draft
- Type: Story
- Created: 2026-12-04
- Source: step 3 of the simpl-offboarding experiment (03-user-stories)

## Description and acceptance criteria

**As a**

Governance Authority Representative with role IATTR_M

**I want** to

have the Catalogue read the issuer's status from the Identity Provider when a resource description is published or approved, and refuse with 409 invalidState when the issuer is not ACTIVE, also for a description already submitted and waiting for my approval

**So that**

drafts of an offboarded participant can never be published or activated.

Note: The Catalogue finds the Identity Provider id of an issuer through the issuer's credential subject, the reverse of the A3 mapping (step 2 I9, added after S8).

Note (step 4, C22): fail closed. The Catalogue refuses with 503 dependencyUnavailable when the issuer's status cannot be read from the Identity Provider, and with 409 invalidState when the issuer maps to no participant.

Traces to: OB-R06, OB-R10, BP-OB.05, AD-14, I3, I9, getParticipant

Acceptance Criteria:

**AC1** (main)
Traces to: OB-R10, BP-OB.05, AD-14, A16, I9
# GIVEN participant P has status OFFBOARDED\
**When** a resource description issued by P is submitted for publication to the Catalogue\
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState\
**And** the description is not published

**AC2** (main)
Traces to: OB-R10, AD-14, A16, I9
# GIVEN a resource description of participant P was submitted and waits for the governance authority's approval\
**And** P has since become OFFBOARDED\
**When** I approve the description\
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState\
**And** the description is not published and stays waiting

**AC3** (main)
Traces to: OB-R07, OB-R10, AD-14
# GIVEN participant P has status OFFBOARDING\
**When** a resource description of P is published or approved\
**Then** the Catalogue answers 409 Conflict with problem type urn:problem-type:simpl:catalogue:invalidState

**AC4** (main)
Traces to: AD-14
# GIVEN participant P has status ACTIVE\
**When** a resource description of P is published or approved\
**Then** the Catalogue handles it as today and does not answer 409 invalidState because of the issuer status

**AC5** (corner)
Traces to: AD-14, I9, S8, getParticipant, C22
# GIVEN participant P became OFFBOARDED one second before a description of P is approved\
**When** the description is approved\
**Then** the Catalogue reads the status of P from the Identity Provider (service token with scope participant:read) at that moment, finding P through the issuer's credential subject, and refuses with 409\
**And** when the Identity Provider cannot be read at that moment, the Catalogue refuses with 503 Service Unavailable and problem type urn:problem-type:simpl:catalogue:dependencyUnavailable\
**And** when the issuer id of the description maps to no participant, the Catalogue refuses with 409 invalidState\
**And** in none of these cases is the description published
