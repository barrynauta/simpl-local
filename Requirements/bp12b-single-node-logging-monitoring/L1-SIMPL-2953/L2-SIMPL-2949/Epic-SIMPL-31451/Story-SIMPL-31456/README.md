<!--
key: SIMPL-31456
type: Story
summary: Participant automatically logs for failures during tier 2 communication
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-31451]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31456 - Participant automatically logs for failures during tier 2 communication

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-31451](../README.md) (Epic) › SIMPL-31456 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This US tracks the validation failure that occur on the Participant side (Governance Authority, Consumer, Providers) when a trustor participant receives an ephemeral proof receives a tier2 communication.*

*See \[REDACTED\] for a complete overview of the full handshake. For the validation error mentioned here, see arrow 18 and 33.*

*The ephemeral proof validation failure on the GA side is tracked in SIMPL-31450.*

---

**As a**

Participant

**I want to**

automatically generate a business log for mTLS handshake failures and ephemeral proof validation failures occurring during tier 2 communication

**So that**

I can ensure accountability and traceability of security events during participant exchanges.

---

**Acceptance Criteria**

1. **GIVEN** a Trusted Participant holds an invalid ephemeral proof\
    **WHEN** the ephemeral proof is presented (see API SIMPL-28078)\
    **AND** the validation fails\
    **THEN** a business log is created\
    **AND** the business log contains\
     the issuer of the ephemeral proof\
     the participant ID to whom the ephemeral proof has been issued\
     the reason why the ephemeral proof is invalid (invalid format, expired or coming from an untrusted authority as per SIMPL-28078)\*`*`
2. **GIVEN** a calling participant presents a client certificate during a tier 2 communication request\
    **WHEN** the mTLS handshake fails\
    **AND** the failure is due to the client certificate not being trusted\
    **THEN** a business log is created\
    **AND** the business log contains:
    - the subject of the certificate presented by the client
    - the issuer of the certificate presented by the client

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-31451 - Participant logs security failures during tier 2 communication](../README.md) (Epic)

