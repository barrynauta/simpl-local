<!--
key: SIMPL-14531
type: Story
summary: "[UI][REFACTOR] Dataspace Governance Authority viewing the onboarded participants list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-04
-->

# SIMPL-14531 - [UI][REFACTOR] Dataspace Governance Authority viewing the onboarded participants list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14531 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority \_\_ user with the Tier 2 identity attributes manager (IATTR_M) role, accessing the Participant Management Page in the Dataspace Governance Authority agent

**I want to**

view a list of all participants that have been onboarded in the dataspace

**So that**

I can manage their identity in the dataspace

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the onboarded participants list page\
    **THEN** I can see a table listing all participants retrieved from the Dataspace Governance Authority\
    **AND** each row contains the following details:
    1. organization name (organization field from the underlying service),
    2. onboarding date (creationTimestamp from the underlying service),
    3. last update date (updateTimestamp from the underlying service),
    4. the participant actions on the active credential (if any): revoke or suspending/reactivating
2. **GIVEN** that I am an unauthenticated user\
    **WHEN** I access the onboarded participants list page\
    **THEN** I am shown a 401 Unauthorized landing page
3. **GIVEN** that I am a user without the IATTR_M role\
    **WHEN** I access the onboarded participants list page\
    **THEN** I am shown a 403 Forbidden landing page

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

