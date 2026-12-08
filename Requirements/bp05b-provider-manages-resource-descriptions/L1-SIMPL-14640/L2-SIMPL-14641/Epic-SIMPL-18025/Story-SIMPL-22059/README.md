<!--
key: SIMPL-22059
type: Story
summary: "[API] The Governance Authority revokes a Resource Description (Catalogue)"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "No"
parents: [SIMPL-18025]
created: 2025-12-09
updated: 2026-12-01
-->

# SIMPL-22059 - [API] The Governance Authority revokes a Resource Description (Catalogue)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14640](../../../README.md) (L1) › [SIMPL-14641](../../README.md) (L2) › [SIMPL-18025](../README.md) (Epic) › SIMPL-22059 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to revoke a resource description upon request of a provider |
| so that | the Provider can manage their resource descriptions. |

### Acceptance criteria

| Scenario | The Governance Authority revokes a resource description - positive case |
| --- | --- |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and  | the resource description is published |
| Then | the resource description is revoked. |
|   |   |
| Scenario | The Governance Authority revokes a resource description - negative case: resource description not in published status |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and  | the resource description exists but is not published |
| Then | the resource description is not revoked |
| and | an error message is returned. |
|   |   |
| Scenario | The Governance Authority revokes a resource description - negative case: resource description not existing |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and  | the resource description does not exist |
| Then | an error message is returned. |
|   |   |
| Scenario | The Governance Authority revokes a resource description - negative case: insufficient permission |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is not authorised with the identity attributes to manage resource descriptions |
| Then | an error message is returned. |
|   |   |
| Scenario | The Governance Authority revokes a resource description - bad request |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | the request is invalid |
| Then | an error message is returned. |
| — | — |
| Scenario | The Governance Authority revokes a resource description - negative case: internal server error |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | there is an internal error |
| Then | an error message is returned. |

### Technical information

- Endpoint defined in SIMPL-22587 \[API definition\] API to request the revocation of a resource description (Catalogue)
- Change from using the resource description hash to using the ID.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18025 - The Governance Authority revokes a resource description](../README.md) (Epic)

