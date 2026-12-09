Feature: REG-008 Any 403 shows the authorisation message, also on the list

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 12 suite (verbatim), see ../REGRESSIONS.md.

  # from run 12 ui_list.feature
  @regression @REG-008 @ui @AC_SIMPL-18195_AC2 @D16 @D18 @negative
  Scenario: A user without a vocabulary role sees the authorisation message and no restricted action
    Given I am signed in to the UI as "ga-norole"
    When I open the page "/vocabularies"
    Then I see the text "You are not authorized to perform this action."
    And I do not see the button "New Vocabulary +"
