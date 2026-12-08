<!--
key: SIMPL-28144
type: Story
summary: "[UI] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
parents: [SIMPL-24117]
created: 2026-05-28
updated: 2026-12-01
-->

# SIMPL-28144 - [UI] Governance Authority update metadata quality governance rules by publishing an updated Metadata Quality Profile

> **Trace:** [SA06 · SIMPL-22696](../../../../README.md) (L0) › [SIMPL-24088](../../../README.md) (L1) › [SIMPL-24100](../../README.md) (L2) › [SIMPL-24117](../README.md) (Epic) › SIMPL-28144 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority End User,

**I want to** update metadata quality governance rules via UI by submitting an updated Metadata Quality Profile RDF document in Schema Manager,

**so that** governance changes are applied consistently from a controlled semantic source.

##### Technical Details:

- Profile update via UI creates a new active Metadata Quality Profile version instead of mutating historical versions in place
- Governance definitions (dimensions with weights, classifications, score ranges, thresholds) are fully sourced from the uploaded RDF profile
- Authorization is enforced before semantic processing; unauthorized attempts return authorization errors
- Validation is split into syntax validation (RDF parse) and semantic/vocabulary validation (Metadata Quality Profile structure and constraints)
- Validation errors use non-sensitive error codes and messages suitable

##### Acceptance Criteria

##### AC1

**Given** I am authenticated and authorized to manage metadata quality governance

**When** I access the Metadata Quality Profile section in Schema Manager UI

**Then** I can select the active profile and submit an updated Metadata Quality Profile RDF document.

##### AC2

**Given** I upload a syntactically valid RDF document conforming to the Metadata Quality Profile vocabulary

**When** Schema Manager processes the update

**Then** updated governance definitions are persisted in the new active profile version

**And** previous profile versions remain available for traceability.

##### AC3

**Given** I upload a document that is not valid RDF syntax or semantic

**When** Schema Manager validates the document

**Then** the update is rejected

**And** an error is returned with a non-sensitive code and syntax-focused description.

##### AC4

**Given** I upload a syntactically valid RDF document

**And** the document does not conform to the Metadata Quality Profile vocabulary or structural constraints

**When** Schema Manager validates governance definitions

**Then** the update is rejected

**And** an error is returned with a non-sensitive code and a description identifying the structural issue.

##### AC5

**Given** I am not authorized to manage metadata quality governance

**When** I attempt to update the Metadata Quality Profile via UI

**Then** Simpl-Open returns an authorization error.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24117 - The Governance Authority updates a selected metadata quality governance rule via the UI and API](../README.md) (Epic)

