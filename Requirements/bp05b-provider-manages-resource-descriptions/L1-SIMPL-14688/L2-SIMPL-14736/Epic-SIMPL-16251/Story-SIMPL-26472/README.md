<!--
key: SIMPL-26472
type: Story
summary: A Provider adds a licence agreement to a new resource description via UI
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-16251]
created: 2026-04-17
updated: 2026-12-01
-->

# SIMPL-26472 - A Provider adds a licence agreement to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-16251](../README.md) (Epic) › SIMPL-26472 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider end user

**I want to** to add the data of the contract clause License Agreement to a new resource description via UI

**so that** I can ensure that the new resource description includes all relevant information to be compliant with the schema of the contract clause 'License Agreement'

**Acceptance Criteria**

**AC1 - A Provider adds a contract clause of type 'Licence Agreement' to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I am on the step 'Contract Clauses' in the wizard

**And** I choose to add a new contract clause of type 'Licence Agreement' in the UI wizard,

**Then** the UI shows the properties of the contract clause of type 'Licence Agreement':

- Title;
- Source.

**AC2 - A Provider finishes adding a contract clause of type 'Licence Agreement' to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**and** I am on the step 'Contract Clauses' in the wizard

**and** I choose to add a new contract clause of type 'Licence Agreement' in the UI wizard,

**When** I provide the values of the properties of the contract clause of type 'Licence Agreement':

- Title: Text;
- Source: Button to select and upload a document\* or provide a link to an existing licence (text).

**Then** a contract clause of type 'Licence Agreement' is associated with the current resource description being created

**And** the uploaded document (if any) is stored and the document metadata is generated (documentId, hash, hashAlgorithm) and linked to the contract clause

**And** I can navigate to the next step in the wizard

\*Note: The upload of the document is covered in \[REDACTED\]

**AC3 - Syntactically invalid data metadata prevents submission of the resource description via UI**

**Given** I am authenticated as a Provider end user

**And** I have a role authorising the management of resource descriptions

**And** I am creating a new resource description

**When** I enter a value in a data metadata field that does not comply with the field validation rules of the contract clause

**Then** the invalid field is visually highlighted

**And** an error message is displayed next to the field indicating that the value is not valid

**And** the Sign & Submit action is disabled

**And** I cannot proceed with the publication of the resource description until all invalid values are corrected

**AC4 - A Provider is only allowed to assign one licence to a resource description**

**Given** I am authenticated as a Provider end user

**And** I have a role authorising the management of resource descriptions

**And** I am creating a new resource description

**And** I am on the step 'Contract Clauses' in the wizard

**And** I have already added a contract clause of type 'Licence Agreement' in the UI wizard

**When** I add another Contract Clause

**Then** the UI does not show the option to select the type 'Licence Agreement' for this contract clause

**AC5 - A Provider uploads a document when creating a new resource description via UI, but decides to replace it before submission**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**and** I am on the step 'Contract Clauses' in the wizard

**and** I have chosen to add a new contract clause in the UI wizard,

**and** I have provided the values of the properties of the contract clause

**and** I have uploaded a document

**When** I want to change the document before submission

**Then** I can click on the button to select another document

**And** the new uploaded document is stored and the document metadata is generated (documentId, hash, hashAlgorithm) and linked to the contract clause (overwriting the previously linked metadata)

**And** I can navigate to the next step in the wizard

**AC6 - A Provider uploads a document when creating a new resource description via UI, but decides to remove it before submission**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**and** I am on the step 'Contract Clauses' in the wizard

**and** I have chosen to add a new contract clause in the UI wizard,

**and** I have provided the values of the properties of the contract clause

**and** I have uploaded a document

**When** I want to change the document before submission

**Then** I can click on the button to remove the current document

**And** the previously linked document metadata is unlinked from the contract clause (overwriting the previously linked metadata)

**And** I can navigate to the next step in the wizard

**References / Supporting Material / Documentation / Validation rules:** Contract Clauses management - SIMPL - Confluence

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16251 - A Provider adds contract clauses to a new Resource description via UI](../README.md) (Epic)

