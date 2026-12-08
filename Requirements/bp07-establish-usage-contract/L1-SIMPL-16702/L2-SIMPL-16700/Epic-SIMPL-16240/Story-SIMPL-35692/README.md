<!--
key: SIMPL-35692
type: Story
summary: Contract UI backend will terminate unsigned contract offers after X days
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Contract, Contract Management]
parents: [SIMPL-16240]
created: 2026-10-22
updated: 2026-12-04
-->

# SIMPL-35692 - Contract UI backend will terminate unsigned contract offers after X days

> **Trace:** [BP07 · SIMPL-10770](../../../../README.md) (L0) › [SIMPL-16702](../../../README.md) (L1) › [SIMPL-16700](../../README.md) (L2) › [SIMPL-16240](../README.md) (Epic) › SIMPL-35692 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer

**I want to** terminate all contract offers that are not finalised within the configured timeout (default 7 days)

**So that** stale offers are closed and no longer presented to the user as pending

**Acceptance Criteria:**

**AC1: Scheduler terminates pending offers older than the timeout (Positive scenario)**

**Given** the Consumer has a configured timeout value (default 7 days)

**When** there is a pending contract offer created more than the timeout ago and scheduler is executed

**Then** the contract offer is terminated

**And** the EDC endpoint /signed/{contractNegotiationId}/false is invoked

**And** contract termination process for the Consumer is started on the EDC side

**AC2: Scheduler does not terminate recent offers (Negative scenario)**

**Given** the Consumer has a configured timeout value (default 7 days)

**When** a pending contract offer was created less than the timeout ago and scheduler is executed

**Then** the contract offer is not terminated

**AC3: Scheduler does not terminate finalised contracts (Negative scenario)**

**Given** the Consumer has a configured timeout value (default 7 days)

**When** a contract offer older than the timeout is already finalised and scheduler is executed

**Then** the contract is not changed

**AC4: Terminated offer is visible to the Consumer**

**Given** a contract offer was terminated by the scheduler

**When** the Consumer user opens the contract offers list in the Contract Manager UI or via API

**Then** the offer is shown with status Terminated

**Technical Description:**

A new scheduler will be introduced in the Contract UI backend. It will:

- Execute every day at 01:00 (configurable in application.properties and values.yaml)
- Search for all contract offers in the Pending state that are older than the timeout, counted from the creation date in the Contract UI database (default 7 days, configurable in application.properties and values.yaml)
- For each of them:
  - Mark it as terminated in contract UI database
  - Send a rejection request to the Contract Manager /contractOffers/{contractNegotiationId}/reject, which will propagate to the EDC connector (and will finally cause contract termination)

**References:**

- Business process: BP07 V1.0 – step BP07.06 and Outcomes
- Technical architecture: R17 – Usage contract establishment – Technical Architecture (Timeout timer for contract termination)
- Related task: SIMPL-35693 (Implementation)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16240 - Consumer reviews the usage contract offer](../README.md) (Epic)

