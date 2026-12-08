<!--
key: SIMPL-260
type: Story
summary: "[UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2179]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-260 - [UI] Applicant dataspace participant user access Public Dataspace Onboarding Site - access granted

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1291](../../../README.md) (L1) › [SIMPL-1672](../../README.md) (L2) › [SIMPL-2179](../README.md) (Epic) › SIMPL-260 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user of an applicant dataspace participant, responsible for onboarding the applicant dataspace participant, with an account in the dataspace governance authority

**I want to**

access the Restricted Dataspace Onboarding Site through keycloak configured into the dataspace governance authority agent (Tier 1)

**So that**

I access the Public Dataspace Onboarding Site

**Linked Sovereign X US ID**: ARU_US_005

**Acceptance Criteria:**

1. **Given that I am a user of an applicant dataspace participant with an account in the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site, I should be redirected to the keycloak login page configured into the dataspace governance authority agent (Tier 1).**
2. **Given that I am redirected to the keycloak login page, when I enter valid login credentials for the dataspace governance authority, I should be authenticated successfully.**
3. **Given that I am authenticated successfully by the dataspace governance authority, when I attempt to access the Public Dataspace Onboarding Site again, I should be granted access and directed to the onboarding procedure form.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2179 - Starting onboarding procedure](../README.md) (Epic)

