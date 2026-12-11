@ui @SIMPL-9746
Feature: SIMPL-9746 [UI] IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe

  Generic UI scenarios: the criterion text is carried as data; step 60 drives the UI.
  Not run by the API suite (tag @ui).

  @AC_SIMPL-9746_AC1
  Scenario: SIMPL-9746 AC1 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manage
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) role navigating to the page for configuring a new onboarding procedure templates for a participant type
      """
    When the UI user does
      """
      WHEN I click on "Define Onboarding Procedure"
      """
    Then the UI shows
      """
      THEN I want to be prompted a mandatory select input field that allows me to select a time Unit (HOURS, DAYS)
      """

  @AC_SIMPL-9746_AC2
  Scenario: SIMPL-9746 AC2 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manage
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) role navigating to the page for configuring an onboarding procedure template for a participant type
      """
    When the UI user does
      """
      WHEN I click the save button
      """
    Then the UI shows
      """
      THEN I want the Onboarding Procedure Template to be saved with the selected timeframe
      """

  @AC_SIMPL-9746_AC3
  Scenario: SIMPL-9746 AC3 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manage
    Given "manager1" is signed in to the UI
    And the UI situation is
      """
      GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2IAAM) role navigating to the page for editing an onboarding procedure template for a participant type
      """
    When the UI user does
      """
      WHEN I open the procedure details page
      """
    Then the UI shows
      """
      THEN I want to see the selected timeframe along with the time unit
      """
