<!--
key: SIMPL-17750
type: Story
summary: "[UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is installed"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2257]
created: 2025-09-03
updated: 2026-12-01
-->

# SIMPL-17750 - [UI][IMPROVEMENT] Disable Download participant credential for APPLICANT once credential is installed

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-17750 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant (logged in as APPLICANT) who belongs to an onboarded participant with an active credential on their agent, navigating to the approved onboarding request summary page

**I want to**

be prevented from downloading the credentials from the summary page

**So that**

I cannot download the credentials once the onboarding is complete and credential management has moved to the Dataspace Governance Authority.

**Acceptance Criteria:**

1. **GIVEN** I am authenticated with the APPLICANT role\
    **AND** the specified onboarding request belongs to the participant I onboarded\
    **AND** the participant's agent has no installed credentials\
    **WHEN** I view the onboarding request summary page\
    **THEN** a Download credential button is enabled
2. **GIVEN** I am authenticated with the APPLICANT role\
    **AND** the specified participant is the one I onboarded\
    **AND** the participant already has an installed (active) credential\
    **WHEN** I view the onboarding request summary page\
    **THEN** the Download credential button is disabled (non-interactive)\
    **AND** on hover, a tooltip/message is displayed explaining that credentials cannot be downloaded once installed, as credential management is handled by the Dataspace Governance Authority

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

