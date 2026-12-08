<!--
key: SIMPL-21642
type: Story
summary: "[UI] A Provider views notifications about validation errors"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-2282]
created: 2025-12-02
updated: 2026-12-01
-->

# SIMPL-21642 - [UI] A Provider views notifications about validation errors

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2282](../README.md) (Epic) › SIMPL-21642 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider end user |
| I want | to view notifications about errors during validation on Governance Authority side |
| so that | I can correct the Resource description and resubmit it for publication. |

### Acceptance criteria

| Scenario | A provider views notifications about validation errors |
| --- | --- |
| Given | I am authenticated as Provider |
| and | I have a role authorising the management of Resource descriptions |
| and | I have created a Resource description or a new version of a Resource description |
| and | there are errors in the Resource description or new version of a Resource description |
| when | I submit the new Resource description or new version of a Resource description |
| and | the Governance Authority validates the resource description or new version of a Resource description |
| then | the validation errors are shown in the UI |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2282 - A Provider receives notifications about validation errors via UI or API](../README.md) (Epic)

