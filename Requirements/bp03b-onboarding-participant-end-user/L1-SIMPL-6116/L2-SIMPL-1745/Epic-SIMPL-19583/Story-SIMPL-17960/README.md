<!--
key: SIMPL-17960
type: Story
summary: "[UI][REFACTOR] Identity Attributes local copy information page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-19583]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17960 - [UI][REFACTOR] Identity Attributes local copy information page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-17960 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint called by the page functionality using the v2 endpoint. The AC1 was reworded accordingly.*

**As a**

user with Tier 1 user and role manager role (T1UAR_M) in a dataspace participant, viewing the Identity Attribute local copy information page

**I want to**

see a table list of identity attributes contained in the local copy with these headings: Name, Code, Assignable to roles, Last Synchronization Date

**So that**

I view the paginated list of identity attributes assigned to the specified participant, which are contained in the local copy

**Acceptance Criteria:**

1. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** I navigate to the Identity Attribute local copy information page\
    **THEN** the page invokes GET tier1/v2/identityAttributes to retrieve the local copy
2. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** I navigate to the Identity Attribute local copy information page\
    **THEN** the page displays a table list of identity attributes with the correct column headings: "Name", "Code", "Assignable to roles", and "Last Synchronization Date"
3. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** there are identity attributes assigned to the specified participant\
    **THEN** the table displays a paginated list of identity attributes with their corresponding values
4. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** viewing the "Assignable to roles" column\
    **THEN** the column displays a boolean value (true/false) indicating whether the identity attribute can be assigned to a participant's local role
5. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** identity attributes are present in the local copy\
    **THEN** the table displays a pagination control to navigate through the list
6. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** viewing the "Last Synchronization Date" column\
    **THEN** dates are displayed in a consistent and readable format
7. **GIVEN** I am logged in without the T1UAR_M role in the participant\
    **WHEN** I navigate to the Identity Attribute local copy information page\
    **THEN** I am redirected to a 401 landing page stating that the resource is unavailable
8. **GIVEN** I am not logged in to the participant\
    **WHEN** I navigate to the Identity Attribute local copy information page\
    **THEN** I am redirected to the Keycloak login page
9. **GIVEN** I am logged in with the T1UAR_M role in the participant\
    **WHEN** there are no identity attributes stored locally\
    **THEN** the page displays an empty table list with the column headings

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

