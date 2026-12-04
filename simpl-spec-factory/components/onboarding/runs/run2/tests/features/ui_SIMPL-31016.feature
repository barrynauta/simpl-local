@ui
Feature: [IMPROVEMENT] Governance authority views contact email address of an onboarding request
  UI criteria of SIMPL-31016. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-31016_AC1 @D14
  Scenario: SIMPL-31016 AC1 GIVEN that I am logged in with the NOTARY role And the Applicant has provided the contact email
    # GIVEN that I am logged in with the NOTARY role And the Applicant has provided the
    # contact email address during the onboarding request creation When I open the
    # onboarding request details page
    # (identity-provider/onboarding-requests/(onboardingRequestId)) Then I see the contact
    # email provided by the applicant
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "contact-{RID}@example.org"
