<!--
key: SIMPL-16065
type: Epic
summary: Governance Authority views logged credential action records
status: Defined
priority: Medium
epic_name: Governance Authority views logged credential action records
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-2917]
created: 2025-07-28
updated: 2026-12-01
-->

# SIMPL-16065 - Governance Authority views logged credential action records

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2917](../README.md) (L2) › SIMPL-16065 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Governance Authority views logged credential action records**

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority

**I want to**

view the logged records of credential revocation, suspension, and reactivation actions for any participant

**So that**

I can understand when a credential action occurred, why it was performed, and ensure transparency and oversight of credential lifecycle operations.

**Acceptance Criteria:**

**1/**

**GIVEN** that I am a Dataspace Governance Authority user with the appropriate role

**WHEN** I access a participant’s credential action details

**THEN** I can view the list of logged actions performed on that participant

**AND** each entry includes the timestamp and the type of action.

**2/**

**GIVEN** that I am a Dataspace Governance Authority user with the appropriate role

**WHEN** I inspect a logged credential action in the business logs

**THEN** I can see the recorded information, including:

- the timestamp of the action,
- the action performed (revoke, suspend, reactivate),
- the identifier of the affected participant,
- the reason provided by the user who acted.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2917 - A Participant creates and configures custom dashboards for monitoring](../README.md) (L2 Requirement)

