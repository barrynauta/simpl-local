<!--
key: SIMPL-9745
type: Story
summary: "[API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2227]
created: 2025-01-15
updated: 2026-12-01
-->

# SIMPL-9745 - [API] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2227](../README.md) (Epic) › SIMPL-9745 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The governance authority representative can input an expiration timeframe when defining an onboarding procedure template (see linked Story).*

*At the moment the user can only input the timeframe in seconds (left image). We want to improve the UX by allowing the user to input a number along the duration (right image). This way, the user can input 6 + MONTH(S) instead of being forced to input 15.000.000 seconds.*

*\[image: image-2025-01-29-15-27-19-079.png\]\[image: image-2025-01-15-15-13-55-406.png\]*

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role in the Dataspace Governance Authority

**I want to**

set the expiration timeframe of an Onboarding procedure template by expressing a time unit (HOURS, DAYS, YEARS) along with the input number

**So that**

I can easily define and read the Onboarding procedure template expiration timeframe without calculating it in seconds

**Acceptance Criteria**

1. **GIVEN that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role WHEN I invoke POST /onboardingTemplates/{participantTypeId} including the timeUnit parameter in the body along with the [expirationTimeFrame](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v0.yaml?ref_type=heads#L1012) then I receive a 201 Created response and the body contains both the expirationTimeFrame and the timeUnit for the created onboarding procedure template. ^(1)^**
2. **GIVEN that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role WHEN I invoke PUT /onboardingTemplates/participantTypeId including the timeUnit parameter in the body along with the [expirationTimeFrame](https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/blob/develop/simpl-api-iaa/src/main/resources/static/openapi/onboarding-v0.yaml?ref_type=heads#L1012) then I receive a 200 OK response and the body contains both the expirationTimeFrame and the timeUnit for the updated onboarding procedure template. (2)**
3. **GIVEN that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role WHEN I invoke GET /onboardingTemplates/{participantTypeId} then I receive a 200 OK response and the body contains both the expirationTimeFrame and the timeUnit for the onboarding procedure template**\*`*` (3)

Updated OpenAPI Spec: \[https://code.europa.eu/simpl/simpl-open/development/iaa/common/-/compare/develop...feature%2Fstory-exp-timeunit\]

Notes after API refactoring to v1 (SIMPL-7383):

(1) Since version 2.X the onboarding procedure template is created using a POST /onboardingProcedureTemplates

(2) Since version 2.X the onboarding procedure template is updated using a POST /onboardingProcedureTemplates/{onboardingProcedureTemplateId}

(3) Since version 2.X the onboarding procedure template is obtained using a GET /onboardingProcedureTemplates/{onboardingProcedureTemplateId}

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2227 - Rejecting onboarding request – setting an expiration timeframe](../README.md) (Epic)

