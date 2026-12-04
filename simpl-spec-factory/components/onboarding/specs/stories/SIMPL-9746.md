# SIMPL-9746: [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2025-01-15, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-9746 (collected 2026-12-02)

## Description and acceptance criteria

The governance authority representative can input an expiration timeframe when defining an onboarding procedure template (see linked Story).

Currently, the user can only input the timeframe in seconds (left image). We want to improve the UX by allowing the user to input a number along the duration (right image). This way, the user can input 6 + MONTH(S) instead of being forced to input 15.000.000 seconds.

!image-2025-01-29-16-12-08-070.png|width=306,height=166!!image-2025-01-15-15-13-36-027.png|width=389,height=292!

---

**As A**

dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role in the Dataspace Governance Authority

**I want** to

set the expiration timeframe of an Onboarding procedure template by expressing a time unit (HOURS, DAYS, YEARS) along with the input number

**So that**

I can easily define and read the Onboarding procedure template expiration timeframe without calculating it in seconds

Acceptance Criteria\
# GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role navigating to the page for configuring a new onboarding procedure templates for a participant type WHEN I click on "Define Onboarding Procedure" THEN I want to be prompted a mandatory select input field that allows me to select a time Unit (HOURS, DAYS)\
# GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role navigating to the page for configuring an onboarding procedure template for a participant type WHEN I click the save button THEN I want the Onboarding Procedure Template to be saved with the selected timeframe\
# GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAA_M) role navigating to the page for editing an onboarding procedure template for a participant type WHEN I open the procedure details page THEN I want to see the selected timeframe along with the time unit
