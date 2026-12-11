@ui @a11y @NFR-10 @D129
Feature: Accessibility of the pages and dialogs (WCAG 2.1 AA, checked with axe)

  The participant list SC1 is checked by REG-003 in regression.feature.

  Scenario: the participant detail SC2 has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And in the UI the list holds the ACTIVE participant P that is not the authority
    When in the UI I open the detail page of P from the list
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the off-boarding confirmation D1 has no WCAG 2.1 AA violation
    Given in the UI I am logged in as "operator1"
    And in the UI the off-boarding confirmation of P is open
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation

  Scenario: the review of a forced off-boarding D2 has no WCAG 2.1 AA violation
    Given in the UI "operator1" has requested a forced off-boarding of P
    And in the UI I am logged in as "operator2"
    When in the UI I choose Review forced off-boarding for P
    Then in the UI the axe check of the page reports no WCAG 2.1 AA violation
