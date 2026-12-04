@ui
Feature: [IMPROVEMENT] Avoid to prefill organisation name on onboarding creation page
  UI criteria of SIMPL-24271. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-24271_AC1 @D14
  Scenario: SIMPL-24271 AC1 [DEPRECATES AC6 of SIMPL-21608] Given that I am a user wanting to create a new onboarding reque
    # [DEPRECATES AC6 of SIMPL-21608] Given that I am a user wanting to create a new
    # onboarding request on behalf of my organisation When I open the page to create an
    # onboarding request Then the GET v1/user/onboardingData is NOT invoked (SIMPL-20636)
    # And the onboarding creation form is NOT populated with the data coming from the API
    # And the organisation name must be inserted manually by the applicant
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the request creation form
    And the field "Organisation name" holds ""
    And the browser sent no request to a path ending in "/user/onboardingData"
