<!--
key: SIMPL-27794
type: Story
summary: "[UI] Participant consult metadata quality governance rules from Metadata Quality Profile"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24110]
created: 2026-05-19
updated: 2026-12-01
-->

# SIMPL-27794 - [UI] Participant consult metadata quality governance rules from Metadata Quality Profile

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24082](../../../README.md) (L1) › [SIMPL-24093](../../README.md) (L2) › [SIMPL-24110](../README.md) (Epic) › SIMPL-27794 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Participant,

I want to consult metadata quality governance rules via UI from the Metadata Quality Profile,

so that I can understand how metadata quality is governed, calculated, classified, and validated.

##### Technical Details:

- Governance-rule consultation reads from the active Metadata Quality Profile.
- Data retrieval is performed through the Schema Cache.
- Returned governance information includes dimensions, linked rules, dimension weights, classifications, score ranges, and thresholds.
- Errors must be returned when the Schema Cache cannot provide the active profile.
- Add a new tab to catalogue search UI to consult the metadata governance rules

##### Acceptance Criteria

##### AC1

Given I am authenticated as a Participant

When I request metadata quality governance rules via UI (by selecting the metadata quality profile to consult)

Then Simpl-Open retrieves the active Metadata Quality Profile

##### AC2

Given the Metadata Quality Profile is available

When the MQP is displayed to the end user

Then I can consult the metadata quality dimensions and their underlying rules

And quality calculation weights of dimensions

And metadata quality classifications for overall score and specific dimensions

And quality score ranges for overall score and for specific classifications

And metadata quality thresholds.

##### AC3

Given the Schema Cache is unavailable

When a request is received

Then Simpl-Open returns an error indicating the profile could not be retrieved.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24110 - A Participant consults the metadata quality governance rules via the UI and API](../README.md) (Epic)

