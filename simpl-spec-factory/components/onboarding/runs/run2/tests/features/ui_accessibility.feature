@ui @a11y
Feature: Accessibility of the main pages (WCAG 2.1 AA)
  One axe check per main page of the onboarding UI, with the rule tags wcag2a,
  wcag2aa, wcag21a and wcag21aa. Every violation is listed in the scenario output and
  in reports/a11y/<scenario>.json. The pages are the ones the decisions name: the
  public start page (D66), the applicant's creation form, request list and request
  detail (D67), the NOTARY request list and detail and the T2IAA_M template pages
  (D27), and the 'Access denied' page (D27).

  @ui @a11y @NFR-10 @D66
  Scenario: The public start page has no WCAG 2.1 AA violations
    Given a visitor without a session opens the start page
    Then the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D67 @D14
  Scenario: The request creation form has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the request creation form
    And the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D67
  Scenario: The applicant's request list has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    Then the page shows the list of onboarding requests with "R1"
    And the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D67 @D10
  Scenario: The applicant's request detail has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D27 @D34
  Scenario: The NOTARY request list has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    Then the table shows a row with "{ORG:R}"
    And the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D27
  Scenario: The NOTARY request detail has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D27 @D21
  Scenario: The onboarding procedure template pages have no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When the user opens the onboarding procedure of "Consumer"
    Then the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D27
  Scenario: The 'Access denied' page has no WCAG 2.1 AA violations
    Given "other1" is logged in to the onboarding UI
    Then the page shows "Access denied"
    And the page has no WCAG 2.1 AA violations
