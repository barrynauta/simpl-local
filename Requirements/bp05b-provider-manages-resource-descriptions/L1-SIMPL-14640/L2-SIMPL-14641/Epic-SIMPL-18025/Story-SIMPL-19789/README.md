<!--
key: SIMPL-19789
type: Story
summary: "[API] The Governance Authority revokes a Resource Description (Query Mapper)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-18025]
created: 2025-10-20
updated: 2026-12-01
-->

# SIMPL-19789 - [API] The Governance Authority revokes a Resource Description (Query Mapper)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14640](../../../README.md) (L1) › [SIMPL-14641](../../README.md) (L2) › [SIMPL-18025](../README.md) (Epic) › SIMPL-19789 (Story)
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
| and | the Provider is authorised with the identity attributes to manage resource descriptions (one of DATA_PROVIDER_PUBLISHER, APP_PROVIDER_PUBLISHER, INFRA_PROVIDER_PUBLISHER) |
| and  | the resource description to be revoked was published by the revoking Provider |
| and  | the resource description is published |
| Then | the resource description is revoked. |
|   |   |
| Scenario | A Provider requests the revocation of a Resource description via API - negative case: not an own resource description |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and  | the resource description to be revoked was not published by the revoking Provider |
| Then | a message is returned that the Provider is not authorised. |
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
| Scenario | The Governance Authority revokes a resource description - negative case: internal server error |
| When | I, the Governance Authority, receive a request to revoke a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | there is an internal error |
| Then | an error message is returned. |

### Technical information:

- API of the Query Mapper component
- Endpoint defined in \[REDACTED\]
- The resource descriptions published by a Provider contain the provider ID as attribute. This provider ID in the resource description should be compared to the provider ID from the token to establish whether resource description was published by the same provider who wants to revoke it now.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18025 - The Governance Authority revokes a resource description](../README.md) (Epic)

