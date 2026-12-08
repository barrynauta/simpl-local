<!--
key: SIMPL-24267
type: Story
summary: "[API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "No"
parents: [SIMPL-24291]
created: 2026-02-20
updated: 2026-12-01
-->

# SIMPL-24267 - [API] [IMPROVEMENT] Enable the search by organisation name in the list of onboarding requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1673](../../README.md) (L2) › [SIMPL-24291](../README.md) (Epic) › SIMPL-24267 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-5236, by allowing a Notary or Applicant to filter onboarding requests by company name.*

---

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the public dataspace onboarding site (APPLICANT) or a user responsible for reviewing onboarding requests (NOTARY)

**I want to**

via API, search onboarding requests by company name

**So that**

the system returns only onboarding requests matching the specified company name

**Acceptance Criteria**

1. **GIVEN** that I am an APPLICANT willing to get the list of my onboarding requests\
    **WHEN** I call GET /onboardingRequests?organization={organizationName}\
    **THEN** I receive a 200 OK response\
    **AND** I receive a list of my onboarding requests whose organisation name contains the search query (case-insensitive match)
2. **GIVEN** that I am a NOTARY willing to get the list of Applicants' onboarding requests\
    **WHEN** I call GET /onboardingRequests?organization={organizationName}\
    **THEN** I receive a 200 OK response\
    **AND** the response contains the list of onboarding requests whose organisation name contains the search query (case-insensitive match)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24291 - Applicant creates multiple onboarding requests](../README.md) (Epic)

