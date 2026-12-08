<!--
key: SIMPL-10489
type: L2 Requirement
summary: Onboarding request automated validation
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
components: [Onboarding]
parents: [SIMPL-1288]
children: [SIMPL-2199, SIMPL-8529, SIMPL-8530]
created: 2025-02-17
updated: 2026-12-01
-->

# SIMPL-10489 - Onboarding request automated validation

> **Trace:** [BP03A · SIMPL-10765](../../README.md) (L0) › [SIMPL-1288](../README.md) (L1) › SIMPL-10489 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl shall automatically verify onboarding request submissions and validate them against the rules defined in the onboarding request templates. Simpl shall store the result of the rule evaluation and provide it to the Governance Authority Representative, indicating whether the rules were executed successfully or not, along with the reason for any failures. Simpl shall support automatic approval or rejection of onboarding requests based on the evaluation results.

The evaluation of at least the following rules is supported:

- presence check rules to check if a document has been uploaded.
- content check rules to check the content of a document (delegated to an external validation service based on a well-established API contract)
- composite rule to evaluate any combination of content and presence rules
- eIDAS rule to evaluate the presence of eIDAS attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1288 - Onboarding of a new data space participant - review of the onboarding request](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](Epic-SIMPL-2199/README.md) (Epic)
- 🔗 [SIMPL-8529 - Governance Authority checks the outcome of rules execution for an onboarding request](Epic-SIMPL-8529/README.md) (Epic)
- 🔗 [SIMPL-8530 - Participant checks the outcome of rules execution for its onboarding requests](Epic-SIMPL-8530/README.md) (Epic)

