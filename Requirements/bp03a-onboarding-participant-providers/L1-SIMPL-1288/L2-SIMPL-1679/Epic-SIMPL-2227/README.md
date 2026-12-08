<!--
key: SIMPL-2227
type: Epic
summary: "Rejecting onboarding request – setting an expiration timeframe"
status: Internal QA check
priority: Low
epic_name: "Rejecting onboarding request – setting an expiration timeframe"
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1679]
children: [SIMPL-5691, SIMPL-5693, SIMPL-9745, SIMPL-9746]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2227 - Rejecting onboarding request – setting an expiration timeframe

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-1679](../README.md) (L2) › SIMPL-2227 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Rejecting onboarding request – setting an expiration timeframe**

<!-- field: description -->
## Description

**As a**

Dataspace governance authority,

**I want to**

have a UI and an API to set an expiration timeframe for inactive onboarding request

**so that**

I can check if no action is performed by the applicant dataspace participant on the onboarding request during that timeframe, and automatically reject the request when exceeding the allocated time for inactivity.

**Acceptance Criteria**

- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I configure an expiration timeframe for an onboarding request via the API, then the request will automatically be rejected if no action is taken by the applicant dataspace participant within the set timeframe.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I configure an expiration timeframe for an onboarding procedure template via the API, then any new onboarding request created from that template will inherit the specified expiration timeframe.**
- **Given that an onboarding request is created from an onboarding procedure template with an expiration timeframe, when the request is generated, then the expiration timeframe is copied from the template and applied to the request.**
- **Given that I am a user in the Dataspace Governance Authority configuring an expiration timeframe via the API, when I specify the expiration period, then I can select the time unit (e.g., hours, days, weeks) to define the timeframe accurately.**
- **Given that I am a user in the Dataspace Governance Authority configuring an expiration timeframe via the UI, when I set the expiration period, then I can select the time unit (e.g., hours, days, weeks) through the UI, ensuring clear and precise configuration.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1679 - Onboarding requests - rejection support](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-5691 - \[API\] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template](Story-SIMPL-5691/README.md) (Story)
- 🔗 [SIMPL-5693 - \[API\] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests](Story-SIMPL-5693/README.md) (Story)
- 🔗 [SIMPL-9745 - \[API\] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe](Story-SIMPL-9745/README.md) (Story)
- 🔗 [SIMPL-9746 - \[UI\] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe](Story-SIMPL-9746/README.md) (Story)

