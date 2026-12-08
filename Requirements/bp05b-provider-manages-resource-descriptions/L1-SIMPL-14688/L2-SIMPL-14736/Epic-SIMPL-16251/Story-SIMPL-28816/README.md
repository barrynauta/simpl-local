<!--
key: SIMPL-28816
type: Story
summary: A Provider adds an SLA to a new resource description via UI
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Resource Offering Editor]
parents: [SIMPL-16251]
created: 2026-06-15
updated: 2026-12-01
-->

# SIMPL-28816 - A Provider adds an SLA to a new resource description via UI

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-16251](../README.md) (Epic) › SIMPL-28816 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider end user

**I want to** to add the data of the contract clause 'SLA' to a new resource description via UI

**so that** I can ensure that the new resource description includes all relevant information to be compliant with the schema of the contract clause 'SLA'

**Acceptance Criteria**

**AC1 - A Provider adds a contract clause of type 'SLA' to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step 'Contract Clauses' in the wizard

**And** I choose to add a new contract clause of type 'SLA' in the UI wizard,

**Then** the UI shows the properties of the contract clause of type 'SLA':

- Title;
- Source.

**AC2 - A Provider finishes adding a contract clause of type 'SLA' to a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**and** I reach the step 'Contract Clauses' in the wizard

**and** I choose to add a new contract clause of type 'SLA' in the UI wizard,

**When** I provide the values of the properties of the contract clause of type 'SLA':

- Title (Text);
- Source (Upload a document\*).

**Then** I can proceed adding SLA entries to the SLA in the wizard.

**And** the uploaded document (if any) is stored and the document metadata is generated (documentId, hash, hashAlgorithm) and linked to the contract clause

\*\*Note:\* The upload of the document is covered in \[REDACTED\]

**AC3 - A Provider adds an SLA entry to an SLA in a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step 'Contract Clauses' in the wizard

**And** I have added a new contract clause of type 'SLA' in the UI wizard,

**Then** the UI shows the properties of the SLA entry:

- SLA type;
- SLA target;
- Operator;
- SLA unit.

Then I can proceed adding SLA entries to the SLA in the wizard.

**AC4 - A Provider finishes adding an SLA entry to an SLA in a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step 'Contract Clauses' in the wizard

**And** I have added a new contract clause of type 'SLA' in the UI wizard,

**When** I provide the values of the properties of the SLA entry:

- SLA type (Text);
- SLA target (Text);
- Operator (Comparison operator);
- SLA unit (Text).

**Then** I can proceed adding another SLA entry to the SLA in the wizard or finish adding the SLA.

**AC5 - A Provider finishes adding an SLA in a new resource description via UI**

**Given** I am authenticated as a Provider end user

**and** I have a role authorising the management of resource descriptions

**and** I am creating a new resource description

**When** I reach the step 'Contract Clauses' in the wizard

**And** I have added a new contract clause of type 'SLA' in the UI wizard,

**And** I have added one or more SLA entries to the SLA,

**And** I choose to finish editing the SLA

**Then** a contract clause of type 'SLA' is associated with the current resource description being created

**And** I can navigate to the next step in the wizard

**AC6 - Syntactically invalid data metadata prevents submission of the resource description via UI**

**Given** I am authenticated as a Provider end user

**And** I have a role authorising the management of resource descriptions

**And** I am creating a new resource description

**When** I enter a value in a data metadata field that does not comply with the field validation rules of the contract clause

**Then** the invalid field is visually highlighted

**And** an error message is displayed next to the field indicating that the value is not valid

**And** the Sign & Submit action is disabled

**And** I cannot proceed with the publication of the resource description until all invalid values are corrected

**AC7 - A Provider uploads a document when creating a new resource description via UI, but decides to replace it before submission**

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

**AC8 - A Provider uploads a document when creating a new resource description via UI, but decides to remove it before submission**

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

