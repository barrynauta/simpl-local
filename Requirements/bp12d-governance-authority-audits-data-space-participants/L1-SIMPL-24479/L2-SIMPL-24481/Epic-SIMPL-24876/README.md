<!--
key: SIMPL-24876
type: Epic
summary: The Governance Authority uses custom dashboards for ad-hoc auditing
status: In Progress
priority: Low
epic_name: The Governance Authority uses custom dashboards for ad-hoc auditing
requirement_type: [Functional]
parents: [SIMPL-24481]
created: 2026-03-05
updated: 2026-12-01
-->

# SIMPL-24876 - The Governance Authority uses custom dashboards for ad-hoc auditing

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24479](../../README.md) (L1) › [SIMPL-24481](../README.md) (L2) › SIMPL-24876 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority uses custom dashboards for ad-hoc auditing**

<!-- field: description -->
## Description

**As** the Governance Authority,

**I want to** use the configured custom dashboards for auditing Participants of the data space based on the audit data from the audit repository related to the ad-hoc audits,

**so that** I can track the compliance of a Participant with the ad-hoc audit rules.

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority user with a role authorising ad-hoc auditing,

**When** I access the audit service of my Simpl-Open agent;

**and** I select an audit dashboard;

**Then** the created custom dashboard for standard auditing loads successfully,

**and** it visualises the audit data,

**and** it provides basic interactive functionalities,

**and** the contents of the dashboard are updated regularly displaying new audit data,

**and** the contents of the dashboard are displayed based on the identified role enabled to perform ad-hoc audits.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24481 - The Governance Authority creates and configures custom dashboards for ad-hoc auditing](../README.md) (L2 Requirement)

