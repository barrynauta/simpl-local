<!--
key: SIMPL-32450
type: Epic
summary: Approved participant applicant submits credentials creation request
status: Defined
priority: Low
epic_name: Approved participant applicant submits credentials creation request
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1682]
children: [SIMPL-4636, SIMPL-5488, SIMPL-15726, SIMPL-17944]
created: 2026-09-03
updated: 2026-12-01
-->

# SIMPL-32450 - Approved participant applicant submits credentials creation request

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1287](../../README.md) (L1) › [SIMPL-1682](../README.md) (L2) › SIMPL-32450 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Approved participant applicant submits credentials creation request**

<!-- field: description -->
## Description

**As an** approved dataspace participant after creating a credential request

**I want to** submit it to the Governance Authority

**So that** I can obtain credentials for accessing the data space

**Acceptance Criteria**

1.\
    **GIVEN** I am an approved dataspace participant\
    **WHEN** I create a credentials creation request\
    **THEN** I submit it to the Governance Authority
2.\
    **GIVEN** I am an approved dataspace participant\
    **AND** I successfully submitted it to the Governance Authority\
    **WHEN** the Governance Authority issue an identity credential\
    **THEN** I can download the issued credential

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1682 - Create credential request](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-4636 - \[UI\] Applicant dataspace participant submits a credentials request for my approved onboarding request](Story-SIMPL-4636/README.md) (Story)
- 🔗 [SIMPL-5488 - \[API\] Applicant dataspace participant submits the credentials creation](Story-SIMPL-5488/README.md) (Story)
- 🔗 [SIMPL-15726 - \[UI\]\[IMPROVEMENT\] Prevent Certificate Signing Request upload if credentials are already installed](Story-SIMPL-15726/README.md) (Story)
- 🔗 [SIMPL-17944 - \[UI\]\[REFACTOR\] Applicant dataspace participant submits a credentials request](Story-SIMPL-17944/README.md) (Story)

