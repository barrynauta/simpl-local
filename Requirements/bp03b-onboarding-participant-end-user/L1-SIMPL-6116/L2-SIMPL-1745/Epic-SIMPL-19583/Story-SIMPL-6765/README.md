<!--
key: SIMPL-6765
type: Story
summary: "[UI] Editing assignment between roles and local identity attributes local copy"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19583]
created: 2024-10-29
updated: 2026-12-02
-->

# SIMPL-6765 - [UI] Editing assignment between roles and local identity attributes local copy

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-6765 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager (T1UAR_M)* role in a dataspace participant, in the role detail page

**I want to**

edit the assignment between the role and the local identity attributes

**So that**

I can provide new access rights to end users with the specific role

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, then I see the table list view to add/remove the assignment between the role and all identity attributes**
2. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, attempting to save the modified assignment between the role and identity attributes, then I see an alert message to inform me about that I'm applying a new assignemnt**
3. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, attempting to save the modified assignment between the role and identity attributes, if any error occur then the system must display a error notification to inform me that the procedure is not went as expected**
4. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, attempting to save the modified assignment between the role and identity attributes, then the system must display a notification to inform me that the assignment is done**
5. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, then I see all the already assigned identity attributes with the actual selection already set**
6. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, when I select/deselect on or more identity attributes and save the changes the system is updating the relation between the role and the identity attributes.**
7. **Given that the user is logged in without the T1UAR_M role in the participant, when the user navigates to the role detail information,, then the user is redirected to a 401 landing page stating that the resource is unavailable.**
8. **Given that the user is not logged in to the participant, when the user navigates to the role detail information, then the user is redirected to the keycloak login page.**
9. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail information, then I see the filters to search for matching identity attributes (filter by name, code and last sync date)**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

