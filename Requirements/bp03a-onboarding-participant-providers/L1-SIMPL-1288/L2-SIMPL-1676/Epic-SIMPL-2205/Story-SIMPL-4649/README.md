<!--
key: SIMPL-4649
type: Story
summary: "[UI] Dataspace Governace Authority request more documents for an onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2205]
created: 2024-09-13
updated: 2026-12-01
-->

# SIMPL-4649 - [UI] Dataspace Governace Authority request more documents for an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-4649 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role, viewing the information page of a specific onboarding request that is not yet approved nor rejected

**I want to**

request additional documents that the applicant dataspace participant has to provide to continue the onboarding procedure

**So that**

I can analyze the onboarding request and the applicant dataspace participant can review and provide feedback to the request

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, viewing the information page of a specific onboarding request that is not yet approved or rejected, when I request additional documents, I should see a form to specify the additional documents required.**
2. **Given that I am specifying the additional documents required, for each document, I should be able to enter the expected mime type of the document (following [RFC6838](https://datatracker.ietf.org/doc/html/rfc6838)) and a description to explain the purpose of the requested document.**
3. **Given that I have specified the additional documents required, when I try to submit the form, the system does not permit to finish the action if any of the fields are not filled.**
4. **Given that I have successfully submitted the request for additional documents, when I view the onboarding request information page, I should see an update to the onboarding request status indicating that additional documents are requested.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

