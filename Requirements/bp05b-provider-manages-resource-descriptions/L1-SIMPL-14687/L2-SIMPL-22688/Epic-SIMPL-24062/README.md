<!--
key: SIMPL-24062
type: Epic
summary: The Governance Authority notifies the Provider about metadata quality results
status: Defined
priority: Low
epic_name: The Governance Authority notifies the Provider about metadata quality results
requirement_type: [Functional]
parents: [SIMPL-22688]
children: [SIMPL-28001]
created: 2026-02-16
updated: 2026-12-01
-->

# SIMPL-24062 - The Governance Authority notifies the Provider about metadata quality results

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14687](../../README.md) (L1) › [SIMPL-22688](../README.md) (L2) › SIMPL-24062 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority notifies the Provider about metadata quality results**

<!-- field: description -->
## Description

**As** Governance Authority,

**I want** Simpl-Open to automatically notify the Provider who submitted a resource description about the metadata quality assessment results

**So that** the Provider is transparently informed about the metadata quality evaluation outcome and the publication decision.

#### Acceptance Criteria

**Given** a new valid resource description or a new valid version of a resource description is received by the Governance Authority

**When** the metadata quality evaluation is completed

**Then** Simpl-Open automatically notifies the Provider who submitted the resource description

**And** the notification shall include at least the following information:

- The overall metadata quality score
- The overall metadata quality classification
- The metadata quality score for each defined quality dimension
- The metadata quality classification for each defined quality dimension
- The overall decision result:
  - Approved for publication (metadata quality is higher than all required thresholds), or
  - Rejected (overall score is lower than the overall threshold and/or at least one dimension score is lower than its defined threshold)
- A clear indication of which threshold(s) were not met, in case of rejection

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-22688 - The Governance Authority notifies the Provider about the metadata quality](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28001 - Governance Authority and Provider access metadata quality assessment outcome through publication response](Story-SIMPL-28001/README.md) (Story)

