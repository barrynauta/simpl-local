<!--
key: SIMPL-24290
type: Story
summary: "[API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "No"
parents: [SIMPL-2187]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24290 - [API][IMPROVEMENT] Applicant fetches the list of onboarding procedure templates

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-2187](../README.md) (Epic) › SIMPL-24290 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-5114 and allows a logged-in applicant to download the list of onboarding procedure templates. Prior to this story, the API is allowed only to users with the Tier 2 authorisation manager role. See SIMPL-24286 for context.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT), willing to create a new onboarding request

**I want to**

via API, fetch the list of the onboarding procedure templates

**So that**

I can identify the available participant types and reference a valid template ID when submitting a new onboarding request.

**Acceptance Criteria**

1. **GIVEN** that I am logged in as Applicant\
    **WHEN** I call GET v1/onboardingProcedureTemplates\
    **THEN** I receive a 200 OK response\
    **AND** the response contains the list of defined onboarding procedure templates

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2187 - Onboarding process submission](../README.md) (Epic)

