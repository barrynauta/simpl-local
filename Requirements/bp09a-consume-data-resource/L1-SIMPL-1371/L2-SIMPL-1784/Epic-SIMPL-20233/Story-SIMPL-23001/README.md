<!--
key: SIMPL-23001
type: Story
summary: A Provider streams a data resource to a Consumer
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
affected_release: [Minor Release Q3-2026]
parents: [SIMPL-20233]
created: 2026-01-13
updated: 2026-12-01
-->

# SIMPL-23001 - A Provider streams a data resource to a Consumer

> **Trace:** [BP09A · SIMPL-10772](../../../../README.md) (L0) › [SIMPL-1371](../../../README.md) (L1) › [SIMPL-1784](../../README.md) (L2) › [SIMPL-20233](../README.md) (Epic) › SIMPL-23001 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a **Data Provider**

**I want** to stream a dataset to a Consumer through the data streaming capability

**So that** the Consumer can receive data updates in real-time or near real-time under agreed contract terms

##### **Acceptance Criterion**

AC1:

#### Scenario: Consumer obtains streaming access information

**Given** a Provider has published in the catalogue a resource description for a data resource with a streaming data sharing method

**And** a valid usage contract exists between the Provider and the Consumer

**When** the Consumer requests access to consume the streaming data resource

**Then** the Consumer receives the connection details and access credentials required to access the streaming data resource from the Provider

AC2:

#### Scenario: Consumer consumes streamed data updates

**Given** the Consumer has received valid connection details and access credentials for the streaming data resource

**And** the dataset updates are available through the streaming data resource by the Provider

**When** the Consumer connects to the streaming data resource

**Then** the Consumer receives the streamed dataset updates

AC3:

#### Scenario: Consumer retrieves failed streaming session status

**Given** the Consumer has established access to the streaming data resource

**And** the streaming session status is available to the Consumer

**When** the Consumer cannot access or consume the streaming data resource during the consumption period

**Then** the Provider marks the streaming session status as FAILED

**And** the Consumer can retrieve the streaming session status

AC4:

#### Scenario: Consumer re-establishes streaming access

**Given** the streaming session status is FAILED

**When** the Consumer requests re-establishment of streaming access

**Then** the Provider re-validates the contract and access conditions

**And** the Consumer receives the renewed connection details and access credentials required to access the streaming data resource from the Provider

**And** the Consumer can reconnect to the streaming data resource

---

##### **Technical Implementation (Kafka-based streaming)**

The data streaming capability may be implemented using Apache Kafka as the underlying event streaming technology.

Technical characteristics include:

- Data is published by the Provider to dedicated Kafka topics associated with the streamable dataset.
- The Consumer application consumes the data stream directly from the Kafka topic using access details provided through the Connector Control Plane.
- Contract validation, authentication, and access provisioning occur prior to topic access, while contract and policy conditions may be continuously validated during active streaming sessions.
- Stream status information may be exposed via a Status API.
- Failure scenarios include technical interruptions (e.g., topic unavailability, broker outage, network disruption) or contractual state changes (e.g., contract expiry or revocation).
- Stream restart requires re-validation of subscription and contract state.

Details: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20233 - A Provider streams a data resource to a Consumer](../README.md) (Epic)

