<!--
key: SIMPL-18164
type: Story
summary: Apply filters and sorting via vocabulary list API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16591]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18164 - Apply filters and sorting via vocabulary list API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16001](../../README.md) (L2) › [SIMPL-16591](../README.md) (Epic) › SIMPL-18164 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to apply sorting and filtering when retrieving vocabularies via the API

**so that** I can focus on the records relevant to my needs

**Acceptance Criteria**

**Positive Scenario - Filter and sort vocabularies using supported fields**

**Given** I am authenticated as a Governance Authority and have API access

**When** I request vocabularies using supported filter and sort options on \`name\`, \`status\`, \`creationDate\` and \`lastUpdated\`

**Then** I receive only vocabularies matching the requested filter criteria

**And** the results are ordered according to the requested sort field and direction

**Positive Scenario - Filter returns no matching vocabularies**

**Given** I am authenticated as a Governance Authority and have API access

**When** I request vocabularies using supported filter options and no vocabularies match the criteria

**Then** the API returns an empty result set

**And** the request is handled successfully without returning an error

**Positive Scenario - Pagination is applied together with sorting**

**Given** I am authenticated as a Governance Authority and have API access

**When** I request a paginated vocabulary list using supported sort options on \`name\`, \`status\`, \`creationDate\` and \`lastUpdated\`

**Then** the API returns only the requested page of results

**And** the returned page preserves the requested sort order consistently

**Negative Scenario - Filter or sort parameters are not supported or invalid**

**Given** I am authenticated as a Governance Authority and have API access

**When** I request vocabularies using an unsupported filter or sort field, or an invalid filter value

**Then** the API rejects the request with a validation error

**And** no filtered result set is returned

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16591 - The Governance Authority consults an overview of vocabularies via the UI and API](../README.md) (Epic)

