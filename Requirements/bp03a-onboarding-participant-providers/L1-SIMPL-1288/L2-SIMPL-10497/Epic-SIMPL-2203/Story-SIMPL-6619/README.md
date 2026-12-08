<!--
key: SIMPL-6619
type: Story
summary: "[API] Event Log for new comments"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2203]
created: 2024-10-25
updated: 2026-12-01
-->

# SIMPL-6619 - [API] Event Log for new comments

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10497](../../README.md) (L2) › [SIMPL-2203](../README.md) (Epic) › SIMPL-6619 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

Dataspace Governance authority

**I want to**

be sure that the onboarding app keeps track of all the comments of an onboarding request

**So that**

the event log table containing comments can lay the groundwork for a notification/warning system that helps the parties involved in the onboarding request.

**Acceptance Criteria**

1. **When a comment is added to an onboarding request, an event of type COMMENT_INSERTED must be inserted in the event log table described here** \[REDACTED\]
2. **The COMMENT_INSERTED event must be stored along the initiator user id (provided by the identity provider) , the entity_id (the id of the inserted comment) and creation timestamp. Event details or initiator service must be kept empty.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2203 - Monitoring and warning of onboarding request with a new comment](../README.md) (Epic)

