<!--
key: SIMPL-22586
type: Story
summary: "[UI] Inform end user (provider) about successful revocation"
status: PBI Defined
priority: Low
parents: [SIMPL-18026]
created: 2025-12-18
updated: 2026-12-02
-->

# SIMPL-22586 - [UI] Inform end user (provider) about successful revocation

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-21117](../../../README.md) (L1) › [SIMPL-14642](../../README.md) (L2) › [SIMPL-18026](../README.md) (Epic) › SIMPL-22586 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | a Provider |
| I want | to notify Consumers about the revocation of a resource description |
| So that | they can react on this. |

### Acceptance criteria

| Scenario | The Provider notifies Consumers - revokes a resource description - positive case |
| --- | --- |
| Given | I am a Provider |
| and | I'm authorized to manage resource descriptions  |
| When | I revoke an own resource description via UI |
| and | the revocation of the resource description is successful |
| Then | Simpl-Open send an email to Consumers with an active contract of the resource description about the revocation of the resource description. |

| Scenario | The Provider notifies Consumers - revokes a resource description - negative case: revocation is not successful |
| --- | --- |
| Given | I am a Provider |
| and | I'm authorized to manage resource descriptions  |
| When | I revoke an own resource description via UI |
| and | the revocation of the resource description is not successful |
| and | and an error message is returned via UI |
| Then | Simpl-Open does not send an email to Consumers with an active contract of the resource description about the revocation of the resource description. |

| Scenario | The Provider notifies Consumers - revokes a resource description - negative case: internal server error |
| --- | --- |
| Given | I am a Provider |
| and | I'm authorized to manage resource descriptions  |
| When | I revoke a resource description via UI |
| and | there is an internal error |
| and | and an error message is returned via UI |
| Then | Simpl-Open does not send an email to Consumers with an active contract of the resource description about the revocation of the resource description. |

### Technical details

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-18026 - A Provider notifies Consumers about the revocation of a resource description](../README.md) (Epic)

