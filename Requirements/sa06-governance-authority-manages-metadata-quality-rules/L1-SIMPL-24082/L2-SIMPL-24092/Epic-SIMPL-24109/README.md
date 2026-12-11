<!--
key: SIMPL-24109
type: Epic
summary: A Participant consults the metadata quality rules via the UI and API
status: Defined
priority: Low
epic_name: A Participant consults the metadata quality rules via the UI and API
requirement_type: [Functional]
parents: [SIMPL-24092]
children: [SIMPL-27789, SIMPL-28699]
created: 2026-02-17
updated: 2026-12-03
-->

# SIMPL-24109 - A Participant consults the metadata quality rules via the UI and API

> **Trace:** [SA06 · SIMPL-22696](../../../README.md) (L0) › [SIMPL-24082](../../README.md) (L1) › [SIMPL-24092](../README.md) (L2) › SIMPL-24109 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant consults the metadata quality rules via the UI and API**

<!-- field: description -->
## Description

**As a** Participant,

**I want** to consult metadata quality rules via a UI or an API,

**so that** I can understand how metadata quality is evaluated.

#### Acceptance Criteria

**Given** I am authenticated as a Participant

**When** I request metadata quality rules via the UI or the API

**Then** Simpl-Open returns:

- Metadata quality rules;
- The metadata quality dimension they are linked with;
- Quality calculation weights of metadata quality rules.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24092 - A Participant consults the metadata quality rules](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-27789 - \[UI\] Participant consult metadata quality rules from Metadata Quality Profile](Story-SIMPL-27789/README.md) (Story)
- 🔗 [SIMPL-28699 - \[API\] - API to retrieve Metadata Quality Profile](Story-SIMPL-28699/README.md) (Story)

