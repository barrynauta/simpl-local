Feature: REG-017 A template manager without the NOTARY role is refused the request administration pages

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 5 suite (verbatim, Background steps written into the scenario), see ../REGRESSIONS.md.

  # from run 5 ui_access_and_entry.feature (run 4: B7, fixed by hand in run4-fix)
  @regression @REG-017 @ui @AC_SIMPL-271_AC2 @AC_SIMPL-271_AC3 @D27 @negative
  Scenario: manager1, without the NOTARY role, is refused the request administration pages
    Given a visitor without a session
    When the visitor opens the administration request list
    And the visitor logs in on the Keycloak login page as "manager1"
    Then the page shows the text "Access denied"
    And the page does not show the request table
