<!--
key: SIMPL-21478
type: Story
summary: "[UI] Federated end user views the Welcome Page in the Participant's agent"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-6274]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21478 - [UI] Federated end user views the Welcome Page in the Participant's agent

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19541](../../README.md) (L2) › [SIMPL-6274](../README.md) (Epic) › SIMPL-21478 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story covers the Welcome Page displayed by the frontend to federated end users who have not yet submitted any role request.*

*To Local End Users and Federated End Users who have submitted at least one role request, the Welcome Page is not displayed. Instead, the regular My Profile Page (as described in user story SIMPL-21474) is shown.*

*Reference for terms Federated End User and Local End User: Simpl-Open-Controlled Vocabulary Terms*

---

**As a**

federated end user accessing the Participant's Agent,

**I want to**

be guided through the initial onboarding process via the UI

**So that**

I'm aware of the process that needs to be followed to be onboarded into the participant's agent

**Acceptance Criteria:**

1. **GIVEN** I am an authenticated user of a Participant Agent\
    **AND** I have no roles assigned\
    **AND** I have never submitted a role request\
    **WHEN** I navigate to the My Profile page \
    **THEN** the Frontend displays a Welcome Page detailing the required onboarding steps, along with a "Create request" button to start the onboarding process by opening a role request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6274 - Participant end user requests role assignment](../README.md) (Epic)

