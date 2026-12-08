<!--
key: SIMPL-10173
type: L2 Requirement
summary: Configure a ruleset for the automatic validation of onboarding request documents
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Onboarding]
parents: [SIMPL-10171]
children: [SIMPL-8337, SIMPL-10507, SIMPL-10508, SIMPL-12326, SIMPL-19153, SIMPL-24264]
created: 2025-02-03
updated: 2026-12-01
-->

# SIMPL-10173 - Configure a ruleset for the automatic validation of onboarding request documents

> **Trace:** [BP02A · SIMPL-18783](../../README.md) (L0) › [SIMPL-10171](../README.md) (L1) › SIMPL-10173 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall support the configuration of validation rules to enable the automated validation of documents uploaded during participant onboarding.

Simpl shall, at the least, enable the following rules:

- rules to check whether a document has been uploaded.
- rules to validate the content of a document (delegated to an external validation service based on a well-established API contract)
- Any combination of the above.

By defining these types of rules, the governance authority can:

- define the conditions for automatic approval or rejection of onboarding requests.
- limit the number of onboarding requests to be validated manually.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10171 - Configure Onboarding Procedure Templates](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-8337 - Governance authority creates content check rules for automated document validation](Epic-SIMPL-8337/README.md) (Epic)
- 🔗 [SIMPL-10507 - Governance authority creates presence check rules to check if a document is uploaded](Epic-SIMPL-10507/README.md) (Epic)
- 🔗 [SIMPL-10508 - Governance Authority creates composite rules with custom logical conditions for document validation](Epic-SIMPL-10508/README.md) (Epic)
- 🔗 [SIMPL-12326 - Governance authority deletes a validation rule](Epic-SIMPL-12326/README.md) (Epic)
- 🔗 [SIMPL-19153 - Governance authority creates eIDAS rules for automated onboarding request validation](Epic-SIMPL-19153/README.md) (Epic)
- 🔗 [SIMPL-24264 - Governance authority deletes validation rules used in existing onboarding requests](Epic-SIMPL-24264/README.md) (Epic)

