@ui @a11y
Feature: The main pages meet WCAG 2.1 AA (D129, OFFB-18, OFFB-19, OFFB-20, OFFB-27)
  # One axe check per main page, with the rule sets wcag2a, wcag2aa, wcag21a and wcag21aa.
  # The scenario fails when axe reports a violation, and the report lists each one.

  @a11y @D129 @OFFB-20-page-list
  Scenario: The participant list has no WCAG 2.1 AA violations
    Given I am logged in with role IATTR_M
    And the participant list shows an Active, an Offboarding and an Offboarded participant
    When I run an accessibility check of the participant list
    Then the check reports no violations

  @a11y @D129 @OFFB-20-page-detail
  Scenario: The participant detail page has no WCAG 2.1 AA violations
    Given I am logged in with role IATTR_M
    And an ACTIVE participant P
    When I run an accessibility check of the detail page of P
    Then the check reports no violations

  @a11y @D129 @OFFB-18-page-dialog
  Scenario: The confirmation dialog has no WCAG 2.1 AA violations
    Given I am logged in with role IATTR_M
    And an ACTIVE participant P
    When I choose Off-board for P in the list and run an accessibility check
    Then the check reports no violations

  @a11y @D129 @OFFB-19-page-result
  Scenario: The result of an off-boarding has no WCAG 2.1 AA violations
    Given I am logged in with role IATTR_M
    And an ACTIVE participant P
    When the off-boarding of P ends with a stopped result and I run an accessibility check
    Then the check reports no violations
