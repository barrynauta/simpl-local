<!--
key: SIMPL-20783
type: Story
summary: "API for Resource – Workflow Association and Configuration Validation"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-22371]
created: 2025-11-16
updated: 2026-12-01
-->

# SIMPL-20783 - API for Resource – Workflow Association and Configuration Validation

> **Trace:** [SA01 · SIMPL-16074](../../../../README.md) (L0) › [SIMPL-19291](../../../README.md) (L1) › [SIMPL-19319](../../README.md) (L2) › [SIMPL-22371](../README.md) (Epic) › SIMPL-20783 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Provider

**I want to** associate a resource processing workflow with a specific target resource

**So that** the target resource can be automatically processed when consumed, ensuring that the Consumer receives data in the expected form and quality.

#### Acceptance Criteria:

**Workflow Association**

**Scenario:** The provider wants to associate its resource with a previously defined workflow and its configuration, which will be executed at resource consumption time. The association is performed when the resource description is submitted, if the selected workflow exists and the configuration provided is valid according to its configuration schema.

**Positive Case:**

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a previously defined workflow

**And** I have provided a configuration valid for the associated configuration schema of the workflow

**When** I submit the resource description with the workflow and its configuration

**Then** the API validates the configuration

**And** the API associates the resource with the selected workflow and the provided configuration

**And** the association is stored in the asset orchestrator registry storage

**And** the API responds with status code 201

**Negative Case:**

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a workflow that does not exist

**When** I submit the resource description with the workflow and its configuration

**Then** the API rejects the association due to the identified workflow not existing

**And** no association is stored

**And** the API responds with status code 404

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a previously defined workflow

**And** I have provided a configuration not valid for the associated configuration schema of the workflow

**When** I submit the resource description with the workflow and its configuration

**Then** the API validates the configuration

**And** the API rejects the association due to an invalid configuration

**And** the API responds with status code 400

**And** a clear error message describing the validation issues is presented

**Configuration Validation**

**Scenario:** The provider wants to validate the workflow configuration already during the configuration definition step of the resource description, in order to receive faster feedback on configuration errors. The validation is performed against a configuration schema defined during the workflow definition phase.

**Positive Case:**

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a previously defined workflow

**And** I have provided a configuration valid for the associated configuration schema of the workflow

**And** I want to validate the configuration before submitting the resource description

**When** I submit the configuration for validation via the API

**Then** the API validates the provided configuration against the defined configuration schema

**And** the API confirms that the configuration is valid by responding with status code 200

**Negative Case:**

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a previously defined workflow

**And** I have provided a configuration not valid for the associated configuration schema of the workflow

**And** I want to validate the configuration before submitting the resource description

**When** I submit the configuration for validation via the API

**Then** the API rejects the configuration by responding with status code 200

**And** a clear error message describing the validation issues is presented

**Given** I am an authenticated user with a resource description management role

**And** I am creating a resource description

**And** I have identified a previously defined workflow

**And** I want to validate the configuration before submitting the resource description

**When** I submit the configuration for validation via the API with an invalid request parameter,

**Then** the API rejects the configuration by responding with status code 400

**And** a clear error message describing the validation issues is presented

#### Additional Notes:

The purpose of this US is to contribute to the implementation of a scenario in which a Data Provider wants to execute a previously defined workflow on their resource at the moment the resource is consumed by a Consumer.

From a functional perspective, the scenario described above can be divided into three phases:

1. *Definition phase*: a workflow designer from the provider designs the workflow and its configuration (or an existing workflow is reused).
2. *Association phase*: the provider defines the resource description and selects the workflow to be executed upon consumption, including its configuration. The association between the resource, the workflow, and its configuration takes place at the time the resource description is submitted, after validating the existence of the workflow and the validity of the configuration.
3. *Consumption phase*: the consumer requests access to the dataset, and the associated workflow is automatically executed.

This US focuses on the *Association phase.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-22371 - A Participant associates an event-triggered data orchestration workflow to a resource description](../README.md) (Epic)

