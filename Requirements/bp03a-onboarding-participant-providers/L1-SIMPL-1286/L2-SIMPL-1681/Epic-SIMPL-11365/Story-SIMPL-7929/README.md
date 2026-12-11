<!--
key: SIMPL-7929
type: Story
summary: "[API] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11365]
created: 2024-11-28
updated: 2026-12-01
-->

# SIMPL-7929 - [API] Governance Authority selects Security Identity Attributes before the approval of an Onboarding Request

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1286](../../../README.md) (L1) › [SIMPL-1681](../../README.md) (L2) › [SIMPL-11365](../README.md) (Epic) › SIMPL-7929 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story, along with the related SIMPL-8228, replaces SIMPL-1152. In SIMPL-10175, identity attributes and their mapping with the participant type and the onboarding procedure template were moved from the Security Attributes Provider component to the Onboarding component. This change requires the implementation of new APIs and corresponding modifications to the UI.*

---

**As A**

dataspace governance authority user with the *Tier2 authorization operator (NOTARY)* role

**I want to**

via API, to be able to select any identity attribute defined in the data space, while also being aware of the predefined attributes for the related onboarding procedure template

**So that**

I can finetune the access to functionalities and assets of the participant once fully onboarded

**Acceptance Criteria**

1. **GIVEN** that I am dataspace governance authority user with the \_Tier2 authorization operator (NOTARY)\_ role, and the onboarding request exists and its mapping to the identity attributes hasn't been customized yet **WHEN** I GET /onboardingRequests/{id}/identityAttributes on an onboarding request **THEN** I want to receive 200 OK response containing the list of the identity attributes that have been defined for the related onboarding procedure template
2. **GIVEN** that I am dataspace governance authority user with the *Tier2 authorization operator (NOTARY)*  role, and an onboarding request exists **WHEN** I send a non empty list of identity attributes via PUT /onboardingRequests/{id}/identityAttributes **THEN** I receive a 204 No Content response that confirms that the operation has completed successfully and only the identity attributes sent in the request are linked to the onboarding request (while any previously linked identity attributes not included in the request are unlinked)
3. **GIVEN** that I am dataspace governance authority user with the \_Tier2 authorization operator (NOTARY)\_ role, and the onboarding request exists and its mapping to the identity attributes has already been customized **WHEN** I GET /onboardingRequests/{id}/identityAttributes on an onboarding request **THEN** I want to receive 200 OK response containing the list of the identity attributes that were explicitly selected for this onboarding request
4. **GIVEN** that I am dataspace governance authority user with the *Tier2 authorization operator (NOTARY)*  role, and an onboarding request exists **WHEN** I send an empty list of identity attributes via PUT /onboardingRequests/{id}/identityAttributes **THEN** I receive a 204 No Content response that confirms that the operation has completed successfully and no identity attributes are associated with the onboarding request
5. **GIVEN** that I am dataspace governance authority user with the *Tier2 authorization operator (NOTARY)*  role, viewing details of an onboarding template for a given participant type **WHEN** I PUT /onboardingRequests/{id}/identityAttributes on an onboarding request and some Identity Attributes codes are not valid for the dataspace **THEN** I want to receive a 400 Bad request response and the body has type "/error/invalid-identity-attribute"
6. **GIVEN** that I am dataspace governance authority user WITHOUT the *Tier2 authorization operator (NOTARY)* role,  **WHEN** I PUT /onboardingRequests/{id}/identityAttributes on an onboarding procedure template **THEN** I want to receive a 403 Forbidden error that informs me that I do not have the permissions to perform the operation.

See the linked \[API DEFINITION\] task for a detailed description of the mentioned APIs

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11365 - Dataspace governance authority selects attributes before approving the onboarding request](../README.md) (Epic)

