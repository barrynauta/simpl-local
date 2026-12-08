<!--
key: SIMPL-21833
type: Story
summary: Reviewers notified when a role request is submitted
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-19795]
created: 2025-12-05
updated: 2026-12-01
-->

# SIMPL-21833 - Reviewers notified when a role request is submitted

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19885](../../README.md) (L2) › [SIMPL-19795](../README.md) (Epic) › SIMPL-21833 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M), responsible for the review of end user role requests in a data space

**I want to**

be notified via email when an end user submits a valid role request

**So that**

after receiving the email, I can ensure that access rights are reviewed promptly

**Acceptance Criteria**

1. **GIVEN** that I am a participant user with the Tier 1 user and role manager role (T1UAR_M)\
    **WHEN** an end user submits a role request\
    **THEN** I want to receive an email notification that informs me about the creation \
    **AND** the email contains the following information: email of the submitter, the creation date of the role request, and a link to the role request to quickly open the role request details (see email content proposal below)

---

*Subject: Role Request Ready for Review*

*Dear \[FirstName\],*

*A new role request submitted by \[End User email\] on \[Onboarding Request Creation Date\] is ready for review.*

*To review the role request, open the following link: \[Link to role requests review page\]*

*Thank you*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19795 - Dataspace Participant - Monitoring and notifying of new end-user role requests](../README.md) (Epic)

