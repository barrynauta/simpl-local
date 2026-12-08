<!--
key: SIMPL-18162
type: Story
summary: Retrieve metadata of all vocabularies via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16591]
created: 2025-09-10
updated: 2026-12-07
-->

# SIMPL-18162 - Retrieve metadata of all vocabularies via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16001](../../README.md) (L2) › [SIMPL-16591](../README.md) (Epic) › SIMPL-18162 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to retrieve the metadata of all vocabularies via the API

**so that** I can use this data in external systems and reports

**Acceptance Criteria**

| Scenario | The Governance Authority requests the metadata of each vocabularies - positive case |
| --- | --- |
| Given | I am authenticated as a Governance Authority with a valid authentication token granting vocabulary management role |
| When | I request the metadata of all vocabularies via API |
| Then | Simpl-Open answers with success message 200 OK |
| and | the response body shall contain a paginated list of vocabularies |
| and | each resource in the list shall include all the relevant metadata (name, version, description, status, creationDate, lastUpdateDate) |

| Scenario | The Governance Authority requests the metadata of each vocabularies - negative case: wrong pagination  |
| --- | --- |
| Given | I am authenticated as a Governance Authority with a valid authentication token granting vocabulary management role |
| and | I request the metadata of all vocabularies via API |
| and | I ask with wrong query parameter for pagination |
| Then | Simpl-Open answers with error message 400 Bad request |
| and | the response body shall contain the detail of the error |
| and | metadata shouldn't be returned |

| Scenario | The Governance Authority requests the metadata of each vocabularies - negative case: forbidden user |
| --- | --- |
| Given | I am authenticated as a Governance Authority with a valid authentication token and without vocabulary management role |
| and | I request the metadata of all vocabularies via API |
| Then | Simpl-Open answers with error message 403 Forbidden |
| and | the response body shall contain the detail of the error |
| and | metadata shouldn't be returned |

| Scenario | The Governance Authority requests the metadata of each vocabularies - negative case: internal error |
| --- | --- |
| Given | I am authenticated as a Governance Authority with a valid authentication token granting vocabulary management role |
| and | I request the metadata of all vocabularies via API |
| and | my the request is not processed bacause of an internal error |
| Then | Simpl-Open answers with error message 500 Internal error |
| and | the response body shall contain the detail of the error |
| and | metadata shouldn't be returned |

Technical Description:

- \[REDACTED\]
- \[REDACTED\] - BP Definition
- Figma UI: \[https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management?node-id=0-1&p=f\]
- In scope: Pagination

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16591 - The Governance Authority consults an overview of vocabularies via the UI and API](../README.md) (Epic)

