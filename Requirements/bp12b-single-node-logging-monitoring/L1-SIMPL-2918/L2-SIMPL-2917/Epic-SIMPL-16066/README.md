<!--
key: SIMPL-16066
type: Epic
summary: Participant views logged credential installation events
status: Defined
priority: Medium
epic_name: Participant views logged credential installation events
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [IAA]
parents: [SIMPL-2917]
created: 2025-07-28
updated: 2026-12-01
-->

# SIMPL-16066 - Participant views logged credential installation events

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2918](../../README.md) (L1) › [SIMPL-2917](../README.md) (L2) › SIMPL-16066 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **Participant views logged credential installation events**

<!-- field: description -->
## Description

**As a**

Dataspace participant

**I want to**

view the logged records of credential installation events performed on my participant agent

**So that**

I can understand when a credential was installed and why the installation was triggered.

 **Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I access the participant credential action details    \
    **THEN** I can view a list of logged credential installation events recorded by the system.
2. **GIVEN** that I am a Dataspace Participant user with the appropriate role\
    **WHEN** I select a credential installation event from the logs\
    **THEN** I can see the recorded data, including the timestamp of the installation and the reason provided at installation time.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2917 - A Participant creates and configures custom dashboards for monitoring](../README.md) (L2 Requirement)

