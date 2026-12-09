Feature: REG-010 A confirmation dialog opens with focus on Cancel

  Regression scenarios: kept in every suite from now on. Source: Vocabulary Manager run 14 suite (verbatim), see ../REGRESSIONS.md.

  # from run 14 ui/vocabulary_list_ui.feature
  @regression @REG-010 @ui @AC_SIMPL-18174_AC1 @D60 @D209 @D3
  Scenario: The admin deprecates a vocabulary after confirming
    Given a vocabulary "$Apple" exists
    And I am logged in to the UI as "ga-admin"
    When I open the route "/vocabularies"
    And I filter "Name contains" with "$Apple"
    And I choose "Deprecate" in the menu "Actions for $Apple"
    Then a dialog "Update vocabulary status" asks "Do you want to deprecate '$Apple'?" with focus on "Cancel"
    When I press the button "Confirm"
    Then a status message shows "Status of $Apple changed to Deprecated."
    And the row of "$Apple" shows the status "Deprecated"
    And vocabulary "$Apple" has vocabulary status "DEPRECATED"

  # from run 14 ui/vocabulary_list_ui.feature
  @regression @REG-010 @ui @AC_SIMPL-18174_AC1 @D60 @D209
  Scenario: The admin activates a DEPRECATED vocabulary
    Given a vocabulary "$Apple" exists
    And vocabulary "$Apple" has vocabulary status "DEPRECATED"
    And I am logged in to the UI as "ga-admin"
    When I open the route "/vocabularies"
    And I filter "Name contains" with "$Apple"
    And I choose "Activate" in the menu "Actions for $Apple"
    Then a dialog "Update vocabulary status" asks "Do you want to activate '$Apple'?" with focus on "Cancel"
    When I press the button "Confirm"
    Then a status message shows "Status of $Apple changed to Active."
    And vocabulary "$Apple" has vocabulary status "ACTIVE"

  # from run 14 ui/external_vocabularies_ui.feature
  @regression @REG-010 @ui @D210 @D209
  Scenario: The admin removes an external vocabulary after confirming
    Given an external vocabulary "$Ext" is registered with namespace "$EXT/rm"
    And I am logged in to the UI as "ga-admin"
    When I open the route "/external-vocabularies"
    And I page with "Next page" until the row of "$Ext" appears
    And I choose "Remove" for "$Ext"
    Then a dialog asks "Do you want to remove '$Ext'?" with focus on "Cancel"
    When I press the button "Confirm"
    Then a status message shows "External vocabulary $Ext was removed."
    And the external vocabulary "$Ext" is not registered
