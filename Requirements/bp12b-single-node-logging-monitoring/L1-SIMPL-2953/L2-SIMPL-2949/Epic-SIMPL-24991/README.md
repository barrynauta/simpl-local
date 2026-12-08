<!--
key: SIMPL-24991
type: Epic
summary: Governance Authority logs federation actions
status: Defined
priority: Low
epic_name: Governance Authority logs federation actions
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-2949]
children: [SIMPL-25331, SIMPL-31450]
created: 2026-03-11
updated: 2026-12-01
-->

# SIMPL-24991 - Governance Authority logs federation actions

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-24991 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority logs federation actions**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

automatically store a business log of all suspension, revocation, and re-enablement operations performed on any federation with a Trusted or Trustor Authority, including the reason behind each action

**So that**

I can ensure accountability and traceability of the federation lifecycle management.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority user who has suspended a federation with a Trusted or Trustor Authority\
    **WHEN** the suspension is confirmed\
    **THEN** a business log of the suspension is created\
    **AND** the business log contains\
    the public URL of the Governance Authority affected by the change\
    the reason provided for the action
2. **GIVEN** I am a Governance Authority user who has re-enabled a federation with a Trusted or Trustor Authority\
    **WHEN** the re-enablement is confirmed\
    **THEN** a business log of the re-enablement is created\
    **AND** the business log contains\
    the public URL of the Governance Authority affected by the change\
    the reason provided for the action
3. **GIVEN** I am a Governance Authority user who has revoked a federation with a Trusted or Trustor Authority\
    **WHEN** the revocation is confirmed\
    **THEN** a business log of the revocation is created\
    **AND** the business log contains\
    the public URL of the Governance Authority affected by the change\
    the reason provided for the action
4. **GIVEN** I am a Governance Authority user who has confirmed a new federation with a Trusted or Trusted Authority\
    **WHEN** the federation is marked as enabled\
    **THEN** a business log of the federation activation is created\
    **AND** the business log contains the public URL of the Governance Authority affected by the change
5. **GIVEN** I am a Governance Authority user who has updated the identity attribute mapping for a Trusted Authority\
    **WHEN** the updated mapping is confirmed\
    **THEN** a business log of the mapping update is created\
    **AND** the business log contains\
    the public URL of the Trusted Authority\
    the details about the updated mapping
6. **GIVEN** I am a Governance Authority user who has refreshed the signing credentials of a Trusted or Trustor Authority\
    **WHEN** the credential refresh is confirmed\
    **THEN** a business log of the credential refresh is created \
    **AND** the business log contains the public URL of the Governance Authority affected by the change

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25331 - Governance Authority logs federation actions](Story-SIMPL-25331/README.md) (Story)
- 🔗 [SIMPL-31450 - \[IMPROVEMENT\] Governance Authority logs ephemeral proof validation failures](Story-SIMPL-31450/README.md) (Story)

