<!--
key: SIMPL-2217
type: Epic
summary: Rejecting onboarding request
status: Internal QA check
priority: Low
epic_name: Rejecting onboarding request
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-1679]
children: [SIMPL-278, SIMPL-4697, SIMPL-5505]
created: 2024-07-04
updated: 2026-12-01
-->

# SIMPL-2217 - Rejecting onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../README.md) (L0) › [SIMPL-1288](../../README.md) (L1) › [SIMPL-1679](../README.md) (L2) › SIMPL-2217 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Rejecting onboarding request**

<!-- field: description -->
## Description

**As a**

dataspace governance authority,

**I want**

via an API or a UI, to have the option to reject an onboarding procedure request, providing the reason for rejection in a report

**So that**

I do not onboard participants who do not comply with the dataspace's rules.

**Acceptance Criteria**

- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I reject an onboarding request via the API, then the request is marked as "rejected," and the rejection is recorded in the system.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I reject an onboarding request via the UI, then I must provide a reason for rejection, which is stored and visible in the onboarding request details.**
- **Given that I am a user in the Dataspace Governance Authority with the necessary permissions, when I access the onboarding administration dashboard, then I can see pending onboarding requests and take action to either approve or reject them, with an option to enter a rejection reason if rejecting.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1679 - Onboarding requests - rejection support](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-278 - \[UI\] Onboarding administration dashboard for NOTARY role – requests approval and rejection](Story-SIMPL-278/README.md) (Story)
- 🔗 [SIMPL-4697 - \[UI\] Dataspace Governace Authority write a rejection cause in a rejected onboarding request](Story-SIMPL-4697/README.md) (Story)
- 🔗 [SIMPL-5505 - \[API\] Dataspace Governance Authority rejects an onboarding request](Story-SIMPL-5505/README.md) (Story)

