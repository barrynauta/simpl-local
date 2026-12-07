@ui @a11y
Feature: Accessibility of the off-boarding screens (WCAG 2.1 AA)
  One axe check per main page and dialog state of the design (SC1, SC2, D1, D2), WCAG 2.1 A and AA rules. The axe
  report of each page is written to reports/a11y/. P8 of PATTERNS.md, NFR-10.

  @E109 @D111 @NFR-10
  Scenario: The participant list has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participants with status ACTIVE, OFFBOARDING and OFFBOARDED
    When in the UI I open the participant list
    Then in the UI axe finds no WCAG 2.1 AA violation on the "participant list" page

  @E109 @D111 @NFR-10
  Scenario: The participant detail page has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status OFFBOARDING and isAuthority false
    When in the UI I open the detail page of P
    Then in the UI axe finds no WCAG 2.1 AA violation on the "participant detail" page

  @E109 @NFR-10
  Scenario: The off-boarding confirmation dialog has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI the confirmation dialog for P is open
    Then in the UI axe finds no WCAG 2.1 AA violation on the "off-boarding confirmation dialog" page

  @E109 @NFR-10
  Scenario: The off-boarding result dialog has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    When in the UI the result of a stopped off-boarding of P is shown
    Then in the UI axe finds no WCAG 2.1 AA violation on the "off-boarding result dialog" page

  @E109 @NFR-10
  Scenario: The forced off-boarding review dialog has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator2"
    And the Identity Provider lists participant P with status ACTIVE and isAuthority false
    And a forced request for P is PENDING
    When in the UI I choose Review forced off-boarding for P
    Then in the UI axe finds no WCAG 2.1 AA violation on the "forced off-boarding review dialog" page
