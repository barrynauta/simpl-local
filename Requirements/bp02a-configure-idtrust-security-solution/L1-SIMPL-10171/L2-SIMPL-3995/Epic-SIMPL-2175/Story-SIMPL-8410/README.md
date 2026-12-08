<!--
key: SIMPL-8410
type: Story
summary: "[API] Add the \"name\" attribute to document templates"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2175]
created: 2024-12-09
updated: 2026-12-01
-->

# SIMPL-8410 - [API] Add the "name" attribute to document templates

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-8410 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Description**

*When creating a document validation rule (see \[REDACTED\]) the user must select the document associated with the rule (see the foreign key between the validation_rule and the document_template table in the Data Model).*

*Currently, the only readable attribute of a document template is the "Description" (see the document_template table in the Physical Data Model of Onboarding Microservice), which may be too long to be rendered in a dropdown menu for the document selection during the creation of an onboarding rule.*

*To help the user read a short meaningful name in the dropdown menu of a rule creation section, add the required "name" attribute to the Document Template entity so that the document template name is shown to the user instead of the document template description.*

**\[image: image-2024-12-11-12-33-38-719.png\]**

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role, viewing details of an onboarding template for a given participant type.

**I want to**

via API, be able to add a document name to a document template

**So that**

a short descriptive name can be read and used whenever a pointer to a document must be shown

**Acceptance Criteria**

1.  **Given that I am logged in as Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* I want to create an onboarding procedure template via PUT /onboarding-template/{participantType} and be able to define a name for each document template and the name is stored in the document template data along the description**
2.  **Given that I am logged in as Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* I want to update an onboarding procedure template via PUT /onboarding-template/{participantType} and be able to update a name for each document template and the name is stored in the document template data along the description**
3.  {\*}Given that I am logged in as Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* I want to GET  /onboarding-template/{participantType} and be able to read a name for each document template attached to the onboarding procedure template**\***

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

