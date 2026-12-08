<!--
key: SIMPL-24867
type: Epic
summary: The Governance Authority creates audit reports for ad-hoc auditing
status: In Progress
priority: Low
epic_name: The Governance Authority creates audit reports for ad-hoc auditing
requirement_type: [Functional]
parents: [SIMPL-24490]
created: 2026-03-05
updated: 2026-12-01
-->

# SIMPL-24867 - The Governance Authority creates audit reports for ad-hoc auditing

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24488](../../README.md) (L1) › [SIMPL-24490](../README.md) (L2) › SIMPL-24867 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority creates audit reports for ad-hoc auditing**

<!-- field: description -->
## Description

**As** the Governance Authority,

**I want to** create an audit report via UI based on the audit data from the audit repository related to the ad-hoc audits,

**so that** I can analyse the reported data reflecting additional audit data for ad-hoc audit purposes.

**Acceptance Criteria:**

**Given** I am authenticated as a Governance Authority user with a role authorising ad-hoc auditing,

**When** I define the necessary configuration parameters (based on the reporting tool) such as a selection of audit data stored in the audit repository, or an aggregation of these, a time range and filters on the selected audit data, and the formatting parameters of the audit report,

**and** I initiate creation of the report via UI,

**Then** Simpl-Open successfully generates an audit report based on the provided configuration parameters.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24490 - The Governance Authority creates audit reports for ad-hoc auditing](../README.md) (L2 Requirement)

