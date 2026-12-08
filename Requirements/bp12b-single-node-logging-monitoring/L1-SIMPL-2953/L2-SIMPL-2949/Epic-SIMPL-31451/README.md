<!--
key: SIMPL-31451
type: Epic
summary: Participant logs security failures during tier 2 communication
status: Defined
priority: Low
epic_name: Participant logs security failures during tier 2 communication
requirement_type: [Non-Functional]
parents: [SIMPL-2949]
children: [SIMPL-31456]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31451 - Participant logs security failures during tier 2 communication

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-31451 (Epic)
>
> **Epic** · Requirement Type: **Non-Functional**
>
> Epic Name: **Participant logs security failures during tier 2 communication**

<!-- field: description -->
## Description

**As a**

Participant

**I want to**

automatically store a business log of security failures occurring during tier 2 communication

**So that**

I can ensure accountability and traceability of security events during participant exchanges.

**Acceptance Criteria**

1. **GIVEN**\
    I am a Participant receiving a tier 2 communication request from another participant\
    **WHEN** the ephemeral proof presented by the calling participant is not valid\
    **THEN** a business log of the failed ephemeral proof validation is created\
    **AND** the business log contains the identifier of the calling participant and the reason for the failure
2. **GIVEN** I am a Participant receiving a tier 2 communication request from another participant\
    **WHEN** the mTLS handshake fails because the certificate presented by the calling participant is not trusted\
    **THEN** a business log of the failed mTLS handshake is created\
    **AND** the business log contains the identifier of the calling participant and the reason for the failure

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31456 - Participant automatically logs for failures during tier 2 communication](Story-SIMPL-31456/README.md) (Story)

