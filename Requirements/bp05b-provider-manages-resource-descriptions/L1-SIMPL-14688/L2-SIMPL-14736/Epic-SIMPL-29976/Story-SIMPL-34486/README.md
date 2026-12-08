<!--
key: SIMPL-34486
type: Story
summary: "[UI] Enable Consent Management Intended purpose Contract Clauses Document Download in SDTooling UI"
status: PBI Defined
priority: High
to_integrate: "Yes"
parents: [SIMPL-29976]
created: 2026-10-07
updated: 2026-12-02
-->

# SIMPL-34486 - [UI] Enable Consent Management Intended purpose Contract Clauses Document Download in SDTooling UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-29976](../README.md) (Epic) › SIMPL-34486 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Provider,

**I want** to access the documents associated with Contract Clauses categories (Intended Purpose) for the resources published on the Catalogue,

**so that** I can verify and review the related contractual documentation.

**Technical Description** This task aims to enhance the Contract Clauses section of the SD-Tooling UI by providing access to the documents provided by the provider. For each Contract Clauses category (Intended Purpose), the SD-Tooling UI shall verify whether a document is available. Whenever a document exists for a given category, the application shall display an **Open Document** button associated with that document.

The document can be provided in one of two ways:

- **Uploaded file**: upon user interaction, the SD-Tooling UI shall invoke the API exposed by the **xfsc-adv-search component**, implemented under ticket SIMPL-29049, to retrieve the selected document and download it to the user's device (it is not opened in the browser).
- **Public URL**: upon user interaction, the SD-Tooling UI shall open the specified URL in a new browser tab.

**Acceptance Criteria**

**AC1 - Display Open Document Button**

**Given** the Provider is viewing the Contract Clauses section of a published resource

**And** a document is available for an Intended Purpose Contract Clause (either an uploaded file or a public URL)

**When** the section is displayed

**Then** an **Open Document** button shall be displayed for each available document

**And** the document name shall be visible to the user

**AC2 - Successful Download (Uploaded File)**

**Given** an **Open Document** button is displayed for a document provided as an uploaded file

**When** the Provider clicks the **Open Document** button

**And** the document is successfully retrieved by the backend service

**Then** the document shall be downloaded to the user's device

**And** the document shall not be opened in the browser

**AC3 - Open Public URL**

**Given** an **Open Document** button is displayed for a document provided as a public URL

**When** the Provider clicks the **Open Document** button

**Then** the URL shall be opened in a new browser tab

**AC4 - No Documents Available**

**Given** the Provider is viewing a Contract Clauses category (Intended Purpose) for which no document is available

**When** the Contract Clauses section is displayed

**Then** no **Open Document** button shall be displayed for that category

**AC5 - Download Failure Handling (Uploaded File)**

**Given** an **Open Document** button is displayed for a document provided as an uploaded file

**When** the Provider clicks the **Open Document** button

**And** the document cannot be retrieved due to an API or backend error

**Then** the download shall not start

**And** the user shall be notified within the dedicated SD-Tooling error notification area at the top of the page with the following message: "A technical issue has occurred, and it is not possible to access the file content."

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29976 - A Provider adds a contract clauses related to the intended purpose of the data resource to a new resource description via UI](../README.md) (Epic)

