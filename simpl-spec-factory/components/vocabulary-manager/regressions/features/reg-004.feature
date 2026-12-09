Feature: REG-004 The validation report is a region named Validation report

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_forms_ui.feature
  @regression @REG-004 @ui @AC_SIMPL-18180_AC2 @AC_SIMPL-18180_AC6 @AC_SIMPL-18182_AC1 @AC_SIMPL-18182_AC3 @AC_SIMPL-18193_AC2 @D14 @D90 @D109 @D9
  Scenario: Semantic errors on submit are shown in the validation report and the form stays open
    Given I am logged in to the UI as "ga-admin"
    When I open the route "/vocabularies/new"
    And I fill "Name" with "$Apple" and "Description" with "Fruit terms."
    And I choose for "Vocabulary file" a Turtle file with a literal value for an object property
    And I press the button "Submit"
    Then the region "Validation report" starts with an alert "1 error found"
    And the region "Validation report" lists "Literal value for object property" with its location
    And I am on the route "/vocabularies/new"
    And 0 vocabularies have a name containing "$Apple"
