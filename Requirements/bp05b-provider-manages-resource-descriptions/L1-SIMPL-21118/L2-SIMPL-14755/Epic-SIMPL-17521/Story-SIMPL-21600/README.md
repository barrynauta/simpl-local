<!--
key: SIMPL-21600
type: Story
summary: "[BE] A Provider notifies Consumers about a new version of a Resource description"
status: DevTeam PBI blocked
priority: Low
parents: [SIMPL-17521]
created: 2025-12-01
updated: 2026-12-02
-->

# SIMPL-21600 - [BE] A Provider notifies Consumers about a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-21118](../../../README.md) (L1) › [SIMPL-14755](../../README.md) (L2) › [SIMPL-17521](../README.md) (Epic) › SIMPL-21600 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a |  Provider |
| I want | to notify the Consumers of a resource about a published new version of a Resource description |
| so that | so that Consumers can decide if any actions are required based on this new version. |

#### Acceptance Criteria

##### AC1 – Provider notifies Consumers about a new version of a Resource Description

**Given** I, as a Provider, have requested the publication of a new version of a Resource Description

**When** the publication of the new version of the Resource Description is successful

**Then** the system retrieves the Consumers having an active contract associated with previous version of the Resource Description

**And** a notification is sent to those Consumers informing them that a new version of the Resource Description has been published.

##### AC2 – Publication of a new version is not successful

**Given** I, as a Provider, have requested the publication of a new version of a Resource Description

**When** the publication of the new version of the Resource Description fails

**Then** no notification is sent to any Consumer

**And** the notification process is not triggered.

#### Technical Details

The list of Consumers to be notified shall be retrieved from the Contract Management component by invoking the **`/agreements/search`** API exposed by Contract Manager (\[https://code.europa.eu/simpl/simpl-open/governance/contract-management/contract-lifecycle-management/contract-manager/contract-manager-be/-/blob/main/openapi/openapi3-v1.yaml?ref_type=heads\]).

Only Consumers having an **active contract** associated with a previous version of the Resource Description shall be considered eligible recipients for the notification.

Once the list of eligible Consumers has been retrieved, the notification email shall be sent through the **Notification Service**.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17521 - A Provider notifies Consumers about a new version of a Resource description](../README.md) (Epic)

