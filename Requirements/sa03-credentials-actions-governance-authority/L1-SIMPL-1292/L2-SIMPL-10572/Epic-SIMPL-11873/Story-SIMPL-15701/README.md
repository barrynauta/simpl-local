<!--
key: SIMPL-15701
type: Story
summary: "[API] Dataspace Governance Authority and Applicant users retrieves participant's details"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-07-16
updated: 2026-12-01
-->

# SIMPL-15701 - [API] Dataspace Governance Authority and Applicant users retrieves participant's details

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-15701 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story replaces and supersedes SIMPL-14420. It updates the access logic for the GET /participants/{participantId} endpoint to also allow users with the APPLICANT role to retrieve details of their own participant. The logic ensures that APPLICANT users can only query the participant they onboarded, while users with NOTARY and IATTR_M roles retain their broader access permissions.*

**As a**

user of the Dataspace Governance Authority with the Tier 2 identity attributes manager (IATTR_M), Tier 2 authorization operator (NOTARY), or APPLICANT role

**I want to**

via an API, retrieve a participant's details by specifying their unique identifier

**So that**

I can inspect the participant's information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY, IATTR_M or APPLICANT roles\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the participant's data:
    1. id (UUID) - participant unique identifier in the dataspace,
    2. organization (string) - the organization represented by the participant,
    3. tierOnePublicKey (PEM format, optional) - the tier 1 public key of the participant,
    4. creationTimestamp (timestamp) - participant creation timestamp,
    5. updateTimestamp (timestamp) - participant last update timestamp
2. **GIVEN** I am an authenticated user with the NOTARY, IATTR_M or APPLICANT roles\
    **AND** the specified specified participantId is not an UUID\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 400 Bad request
3. **GIVEN** I am an authenticated user with the NOTARY, IATTR_M or APPLICANT roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user without the NOTARY, IATTR_M or APPLICANT roles\
    **WHEN** I send a GET /participants/ {participantId} request\
    **THEN** the API returns HTTP 403 Forbidden
5. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** I am not the APPLICANT user associated with that participant\
    **WHEN** I send a GET /participants/{participantId}request\
    **THEN** the API returns HTTP 403 Forbidden
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

