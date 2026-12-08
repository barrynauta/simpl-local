<!--
key: SIMPL-19319
type: L2 Requirement
summary: Participant executes data orchestration workflows automatically based on events
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-19291]
children: [SIMPL-19335, SIMPL-22371]
created: 2025-10-08
updated: 2026-12-01
-->

# SIMPL-19319 - Participant executes data orchestration workflows automatically based on events

> **Trace:** [SA01 · SIMPL-16074](../../README.md) (L0) › [SIMPL-19291](../README.md) (L1) › SIMPL-19319 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall provide capabilities that enable a Participant to associate an already created data orchestration workflow to a resource description upon its creation and its automatic execution through an event-based triggering mechanism.

At least the following triggering options shall be supported:

- During consumption of an input dataset
- Input dataset change

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19291 - Participant executes a data orchestration workflow](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-19335 - A Participant automatically executes an event-triggered data orchestration workflow execution](Epic-SIMPL-19335/README.md) (Epic)
- 🔗 [SIMPL-22371 - A Participant associates an event-triggered data orchestration workflow to a resource description](Epic-SIMPL-22371/README.md) (Epic)

