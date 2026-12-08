<!--
key: SIMPL-6346
type: Story
summary: Governance Authority warned when new comment is inserted
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-2203]
created: 2024-10-18
updated: 2026-12-01
-->

# SIMPL-6346 - Governance Authority warned when new comment is inserted

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-2203](../README.md) (Epic) › SIMPL-6346 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the Tier2 authorization operator (NOTARY) role, responsible for the review of applicants' onboarding requests in a data space

**I want to**

be warned via email notification when an applicant inserts new comments on the onboarding request

**So that**

I am notified when the APPLICANT inserts a comment and can review it in the email, allowing me to log in to the onboarding system and take action if necessary

**Acceptance Criteria**

1. **GIVEN** that I am a governance authority user with the Tier2 authorization operator (NOTARY) role\
    **WHEN** an applicant adds a comment to an onboarding request\
    **THEN** I receive an email notification that informs me about the comment\
    **AND** the email contains the following information: applicant organization name, the creation date of the onboarding request, the content of the comment, and a link to the onboarding request to quickly open the onboarding request details (see email content proposal below)

---

**Mail content proposal:**

***Subject:*** *New Comment: \[Applicant Organization Name\] Onboarding Request*

*Hello,*

***\[Applicant Organization Name\]** has added a comment to their onboarding request (created on **\[Creation Date\]**).*

***Comment:***

*"\[Comment Content\]"*

*To review the request, open the following link: **\[Link to Onboarding Request\]***

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2203 - Monitoring and warning of onboarding request with a new comment](../README.md) (Epic)

