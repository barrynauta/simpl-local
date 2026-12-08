<!--
key: SIMPL-19579
type: Epic
summary: End users management
status: Defined
priority: Low
epic_name: End users management
impact_on: Requirements
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1689]
children: [SIMPL-3992, SIMPL-4512, SIMPL-4513, SIMPL-4514, SIMPL-5413, SIMPL-5418, SIMPL-5433, SIMPL-10085, SIMPL-19915, SIMPL-19916, SIMPL-19917, SIMPL-19918, SIMPL-19919, SIMPL-19922, SIMPL-20362, SIMPL-20363, SIMPL-20364, SIMPL-21589, SIMPL-21662, SIMPL-21663, SIMPL-21681, SIMPL-21682]
created: 2025-10-15
updated: 2026-12-01
-->

# SIMPL-19579 - End users management

> **Trace:** [BP03B · SIMPL-10766](../../../README.md) (L0) › [SIMPL-1290](../../README.md) (L1) › [SIMPL-1689](../README.md) (L2) › SIMPL-19579 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Requirements** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **End users management**

<!-- field: description -->
## Description

**As a**

dataspace participant

**I want to**

manage users of my Simpl-Open Agent

**So that**

I can ensure that only authorised users of my organisation can log into Simpl-Open

**Acceptance Criteria**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I update an end user by changing their related information \
    **THEN** the user can log into the Participant Agent and use the Simpl-Open functionalities with an updated configuration
2. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I delete an end user\
    **THEN** the user is not able to perform further logins into the Participant Agent
3. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I create an end user\
    **THEN** the user of my organisation can log into the Participant Agent and start using Simpl-Open functionalities
4. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I can disable an end user\
    **THEN** the user is unable to perform further logins into the Participant Agent
5. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I can enable an end user\
    **THEN** the user can log into Participant Agent

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1689 - Users and roles configuration](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-3992 - Management API for Agent Users](Story-SIMPL-3992/README.md) (Story)
- 🔗 [SIMPL-4512 - \[UI\] Agent users information page](Story-SIMPL-4512/README.md) (Story)
- 🔗 [SIMPL-4513 - \[UI\] Agent users information page - filtering](Story-SIMPL-4513/README.md) (Story)
- 🔗 [SIMPL-4514 - \[UI\] Agent users information page - ordering](Story-SIMPL-4514/README.md) (Story)
- 🔗 [SIMPL-5413 - \[UI\] Users information page - creating a new user](Story-SIMPL-5413/README.md) (Story)
- 🔗 [SIMPL-5418 - \[UI\] Users creation page](Story-SIMPL-5418/README.md) (Story)
- 🔗 [SIMPL-5433 - \[UI\]\[IMPROVEMENT\] Agent users information page - displaying roles for each user](Story-SIMPL-5433/README.md) (Story)
- 🔗 [SIMPL-10085 - \[API\] Disable/Enable user for accessing agent APIs](Story-SIMPL-10085/README.md) (Story)
- 🔗 [SIMPL-19915 - \[API\] \[IMPROVEMENT\] Participant retrieves the list of Participant's Agent users](Story-SIMPL-19915/README.md) (Story)
- 🔗 [SIMPL-19916 - \[API\] \[IMPROVEMENT\] Participant creates new user in the Participant's Agent](Story-SIMPL-19916/README.md) (Story)
- 🔗 [SIMPL-19917 - \[API\] \[IMPROVEMENT\] Participant retrieves a user of the Participant's Agent](Story-SIMPL-19917/README.md) (Story)
- 🔗 [SIMPL-19918 - \[API\] \[IMPROVEMENT\] Participant updates a user of the Participant's Agent](Story-SIMPL-19918/README.md) (Story)
- 🔗 [SIMPL-19919 - \[API\] \[IMPROVEMENT\] Participant deletes a user of the Participant's Agent](Story-SIMPL-19919/README.md) (Story)
- 🔗 [SIMPL-19922 - \[API\] Participant changes the user status](Story-SIMPL-19922/README.md) (Story)
- 🔗 [SIMPL-20362 - \[UI\] \[IMPROVEMENT\] User Management page](Story-SIMPL-20362/README.md) (Story)
- 🔗 [SIMPL-20363 - \[UI\] Participant updates a user of the Participant's Agent](Story-SIMPL-20363/README.md) (Story)
- 🔗 [SIMPL-20364 - \[UI\] Participant deletes a user of the Participant's Agent](Story-SIMPL-20364/README.md) (Story)
- 🔗 [SIMPL-21589 - \[UI\] \[IMPROVEMENT\] Participant changes the user status](Story-SIMPL-21589/README.md) (Story)
- 🔗 [SIMPL-21662 - \[API\] \[IMPROVEMENT\] Default role assigned to new end users in the Participant's Agent](Story-SIMPL-21662/README.md) (Story)
- 🔗 [SIMPL-21663 - \[API\] \[IMPROVEMENT\] Default role assigned on updating existing end users in the Participant's Agent](Story-SIMPL-21663/README.md) (Story)
- 🔗 [SIMPL-21681 - \[UI\] \[IMPROVEMENT\] SIMPL_USER role pre-selected in the create end user page in the Participant's Agent](Story-SIMPL-21681/README.md) (Story)
- 🔗 [SIMPL-21682 - \[UI\] \[IMPROVEMENT\] SIMPL_USER role pre-selected in the update end user page in the Participant's Agent](Story-SIMPL-21682/README.md) (Story)

