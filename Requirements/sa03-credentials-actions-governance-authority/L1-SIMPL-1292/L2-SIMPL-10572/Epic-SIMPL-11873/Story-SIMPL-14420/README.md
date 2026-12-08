<!--
key: SIMPL-14420
type: Story
summary: "[API] Dataspace Governance Authority retrieves participant's details"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14420 - [API] Dataspace Governance Authority retrieves participant's details

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14420 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Note to testers: this api will also be invokable to APPLICANT role in the SIMPL-15701*

**As a**

user of Dataspace Governance Authority with Tier 2 identity attributes manager (IATTR_M) or Tier 2 authorization operator (NOTARY) roles

**I want to**

via an API, retrieve a participant's details by specifying their unique identifier

**So that**

I can inspect each participant's information before taking administrative actions

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId exists\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 200 OK\
    **AND** the response contains the participant's data:\
    id (UUID) - participant unique identifier in the dataspace,\
    organization (string) - the organization represented by the participant,\
    tierOnePublicKey (PEM format, optional) - the tier 1 public key of the participant,\
    creationTimestamp (timestamp) - participant creation timestamp,\
    updateTimestamp (timestamp) - participant last update timestamp
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the specified specified participantId is not an UUID\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 400 Bad request
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the participant with the specified participantId does not exist\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 404 Not Found
4. **GIVEN** I am an authenticated user without the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants/ {participantId} request\
    **THEN** the API returns HTTP 403 Forbidden
5. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /participants/{participantId} request\
    **THEN** the API returns HTTP 401 Unauthorized

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

