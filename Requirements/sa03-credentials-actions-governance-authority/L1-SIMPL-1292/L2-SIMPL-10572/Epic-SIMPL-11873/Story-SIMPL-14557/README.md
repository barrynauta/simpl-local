<!--
key: SIMPL-14557
type: Story
summary: "[UI][REFACTOR] Dataspace Governance Authority views participant details from the list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14557 - [UI][REFACTOR] Dataspace Governance Authority views participant details from the list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14557 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Management Page in the Dataspace Governance Authority agent

**I want to**

click on a participant row in the list and navigate to their detail page

**So that**

I can inspect the identity information and credentials associated with that participant

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the IATTR_M role\
    **WHEN** I am viewing the onboarded participants list\
    **THEN** each row in the table is clickable and opens the corresponding participant's detail page
2. **GIVEN** that I am logged in with the IATTR_M role\
    **AND** I click on a participant row\
    **WHEN** I am redirected to the participant detail page\
    **THEN** I can see the following information and buttons:
    1. the participant's actual active credential id,
    2. the participant's actual active credential expiration date (as reported by the participant agent during the credential installation),
    3. the organization name,
    4. the onboarding date,
    5. an Identity Attributes section showing all attributes associated with the participant,
    6. a Credentials section listing all credentials associated with the participant
    7. a button to suspend/reactivate the current active credential (if any)
    8. a button to renew the participant credential

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

