@ui @a11y
Feature: Accessibility of the main pages
  One axe check per main page against WCAG 2.1 level AA (rule NFR-10: the user interface meets WCAG 2.1 AA, as
  EN 301 549 asks for public services in the EU). Each scenario writes the axe result to reports/a11y/ and fails
  when axe reports a violation. The Keycloak login page is not built by this component (D3) but is part of the
  applicant's path, so it is checked too.

  @NFR-10 @D66
  Scenario: The public onboarding page meets WCAG 2.1 AA
    When in the UI, I open the public onboarding page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D3
  Scenario: The Keycloak login page of the onboarding realm meets WCAG 2.1 AA
    When in the UI, I open the Keycloak login page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D67
  Scenario: The applicant request list meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open the applicant request list for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D14
  Scenario: The request creation page meets WCAG 2.1 AA
    Given the flow template is prepared
    When in the UI, I open the request creation page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D9
  Scenario: The applicant request detail page meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open the applicant request detail page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D34
  Scenario: The administration request list meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open the administration request list for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D10
  Scenario: The administration request detail page meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open the administration request detail page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D33
  Scenario: The onboarding procedure templates page meets WCAG 2.1 AA
    Given the flow template is prepared
    When in the UI, I open the onboarding procedure templates page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D21
  Scenario: The onboarding procedure update page meets WCAG 2.1 AA
    Given the flow template is prepared
    When in the UI, I open the onboarding procedure update page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe

  @NFR-10 @D27
  Scenario: The access denied page meets WCAG 2.1 AA
    When in the UI, I open the access denied page for an accessibility check
    Then in the UI, the page has no WCAG 2.1 AA violations reported by axe
