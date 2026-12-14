Feature: REG-007 Accessibility: the tabs of the template pages are valid ARIA

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 3 suite (the run 2 fault was on the same tablist) (verbatim), see ../REGRESSIONS.md.
  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  # from run 3 ui_accessibility.feature
  # Adapted: @D27 added, the suite rule asks for a decision tag on a scenario without an AC tag.
  @regression @REG-007 @ui @a11y @NFR-10 @D27
  Scenario: The template manager's onboarding procedure template page meets WCAG 2.1 AA
    Given manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the dashboard shows the template management page
    And the page has no WCAG 2.1 AA violations
