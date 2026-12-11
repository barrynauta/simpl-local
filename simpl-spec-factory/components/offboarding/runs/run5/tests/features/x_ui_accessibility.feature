@ui @a11y @NFR-10 @D129 @E109
Feature: Accessibility of the off-boarding screens (WCAG 2.1 AA, axe)

  # One axe check per main page and dialog (NFR-10, PATTERNS P8). axe runs with the WCAG 2.0 and 2.1 A and
  # AA rules; every violation is written to reports/a11y/ and named in the failure message.

  Scenario: the participant list SC1 has no WCAG 2.1 AA violation
    Given in the UI the list holds Active, Offboarding and Offboarded participants
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the participant detail SC2 has no WCAG 2.1 AA violation
    Given in the UI participant P has status OFFBOARDING
    And in the UI I am logged in with role IATTR_M
    When in the UI I open the detail page of P
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the confirmation dialog D1.1 has no WCAG 2.1 AA violation
    Given in the UI the confirmation dialog for P is shown
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the stopped result D1.5 has no WCAG 2.1 AA violation
    Given in the UI I have confirmed the off-boarding of P
    When in the UI the answer is 201 STOPPED with a NOT_POSSIBLE check
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the forced off-boarding review dialog D2.3 has no WCAG 2.1 AA violation
    Given in the UI I am operator O2 and chose Review forced off-boarding for P
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
