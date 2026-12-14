@ui @a11y @NFR-10
Feature: Accessibility of the main pages (WCAG 2.1 AA)

  NFR-10: the user interface meets WCAG 2.1 level AA. One axe check (axe-core, tags wcag2a, wcag2aa, wcag21a,
  wcag21aa) per main page; a scenario fails with the list of violations. Step 60.
  Pages already checked by REG-006 and REG-007 (applicant detail, NOTARY list and detail, template detail,
  rules tab) are not repeated here.

  @D66
  Scenario: The public start page meets WCAG 2.1 AA
    Given "visitor" opens the page "public start page" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D67 @D34
  Scenario: The applicant's request list meets WCAG 2.1 AA
    Given "applicant" opens the page "applicant request list" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D14
  Scenario: The request creation page meets WCAG 2.1 AA
    Given "applicant" opens the page "request creation" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D78
  Scenario: An approved request with the credential block meets WCAG 2.1 AA
    Given "applicant" opens the page "approved request with credentials" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D27
  Scenario: The access denied page meets WCAG 2.1 AA
    Given "other1" opens the page "access denied" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D27 @D21
  Scenario: The onboarding procedure templates page meets WCAG 2.1 AA
    Given "manager1" opens the page "onboarding procedure templates" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D27 @D21
  Scenario: The page to define an onboarding procedure template meets WCAG 2.1 AA
    Given "manager1" opens the page "new onboarding procedure template" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations

  @D27
  Scenario: The MIME types page meets WCAG 2.1 AA
    Given "manager1" opens the page "MIME types" of the UI
    Then an axe check for WCAG 2.1 AA reports no violations
