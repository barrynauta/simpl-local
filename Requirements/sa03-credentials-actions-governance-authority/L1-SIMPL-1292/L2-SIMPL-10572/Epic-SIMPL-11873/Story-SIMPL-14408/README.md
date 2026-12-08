<!--
key: SIMPL-14408
type: Story
summary: "[API] Dataspace Governance Authority retrieves the list of dataspace participants"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-18
updated: 2026-12-01
-->

# SIMPL-14408 - [API] Dataspace Governance Authority retrieves the list of dataspace participants

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14408 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user of Dataspace Governance Authority with Tier 2 identity attributes manager (IATTR_M) or Tier 2 authorization operator (NOTARY) roles

**I want to**

via an API, retrieve a paginated and filterable list of registered participants

**So that**

I can view any dataspace participant's information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I send a GET /participants request with optional filters (organization, creationTimestampFrom, creationTimestampTo)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of participants with:\
    id (UUID) - participant unique identifier in the dataspace,\
    organization (string) - the organization represented by the participant,\
    tierOnePublicKey (PEM format, optional) - the tier 1 public key of the participant,\
    creationTimestamp (timestamp) - participant creation timestamp,\
    updateTimestamp (timestamp) - participant last update timestamp\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I call GET /participants\
    **AND** I specified a search filter\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of participants that match the filter criteria
3. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I call GET /participants\
    **AND** I specified a search filter\
    **AND** the filter does not match any participant\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **WHEN** I call GET /participants\
    **AND** I specified creationTimestamp descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of participants sorted by creationTimestamp descending/ascending
5. **GIVEN** I am an authenticated user with the NOTARY or IATTR_M roles\
    **AND** the filter contains values of an invalid type (e.g., numeric organization, malformed timestamp)\
    **WHEN** I call GET /participants\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I request GET /participants\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated without NOTARY or IATTR_M roles\
    **WHEN** I request GET /participants\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

