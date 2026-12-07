Feature: Accessibility of the main pages and dialogs (WCAG 2.1 level AA)
  Each scenario opens one page or dialog of the off-boarding screens and runs an automated check with axe-core for the
  rules tagged WCAG 2 A, WCAG 2 AA, WCAG 2.1 A and WCAG 2.1 AA (PATTERNS.md P8). A violation fails the scenario and is listed
  with its rule, its impact and the first elements. The full list is written to reports/a11y/. An automated check finds
  part of the problems only; keyboard use and focus order are checked by the scenarios OFFB-18/AC11 and OFFB-20/AC8.

  @ui @a11y @D129
  Scenario: The participant list has no WCAG 2.1 AA violations
    Given [UI] I open the participant list
    When [UI] I run an accessibility check for WCAG 2.1 level AA
    Then [UI] the check reports no violations

  @ui @a11y @D129
  Scenario: The participant detail page has no WCAG 2.1 AA violations
    Given [UI] I open the detail page of a participant in status Offboarding
    When [UI] I run an accessibility check for WCAG 2.1 level AA
    Then [UI] the check reports no violations

  @ui @a11y @D129
  Scenario: The Off-board confirmation dialog has no WCAG 2.1 AA violations
    Given [UI] I open the Off-board confirmation dialog on the list
    When [UI] I run an accessibility check for WCAG 2.1 level AA
    Then [UI] the check reports no violations

  @ui @a11y @D129
  Scenario: The stopped result dialog has no WCAG 2.1 AA violations
    Given [UI] I open the result of a stopped off-boarding on the list
    When [UI] I run an accessibility check for WCAG 2.1 level AA
    Then [UI] the check reports no violations
