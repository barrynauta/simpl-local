<!--
key: SIMPL-27789
type: Story
summary: "[UI] Participant consult metadata quality rules from Metadata Quality Profile"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24109]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27789 - [UI] Participant consult metadata quality rules from Metadata Quality Profile

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24082](../../../README.md) (L1) › [SIMPL-24092](../../README.md) (L2) › [SIMPL-24109](../README.md) (Epic) › SIMPL-27789 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant,

**I want to** consult metadata quality rules via UI from the Metadata Quality Profile,

**so that I** can understand how metadata quality is evaluated.

##### Technical Details:

- The active Metadata Quality Profile is the source of truth for metadata quality rules.
- Rule consultation retrieves data through the Schema Cache.
- Returned information includes rules, linked dimensions, and rule weights.
- Schema Cache retrieval failures must be surfaced as explicit errors.
- Add a new tab to catalogue search UI to consult the metadata quality rules

##### Acceptance Criteria

##### AC1

Given I am authenticated as a Participant

When I request metadata quality rules via UI (by selecting the metadata quality profile to consult)

Then Simpl-Open retrieves the active Metadata Quality Profile

##### AC2

Given the Metadata Quality Profile is available

When the MQP is displayed to the end user

Then I can consult the Simpl-Open metadata quality rules

And the metadata quality dimension linked to each rule

And the quality calculation weight of each metadata quality rule.

##### AC3

Given the Schema Cache is unavailable

When a request is received

Then Simpl-Open returns an error indicating the profile could not be retrieved.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24109 - A Participant consults the metadata quality rules via the UI and API](../README.md) (Epic)

