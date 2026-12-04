@ui @a11y
Feature: Accessibility of the main pages (WCAG 2.1 AA)
  Rule NFR-10: the user interface meets WCAG 2.1 level AA. One axe check per main page,
  rule tags wcag2a, wcag2aa, wcag21a and wcag21aa. Violations are listed in the step
  output and in reports/ui-a11y.json. What axe marks incomplete needs a manual check.

  @ui @a11y @NFR-10 @D27
  Scenario Outline: The page "<page>" has no WCAG 2.1 AA violations
    Given "<user>" opens the page "<page>" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

    Examples:
      | page                           | user       |
      | Keycloak login                 | applicant1 |
      | applicant request list         | applicant1 |
      | request creation form          | applicant1 |
      | applicant request detail       | applicant1 |
      | NOTARY request list            | notary1    |
      | NOTARY request detail          | notary1    |
      | onboarding procedure templates | manager1   |
      | onboarding procedure template  | manager1   |
      | validation rules               | manager1   |
      | MIME types                     | manager1   |
      | access denied                  | other1     |
