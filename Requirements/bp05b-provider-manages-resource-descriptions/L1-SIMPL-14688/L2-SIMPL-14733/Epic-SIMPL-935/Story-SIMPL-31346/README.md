<!--
key: SIMPL-31346
type: Story
summary: "[API] Provider retrieves the list of access policy templates"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Data Space Connector, EDC Connector]
parents: [SIMPL-935]
created: 2026-08-10
updated: 2026-12-01
-->

# SIMPL-31346 - [API] Provider retrieves the list of access policy templates

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14733](../../README.md) (L2) › [SIMPL-935](../README.md) (Epic) › SIMPL-31346 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Story card

| | |
| --- | --- |
| As | an authorised Provider managing Resource Descriptions |
| I want | to retrieve the installed access-policy templates through the policy-template API |
| So that | I can select a template when adding an access policy to a Resource Description |

### Acceptance criteria

#### Provider retrieves the access-policy templates

| | |
| --- | --- |
| Given | I am authenticated as a Provider with the required role |
| When | I request the installed policy templates using the access-policy filter |
| Then | the service responds with `200 OK` |
| And | returns every installed access-policy template |
| And | each item contains a stable identifier, name, and description |

#### No access-policy templates are installed

| | |
| --- | --- |
| Given | I am authenticated as a Provider with the required role |
| And | no access-policy templates are installed |
| When | I request the installed policy templates using the access-policy filter |
| Then | the service responds with `200 OK` |
| And | returns an empty array `[]` |

#### Unauthenticated client is rejected

| | |
| --- | --- |
| Given | I am not authenticated |
| When | I request the installed policy templates using the access-policy filter |
| Then | the service responds with `401 Unauthorized` |
| And | returns no templates |

#### Provider without the required role is rejected

| | |
| --- | --- |
| Given | I am authenticated without a role that allows me to manage Resource Descriptions |
| When | I request the installed policy templates using the access-policy filter |
| Then | the service responds with `403 Forbidden` |
| And | returns no templates |

### Technical details

- This is a read-only operation in the shared policy-template API defined by SIMPL-31345.
- Access and usage templates use the same API and are distinguished through policy-type filtering.
- The access filter returns every installed access-policy template; visibility is not Provider-specific.
- Each list item contains the summary information defined by the OpenAPI contract.
- The stable identifier is used by SIMPL-31347 to retrieve the full template descriptor.
- Responses are structured JSON and follow the authentication, authorisation, and RFC 9457 error rules defined in SIMPL-31345.
- The direct OpenAPI operation link will be added when the AI Approach implementation produces the artifact.

### Additional documentation

- Access-policy templates API — SIMPL-31345
- Access-policy template details — SIMPL-31347
- Policy Definition
- [W3C ODRL Information Model](https://www.w3.org/TR/odrl-model/)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-935 - A Provider is supported in defining an access policy by a using policy template via API](../README.md) (Epic)

