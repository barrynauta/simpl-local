<!--
key: SIMPL-19831
type: Epic
summary: Monitoring and warning of onboarding request status change
status: Defined
priority: Low
epic_name: Monitoring and warning of onboarding request status change
requirement_type: [Functional]
parents: [SIMPL-10497]
children: [SIMPL-6620, SIMPL-19832, SIMPL-19833]
created: 2025-10-22
updated: 2026-12-01
-->

# SIMPL-19831 - Monitoring and warning of onboarding request status change

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-10497](../README.md) (L2) › SIMPL-19831 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Monitoring and warning of onboarding request status change**

<!-- field: description -->
## Description

*Context: the statuses of an onboarding request are documented in \[REDACTED\]*

---

**As a**

Dataspace Governance Authority,

**I want to**

have a monitoring service that detects onboarding request status changes,

**So that**

I can notify the relevant party (either the Dataspace Governance Authority or the applicant dataspace participant) about the status change

**Acceptance Criteria**

1. **GIVEN** that I am dataspace governance authority user, responsible for reviewing onboarding requests\
    **WHEN** the applicant who manages the onboarding request on behalf of their organisation changes the status of the onboarding request\
    **THEN** I receive a notification informing me that the onboarding request status has changed
2. **GIVEN** that I am dataspace governance authority user, responsible for managing the onboarding request on behalf of my organisation \
    **WHEN** the user responsible for reviewing onboarding requests changes the status of my onboarding request\
    **THEN** I receive a notification informing me that my onboarding request status has changed
3. **GIVEN** that I am dataspace governance authority user, responsible for managing the onboarding request on behalf of my organisation \
    **WHEN** my onboarding request is automatically approved or temporarily rejected\
    **THEN** I receive a notification informing me that my onboarding request status has changed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10497 - Onboarding request notifications and warnings](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6620 - \[API\] Event Log for status changes](Story-SIMPL-6620/README.md) (Story)
- 🔗 [SIMPL-19832 - Governance Authority warned when onboarding request status changes](Story-SIMPL-19832/README.md) (Story)
- 🔗 [SIMPL-19833 - Applicant warned when onboarding request status changes](Story-SIMPL-19833/README.md) (Story)

