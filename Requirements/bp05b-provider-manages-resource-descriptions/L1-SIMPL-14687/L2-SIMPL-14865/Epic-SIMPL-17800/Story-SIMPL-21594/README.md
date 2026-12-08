<!--
key: SIMPL-21594
type: Story
summary: "[API] The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-17800]
created: 2025-12-01
updated: 2026-12-01
-->

# SIMPL-21594 - [API] The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14865](../../README.md) (L2) › [SIMPL-17800](../README.md) (Epic) › SIMPL-21594 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

| | |
| --- | --- |
| As | Governance Authority |
| I want | to notify Providers about a wrong version number of a new version of a resource description |
| so that | the Provider can correct the error. |

### Acceptance criteria

| | |
| --- | --- |
| Given | an algorithm to calculate and verify version numbers of resource description is defined by me, the Governance Authority |
| and | I have received a new resource description or a new version of a resource description with an incorrect version number |
| When | it is checked that the version number of the new version of a Resource description is correct based on the version numbering algorithm |
| and | version number validation for the new version of a Resource description has the result "invalid". |
| Then | a notification about an version numbering error is sent to the Provider. |

### Technical details

The version validation mechanism shall be implemented in a configurable and extensible manner so that the versioning strategy can be changed or replaced.

Approach is described here:

\[REDACTED\]

A http response with a suitable error code and a meaningful error description is sufficient.

API: \[https://code.europa.eu/simpl/simpl-open/development/gaia-x-edc/simpl-fc-service/-/blob/main/openapi/fc_openapi-itb.yaml?ref_type=heads\]

Endpoint: POST /selfDescriptions/resource

Validations:

- incremental versioning - if latest version is 5 and I get 7 - REJECT
- numeric versioning - reject strings or other formats
- reject negative numbers

HTTP Status Code for successful validation: 201

HTTP Status Code for negative scenarios: 422

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17800 - The Governance Authority notifies a Provider about a wrong version number of a new version of a Resource description](../README.md) (Epic)

