@ui @a11y
Feature: Accessibility of the main UI pages (WCAG 2.1 AA, axe)
  Step 60. One axe check per main page of the UI that the regression file REG-006 and REG-007 do not
  check already. The regression file checks the applicant request detail, the NOTARY request list, the
  NOTARY request detail, the onboarding procedure template page and the validation rules page. This file
  adds the public start page (D66), the applicant request list (D2, D67) and the request creation page
  (D14). The violations of each page are written to reports/a11y/ and printed in the step's failure text.

  @ui @a11y @NFR-10 @D66
  Scenario: The public start page has no WCAG 2.1 AA violations
    Given a visitor without a session
    When the visitor opens the public start page
    Then the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D2 @D67
  Scenario: The applicant request list has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the applicant request list
    Then the request table has a row with the organisation "Org {RID} R1"
    And the page has no WCAG 2.1 AA violations

  @ui @a11y @NFR-10 @D14
  Scenario: The onboarding request creation page has no WCAG 2.1 AA violations
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    Then the creation form has the fields "organisation name, organisation contact email, participant type"
    And the page has no WCAG 2.1 AA violations
