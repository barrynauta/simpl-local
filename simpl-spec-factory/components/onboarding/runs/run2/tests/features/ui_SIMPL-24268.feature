@ui
Feature: [IMPROVEMENT] Notary sees the organisation name in the onboarding request list and details page
  UI criteria of SIMPL-24268. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-24268_AC1 @D34
  Scenario: SIMPL-24268 AC1 GIVEN that I am logged in as NOTARY When I open the list of onboarding requests (onboarding/adm
    # GIVEN that I am logged in as NOTARY When I open the list of onboarding requests
    # (onboarding/administration page) Then the table has a column "Organisation name"
    # where I can see the organisation name for each onboarding request And I can filter
    # the table by organisation name
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And "notary1" is logged in to the onboarding UI
    Then the table shows the columns "Organisation name"
    When the user fills "Organisation name" with "{ORG:R1}"
    Then every row of the table shows "{ORG:R1}"
    And the table shows no row with "{ORG:R2}"

  @ui @AC_SIMPL-24268_AC2 @D34
  Scenario: SIMPL-24268 AC2 GIVEN that I am logged in as NOTARY When I open the details of an onboarding request (onboardin
    # GIVEN that I am logged in as NOTARY When I open the details of an onboarding request
    # (onboarding/administration/(onboardingRequestId) page) Then the page shows the
    # organisation name for the onboarding request
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "{ORG:R}"
