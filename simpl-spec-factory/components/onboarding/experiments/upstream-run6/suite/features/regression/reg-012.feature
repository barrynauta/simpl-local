Feature: REG-012 Creation form: a failure loading the templates halts the creation

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (verbatim), see ../REGRESSIONS.md.

  # from run 3 ui_applicant_create.feature
  # SIMPL-24286/AC1 is about no template being defined (scenario above); this one keeps the
  # same rule when the template list cannot be read: no form, no creation (review SR-45).
  @regression @REG-012 @D14 @D21 @negative @ui
  Scenario: A failure loading the templates halts the creation
    Given applicant1 is logged in to the onboarding UI
    And the UI's call to "getOnboardingTemplates" fails
    When the user opens the request creation page
    Then the page shows an error message
    And the page does not show the button "Submit"
