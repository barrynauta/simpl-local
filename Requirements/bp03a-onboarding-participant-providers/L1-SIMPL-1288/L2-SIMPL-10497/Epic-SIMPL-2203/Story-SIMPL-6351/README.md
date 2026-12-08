<!--
key: SIMPL-6351
type: Story
summary: Applicant warned when new comment is inserted
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-2203]
created: 2024-10-18
updated: 2026-12-01
-->

# SIMPL-6351 - Applicant warned when new comment is inserted

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-2203](../README.md) (Epic) › SIMPL-6351 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT)

**I want to**

be warned via email notification when the governance authority user inserts new comments on the onboarding request

**So that**

I can review the comment in the email and log in to the onboarding system and take action if necessary

**Acceptance Criteria**

1. **GIVEN** that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT\
    **WHEN** a user with the NOTARY role adds a comment to an onboarding request\
    **THEN** I want to receive an email notification that informs me about the comment\
    **AND** the email contains the following information: applicant organization name, the content of the comment, the creation date of the onboarding request, and a link to the onboarding request to quickly open the onboarding request details (see email content proposal below)

---

**Mail content proposal:**

**Subject:** New comment on your onboarding request

*Hello,*

*The Dataspace Governance Authority has added a comment to your onboarding request for **\[Applicant Organization Name\]**.*

***Comment:***

*"\[Comment Content\]"*

*To review the request, open the following link: **`*`**`*`***\[Link to Onboarding Request\]**

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2203 - Monitoring and warning of onboarding request with a new comment](../README.md) (Epic)

