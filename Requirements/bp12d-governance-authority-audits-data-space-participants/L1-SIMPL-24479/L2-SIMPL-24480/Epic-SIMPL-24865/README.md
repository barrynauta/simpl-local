<!--
key: SIMPL-24865
type: Epic
summary: The Governance Authority uses custom dashboards for standard auditing
status: In Progress
priority: Low
epic_name: The Governance Authority uses custom dashboards for standard auditing
requirement_type: [Functional]
parents: [SIMPL-24480]
created: 2026-03-05
updated: 2026-12-01
-->

# SIMPL-24865 - The Governance Authority uses custom dashboards for standard auditing

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24479](../../README.md) (L1) › [SIMPL-24480](../README.md) (L2) › SIMPL-24865 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority uses custom dashboards for standard auditing**

<!-- field: description -->
## Description

**As** the Governance Authority,

**I want to** use the configured custom dashboards for auditing Participants of the data space based on the audit data from the audit repository related to the standard audit rules,

**so that** I can track the compliance of a Participant with the standard audit rules.

**Acceptance Criteria:**\*\*

**Given** I am authenticated as a Governance Authority user with a role authorising standard auditing,

**When** I access the audit service of my Simpl-Open agent,

**and** I select an audit dashboard,

**Then** the created custom dashboard for standard auditing loads successfully,

**and** it visualises the audit data,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new audit data,

**and** the contents of the dashboard are displayed based on the identified role enabled to perform standard audits.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24480 - The Governance Authority creates and configures custom dashboards for standard auditing](../README.md) (L2 Requirement)

