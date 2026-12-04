@ui
Feature: [IMPROVEMENT] Governance Authority Manages document template types on onboarding procedure templates
  UI criteria of SIMPL-20517. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-20517_AC1 @D21
  Scenario: SIMPL-20517 AC1 GIVEN that I am authenticated with the T2IAA M role When I click on the "Edit Documents" and th
    # GIVEN that I am authenticated with the T2IAA M role When I click on the "Edit
    # Documents" and then the "Add Documents" button Then I see a dropdown list that
    # contains at least the default item "User Upload" (1) At the moment, only UPLOAD
    # (always enabled) and EIDAS REMOTE FETCH (enabled only if the feature is enabled at
    # deployment time) are allowed as document types. Please refer to the Onboarding
    # OpenAPI definition for the list of valid document template type values. More
    # document types may be added in the future.
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Application Provider"
    And the user clicks "Documents"
    And the user clicks "Edit Documents"
    And the user clicks "Add Documents"
    Then the page shows the control "User Upload"
