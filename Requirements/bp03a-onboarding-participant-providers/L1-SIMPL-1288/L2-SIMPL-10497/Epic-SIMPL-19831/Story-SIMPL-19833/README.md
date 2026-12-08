<!--
key: SIMPL-19833
type: Story
summary: Applicant warned when onboarding request status changes
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-19831]
created: 2025-10-22
updated: 2026-12-01
-->

# SIMPL-19833 - Applicant warned when onboarding request status changes

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-19831](../README.md) (Epic) › SIMPL-19833 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

\_The onboarding request statuses are described here: \[REDACTED\]

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT)

**I want to**

be warned via email notification when the governance authority changes the status of my onboarding request (either manually or via automatic validation)

**So that**

after receiving the email, I can log in to the onboarding system and take action if necessary

**Acceptance Criteria**

1. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** a user with the NOTARY role approves the onboarding request \
    **AND** the onboarding request status changes to APPROVED\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to open directly the onboarding request details (see email content proposal below)
2. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** the onboarding request is automatically approved\
    **AND** the onboarding request status changes to APPROVED\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to open directly the onboarding request details (see email content proposal below)
3. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** a user with the NOTARY role rejects the onboarding request \
    **AND** the onboarding request status changes to REJECTED\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to open directly the onboarding request details (see email content proposal below)
4. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** a user with the NOTARY role requests a revision on the onboarding request \
    **AND** the onboarding request status changes to IN PROGRESS\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to open directly the onboarding request details (see email content proposal below)
5. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** my onboarding request is automatically temporary rejected\
    **AND** the onboarding request status changes to IN PROGRESS\
    **THEN** I want to receive an email notification that informs me about the new status\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request, and a link to the onboarding request to open directly the onboarding request details (see email content proposal below)
6. **GIVEN**  that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** my onboarding request expires\
    **THEN** I want to receive an email notification that informs me about the deletion of the onboarding request\
    **AND** the email contains the following information: applicant organisation name, the new status of the onboarding request, the creation date of the onboarding request (see email content proposal below)

---

**Mail content proposal (AC1 to AC5):**

***Subject:*** *\[Applicant Organisation Name\] - Onboarding Request \[New Status\]*

*Dear **\[FirstName\]**,*

*Your onboarding request for **\[Applicant Organisation Name\],** created on **\[Onboarding Request Creation Date\]** has been updated to **\[New Status\]**.*

*To review the request, open the following link: **\[Link to Onboarding Request\]***

*Thank you*

**Mail content proposal (AC6):**

***Subject:*** *\[Applicant Organisation Name\] - Onboarding Request Deleted*

*Dear **\[FirstName\]**,*

*Your onboarding request for **\[Applicant Organisation Name\],** created on **\[Onboarding Request Creation Date\]** has been deleted due to inactivity.*

*To start a new onboarding application, open the following link: ***\[Link to Onboarding Request\]****

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19831 - Monitoring and warning of onboarding request status change](../README.md) (Epic)

