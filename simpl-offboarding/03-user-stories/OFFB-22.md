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

Acceptance criteria: to be written in step 4.
