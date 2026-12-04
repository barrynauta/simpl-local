@ui
Feature: [IMPROVEMENT] Applicant provides contact email address during onboarding
  UI criteria of SIMPL-31308. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-31308_AC1 @D14
  Scenario: SIMPL-31308 AC1 GIVEN that I am logged in with the APPLICANT role When I open the page to create a new onboardi
    # GIVEN that I am logged in with the APPLICANT role When I open the page to create a
    # new onboarding request (/onboarding/application/create-onboarding-request) Then I
    # see a "Organization contact email" input field that allows me to input a mandatory
    # contact email address for my organisation And the label for that field has a tooltip
    # that shows the message "This email will be used to contact your organisation once
    # onboarded, and can differ from your own account email."
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    Then the page shows the field "Organization contact email"
    And the field "Organization contact email" is required
    And the label "Organization contact email" has the tooltip "This email will be used to contact your organisation once onboarded, and can differ from your own account email."

  @ui @AC_SIMPL-31308_AC2 @D14
  Scenario: SIMPL-31308 AC2 GIVEN that I am logged in with the APPLICANT role When I fill all the mandatory fields, includi
    # GIVEN that I am logged in with the APPLICANT role When I fill all the mandatory
    # fields, including a valid contact email Then the "Submit" button becomes enabled
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "newuser2" has no onboarding request
    And "newuser2" is logged in to the onboarding UI
    When the user fills "Organisation name" with "UI Org {RID}"
    And the user selects "Consumer" in "Participant type"
    Then the page shows the control "Submit" disabled
    When the user fills "Organization contact email" with "ui-{RID}@example.org"
    Then the page shows the control "Submit" enabled
