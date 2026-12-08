<!--
key: SIMPL-2203
type: Epic
summary: Monitoring and warning of onboarding request with a new comment
status: Defined
priority: Low
epic_name: Monitoring and warning of onboarding request with a new comment
requirement_type: [Functional]
parents: [SIMPL-10497]
children: [SIMPL-6346, SIMPL-6351, SIMPL-6619]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2203 - Monitoring and warning of onboarding request with a new comment

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-10497](../README.md) (L2) › SIMPL-2203 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Monitoring and warning of onboarding request with a new comment**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

have a monitoring service that detects new onboarding request comments,

**So that**

I can warn the recipient (either the dataspace governance authority or the applicant dataspace participant) about the comment

**Acceptance Criteria**

1. **GIVEN** that I am dataspace governance authority user, responsible for reviewing onboarding requests\
    **WHEN** the applicant who manages the onboarding request on behalf of their organisation adds a new comment on the onboarding request\
    **THEN** I receive a notification informing me that a new comment has been inserted
2. **GIVEN** that I am dataspace governance authority user, responsible for managing the onboarding request on behalf of my organisation \
    **WHEN** when the user responsible for reviewing onboarding requests adds a comment to my onboarding request\
    **THEN** I receive a notification informing me that a new comment has been inserted

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10497 - Onboarding request notifications and warnings](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6346 - Governance Authority warned when new comment is inserted](Story-SIMPL-6346/README.md) (Story)
- 🔗 [SIMPL-6351 - Applicant warned when new comment is inserted](Story-SIMPL-6351/README.md) (Story)
- 🔗 [SIMPL-6619 - \[API\] Event Log for new comments](Story-SIMPL-6619/README.md) (Story)

