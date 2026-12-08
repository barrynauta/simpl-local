<!--
key: SIMPL-17307
type: Story
summary: "[API] Participant retrieves the list of dataspace identity attributes"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
components: [IAA]
parents: [SIMPL-19583]
created: 2025-08-21
updated: 2026-12-01
-->

# SIMPL-17307 - [API] Participant retrieves the list of dataspace identity attributes

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-17307 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story outlines the adaptation and migration of the v1 API implementation to v2, based on guidelines derived from the API definition tasks. Linked to this, there are the API definition tasks that explain what this API will substitute.*

**As a**

participant user with Tier 1 user & role manager (T1UAR_M) role

**I want to**

via an API, retrieve the list of all identity attributes defined by the dataspace governance authority

**So that**

I can view the identity attributes available in the dataspace

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the role T1UAR_M\
    **WHEN** I send a GET /identityAttributes request\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of identity attributes where each item contains:\
    *code*: the unique code of the attribute\
    *name*: the human-readable name of the  attribute\
    *description:* human-readable description\
    *assignableToRoles*: whether it can be assigned to roles\
    *enabled:* whether it is enabled\
    *creationTimestamp*: the attribute creation timestamp\
    *updateTimestamp:* the last update timestamp\
    *right:* whether this attribute represents a legal right\
    *builtIn*: whether this attribute is built-in and immutable\
    **AND** pagination information: self, page, pageSize, total, and navigation URIs first, last, prev, next
2. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I call GET /identityAttributes\
    **AND** I specify one or more filter parameters (code, name, assignableToRoles, enabled)\
    **THEN** I receive a 200 OK response\
    **AND** the returned items match the filter criteria
3. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I call GET /identityAttributes\
    **AND** my filter does not match any identity attribute\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty item list
4. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **AND** I provide pagination parameters (page, pageSize)\
    **WHEN** I call GET /identityAttributes\
    **THEN** the response reflects the requested slice of results and includes navigation links (first, last, prev, next) consistent with the pagination state
5. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **AND** I provide one or more invalid filter or pagination values (e.g., non-boolean for enabled/assignableToRoles, malformed timestamps, non-integer page/pageSize)\
    **WHEN** I call GET /identityAttributes\
    **THEN** I receive a 400 Bad Request response\
    **AND** the response includes the reason behind the error
6. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **AND** my agent credentials are not installed\
    **WHEN** I call GET /identityAttributes\
    **THEN** I receive a 422 Unprocessable Entity response
7. **GIVEN** I am an unauthenticated caller\
    **WHEN** I request GET /identityAttributes\
    **THEN** I receive a 401 Unauthorized response
8. **GIVEN** I am an authenticated user without the roles T1UAR_M\
    **WHEN** I request GET /identityAttributes\
    **THEN** I receive a 403 Forbidden response

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

