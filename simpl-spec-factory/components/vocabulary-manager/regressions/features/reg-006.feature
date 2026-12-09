Feature: REG-006 Submit with empty fields shows every field error

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_forms_ui.feature
  @regression @REG-006 @ui @AC_SIMPL-18169_AC2 @D37 @D62 @D101
  Scenario: Submit with empty fields shows every field error and sends nothing
    Given I am logged in to the UI as "ga-admin"
    When I open the route "/vocabularies/new"
    And I press the button "Submit"
    Then each of "Name", "Description" and "Vocabulary file" shows a field error
    And the focus is on the field "Name"
    And no POST request was sent
