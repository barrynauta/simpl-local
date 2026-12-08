<!--
key: SIMPL-30018
type: Epic
summary: A Provider sets up a VPN tunnel to transfer a data resource to a Consumer based on the predefined VPN configuration
status: In Progress
priority: Low
epic_name: A Provider sets up a VPN tunnel to transfer a data resource to a Consumer based on the predefined VPN configuration
requirement_type: [Functional]
parents: [SIMPL-30017]
created: 2026-07-09
updated: 2026-12-03
-->

# SIMPL-30018 - A Provider sets up a VPN tunnel to transfer a data resource to a Consumer based on the predefined VPN configuration

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-1371](../../README.md) (L1) › [SIMPL-30017](../README.md) (L2) › SIMPL-30018 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider sets up a VPN tunnel to transfer a data resource to a Consumer based on the predefined VPN configuration**

<!-- field: description -->
## Description

**As a** Provider

**I want** to securely transfer a data resource to the Consumer by automatically establishing a VPN tunnel based on the VPN configuration and automatically closing the VPN tunnel after the transfer is completed.

**So that** I can ensure that my data resource is securely transferred to the Consumer.

**Acceptance criteria**

**Given** I am authenticated as a Consumer

**and** I have a role authorising the consumption of data resources

**and** I selected a data resource for initiating the consumption with a data transfer

**and** VPN configuration of the data resource for Agent-to-Agent transfer is set

**When** I initiate the consumption of the data resource

**then** Simpl-Open agent of the Provider automatically sets up a VPN tunnel for data transfer

**and** Simpl-Open agent of the Provider transfers the data resource

**and** Simpl-Open agent of the Provider closes the VPN tunnel when the transfer is completed.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30017 - A Provider sets up a VPN tunnel to transfer a data resource to a Consumer](../README.md) (L2 Requirement)

