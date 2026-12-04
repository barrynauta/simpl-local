@ui
Feature: Applicant views contact email address of an onboarding request
  UI criteria of SIMPL-31476. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-31476_AC1 @D14
  Scenario: SIMPL-31476 AC1 GIVEN that I am logged in with the APPLICANT role And I have provided the contact email address
    # GIVEN that I am logged in with the APPLICANT role And I have provided the contact
    # email address during the onboarding request creation When I open the onboarding
    # request details page (onboarding/onboarding-requests/(onboardingRequestId)) Then I
    # see the contact email I provided when I created the onboarding request under the
    # "Organisation contact email" label
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has no onboarding request
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "applicant1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "Organisation contact email"
    And the page shows "contact-{RID}@example.org"
