<!--
key: SIMPL-11873
type: Epic
summary: Dataspace Governance Authority - Credentials information on participants
status: In Progress
priority: Medium
epic_name: Dataspace Governance Authority - Credentials information on participants
impact_on: Business
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-10572]
children: [SIMPL-1119, SIMPL-1120, SIMPL-1121, SIMPL-1122, SIMPL-1123, SIMPL-2867, SIMPL-3996, SIMPL-10509, SIMPL-14408, SIMPL-14411, SIMPL-14420, SIMPL-14421, SIMPL-14429, SIMPL-14441, SIMPL-14531, SIMPL-14542, SIMPL-14544, SIMPL-14557, SIMPL-14579, SIMPL-14580, SIMPL-14581, SIMPL-14989, SIMPL-15701]
created: 2025-04-01
updated: 2026-12-01
-->

# SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants

> **Trace:** [SA03 · SIMPL-10778](../../../README.md) (L0) › [SIMPL-1292](../../README.md) (L1) › [SIMPL-10572](../README.md) (L2) › SIMPL-11873 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Impact on: **Business** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Dataspace Governance Authority - Credentials information on participants**

<!-- field: description -->
## Description

**As A**

Dataspace Governance Authority

**I want to**

check each participant's information, including credentials status and expiration time within the managed dataspace

**So that**

I can make informed decisions regarding participant access

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I access an overview of dataspace participants\
    **THEN** I can understand the current credential state and validity of each participant
2. **GIVEN** that I am a Dataspace Governance Authority user with the appropriate role\
    **WHEN** I inspect a specific participant\
    **THEN** I can view detailed insights into their credential lifecycle status

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10572 - Governance Authority - Credentials actions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-1119 - \[UI\] Governance Authority views participants management page](Story-SIMPL-1119/README.md) (Story)
- 🔗 [SIMPL-1120 - \[UI\] Governance Authority filters participants list](Story-SIMPL-1120/README.md) (Story)
- 🔗 [SIMPL-1121 - \[UI\] Governance Authority orders participants list](Story-SIMPL-1121/README.md) (Story)
- 🔗 [SIMPL-1122 - \[UI\] Governance Authority views participant details](Story-SIMPL-1122/README.md) (Story)
- 🔗 [SIMPL-1123 - \[API\] Governance Authority retrieves onboarded participants](Story-SIMPL-1123/README.md) (Story)
- 🔗 [SIMPL-2867 - \[UI\] Governance Authority views participant's public key details in the UI](Story-SIMPL-2867/README.md) (Story)
- 🔗 [SIMPL-3996 - \[API\] Governance Authority retrieves credential validity status of a participant](Story-SIMPL-3996/README.md) (Story)
- 🔗 [SIMPL-10509 - \[API\] \[IMPROVEMENT\] Governance Authority retrieves credential status](Story-SIMPL-10509/README.md) (Story)
- 🔗 [SIMPL-14408 - \[API\] Dataspace Governance Authority retrieves the list of dataspace participants](Story-SIMPL-14408/README.md) (Story)
- 🔗 [SIMPL-14411 - \[API\] Dataspace Governance Authority agent creates a participant](Story-SIMPL-14411/README.md) (Story)
- 🔗 [SIMPL-14420 - \[API\] Dataspace Governance Authority retrieves participant's details](Story-SIMPL-14420/README.md) (Story)
- 🔗 [SIMPL-14421 - \[API\] Dataspace Governance Authority retrieves a participant certificate signing request](Story-SIMPL-14421/README.md) (Story)
- 🔗 [SIMPL-14429 - \[API\] Dataspace Governance Authority retrieves the credentials of a participant](Story-SIMPL-14429/README.md) (Story)
- 🔗 [SIMPL-14441 - \[API\] Dataspace Governance Authority retrieves a credential by its identifier](Story-SIMPL-14441/README.md) (Story)
- 🔗 [SIMPL-14531 - \[UI\]\[REFACTOR\] Dataspace Governance Authority viewing the onboarded participants list](Story-SIMPL-14531/README.md) (Story)
- 🔗 [SIMPL-14542 - \[UI\]\[REFACTOR\] Dataspace Governance Authority ordering the onboarded participants list](Story-SIMPL-14542/README.md) (Story)
- 🔗 [SIMPL-14544 - \[UI\]\[REFACTOR\] Dataspace Governance Authority filters the onboarded participants list](Story-SIMPL-14544/README.md) (Story)
- 🔗 [SIMPL-14557 - \[UI\]\[REFACTOR\] Dataspace Governance Authority views participant details from the list](Story-SIMPL-14557/README.md) (Story)
- 🔗 [SIMPL-14579 - \[UI\] Dataspace Governance Authority filters participant credentials](Story-SIMPL-14579/README.md) (Story)
- 🔗 [SIMPL-14580 - \[UI\] Dataspace Governance Authority sorts participant credentials](Story-SIMPL-14580/README.md) (Story)
- 🔗 [SIMPL-14581 - \[UI\] Dataspace Governance Authority views participant credential renewal request](Story-SIMPL-14581/README.md) (Story)
- 🔗 [SIMPL-14989 - \[UI\] Dataspace Governance Authority manages participant active credential from participant details page](Story-SIMPL-14989/README.md) (Story)
- 🔗 [SIMPL-15701 - \[API\] Dataspace Governance Authority and Applicant users retrieves participant's details](Story-SIMPL-15701/README.md) (Story)

