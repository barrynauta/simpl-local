<!--
key: SIMPL-2292
type: Epic
summary: A Provider signs and  submits a new Resource description or a new version of a Resource description
status: Defined
priority: Low
epic_name: A Provider signs and  submits a new Resource description or a new version of a Resource description
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-14745]
children: [SIMPL-110, SIMPL-226, SIMPL-228, SIMPL-233, SIMPL-241, SIMPL-314, SIMPL-489, SIMPL-1083, SIMPL-6287, SIMPL-15289, SIMPL-16825, SIMPL-24346]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2292 - A Provider signs and  submits a new Resource description or a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14729](../../README.md) (L1) › [SIMPL-14745](../README.md) (L2) › SIMPL-2292 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider signs and  submits a new Resource description or a new version of a Resource description**

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | to sign and submit a new resource description or a new version of a resource description to the Governance Authority using an API |
| so that | the resource description can be published in the Catalogue . |

### Acceptance criteria

| Scenario | A Provider signs and submits a new Resource description or a new version of a Resource description |
| --- | --- |
| Given | I am authenticated as a Provider |
| and | I have a role authorising the management of resource descriptions |
| and | I have finished editing or updating a new Resource description or a new version of a Resource description |
| When | I request the publication of the new Resource description or new version of a Resource description |
| then | the new Resource description or new version of the Resource description is validated |
| and | the elements of the resource description, required to later support consumption of the resource, are stored in my agent |
| and | the new Resource description or new version of the Resource description is signed |
| and | the signed new Resource description or new version of the Resource description is submitted to the Governance Authority for publication. |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14745 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-110 - Implement credential management logic](Story-SIMPL-110/README.md) (Story)
- 🔗 [SIMPL-226 - Sign created json-ld document with a signer](Story-SIMPL-226/README.md) (Story)
- 🔗 [SIMPL-228 - \[UI\] Create UI frontend for XFSC catalogue - Dialog add resource](Story-SIMPL-228/README.md) (Story)
- 🔗 [SIMPL-233 - Interactively Create a Service Self-Description](Story-SIMPL-233/README.md) (Story)
- 🔗 [SIMPL-241 - Deploy signer service](Story-SIMPL-241/README.md) (Story)
- 🔗 [SIMPL-314 - \[UI\] User Interface for Sign created JSON-LD document](Story-SIMPL-314/README.md) (Story)
- 🔗 [SIMPL-489 - Syntax Validation of Self-Description](Story-SIMPL-489/README.md) (Story)
- 🔗 [SIMPL-1083 - Simpl Self-Description Frontend](Story-SIMPL-1083/README.md) (Story)
- 🔗 [SIMPL-6287 - Integrating the asset registering of the connector in to the published process of SD](Story-SIMPL-6287/README.md) (Story)
- 🔗 [SIMPL-15289 - Automatically populate the provider id on the resource description](Story-SIMPL-15289/README.md) (Story)
- 🔗 [SIMPL-16825 - \[BE\] Automatically populate the version number of a new resource description](Story-SIMPL-16825/README.md) (Story)
- 🔗 [SIMPL-24346 - \[BE\] Automatically populate the version number of a new version of a resource description](Story-SIMPL-24346/README.md) (Story)

