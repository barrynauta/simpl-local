<!--
key: SIMPL-34485
type: Story
summary: "[UI] Enable Consent Management Contract Clauses Document Download in SDTooling UI"
status: PBI Defined
priority: High
to_integrate: "Yes"
parents: [SIMPL-29975]
created: 2026-10-07
updated: 2026-12-02
-->

# SIMPL-34485 - [UI] Enable Consent Management Contract Clauses Document Download in SDTooling UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-29975](../README.md) (Epic) › SIMPL-34485 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Provider**,**

**I want** to download the documents associated with Contract Clauses categories (Resource Consent) for the resources published on the Catalogue,

**so that** I can verify and review the related contractual documentation.

**Technical Description**

This task aims to enhance the Contract Clauses section of the SDTooling UI by providing access to documents uploaded by the provider. For each Contract Clauses category (Resource Consent), SD-Tooling UI shall verify whether the document is available. Whenever the document exists for a given category (resource consent), the application shall display a **Open Document** button associated with that document.

The document can be provided in one of two ways:

- Uploaded file: upon user interaction, the SD-Tooling UI shall invoke the API exposed by the xfsc-adv-search component, implemented under ticket SIMPL-29049, to retrieve the selected document and download it to the user's device (it is not opened in the browser).
- Public URL: upon user interaction, the SD-Tooling UI shall open the specified URL in a new browser tab.

**Acceptance Criteria**

**AC1 - Display Open Document Button**

**Given** the Provider is viewing the Contract Clauses section of a published resource

**And** a document is available for a Resource Consent Contract Clause (either an uploaded file or a public URL)

**When** the section is displayed

**Then** an **Open Document** button shall be displayed for each available document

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

**Given** the Provider is viewing the Contract Clauses section of a published resource

**And** no document is available for the Resource Consent Contract Clause

**When** the Contract Clauses section is displayed

**Then** no **Open Document** button shall be displayed for the Resource Consent Contract Clause

**AC5 - Download Failure Handling (Uploaded File)**

**Given** an **Open Document** button is displayed for a Resource Consent Contract Clause document provided as an uploaded file

**When** the Provider clicks the **Open Document** button

**And** the document cannot be retrieved due to an API or backend error

**Then** the download shall not start

**And** the user shall be notified within the dedicated SD-Tooling error notification area at the top of the page with the following message: "A technical issue has occurred, and it is not possible to access the file content."

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29975 - A Provider adds a contract clauses related resource consent of the data resource to a new resource description via UI](../README.md) (Epic)

