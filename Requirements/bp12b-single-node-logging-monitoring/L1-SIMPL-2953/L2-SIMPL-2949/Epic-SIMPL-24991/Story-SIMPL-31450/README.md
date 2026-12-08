<!--
key: SIMPL-31450
type: Story
summary: "[IMPROVEMENT] Governance Authority logs ephemeral proof validation failures"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24991]
created: 2026-08-11
updated: 2026-12-01
-->

# SIMPL-31450 - [IMPROVEMENT] Governance Authority logs ephemeral proof validation failures

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-24991](../README.md) (Epic) › SIMPL-31450 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves SIMPL-25331 to add new business logs requested during the NFR review. It tracks the validation failure that occur on the Governance Authority side when a trustor participant tries to exchange an ephemeral proof received by a trusted participant.*

*See \[REDACTED\] for a complete overview of the full handshake. For the validation error mentioned here, see arrow 22.*

*The mtls failures and ephemeral proof failures for all the participants (Governance Authroity, Consumer, Providers) are described in SIMPL-31456.*

**\[image: image-2026-08-12-17-12-08-832.png\]**

---

**As a**

Governance Authority

**I want to**

automatically generate a business log for errors occurring during the validation of ephemeral proof during Tier 2 federated communication

**So that**

I can ensure accountability and traceability of the federation communication

**Acceptance Criteria**

1. **GIVEN** a Trusted Participant holds an invalid ephemeral proof\
    **AND** the ephemeral proof is presented to a trustor participant\
    **WHEN** the ephemeral proof is presented to the trustor Governance Authority to obtain a mapped ephemeral proof (see API SIMPL-26865)\
    **AND** the validation fails\
    **THEN** a business log is created\
    **AND** the business log contains\
     the issuer of the ephemeral proof\
     the participant ID to whom the ephemeral proof has been issued\
     the reason why the ephemeral proof is invalid (invalid format, expired or coming from an untrusted authority as per SIMPL-26865)

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24991 - Governance Authority logs federation actions](../README.md) (Epic)

