@ui
Feature: IMPROVEMENT Governance Authority selects time unit while configuring onboarding procedure expiration timeframe
  UI criteria of SIMPL-9746. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-9746_AC1 @D12
  Scenario: SIMPL-9746 AC1 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2
    # Decision override (D12): the units are HOUR, DAY and YEAR; the value is 1 to 1000.
    # GIVEN that I am a dataspace governance authority user with the Tier 2 authorization
    # manager (T2IAA M) role navigating to the page for configuring a new onboarding
    # procedure templates for a participant type WHEN I click on "Define Onboarding
    # Procedure" THEN I want to be prompted a mandatory select input field that allows me
    # to select a time Unit (HOURS, DAYS)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    Then the page shows the field "unit"
    And the field "unit" is required
    And the select "unit" offers options matching "hour, day, year"

  @ui @AC_SIMPL-9746_AC2 @D12
  Scenario: SIMPL-9746 AC2 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2
    # GIVEN that I am a dataspace governance authority user with the Tier 2 authorization
    # manager (T2IAA M) role navigating to the page for configuring an onboarding
    # procedure template for a participant type WHEN I click the save button THEN I want
    # the Onboarding Procedure Template to be saved with the selected timeframe
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Define Onboarding Procedure"
    And the user fills "Expiration timeframe" with "5"
    And the user selects "Hour" in "unit"
    And the user clicks "Save"
    Then the template for "APPLICATION_PROVIDER" has the expiration timeframe 5 "HOUR"

  @ui @AC_SIMPL-9746_AC3 @D12
  Scenario: SIMPL-9746 AC3 GIVEN that I am a dataspace governance authority user with the Tier 2 authorization manager (T2
    # GIVEN that I am a dataspace governance authority user with the Tier 2 authorization
    # manager (T2IAA M) role navigating to the page for editing an onboarding procedure
    # template for a participant type WHEN I open the procedure details page THEN I want
    # to see the selected timeframe along with the time unit
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page shows text matching "1000\s*Days?"
