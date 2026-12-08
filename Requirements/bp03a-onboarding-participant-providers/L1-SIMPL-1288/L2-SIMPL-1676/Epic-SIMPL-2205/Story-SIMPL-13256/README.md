<!--
key: SIMPL-13256
type: Story
summary: "[UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
components: [Onboarding]
parents: [SIMPL-2205]
created: 2025-05-14
updated: 2026-12-01
-->

# SIMPL-13256 - [UI] [IMPROVEMENT] Ensure notary understands finalization step to request applicant revision of an onboarding request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1676](../../README.md) (L2) › [SIMPL-2205](../README.md) (Epic) › SIMPL-13256 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This is a minor UI improvement that will help the Notary to better understand the need to explicitly request a onboarding request revision. It involves only some UI label changes. The attachment screenshot contains both the current status of the mentioned pages along with a wireframe showing the new behaviour. The description of the onboarding request statuses can be found here \[REDACTED\]*

---

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role viewing the information page of a specific onboarding request in the IN REVIEW status

**I want**

via the UI, to see a message that informs me that additional documents can be uploaded by the APPLICANT only after I explicitly request a revision

**So that**

I ensure onboarding requests move to the *IN PROGRESS* status when a document upload is expected from the applicant

**Acceptance Criteria**

1. **GIVEN** that I want to request an additional document to an onboarding request in the IN REVIEW status\
    **WHEN** the popup to add the request is shown\
    **THEN** I should see a message stating that an explicit revision request must be triggered to allow the applicant to upload the document (e.g. *"Make sure to click the "Request review" button to allow the applicant to upload this document."*)
2. **GIVEN** that I have added an additional document to an onboarding request in the IN REVIEW status\
    **WHEN** the document request is shown in the list\
    **THEN** I should see a message next to the document stating that an explicit revision request must be triggered to allow the applicant to upload the document (e.g. *"Make sure to click the "Request review" button to allow the applicant to upload this document."*)
3. **GIVEN** that I have added an additional document to an onboarding request in a status which is different from IN REVIEW\
    **WHEN** the document request is shown in the list\
    **THEN** I should see a message next to the document stating that the applicant has not uploaded the document

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2205 - Requesting for/Providing new resources/documentation to the onboarding requests](../README.md) (Epic)

