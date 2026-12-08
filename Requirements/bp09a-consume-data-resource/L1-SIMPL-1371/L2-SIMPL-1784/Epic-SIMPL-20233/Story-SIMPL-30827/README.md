<!--
key: SIMPL-30827
type: Story
summary: "[UI] Implement Kafka Transfer Information Visualization for Data Streaming Assets"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-20233]
created: 2026-07-27
updated: 2026-12-01
-->

# SIMPL-30827 - [UI] Implement Kafka Transfer Information Visualization for Data Streaming Assets

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-20233](../README.md) (Epic) › SIMPL-30827 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer User,

**I want to** view the broker connection details associated with a completed data-streaming transfer

**so that** I can configure my client and consume the data stream provided by the asset owner.

##### Description

Implement the frontend functionality that allows users to retrieve and visualize Kafka connection information for assets consumed in **data-streaming** mode.

For completed data-streaming consumption requests, the Catalogue UI shall allow consumers to visualize the transfer connection information.

The user shall be able to select a dedicated **"Visualize Transfer Info"** action associated with the transfer process.

Upon selecting this action, the Catalogue UI shall invoke the dedicated API exposed by the **contract-consumption-be** component to retrieve the Kafka broker connection information associated with the transfer process.

The retrieved information shall be displayed as detail of the transfer process, allowing the user to access all the parameters required to connect to the Kafka broker and consume the streaming data.

##### Acceptance Criteria

##### AC1 – Availability of transfer information action

**Given** a consumer has initiated a transfer process for a data-streaming asset

**When** the transfer process has been successfully established and the transfer information is available

**Then** the **"Visualize Transfer Info"** action is displayed to the consumer.

##### AC2 – Visualization of connection details

**Given** the transfer information is available for a data-streaming transfer

**When** the consumer selects **"Visualize Transfer Info"**

**Then** the connection information required to access the data stream is displayed (**bootstrap servers, security protocol, topic, authorization token**).

##### AC3 – Availability only for data-streaming assets

**Given** the consumer has initiated a transfer process for a non-data-streaming asset

**When** the transfer details are displayed

**Then** the **"Visualize Transfer Info"** action is not available.

##### AC4 – Failure while retrieving connection information

**Given** the consumer selects **"Visualize Transfer Info"**

**When** the connection information cannot be retrieved (e.g. API error or empty response)

**Then** the Catalogue UI shall display an informative error message stating that the transfer information is currently unavailable and no connection details shall be shown.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20233 - A Provider streams a data resource to a Consumer](../README.md) (Epic)

