<!--
key: SIMPL-19892
type: Story
summary: "[API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19575]
created: 2025-10-23
updated: 2026-12-01
-->

# SIMPL-19892 - [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-19892 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-3991*

*The improvement consists of implementing the v2 endpoint for this functionality. API Definition task: SIMPL-19005*

---

**As a**

Participant user of the Tier 1 user and role manager role (T1UAR_M)

**I want to**

via an API, retrieve a paginated and filterable list of the roles defined in my participant's Agent

**So that**

I can view any roles's information

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles request with optional filters (code, id, name, enabled, predefined)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles with:\
       id (UUID) - role unique identifier in the participant's agent,\
       code (string) - unique code identifying the role,\
       *name (string) - human readable name of the role \*\*,*\
       description (string) - human readable description of the role,\
       *build-in (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
       *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified a search filter\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles that match the filter criteria
3. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified a search filter\
    **AND** the filter does not match any role\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. **GIVEN** I am an authenticated user with T1UAR_M role\
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified code descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of roles sorted by code descending/ascending
5. **GIVEN** I am an authenticated user with T1UAR_M role\
    **AND** the request is invalid\
    **WHEN** I send a GET /tier1/v2/roles\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/roles\
    **THEN** I receive a 401 Unauthorized response
7. **GIVEN** I am an authenticated without T1UAR_M role\
    **WHEN** I request GET /tier1/v2/roles\
    **THEN** I receive a 403 Forbidden response

*\* The implementation of the enable/disable and build-in functionalities have been postponed and will be managed in a dedicated user story.*

*\*\* The 'name' element will contain the same value as the 'code' element. The actual implementation will be handled in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

