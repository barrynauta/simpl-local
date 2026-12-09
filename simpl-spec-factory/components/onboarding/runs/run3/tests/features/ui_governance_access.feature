@ui @ui-governance
Feature: Governance UI: access to the administration pages per role
  The NOTARY reaches the onboarding request management pages, the T2IAA_M template manager
  reaches the onboarding procedure template pages, a user with both roles reaches both and a
  user with neither sees an 'Access denied' page (D27). Login is the Keycloak login (D3, D26).

  @AC_SIMPL-246_AC1 @AC_SIMPL-246_AC2 @D27 @D26
  Scenario: The template manager logs in through the Keycloak login button
    When manager1 starts the dashboard login with the Keycloak button
    Then the dashboard login page of Keycloak is shown
    When manager1 fills the Keycloak login form on the dashboard login page
    Then manager1 is logged in to the dashboard

  @AC_SIMPL-246_AC3 @D27
  Scenario: The template manager enters the onboarding procedure template pages
    Given manager1 is logged in to the dashboard
    When manager1 opens the template management dashboard
    Then the dashboard shows the template management page
    And the dashboard does not show the text "Access denied"

  @AC_SIMPL-255_AC1 @AC_SIMPL-255_AC2 @D27 @D26
  Scenario: A governance user without the T2IAA_M role logs in through the Keycloak login button
    When notary1 starts the dashboard login with the Keycloak button
    Then the dashboard login page of Keycloak is shown
    When notary1 fills the Keycloak login form on the dashboard login page
    Then notary1 is logged in to the dashboard

  @AC_SIMPL-255_AC3 @D27 @negative
  Scenario Outline: A user without the T2IAA_M role is refused the onboarding procedure template pages
    Given <user> is logged in to the dashboard
    When <user> opens the template management dashboard
    Then the dashboard shows the text "Access denied"
    And the dashboard does not show the template management page

    Examples: a user with no administration role lands on the Access denied page (D27, D67)
      | user    |
      | other1  |

    # @manual: notary1 has no link to the template pages and no decision names their route,
    # so the page cannot be opened without a route of one build (COVERAGE.md, question Q-UI-1).
    @manual
    Examples: a NOTARY without T2IAA_M
      | user    |
      | notary1 |

  @AC_SIMPL-271_AC1 @D27 @D26 @negative
  Scenario: A user without the NOTARY role is sent to the Keycloak login first
    When other1 opens the onboarding administration dashboard without a session
    Then the dashboard login page of Keycloak is shown

  @AC_SIMPL-271_AC2 @D26
  Scenario: A user without the NOTARY role authenticates with valid credentials
    Given other1 opens the onboarding administration dashboard without a session
    When other1 fills the Keycloak login form on the dashboard login page
    Then other1 is logged in to the dashboard

  @AC_SIMPL-271_AC3 @D27 @negative
  Scenario Outline: A user without the NOTARY role is refused the request management dashboard
    Given <user> is logged in to the dashboard
    When <user> opens the onboarding administration dashboard
    Then the dashboard shows the text "Access denied"
    And the dashboard does not show the request management page

    Examples: a user with no administration role lands on the Access denied page (D27, D67)
      | user     |
      | other1   |

    # @manual: manager1 has no link to the request management pages and no decision names
    # their route (COVERAGE.md, question Q-UI-1).
    @manual
    Examples: a template manager without NOTARY
      | user     |
      | manager1 |

  @AC_SIMPL-272_AC1 @D27 @D26
  Scenario: A NOTARY is sent to the Keycloak login first
    When notary1 opens the onboarding administration dashboard without a session
    Then the dashboard login page of Keycloak is shown

  @AC_SIMPL-272_AC2 @D26
  Scenario: A NOTARY authenticates with valid credentials
    Given notary1 opens the onboarding administration dashboard without a session
    When notary1 fills the Keycloak login form on the dashboard login page
    Then notary1 is logged in to the dashboard

  @AC_SIMPL-272_AC3 @D27
  Scenario: A NOTARY is granted the request management dashboard
    Given notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard shows the request management page
    And the dashboard does not show the text "Access denied"

  @D27
  Scenario: A user with both governance roles reaches both administration areas
    Given both1 is logged in to the dashboard
    When both1 opens the onboarding administration dashboard
    Then the dashboard shows the request management page
    When both1 opens the template management dashboard
    Then the dashboard shows the template management page
