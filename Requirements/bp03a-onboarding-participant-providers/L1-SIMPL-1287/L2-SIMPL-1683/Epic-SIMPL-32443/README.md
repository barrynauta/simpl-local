<!--
key: SIMPL-32443
type: Epic
summary: Governance Authority issues credentials to approved data space participant
status: Defined
priority: Medium
epic_name: Governance Authority issues credentials to approved data space participant
requirement_type: [Functional]
business_process: ["3_Onboarding_of_a_new_Dataspace_Participant_(TI,TII)"]
parents: [SIMPL-1683]
children: [SIMPL-324]
created: 2026-09-03
updated: 2026-12-01
-->

# SIMPL-32443 - Governance Authority issues credentials to approved data space participant

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1287](../../README.md) (L1) › [SIMPL-1683](../README.md) (L2) › SIMPL-32443 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **3_Onboarding_of_a_new_Dataspace_Participant\_(TI,TII)**
>
> Epic Name: **Governance Authority issues credentials to approved data space participant**

<!-- field: description -->
## Description

**As a** Data space Governance Authority

**I want to** securely issue digital credentials to approved data space participants after receiving a credential creation request

**so that** they can prove their identity within the data space and during federation with other data spaces.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority\
    **WHEN** I receive a credential creation request from an approved data space participant\
    **THEN** I issue an identity credential for the approved requesting participant

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1683 - Credential creation](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-324 - \[UI\] Onboarding administration dashboard for NOTARY role – initialize the credentials creation](Story-SIMPL-324/README.md) (Story)

