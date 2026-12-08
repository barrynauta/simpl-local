<!--
key: SIMPL-19832
type: Story
summary: Governance Authority warned when onboarding request status changes
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-19831]
created: 2025-10-22
updated: 2026-12-01
-->

# SIMPL-19832 - Governance Authority warned when onboarding request status changes

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-19831](../README.md) (Epic) › SIMPL-19832 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

\_The onboarding request statuses are described here: \[REDACTED\]

---

**As A**

dataspace governance authority user with the Tier2 authorization operator (NOTARY) role, responsible for the review of applicants onboarding requests in a data space

**I want to**

be warned via email notification when an applicant submits a valid onboarding request

**So that**

after receiving the email, I can determine whether I need to review the request manually or be aware that it has been automatically validated

**Acceptance Criteria**

1. **GIVEN** that I am a governance authority user with the Tier2 authorisation operator (NOTARY) role\
    **WHEN** an applicant submits the onboarding request\
    **AND** the onboarding request status is ultimately updated to IN REVIEW (if rules are present, after passing the rule evaluation phase)\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to quickly open the onboarding request details (see email content proposal below)
2. **GIVEN** that I am a governance authority user with the Tier2 authorisation operator (NOTARY) role\
    **WHEN** an applicant submits the onboarding request\
    **AND** the onboarding request status is automatically updated to APPROVED due to an automatic validation\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to quickly open the onboarding request details (see email content proposal below)

---

**Mail content proposal (IN REVIEW):**

***Subject:*** *\[Applicant Organisation Name\] - Onboarding Request Ready for Review*

*Dear **\[FirstName\]**,*

*The onboarding request for **\[Applicant Organisation Name\],** created on **\[Onboarding Request Creation Date\]** is ready for review.*

*To review the request, open the following link: **\[Link to Onboarding Request\]***

*Thank you*

**Mail content proposal (AUTOMATICALLY APPROVED):**

***Subject:*** *\[Applicant Organisation Name\] - Onboarding Request Automatically Approved*

*Dear **\[FirstName\]**,*

*The onboarding request for **\[Applicant Organisation Name\],** created on **\[Onboarding Request Creation Date\]** has been automatically approved.*

*To review the request, open the following link: **\[Link to Onboarding Request\]***

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19831 - Monitoring and warning of onboarding request status change](../README.md) (Epic)

