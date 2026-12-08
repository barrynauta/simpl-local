<!--
key: SIMPL-2867
type: Story
summary: "[UI] Governance Authority views participant's public key details in the UI"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-11873]
created: 2024-07-16
updated: 2026-12-01
-->

# SIMPL-2867 - [UI] Governance Authority views participant's public key details in the UI

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-2867 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager role* in the Dataspace Governance Authority, in the Participants Management page, viewing the participant detail information page

**I want to**

see the credential Expiration Date of the selected participant

**So that**

can use that information as required (knowing when the expiration of credential will occur)

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user is viewing the onboarded participants table list, then each row in the table is clickable.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks on a row in the onboarded participants table list, then the system navigates to the Participant detail information page for the selected participant.**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user is on the Participant detail information page, then the page displays the detailed information of the selected participant, including Participant name, Participant type, Applicant user email, Onboarding date, Participant Identifier, and the Participant credentials Expiration Date.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

