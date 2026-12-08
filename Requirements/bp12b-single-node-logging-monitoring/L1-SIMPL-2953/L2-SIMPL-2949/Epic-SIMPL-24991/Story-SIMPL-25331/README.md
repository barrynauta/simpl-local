<!--
key: SIMPL-25331
type: Story
summary: Governance Authority logs federation actions
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24991]
created: 2026-03-20
updated: 2026-12-01
-->

# SIMPL-25331 - Governance Authority logs federation actions

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-24991](../README.md) (Epic) › SIMPL-25331 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Governance Authority user with the Federation Manager role (FED_M), mantaining the federation with a Trusted or Trustor Authority

**I want to**

automatically generate a business log for the operations I perform on any established federation

**So that**

I can ensure accountability and traceability of the federation lifecycle management

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I suspend a federation\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority \
     previous status of the federation\
     current status of the federation\
     reason provided by the user for the suspension
2. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I reactivate a federation\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority \
     previous status of the federation\
     current status of the federation\
     reason provided by the user for the reactivation
3. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I revoke a federation\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority \
     previous status of the federation\
     current status of the federation\
     reason provided by the user for the revocation
4. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I set up a new federation\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority \
     previous status of the federation (equals to blank in this scenario)\
     current status of the federation
5. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I update a federation with a Trustor Authority\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority
6. **GIVEN** I am an authenticated user with the Federation Manager role (FED_M)\
    **WHEN** I update a federation with a Trusted Authority\
    **THEN** a business log is created\
    **AND** the business log contains\
     public url of the counterpart Governance Authority \
     dataspace name of counterpart Governance Authority \
     updated mapping between local and remote identity attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24991 - Governance Authority logs federation actions](../README.md) (Epic)

