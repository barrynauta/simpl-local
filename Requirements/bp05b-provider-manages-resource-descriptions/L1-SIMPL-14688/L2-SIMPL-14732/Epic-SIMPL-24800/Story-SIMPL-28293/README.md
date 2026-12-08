<!--
key: SIMPL-28293
type: Story
summary: "[UI] Add infrastructure deployment script link"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
parents: [SIMPL-24800]
created: 2026-06-01
updated: 2026-12-01
-->

# SIMPL-28293 - [UI] Add infrastructure deployment script link

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14732](../../README.md) (L2) › [SIMPL-24800](../README.md) (Epic) › SIMPL-28293 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider end user,

**I want to** link a deployment script to a new infrastructure resource description via UI,

**so that** I can ensure that the new resource description includes all relevant information to be compliant with the data space schema of the selected resource type.

**Acceptance criteria:**

**AC1 - A Provider adds a link to the infrastructure deployment script to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of Resource Descriptions

**and** I am creating a new infrastructure resource description

**When** I reach the step "Asset Properties" in the wizard

**Then** the list of active deployment scripts is retrieved

**And** this list is presented in a dropdown

**And** I can select one of the available deployments scripts

**AC2 - A Provider finishes adding a link to the infrastructure deployment script to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of Resource Descriptions

**and** I am creating a new infrastructure resource description

**When** I reach the step "Asset Properties" in the wizard

**and** I select an infrastructure deployment script

**Then** the selected deployment script is associated with the current resource description being created

**and** I can navigate to the next step in the wizard

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24800 - A Provider links a deployment script to a new infrastructure Resource description via UI](../README.md) (Epic)

