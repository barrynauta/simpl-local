<!--
key: SIMPL-21648
type: Story
summary: "[API] The Governance authority provides the version history of a resource description via API (Query mapper)"
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-13658]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21648 - [API] The Governance authority provides the version history of a resource description via API (Query mapper)

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12904](../../README.md) (L2) › [SIMPL-13658](../README.md) (Epic) › SIMPL-21648 (Story)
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
| I want | to provide the version history of one of a Provider's own resource description upon request via API |
| so that | they can review it and decide if any action should be taken. |

### Acceptance criteria

| Scenario | The Governance authority provides the version history of a resource description via API - positive case |
| --- | --- |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | the resource description was published by the requesting Provider |
| then |  the version history of this resource description is returned. |
|   |   |
| Scenario | The Governance authority provides the version history of a resource description via API - negative case: unauthorized |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is not authorised with the identity attributes to manage resource descriptions |
| then |  an error message is returned. |
|   |   |
| Scenario | The Governance authority provides the version history of a resource description via API - negative case: not own resource description |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | the resource description was not published by the requesting Provider |
| then |  an error message is returned. |
|   |   |
| Scenario | The Governance authority provides the version history of a resource description via API - negative case: resource description not existing |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | the resource description does not exist |
| then | an error message is returned. |
|   |   |
| Scenario | The Governance authority provides the version history of a resource description via API - negative case: not acceptable |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | the request is invalid |
| then | an error message is returned. |
|   |   |
| Scenario | The Governance authority provides the version history of a resource description via API - negative case: internal server error |
| When | I, the Governance Authority, receive a request for the version history of a resource description |
| and | the Provider is authorised with the identity attributes to manage resource descriptions |
| and | there is an internal server error |
| then | an error message is returned. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13658 - A Provider consults the version history of one of its own resource descriptions](../README.md) (Epic)

