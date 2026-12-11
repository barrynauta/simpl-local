<!--
key: SIMPL-36153
type: Epic
summary: A Provider uploads a new output template for an infrastructure resource that is only accessible through VPN
status: Defined
priority: Low
epic_name: A Provider uploads a new output template for an infrastructure resource that is only accessible through VPN
requirement_type: [Functional]
parents: [SIMPL-27044]
created: 2026-11-03
updated: 2026-12-03
-->

# SIMPL-36153 - A Provider uploads a new output template for an infrastructure resource that is only accessible through VPN

> **Trace:** [SA04 · SIMPL-20583](../../../README.md) (L0) › [SIMPL-27043](../../README.md) (L1) › [SIMPL-27044](../README.md) (L2) › SIMPL-36153 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider uploads a new output template for an infrastructure resource that is only accessible through VPN**

<!-- field: description -->
## Description

**As a** Provider

**I want** to upload a new output template for an infrastructure resource that is only accessible through VPN via UI or API

**So that** an output message ('output template') with instructions to access the resource can be sent to the Consumer after provisioning the related resource in a consistent way, which contains:

- A link to documentation explaining how to install and configure the VPN client;
- A link to the credentials or certificates required for VPN authentication;
- A link to the credentials required to access the provisioned infrastructure resource.

**Acceptance criteria**

**Given** I am authenticated as a Provider user with a role authorising deployment script management

**When** I upload a new output template for an infrastructure resource that is only accessible through VPN via UI or API

**Then** Simpl-Open stores the output template

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27044 -  A Provider uploads a new output template](../README.md) (L2 Requirement)

