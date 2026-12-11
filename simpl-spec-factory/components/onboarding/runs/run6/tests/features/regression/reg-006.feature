Feature: REG-006 Accessibility: every form control has an accessible name

  Regression scenarios: kept in every suite from now on. Source: Onboarding run 1 and run 2 suites (verbatim), see ../REGRESSIONS.md.

  # from run 2 ui_accessibility.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D67 @D10
  Scenario: The applicant's request detail has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page has no WCAG 2.1 AA violations

  # from run 2 ui_accessibility.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D27 @D34
  Scenario: The NOTARY request list has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    Then the table shows a row with "{ORG:R}"
    And the page has no WCAG 2.1 AA violations

  # from run 1 a11y/a11y.feature
  @regression @REG-006 @ui @a11y @NFR-10 @D27
  Scenario Outline: The page "<page>" has no WCAG 2.1 AA violations
    Given "<user>" opens the page "<page>" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

    Examples:
      | page                           | user       |
      | NOTARY request detail          | notary1    |
      | onboarding procedure template  | manager1   |
      | validation rules               | manager1   |
