<!--
key: SIMPL-30562
type: L2 Requirement
summary: Participant executes workflow on saved distribution configuration with pre-dispatch validation
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-30560]
children: [SIMPL-30563, SIMPL-30564]
created: 2026-07-22
updated: 2026-12-01
-->

# SIMPL-30562 - Participant executes workflow on saved distribution configuration with pre-dispatch validation

> **Trace:** [SA01 · SIMPL-16074](../../README.md) (L0) › [SIMPL-30560](../README.md) (L1) › SIMPL-30562 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

At workflow run start, Simpl-Open shall load the workflow’s saved distribution model and execution cluster, validate connectivity and authorisation for that target, and dispatch execution through the configured orchestration platform only if validation succeeds.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30560 - Participant executes workflow on saved distribution configuration](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-30563 - Simpl-Open executes a data orchestration workflow using the configured distribution model and execution cluster](Epic-SIMPL-30563/README.md) (Epic)
- 🔗 [SIMPL-30564 - Simpl-Open enforces authorization before cluster selection or use](Epic-SIMPL-30564/README.md) (Epic)

