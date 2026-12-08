<!--
key: SIMPL-19785
type: Story
summary: "[API] Provider requests the revocation of a Resource description via API (SD tooling)"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-9764]
created: 2025-10-20
updated: 2026-12-01
-->

# SIMPL-19785 - [API] Provider requests the revocation of a Resource description via API (SD tooling)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14699](../../../README.md) (L1) › [SIMPL-14639](../../README.md) (L2) › [SIMPL-9764](../README.md) (Epic) › SIMPL-19785 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to be able to revoke a Resource description via API |
| so that | the Resource description cannot be used any more. |

### Acceptance criteria

| Scenario | A Provider requests the revocation of a Resource description via API - positive case |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke a Resource description |
| then | a revocation request is sent to the Governance authority. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - not an own resource description |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke a resource description that is not published by me |
| then | a message is returned that I am not authorised. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - not existing resource description |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke an inexistent resource description |
| then | a message is returned that the resource description cannot be found. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - bad request |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke a Resource description but using an invalid resource description ID |
| then | a message is returned that the request is bad. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - wrong role |
| Given | I am authenticated as a Provider |
| and | I do **not** have a role authorising the management of Resource descriptions |
| when | I want to revoke a Resource description |
| then | a message is returned that I am not authorised. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - internal server error |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of Resource descriptions |
| when | I want to revoke a Resource description |
| and | there is an internal error |
| then | a message is returned that the request cannot be fulfilled. |

### Technical information

- API of the SD tooling component.
- Endpoint defined in \[REDACTED\] POST [/resourceDescriptions/{resourceDescriptionId}/revoke](https://code.europa.eu/-/sandbox/swagger#/Resource%20Description/revokeResourceDescription)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-9764 - A Provider requests the revocation of a resource description via UI or API](../README.md) (Epic)

