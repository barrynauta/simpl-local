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

Acceptance criteria: to be written in step 4.
