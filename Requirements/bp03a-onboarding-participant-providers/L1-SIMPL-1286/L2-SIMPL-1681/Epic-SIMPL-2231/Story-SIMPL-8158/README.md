<!--
key: SIMPL-8158
type: Story
summary: "[API] Automatic selection of attributes for automatically onboarded participant"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2231]
created: 2024-12-02
updated: 2026-12-01
-->

# SIMPL-8158 - [API] Automatic selection of attributes for automatically onboarded participant

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1286](../../../README.md) (L1) › [SIMPL-1681](../../README.md) (L2) › [SIMPL-2231](../README.md) (Epic) › SIMPL-8158 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, waiting for the onboarding auto-approval validation rules to complete on an onboarding request in the EVALUATING state (see Onboarding State Machine)

**I want to**

automatically assign the predefined attributes for the related onboarding procedure template when an onboarding request is automatically approved

**So that**

I can streamline the onboarding of a participant by reducing the manual approvals required by the NOTARY

**Acceptance Criteria**

1. **Given that I am a dataspace governance authority user with the NOTARY role, waiting for the onboarding auto-approval validation rules to be executed on an onboarding request in the EVALUATING state WHEN an onboarding request is automatically approved thanks to the onboarding validation rules THEN I want the monitoring service to assign the predefined attributes for the related onboarding procedure template**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2231 - Automatic selection of attributes for automatically onboarded participant](../README.md) (Epic)

