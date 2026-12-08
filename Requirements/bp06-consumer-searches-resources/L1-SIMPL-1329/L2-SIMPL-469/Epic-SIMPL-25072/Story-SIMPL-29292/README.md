<!--
key: SIMPL-29292
type: Story
summary: "[UI] Provider use quick search with quality filter (minimum score and classification)"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Search]
parents: [SIMPL-25072]
created: 2026-06-29
updated: 2026-12-01
-->

# SIMPL-29292 - [UI] Provider use quick search with quality filter (minimum score and classification)

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-469](../../README.md) (L2) › [SIMPL-25072](../README.md) (Epic) › SIMPL-29292 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Participant,

**I want** the Quick Search UI to provide filter options for minimum score and minimum classification,

**so that I** can quickly narrow results to resource descriptions that meet my expected quality level.

##### Acceptance Criteria

##### AC1

**Given** I am authenticated and can access Catalogue Client UI

**When** I open the Quick Search Tab

**Then** I can see optional filter fields for minimum score and minimum classification.

##### AC2

**Given** I enter a minimum score in Quick Search tab

**When** I execute search

**Then** only resource descriptions with overallScore greater than or equal to the minimum score are returned.

##### AC3

**Given** I select a minimum classification in Quick Search

**When** I execute search

**Then** only resource descriptions with overallCategory equal to or better than the selected minimum classification are returned.

**Note on classification hierarchy:**

Classification labels (e.g. "Poor", "Sufficient", "Good") are **dynamic,** they are defined and named by the Governance Authority as part of the active Metadata Quality Profile (MQP) and are not hardcoded in the system (see functional description: "The Governance Authority can define a metadata quality classification to label the level of quality", and technical description: "The Advanced Search UI dynamically retrieves fields from the Metadata Quality Profile to provide Consumers with intuitive quality filters").

The ordering used to evaluate "equal to or better than" is derived from the **score ranges** assigned to each classification in the active MQP. A classification is considered **better** than another if its associated score range has a strictly higher lower bound. For example, if the active MQP defines:

- "Poor": 0–40 %
- "Sufficient": 40–70 %
- "Good": 70–100 %

then selecting "Sufficient" as the minimum returns resource descriptions classified as "Sufficient" or "Good", because those classifications correspond to score ranges with a lower bound ≥ 40 %.

##### AC4

**Given** I set both minimum score and minimum classification

**When** I execute search

**Then** only resource descriptions matching both filters are returned.

##### AC5

**Given** no minimum score and no minimum classification are set

**When** I execute search

**Then** Quick Search behavior remains unchanged and quality filters are not applied.

##### -AC6-

-**Given** a resource description has no score and classification-

-**When** one or more quality filters are active-

-**Then** that resource description is excluded from the filtered result set-

-**And** search execution continues without failure.-

##### -AC7-

-**Given** an invalid score format or classification format-

-**When** I execute search-

-**Then** the UI shows a clear validation message-

-**And** prevents submitting invalid filter values.-

##### Technical Details

- Add two optional UI controls to Quick Search: minimum score and minimum classification.
- Map the two filter values to the Quick Search request model.
- Apply both filters together with existing Quick Search criteria.
- Treat empty filter fields as not set and do not send restrictive values.
- Add input validation and inline error messages for invalid score/classification inputs.
- The filter options are added to the quick search tab and not to the bar in the header

#### Mockup

*\[image: image-2026-06-29-08-38-31-501.png\]*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25072 - A Consumer selects a the metadata quality score range for quick search via a UI or API](../README.md) (Epic)

