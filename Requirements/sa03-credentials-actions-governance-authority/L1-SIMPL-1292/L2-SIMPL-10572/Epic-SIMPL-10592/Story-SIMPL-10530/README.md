<!--
key: SIMPL-10530
type: Story
summary: "[UI] [IMPROVEMENT] Governance Authority cannot revoke the Participant's credentials being already revoked"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10530 - [UI] [IMPROVEMENT] Governance Authority cannot revoke the Participant's credentials being already revoked

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-10530 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority, on the Participants Management page, viewing the onboarded participants table list after revoking a participant credentials

**I want to**

see participants with revoked credentials remain in the table list with a "Revoked" status and ensure that the revocation is not possible for participants with revoked credentials

**So that**

I can identify revoked participants and not mistakenly attempt to revoke an already revoked credential

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list on the Participants Management page, when the user revokes a participant's credentials using the "Revoke Credentials" button, then the participant remains visible in the table list but with the status cell updated to "Revoked".**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list, when a participant has a "Revoked" status, then the "Revoke Credentials" button is disabled, preventing further revocation attempts.**
3. **Given that the user is logged in without the IATTR_M role in the Dataspace Governance Authority and tries to access the Participants Management page, then the system should redirect them to a 401 Landing Page, preventing unauthorized access.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

