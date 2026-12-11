<!--
key: SIMPL-10611
type: Story
summary: "[API] Evaluate rule execution results to determine and update the onboarding request status"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2199]
created: 2025-02-21
updated: 2026-12-01
-->

# SIMPL-10611 - [API] Evaluate rule execution results to determine and update the onboarding request status

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-10489](../../README.md) (L2) › [SIMPL-2199](../README.md) (Epic) › SIMPL-10611 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role, waiting for rule evaluation to finish on an onboarding request

**I want to**

via background service, evaluate the outcome of all the rules evaluated for the onboarding request

**So that**

the status of the onboarding request is automatically changed accordingly

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the NOTARY role and all the rules related to the onboarding request have been evaluated successfully and no rules are flagged for "auto approval" **WHEN** I GET /onboardingRequests/{id} **THEN** I obtain a 200OK response and the onboarding request is status IN REVIEW according to the "Evaluation Success" event described in the diagrams \[REDACTED\]
2. **GIVEN** that I am logged in with the NOTARY role and all the rules related to the onboarding request have been evaluated successfully and at least one rule is flagged for "auto approval" **WHEN** I GET /onboardingRequests/{id} **THEN** I obtain a 200OK response and the onboarding request is status APPROVED according to the "Automatic Approval" event described in the diagram \[REDACTED\]
3. **GIVEN** that I am logged in with the NOTARY role and some of the rules related to the onboarding request have been evaluated with an ERROR **WHEN** I GET /onboardingRequests/{id} **THEN** I obtain a 200OK response and the onboarding request is status IN REVIEW according to the "Evaluation Error" event described in the diagram \[REDACTED\]
4. **GIVEN** that I am logged in with the NOTARY role and some of the rules related to the onboarding request has been evaluated with a REJECTION and these are not required rules **WHEN** I GET /onboardingRequests/{id} **THEN** I obtain a 200OK response and the onboarding request is status IN REVIEW according to the "Evaluation Error" event described in the diagrams \[REDACTED\]
5. **GIVEN** that I am logged in with the NOTARY role and some of the rules related to the onboarding request have been evaluated with a REJECTION and the rejected rule is required **WHEN** I GET /onboardingRequests/{id} **THEN** I obtain a 200OK response and the onboarding request is status IN PROGRESS according to the "Temporarily Reject" event described in the diagrams \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2199 - Evaluate validation rules upon applicant submission](../README.md) (Epic)

