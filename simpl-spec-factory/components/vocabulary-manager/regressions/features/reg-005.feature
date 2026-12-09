Feature: REG-005 The vocabulary list shows the creator of every vocabulary

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_list_ui.feature
  @regression @REG-005 @ui @AC_SIMPL-18161_AC1 @D34 @D100 @D159 @D75 @D72 @D60
  Scenario: The Vocabulary list shows every vocabulary with the decided columns and row actions
    Given vocabularies "$Apple, $Banana" exist
    And I am logged in to the UI as "ga-viewer"
    When I open the menu item "Vocabularies"
    Then I am on the route "/vocabularies"
    When I filter "Name contains" with "$RUN"
    Then the table has the column headers "Name, Status, Latest version, Description, Creator, Date created, Last updated, Actions"
    And the row of "$Apple" shows the status "Active", the latest version "1" and the creator "ga-admin@example.com"
    And the dates in the row of "$Apple" have the form "YYYY-MM-DD HH:mm UTC"
    When I open the menu "Actions for $Apple"
    Then the menu offers "View vocabulary details", "History" and "Download vocabulary"
