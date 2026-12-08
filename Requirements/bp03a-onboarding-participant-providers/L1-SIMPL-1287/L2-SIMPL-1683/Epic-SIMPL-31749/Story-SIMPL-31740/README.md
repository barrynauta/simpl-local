<!--
key: SIMPL-31740
type: Story
summary: "[UI] Governance Authority views the organization agent's public url"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31749]
created: 2026-08-14
updated: 2026-12-01
-->

# SIMPL-31740 - [UI] Governance Authority views the organization agent's public url

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-31749](../README.md) (Epic) › SIMPL-31740 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves SIMPL-14557 . The organization agent's public URL for a participant will be shown in the participant details page.*

---

**As a**

Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, viewing the details page of a participant (identity-provider/participants/{participantId})

**I want to** via UI, view participants' agent's public URL

**So that** I have a complete view of the participant's identity information

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** the participant has been created with a public gateway URL\
    **WHEN** I open the page to see the participant details\
    **THEN** I see the public gateway URL of the participant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31749 - Governance Authority issues credentials to approved data space participant (Extension)](../README.md) (Epic)

