<!--
key: SIMPL-23057
type: Story
summary: "[API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19575]
created: 2026-01-14
updated: 2026-12-01
-->

# SIMPL-23057 - [API] [IMPROVEMENT] Participant retrieves the list of Participant's Agent roles

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-23057 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is an improvement on the development covered by user story SIMPL-19892*

*The improvement consists of changing RBAC configuration to allow any authenticated user to consume the resource. This change is required for the implementation of the Role Request Creation Page (SIMPL-21476)*

*Api Definition task:* \_\[REDACTED\]

*OpenAPI: \[https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/feature/users-roles-v2/simpl-api-iaa/src/main/resources/static/openapi/tier-1/usersroles-tier1-v2.yaml?ref_type=heads\]*

---

**As an**

authenticated user

**I want to**

via an API, retrieve a paginated and filterable list of the roles defined in my participant's Agent

**So that**

I can view any roles's information

**Acceptance Criteria**

1. \[DEPRECATES AC1, AC7 of SIMPL-19892\]\
    **GIVEN** I am an authenticated user\
    **WHEN** I send a GET /tier1/v2/roles request with optional filters (code, id, name, enabled, builtIn)\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles with:\
       id (UUID) - role unique identifier in the participant's agent,\
       code (string) - unique code identifying the role,\
       *name (string) - human readable name of the role \*\*,*\
       description (string) - human readable description of the role,\
       *builtIn (boolean) - flag stating if the role is predefined and therefore cannot be created modified or deleted \**\
       *enabled (boolean) - flag stating if the role is enabled and therefore can be assigned to users \**\
    **AND** pagination metadata: page, pageSize, total, and navigation URIs (first, last, prev, next)
2. \[DEPRECATES AC2, AC7 of SIMPL-19892\]\
    **GIVEN** I am an authenticated user\
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified a search filter\
    **THEN** I receive a 200 OK response\
    **AND** I receive a paginated list of roles that match the filter criteria
3. \[DEPRECATES AC3, AC7 of SIMPL-19892\]\
    **GIVEN** I am an authenticated user \
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified a search filter\
    **AND** the filter does not match any role\
    **THEN** I receive a 200 OK response\
    **AND** I receive an empty paginated list
4. \[DEPRECATES AC4, AC7 of SIMPL-19892\]\
    **GIVEN** I am an authenticated user\
    **WHEN** I send a GET /tier1/v2/roles\
    **AND** I specified code descending/ascending as sorting parameter\
    **THEN** I receive a paginated list of roles sorted by code descending/ascending
5. \[DEPRECATES AC5, AC7 of SIMPL-19892\]\
    **GIVEN** I am an authenticated user\
    **AND** the request is invalid\
    **WHEN** I send a GET /tier1/v2/roles\
    **THEN** I receive a 400 Bad Request
6. **GIVEN** I am an unauthenticated user\
    **WHEN** I send a GET /tier1/v2/roles\
    **THEN** I receive a 401 Unauthorized response

*\* The implementation of the enable/disable and built-in functionalities have been postponed and will be managed in a dedicated user story.*

*\*\* The 'name' element will contain the same value as the 'code' element. The actual implementation will be handled in a dedicated user story.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

