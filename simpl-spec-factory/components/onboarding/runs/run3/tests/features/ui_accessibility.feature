@ui @a11y @NFR-10
Feature: Accessibility of the main pages (WCAG 2.1 AA, axe-core)
  Rule NFR-10: the user interface meets WCAG 2.1 level AA. One axe check per main page; a
  scenario fails when axe reports a violation and lists every violation with its rule id.
  The pages are reached as users reach them (D66, D67, D27); the applicant routes are those
  of D2 and SIMPL-22676.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  Scenario: The public start page meets WCAG 2.1 AA
    When a visitor without a session opens the page "/"
    Then the page has no WCAG 2.1 AA violations

  Scenario: The applicant's request creation page meets WCAG 2.1 AA
    Given applicant1 is logged in to the onboarding UI
    When the user opens the request creation page
    Then the page has no WCAG 2.1 AA violations

  Scenario: The applicant's request list meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the request list page
    Then the table lists the request "R1"
    And the page has no WCAG 2.1 AA violations

  Scenario: The applicant's request detail page meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the detail page of the request "R1" is shown
    And the page has no WCAG 2.1 AA violations

  Scenario: The NOTARY's request list meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard shows the request management page
    And the page has no WCAG 2.1 AA violations

  Scenario: The NOTARY's request detail page meets WCAG 2.1 AA
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then the dashboard shows the notary detail page of "R1"
    And the page has no WCAG 2.1 AA violations

  Scenario: The template manager's onboarding procedure template page meets WCAG 2.1 AA
    Given manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the dashboard shows the template management page
    And the page has no WCAG 2.1 AA violations

  Scenario: The Access denied page meets WCAG 2.1 AA
    Given other1 is logged in to the dashboard
    When other1 opens the onboarding administration dashboard
    Then the dashboard shows the text "Access denied"
    And the page has no WCAG 2.1 AA violations
