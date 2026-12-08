<!--
key: SIMPL-31386
type: Story
summary: "[API] Provider retrieves the details of a usage policy template"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
components: [Data Space Connector, EDC Connector]
parents: [SIMPL-960]
created: 2026-08-10
updated: 2026-12-01
-->

# SIMPL-31386 - [API] Provider retrieves the details of a usage policy template

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14734](../../README.md) (L2) › [SIMPL-960](../README.md) (Epic) › SIMPL-31386 (Story)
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
| I want | to retrieve the details of a usage-policy template |
| So that | I can use the template when defining a usage policy |

### Acceptance criteria

#### Provider retrieves a usage-policy template

| | |
| --- | --- |
| Given | I am authenticated as a Provider authorised to manage Resource Descriptions |
| And | a usage-policy template exists with the requested identifier |
| When | I request that template through the detailed policy-template API |
| Then | the service responds with `200 OK` |
| And | returns the template details needed to display and complete the template |

#### Unauthenticated client is rejected

| | |
| --- | --- |
| Given | I am not authenticated |
| When | I request a usage-policy template |
| Then | the service responds with `401 Unauthorized` |
| And | returns no template |

#### Unauthorised client is rejected

| | |
| --- | --- |
| Given | I am authenticated but not authorised to manage Resource Descriptions |
| When | I request a usage-policy template |
| Then | the service responds with `403 Forbidden` |
| And | returns no template |

#### Requested template does not exist

| | |
| --- | --- |
| Given | I am authenticated as a Provider authorised to manage Resource Descriptions |
| When | I request a usage-policy template using an unknown identifier |
| Then | the service responds with `404 Not Found` |

### Technical details

- This is a read-only operation in the shared policy-template API defined in SIMPL-31345.
- The same API is used for access and usage templates, with filtering by policy type.
- All usage-policy templates can be retrieved by their stable identifier; visibility is not Provider-specific.
- Usage-policy templates do not use connector access-enforcement scopes.
- The direct OpenAPI operation link will be added to this story when it is available.

### Additional notes

- Shared API definition: SIMPL-31345
- Usage-template list: SIMPL-31385
- AI implementation approach: SIMPL-32078
- Policy Definition
- [W3C ODRL Information Model](https://www.w3.org/TR/odrl-model/)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-960 - A Provider is supported in defining a usage policy by using a policy template via API](../README.md) (Epic)

