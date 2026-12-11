<!--
key: SIMPL-9746
type: Story
summary: "[UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2227]
created: 2025-01-15
updated: 2026-12-01
-->

# SIMPL-9746 - [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1679](../../README.md) (L2) › [SIMPL-2227](../README.md) (Epic) › SIMPL-9746 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The governance authority representative can input an expiration timeframe when defining an onboarding procedure template (see linked Story).*

*Currently, the user can only input the timeframe in seconds (left image). We want to improve the UX by allowing the user to input a number along the duration (right image). This way, the user can input 6 + MONTH(S) instead of being forced to input 15.000.000 seconds.*

*\[image: image-2025-01-29-16-12-08-070.png\]\[image: image-2025-01-15-15-13-36-027.png\]*

---

**As A**

dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role in the Dataspace Governance Authority

**I want to**

set the expiration timeframe of an Onboarding procedure template by expressing a time unit (HOURS, DAYS, YEARS) along with the input number

**So that**

I can easily define and read the Onboarding procedure template expiration timeframe without calculating it in seconds

**Acceptance Criteria**

1. **GIVEN** that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role navigating to the page for configuring a new onboarding procedure templates for a participant type **WHEN** I click on "Define Onboarding Procedure" **THEN** I want to be prompted a mandatory select input field that allows me to select a time Unit (HOURS, DAYS)
2. **GIVEN** that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role navigating to the page for configuring an onboarding procedure template for a participant type **WHEN** I click the save button **THEN** I want the Onboarding Procedure Template to be saved with the selected timeframe
3. **GIVEN** that I am a dataspace governance authority user with the *Tier 2 authorization manager* (T2IAA_M) role navigating to the page for editing an onboarding procedure template for a participant type **WHEN** I open the procedure details page **THEN** I want to see the selected timeframe along with the time unit

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2227 - Rejecting onboarding request – setting an expiration timeframe](../README.md) (Epic)

