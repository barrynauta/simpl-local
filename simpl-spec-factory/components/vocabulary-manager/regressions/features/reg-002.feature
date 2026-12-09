Feature: REG-002 The browser syntax check is a Turtle check

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_forms_ui.feature
  @regression @REG-002 @ui @AC_SIMPL-18180_AC1 @AC_SIMPL-18180_AC5 @AC_SIMPL-18180_AC8 @D13 @D60 @D62
  Scenario: Choosing a file with a syntax error shows the line and disables Submit
    Given I am logged in to the UI as "ga-admin"
    When I open the route "/vocabularies/new"
    And I choose for "Vocabulary file" a Turtle file with a syntax error on line 3
    Then the upload check shows an error on line 3
    And the button "Submit" is disabled
    When I choose a valid Turtle file for "Vocabulary file"
    Then the button "Submit" is enabled
