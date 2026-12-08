<!--
key: SIMPL-24061
type: Epic
summary: The Governance Authority approves or rejects a Resource description based on metadata quality
status: Defined
priority: Low
epic_name: The Governance Authority approves or rejects a Resource description based on metadata quality
requirement_type: [Functional]
parents: [SIMPL-24049]
children: [SIMPL-27998]
created: 2026-02-16
updated: 2026-12-03
-->

# SIMPL-24061 - The Governance Authority approves or rejects a Resource description based on metadata quality

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-24049](../README.md) (L2) › SIMPL-24061 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority approves or rejects a Resource description based on metadata quality**

<!-- field: description -->
## Description

**As** Governance Authority,

**I want** Simpl-Open to automatically approve or reject the metadata of a submitted resource description or a new version of a resource description by:

- Evaluating whether the overall metadata quality score is higher than the overall metadata quality threshold;
- Evaluating whether the metadata quality score for each dimension is higher than the quality threshold defined for that dimension;

**So that** only resource descriptions with a minimum required level of metadata quality are approved for publication.

#### Acceptance Criteria

##### AC1 – Automatic Approval

**Given** a new resource description or a new version of a resource description is submitted

**And** the resource description is valid (i.e., it has successfully passed structural and schema validation)

**When** the automatic overall quality score and the quality scores per dimension are calculated

**And** the overall metadata quality score is higher than the overall metadata quality threshold

**And** the metadata quality score for each dimension is higher than the quality threshold defined for that dimension

**Then** Simpl-Open automatically approves the resource description for publication.

##### AC2 – Automatic Rejection

**Given** a new resource description or a new version of a resource description is submitted

**And** the resource description is valid (i.e., it has successfully passed structural and schema validation)

**When** the automatic overall quality score and the quality scores per dimension are calculated

**And** the overall metadata quality score is lower than or equal to the overall metadata quality threshold

**Or** the metadata quality score for at least one dimension is lower than or equal to the quality threshold defined for that dimension

**Then** Simpl-Open automatically rejects the resource description for publication.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24049 - The Governance Authority approves/rejects the metadata of a new resource description or a new version of a resource description](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27998 - Catalogue validates against the Quality Assesment Record and decides the publication before storing self-description](Story-SIMPL-27998/README.md) (Story)

