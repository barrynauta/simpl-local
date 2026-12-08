<!--
key: SIMPL-20233
type: Epic
summary: A Provider streams a data resource to a Consumer
status: In Progress
priority: Low
epic_name: A Provider streams a data resource to a Consumer
requirement_type: [Functional]
parents: [SIMPL-1784]
children: [SIMPL-23001, SIMPL-30824, SIMPL-30825, SIMPL-30827]
created: 2025-11-03
updated: 2026-12-03
-->

# SIMPL-20233 - A Provider streams a data resource to a Consumer

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-1371](../../README.md) (L1) › [SIMPL-1784](../README.md) (L2) › SIMPL-20233 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider streams a data resource to a Consumer**

<!-- field: description -->
## Description

As a **Data Provider**,

**I want to** periodically or continuously stream data to a Data Consumer based on an established contract,

**so that** the Consumer can receive real-time or near real-time data updates  under agreed contract terms.

**Acceptance Criteria:**

**Scenario:** A Data Provider streams data to Consumer based on an established contract.

- **Given** the Provider has published in the catalogue a resource description for a streamable dataset,\
  **and** a valid usage contract exists between the Provider and the Consumer,\
  **and** the Consumer presents valid authentication credentials,
- **When** Consumer subscribes to the data stream related to that resource description,
- **Then** the Data Provider must initiate continuous or periodic streaming of small data chunks to the Data Consumer**.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1784 - A Provider transfers a data resource to a Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-23001 - A Provider streams a data resource to a Consumer](Story-SIMPL-23001/README.md) (Story)
- 🔗 [SIMPL-30824 - \[API\] Retrieve Kafka broker information for Data Streaming (contract-consumption-be)](Story-SIMPL-30824/README.md) (Story)
- 🔗 [SIMPL-30825 - \[API\] Retrieve Kafka broker information for Data Streaming (edc-connector-adapter-be)](Story-SIMPL-30825/README.md) (Story)
- 🔗 [SIMPL-30827 - \[UI\] Implement Kafka Transfer Information Visualization for Data Streaming Assets](Story-SIMPL-30827/README.md) (Story)

