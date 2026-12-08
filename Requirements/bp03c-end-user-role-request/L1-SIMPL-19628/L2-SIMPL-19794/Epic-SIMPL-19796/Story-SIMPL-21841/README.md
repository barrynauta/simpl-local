<!--
key: SIMPL-21841
type: Story
summary: End user notified when a role request is reviewed
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19796]
created: 2025-12-05
updated: 2026-12-01
-->

# SIMPL-21841 - End user notified when a role request is reviewed

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19794](../../README.md) (L2) › [SIMPL-19796](../README.md) (Epic) › SIMPL-21841 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant end user who opened a role request

**I want to**

be notified via email when the request has been reviewed

**So that**

after receiving the email, if approved, I am immediately aware of the assigned roles and can start utilising Simpl-Open functionalities accordingly, and if not, I am promptly informed of the outcome.

**Acceptance Criteria**

1. **GIVEN** that I am a Participant end user who opened a role request\
    **WHEN** my role request is reviewed\
    **THEN** I want to receive an email notification that informs me about the review \
    **AND** the email contains the following information: email of the reviewer, the id, status and review date of the role request and a link to the My Profile page, to see the role request details (see email content proposal below)

---

*Subject: Role Request \[Role Request Id\] has been \[Role Request Status\]*

*Dear \[FirstName\],*

*Your role request \[Role Request ID\] has been reviewed by \[Reviewer\] on \[Role Request Review Date\].*

*See more information in My Profile: \[Link to My Profile page\]*

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19796 - Dataspace Participant - Monitoring and notifying of role request review](../README.md) (Epic)

