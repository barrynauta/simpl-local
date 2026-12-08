<!--
key: SIMPL-4697
type: Story
summary: "[UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2217]
created: 2024-09-16
updated: 2026-12-01
-->

# SIMPL-4697 - [UI] Dataspace Governace Authority write a rejection cause in a rejected onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2217](../README.md) (Epic) › SIMPL-4697 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story improves the actual rejection procedure putting the rejection cause. Related to SIMPL-278*

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request that is not yet approved nor rejected, willing to reject the onboarding request,

**I want to**

write the rejection cause after clicking the reject button

**So that**

the onboarding request will be closed and the rejection cause will be available to the applicant dataspace participant

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, viewing a specific onboarding request information page not yet approved or rejected, willing to reject the onboarding request, I should see a "Reject" button on the page.**
2. **Given that I am a dataspace governance authority user with the NOTARY role, clicking the "Reject" button, I should see a text box or text area that allows me to write the rejection cause.**
3. **Given that I am a dataspace governance authority user with the NOTARY role, willing to write the rejection cause, I should be able to type in the text box or text area and enter the rejection cause.**
4. **Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, I should be able to save or submit the rejection cause and see the onboarding request status changed to "Rejected".**
5. **Given that I am a dataspace governance authority user with the NOTARY role, having written the rejection cause, the rejection cause should be saved and displayed in the onboarding request information page, with a timestamp and my username.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2217 - Rejecting onboarding request](../README.md) (Epic)

