<!--
key: SIMPL-15670
type: Story
summary: "[API][IMPROVEMENT]  Certificate Signing Request submission forbidden if participant has an active credential"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-10592]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15670 - [API][IMPROVEMENT]  Certificate Signing Request submission forbidden if participant has an active credential

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-15670 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), willing to store a newer Certificate Signing Request for my accepted onboarding request

**I want to**

be prevented from replacing the Certificate Signing Request if the participant already has an active credential

**So that**

renewal and credential lifecycle management are handled exclusively by Dataspace Governance Authority users after onboarding is completed

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user with the APPLICANT role\
    **AND** the participant with the specified participantId exists\
    **AND** I am authorised to operate on this participant (i.e., I am the same APPLICANT who initiated the onboarding)\
    **AND** an active credential has already been issued for this participant\
    **WHEN** I send a PUT /participants/{participantId}/csr request\
    **THEN** the API returns HTTP 403 Forbidden\
    **AND** the CSR is not accepted or updated

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

