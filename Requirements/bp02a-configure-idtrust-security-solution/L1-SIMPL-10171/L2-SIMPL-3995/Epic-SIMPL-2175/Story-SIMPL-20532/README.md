<!--
key: SIMPL-20532
type: Story
summary: "[API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding procedure templates"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2175]
created: 2025-11-11
updated: 2026-12-01
-->

# SIMPL-20532 - [API][IMPROVEMENT] Governance Authority Manages different document template types on onboarding procedure templates

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10171](../../../README.md) (L1) › [SIMPL-3995](../../README.md) (L2) › [SIMPL-2175](../README.md) (Epic) › SIMPL-20532 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*Epic for this US is SIMPL-2175. Reviewers to update it due to lack of permissions by the Author.*

*This User Story improves SIMPL-5114 by introducing the concept of* document *type into the API of the onboarding procedure templates.  Given the introduction of the eIDAS document in SIMPL-20516, there is a need to disambiguate between the current available documents that can be uploaded by users (document type UPLOAD), and the eIDAS documents that are fetched by the onboarding application (EIDAS) without requiring the user to upload them.*

*This user story contains only the acceptance criteria related to the new document type field.*

---

**As A**

Dataspace governance authority user with the *Tier 2 authorization manager (T2IAA_M)* role

**I want**

via an API, specify a type when creating a document template to an onboarding procedure template

**So that**

I can eventually handle multiple document types within an onboarding procedure template, depending on which features are enabled in the deployment configuration of the onboarding component ^(1)^

**Acceptance Criteria**

1. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *POST /onboardingProcedureTemplates*\
    **AND** for each documentTemplate in the *documentTemplates field* I specify a document type ^(1)^\
    **THEN** I receive a 201 Created response, and the document template is created with the appropriate type
2. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *POST /onboardingProcedureTemplates*\
    **AND** a documentTemplate in the *documentTemplates* list has the *type* set to null\
    **THEN** I receive a 201 Created, and the document is created with the UPLOAD type (default for retrocompatibility)
3. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *POST /onboardingProcedureTemplates*\
    **AND** a documentTemplate in the *documentTemplates* list has the *type* set to an invalid value ^(1)^\
    **THEN** I receive a 400 Bad Request with a message stating that the document template type is invalid
4. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}*\
    **AND** new documentTemplates in the *documentTemplates* field are added with document type ^(1)^\
    **THEN** I receive a 200 OK response and the document template is added to the onboarding template\*`*`
5. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}*\
    **AND** for existing documentTemplates in the *documentTemplates* field I change the document type \
    **THEN** I receive a 400 Bad Request with a message stating that document template type cannot be updated
6. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}*\
    **AND** a documentTemplate in the *documentTemplates* list has the *type* set to null\
    **THEN** I receive a 400 Bad Request with a message stating that the document template type is missing
7. **GIVEN** that I am authenticated with the T2IAA_M role\
    **WHEN** I call *PUT /onboardingProcedureTemplates/{onboardingProcedureTemplateId}*\
    **AND** a documentTemplate in the *documentTemplates* list has the *type* set to an invalid value \*\*\
    **THEN** I receive a 400 Bad Request with a message stating that the document template type is invalid

*^(1)^ At the moment, only UPLOAD (always enabled) and EIDAS (enabled only if the feature is enabled at deployment time) are allowed as document types. Please refer to the Onboarding OpenAPI definition for the list of valid document template type values. More document types may be added in the future.*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2175 - Onboarding Process Governance Framework - resources/documents](../README.md) (Epic)

