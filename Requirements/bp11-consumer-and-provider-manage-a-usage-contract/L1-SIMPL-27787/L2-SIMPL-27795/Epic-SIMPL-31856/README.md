<!--
key: SIMPL-31856
type: Epic
summary: A Provider renews the access credentials for the reactivated infrastructure resource and sends an output message to the Consumer
status: Defined
priority: Low
epic_name: A Provider renews the access credentials for the reactivated infrastructure resource and sends an output message to the Consumer
requirement_type: [Functional]
parents: [SIMPL-27795]
created: 2026-08-18
updated: 2026-12-04
-->

# SIMPL-31856 - A Provider renews the access credentials for the reactivated infrastructure resource and sends an output message to the Consumer

> **Trace:** [BP11 · SIMPL-27777](../../../README.md) (L0) › [SIMPL-27787](../../README.md) (L1) › [SIMPL-27795](../README.md) (L2) › SIMPL-31856 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider renews the access credentials for the reactivated infrastructure resource and sends an output message to the Consumer**

<!-- field: description -->
## Description

**As a** Provider

**I want to** renew the access credentials for the reactivated infrastructure resource and send an output message to the Consumer with instructions on how to access to the infrastructure resource

**so that** the Consumer can access and use the reactivated infrastructure resource

**Acceptance Criteria**

**Given** a suspended usage contract

**When** the Provider reactivates the usage contract

**Then** the Provider renews the access credentials of the infrastructure resource

**And** creates and sends an output message to the Consumer with instructions on how to access to the infrastructure resource with the renewed credentials using the contact details provided in the reactivation request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27795 -  A Provider reactivates a suspended usage contract](../README.md) (L2 Requirement)

