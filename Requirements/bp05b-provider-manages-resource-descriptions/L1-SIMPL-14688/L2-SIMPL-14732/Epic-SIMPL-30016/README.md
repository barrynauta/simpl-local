<!--
key: SIMPL-30016
type: Epic
summary: A Provider sets the VPN configuration for Agent-to-Agent data transfer via UI
status: Defined
priority: Low
epic_name: A Provider sets the VPN configuration for Agent-to-Agent data transfer via UI
requirement_type: [Functional]
parents: [SIMPL-14732]
created: 2026-07-09
updated: 2026-12-01
-->

# SIMPL-30016 - A Provider sets the VPN configuration for Agent-to-Agent data transfer via UI

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14732](../README.md) (L2) › SIMPL-30016 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider sets the VPN configuration for Agent-to-Agent data transfer via UI**

<!-- field: description -->
## Description

**As a** Provider

**I want** to indicate in a data resource description if the transfer should use a secured VPN tunnel

**So that** I can ensure that my data resource is configured with a secured VPN tunnel that is created automatically at the moment of transfer.

**Acceptance criteria**

**Given** I am authenticated as a Provider

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new data resource description

**and** the transfer method is data transfer

**when** I reach the step "Resource type specific metadata" in the wizard

**then** I can indicate whether the resource will be transferred through a secured VPN tunnel.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14732 - A Provider adds resource type specific metadata to a new Resource description](../README.md) (L2 Requirement)

