<!--
key: SIMPL-16825
type: Story
summary: "[BE] Automatically populate the version number of a new resource description"
status: Ready for DG Acceptance
priority: Medium
impact_on: Technical
to_integrate: "Yes"
parents: [SIMPL-2292]
created: 2025-08-08
updated: 2026-12-01
-->

# SIMPL-16825 - [BE] Automatically populate the version number of a new resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14729](../../../README.md) (L1) › [SIMPL-14745](../../README.md) (L2) › [SIMPL-2292](../README.md) (Epic) › SIMPL-16825 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Technical** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As a | Provider |
| I want | Simpl to automatically assign the initial version number, based on the applicable versioning algorithm, to a new resource description |
| so that | I can uniquely identify the resource description ensuring traceability. |

### Acceptance criteria

| Scenario | A Provider automatically assigns a version number to a new resource desciption - Positive case |
| --- | --- |
| Given | I am authenticated as a provider |
| and | I create a new resource description in the UI |
| When | I submit the filled resource description to the backend to be enriched and validated |
| Then | Simpl-open assigns the initial version number, based on the applicable versioning algorithm for resouce desciptions. |

**Given** a developer wants to define or configure a versioning algorithm

**When** they access the Simpl-open documentation

**Then** the documentation contains instructions describing how to define a versioning algorithm

**And** the documentation includes the default versioning algorithm used by Simpl-open

**And** the documentation is accessible through the official Simpl-open documentation in the code repository

**Note on negative AC:**

The scope of this story is merely to set the initial version number. Thus negative AC should only cover issues with the versioning algorithm itself, not general scenarios, such as not authorised or a general internal server error.

We can assume thast the versioning algorithm has been developed and tested itself outside of the resource description management components. This implies that we also can assume, that the algorithm will be generally able to provide an initial version number and negative scenarios are not necessary in this story.

### Technical Information

- The versioning algorithm is identical to the one used in schema management.
- The versioning algorithm is contained in the same library as used in schema management.
- The related story in schema management is \[REDACTED\]
- Setting the version number in a new version of a resource description is handled in \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2292 - A Provider signs and submits a new Resource description or a new version of a Resource description](../README.md) (Epic)

