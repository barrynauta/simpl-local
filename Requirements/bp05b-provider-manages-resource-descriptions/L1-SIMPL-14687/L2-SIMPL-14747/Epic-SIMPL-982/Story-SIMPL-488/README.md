<!--
key: SIMPL-488
type: Story
summary: Syntax Validation Engine
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-982]
created: 2024-05-28
updated: 2026-12-01
-->

# SIMPL-488 - Syntax Validation Engine

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14687](../../../README.md) (L1) › [SIMPL-14747](../../README.md) (L2) › [SIMPL-982](../README.md) (Epic) › SIMPL-488 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Governance Authority agent

I want integrate a validation engine that is able to validate the syntax of self-descriptions.

So that I can verify if a self-description adheres to the rules and structure defined by the JSON and JSON-LD specifications

**Technical Description:**

Customise Compliance service of GX to implement validation service for JSON-LD (GA Node) . SimplRegistry and SimplComplianceService with NotaryService creating a Compliance Credential in the name of the GovernanceAuthority

\[https://gitlab.com/gaia-x/lab/compliance/gx-compliance/-/blob/development/README-api.md\]

Repo:

\[https://gitlab.com/gaia-x/lab/compliance/gx-compliance/-/tree/development\]

AC

1. The validation engine successfully validates the resource file against the constraints
2. The validation result is parsed correctly
3. The validation result indicates whether the resource file adheres to the constraints or not
4. If any syntax errors are found, review the error messages provided by the validation engine to understand the issue

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-982 - The Governance Authority checks the syntax of a new Resource description or a new version of a Resource Description](../README.md) (Epic)

