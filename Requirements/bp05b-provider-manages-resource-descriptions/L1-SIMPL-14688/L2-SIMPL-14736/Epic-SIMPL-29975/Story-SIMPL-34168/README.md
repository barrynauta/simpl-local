<!--
key: SIMPL-34168
type: Story
summary: "[UI] Add Resource Consent Contract Clause to Resource Description"
status: PBI Defined
priority: High
to_integrate: "Yes"
parents: [SIMPL-29975]
created: 2026-10-01
updated: 2026-12-02
-->

# SIMPL-34168 - [UI] Add Resource Consent Contract Clause to Resource Description

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-14688](../../../README.md) (L1) › [SIMPL-14736](../../README.md) (L2) › [SIMPL-29975](../README.md) (Epic) › SIMPL-34168 (Story)
>
> **Story** · ⚪ **Planned** · To Integrate: **Yes**

<!-- field: description -->
## Description

##### User Story

**As a** Provider

**I want** to add a Resource Consent Contract Clause to a Resource Description

**So that** Consumers explicitly agree that access to the resource may be revoked if a Data Subject withdraws consent.

##### Description

To support Resource Consent Management, SD-Tooling shall allow Providers to upload and associate a Consent Contract Clause to a Resource Description.

From a UI perspective, this Contract Clause shall be managed within the existing **Contract Clauses** step of the Resource Description wizard. The uploaded document shall comply with the structure and metadata defined in SIMPL-34167.

The Resource Consent Contract Clause represents the agreement that the Consumer acknowledges that the Provider may change the status of the related Resource Consent Assertion to **WITHDRAWN**, resulting in the suspension of access to the resource when a Data Subject withdraws consent.

When a Resource Consent Access Policy is configured within the Service Policy section, a Resource Consent Contract Clause is required for the Resource Description. The Contract Clause shall be available within the Contract Clauses step of the Resource Description wizard.

The presence of the mandatory Resource Consent Contract Clause shall be validated by the backend when the Provider attempts to publish the Resource Description. If the required Contract Clause has not been provided, the publication shall be rejected and an appropriate error message shall be returned.

##### Acceptance Criteria

**AC1 – Resource Consent Contract Clause Availability and Mandatory Upload**

**Given** I am authenticated as a Provider

**And** I have permissions to manage Resource Descriptions

**And** I am creating or editing a Resource Description

**And** a Resource Consent Access Policy has been configured in the Service Policy section

**And** no Resource Consent Contract Clause has been added

**When** I try to publish the Resource Description

**Then** the publication is rejected

**And** an error message is returned stating that the Resource Consent Contract Clause is mandatory when a Resource Consent Access Policy is configured

-**Given** I am authenticated as a Provider-

-**And** I am creating or editing a Resource Description-

-**And** a Resource Consent Access Policy has been configured in the Service Policy section-

-**When** I access the Contract Clauses step of the wizard-

-**Then** the Resource Consent Contract Clause is available and mandatory-

-**And** the Provider must upload a document associated with the Resource Consent Contract Clause-

**AC2 – Upload Resource Consent Contract Clause Document**

**Given** a Resource Consent Access Policy has been configured

**When** I upload a document for the Resource Consent Contract Clause

**Then** the document is stored in provider storage

**And** the Contract Clause is associated with the Resource Description

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29975 - A Provider adds a contract clauses related resource consent of the data resource to a new resource description via UI](../README.md) (Epic)

