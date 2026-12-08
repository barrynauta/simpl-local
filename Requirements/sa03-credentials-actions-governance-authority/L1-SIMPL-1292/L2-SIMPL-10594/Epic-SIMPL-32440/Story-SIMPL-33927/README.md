<!--
key: SIMPL-33927
type: Story
summary: "[API] Participant issues a verifiable presentation (Auth provider GET /tier1/v2/verifiablePresentation)"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32440]
created: 2026-09-25
updated: 2026-12-01
-->

# SIMPL-33927 - [API] Participant issues a verifiable presentation (Auth provider GET /tier1/v2/verifiablePresentation)

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-32440](../README.md) (Epic) › SIMPL-33927 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

dataspace agent component

**I want to**

via API, retrieve the participant’s Verifiable Presentation from the Authentication Provider

**so that**

I can use it in the Tier 2 exchanges with another participant.

**Acceptance criteria**

1. **GIVEN** the Authentication Provider has no cached Bitstring Status Lists, ParticipantCredential, or Verifiable Presentation for the participant\
    **AND** the Authority can provide the suspension, revocation, and refresh Bitstring Status Lists and a valid ParticipantCredential\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider downloads and caches the Bitstring Status Lists locally\
    **AND** retrieves and stores the ParticipantCredential from the Authority through the dedicated credential refresh flow (described in SIMPL-33289 and SIMPL-33290)\
    **AND** checks the ParticipantCredential status against the downloaded Bitstring Status Lists\
    **AND** creates and caches a Verifiable Presentation containing the valid ParticipantCredential (whose schema is described in SIMPL-33263)\
    **AND** returns `200 OK` with that Verifiable Presentation in the response body.
2. **GIVEN** an initial call with empty caches, as described in criterion 1, has returned a Verifiable Presentation and populated the caches\
    **AND** the ParticipantCredential passes the status checks against the local suspension, revocation, and refresh Bitstring Status Lists\
    **AND** the status lists do not require an update\
    **AND** the credential is not marked for refresh in the dedicated Bitstring Status List\
    **AND** the cached Verifiable Presentation is still valid\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider returns `200 OK` with the cached Verifiable Presentation in the response body\
    **AND** the returned Verifiable Presentation is identical to the one returned by the initial call.
3. **GIVEN** the credential is marked for refresh in the dedicated Bitstring Status List\
    **AND** the ParticipantCredential is not revoked\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **AND** the Authority successfully provides the refreshed ParticipantCredential through the dedicated refresh flow\
    **THEN** the Authentication Provider creates a Verifiable Presentation from the refreshed ParticipantCredential\
    **AND** caches the new Verifiable Presentation\
    **AND** returns `200 OK` with that presentation in the response body.
4. **GIVEN** the ParticipantCredential is suspended and is not revoked\
    **AND** the credential is marked for refresh in the dedicated Bitstring Status List\
    **AND** the Authority can successfully provide the refreshed ParticipantCredential\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider requests and retrieves a refreshed ParticipantCredential from the Authority through the dedicated refresh flow\
    **AND** creates and caches a new Verifiable Presentation from the refreshed ParticipantCredential\
    **AND** returns `200 OK` with the new Verifiable Presentation in the response body.
5. **GIVEN** the ParticipantCredential is suspended\
    **AND** the credential is not marked for refresh in the dedicated Bitstring Status List\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider returns `409 Conflict`\
    **AND** the response body uses `application/problem+json` with `type` set to `urn:problem-type:simpl:participantCredentialSuspended`\
    **AND** `title` is `ParticipantCredential suspended`\
    **AND** `detail` is `ParticipantCredential <participantCredentialId> is suspended`, where `<participantCredentialId>` is replaced with the affected ParticipantCredential's identifier.
6. **GIVEN** the ParticipantCredential is revoked\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider returns `409 Conflict`\
    **AND** the response body uses `application/problem+json` with `type` set to `urn:problem-type:simpl:participantCredentialRevoked`\
    **AND** `title` is `ParticipantCredential revoked`\
    **AND** `detail` is `ParticipantCredential <participantCredentialId> is revoked`, where `<participantCredentialId>` is replaced with the affected ParticipantCredential's identifier\
    **AND** does not return a Verifiable Presentation.
7. **GIVEN** a required status-list update or ParticipantCredential refresh cannot be completed because the Authority is unavailable\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider returns `504 Gateway Timeout`\
    **AND** the response body uses `application/problem+json` with `status` set to `504`\
    **AND** if the status-list update failed, `type` is `urn:problem-type:simpl:statusListsAuthorityUnavailable`\
    **AND** in that case `title` is `Authority unavailable for status-list update`\
    **AND** `detail` is `The Authority is unavailable while retrieving the required Bitstring Status Lists; no Verifiable Presentation can be returned.`\
    **AND** if the ParticipantCredential refresh (or initial issue in brownfield scenarios) failed, `type` is `urn:problem-type:simpl:credentialRefreshAuthorityUnavailable`\
    **AND** in that case `title` is `Authority unavailable for credential refresh`\
    **AND** `detail` is `The Authority is unavailable while refreshing the local participant's ParticipantCredential; no Verifiable Presentation can be returned.`\
    **AND** does not return a Verifiable Presentation.
8. **GIVEN** the participant has not completed onboarding\
    **AND** the participant has no active certificate credential\
    **WHEN** the internal dataspace agent component calls `GET /tier1/v2/verifiablePresentation`\
    **THEN** the Authentication Provider returns `422 Unprocessable Entity`\
    **AND** the response body uses `application/problem+json` with `status` set to `422`\
    **AND** `type` is `urn:problem-type:simpl:onboardingIncomplete`\
    **AND** `title` is `Participant onboarding incomplete`\
    **AND** `detail` is `The local participant has not completed onboarding and has no active certificate credential; no Verifiable Presentation can be returned.`\
    **AND** does not return a Verifiable Presentation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32440 - Participant requests and installs new credentials (Extension)](../README.md) (Epic)

