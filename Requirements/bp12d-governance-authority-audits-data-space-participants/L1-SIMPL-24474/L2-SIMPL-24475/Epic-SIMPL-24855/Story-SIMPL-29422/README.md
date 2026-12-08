<!--
key: SIMPL-29422
type: Story
summary: A Participant updates aggregation rules
status: DevTeam PBI blocked
priority: Low
components: [Observability]
parents: [SIMPL-24855]
created: 2026-06-30
updated: 2026-12-02
-->

# SIMPL-29422 - A Participant updates aggregation rules

> **Trace:** [BP12D · SIMPL-10779](../../../../README.md) (L0) › [SIMPL-24474](../../../README.md) (L1) › [SIMPL-24475](../../README.md) (L2) › [SIMPL-24855](../README.md) (Epic) › SIMPL-29422 (Story)
>
> **Story** · 🟡 **In development**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** apply an updated audit rule package to the local audit processing,

**So that** subsequent audit results follow the updated GA requirements.

##### Acceptance Criteria

**AC1 - Retrieve and activate an updated rule**

**Given** an active rule and a valid new version in the configured GA rule repository

**When** the Participant Agent performs its next repository check

**Then** it retrieves, verifies and automatically activates the updated package

**And** subsequent evaluations use the updated instructions.

**AC2 - Preserve version traceability**

**Given** the updated package is active

**When** a new audit result is stored

**Then** its `ruleId` and `ruleVersion` identify the updated rule

**And** previously stored results retain their original version information.

**AC3 - Reject an invalid update**

**Given** an invalid or unsupported updated package

**When** activation is attempted

**Then** the update is rejected and its reason is recorded in the package handler’s technical logs

**And** the previous rule remains active.

Technical Specification:

\[REDACTED\]

##### Dependencies

- Rule-package interpretation and aggregation capability under SIMPL-24854.
- Original and updated sample packages.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24855 - A Participant updates aggregation rules for sharing aggregated logs and metrics to the Governance Authority](../README.md) (Epic)

