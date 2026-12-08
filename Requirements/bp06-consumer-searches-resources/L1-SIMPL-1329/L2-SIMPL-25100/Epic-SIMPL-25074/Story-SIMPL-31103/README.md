<!--
key: SIMPL-31103
type: Story
summary: "[UI] A Consumer selects federated catalogues for advanced search via UI"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Search]
parents: [SIMPL-25074]
created: 2026-08-03
updated: 2026-12-01
-->

# SIMPL-31103 - [UI] A Consumer selects federated catalogues for advanced search via UI

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-1329](../../../README.md) (L1) › [SIMPL-25100](../../README.md) (L2) › [SIMPL-25074](../README.md) (Epic) › SIMPL-31103 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer

**I want** to be able to select one or more catalogues from the catalogues of all trustor authorities in which the advanced search is performed

**so that** I can find resource descriptions of the selected resource types.

**Technical Details:**

The API used to retrieve the list of trusted dataspaces is exposed by the *xfsc-adv-search* component through the API implemented under ticket *SIMPL-33471*.

The Catalogue UI invokes this API during the initialization of the Advanced Search workflow in order to populate the catalogue selection component.

If the catalogue retrieval API is unavailable or returns an error, the catalogue selection component shall not be populated and an appropriate error message shall be displayed to the user.

**Acceptance criteria**

**AC1**

**Given** I am authenticated as a Consumer

**And** I have a role authorising searching

**When** I start advanced search

**Then** Simpl-Open allows me to select one or more catalogues from the catalogues of all trustor authorities via UI

##### AC2

**Given** I am authenticated as a Consumer

**And** I have a role authorising searching

**When** I start Advanced Search

**And** the catalogue retrieval API cannot successfully return the list of federated catalogues

**Then** the catalogue selection component is not populated

**And** an appropriate error message is displayed to the user.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25074 - A Consumer selects federated catalogues for advanced search via UI and API](../README.md) (Epic)

