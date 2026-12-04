@ui
Feature: Onboarding administration dashboard for NOTARY role - requests detail
  UI criteria of SIMPL-277. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-277_AC1 @D27
  Scenario: SIMPL-277 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access the o
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # access the onboarding administration dashboard and view the onboarding requests
    # table list, each row in the table should be interactive, allowing me to click on
    # them.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{ORG:R}"
    And the user clicks the row of the onboarding request "R"
    Then the page shows the detail of the onboarding request "R"

  @ui @AC_SIMPL-277_AC2 @D27
  Scenario: SIMPL-277 AC2 Given that I click on a row in the onboarding requests table list, the system should navigate m
    # Given that I click on a row in the onboarding requests table list, the system should
    # navigate me to a detailed information page specific to the selected request,
    # displaying comprehensive information about that particular onboarding request.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{ORG:R}"
    And the user clicks the row of the onboarding request "R"
    Then the page shows the detail of the onboarding request "R"
    And the page shows "{EMAIL:applicant1}"
    And the page shows "contact-{RID}@example.org"

  @ui @AC_SIMPL-277_AC3 @D27
  Scenario: SIMPL-277 AC3 Given that I am viewing the detailed information page for a specific onboarding request, I shou
    # Decision override (D28): the D28 labels exactly.
    # Given that I am viewing the detailed information page for a specific onboarding
    # request, I should be able to see relevant details such as requester email,
    # participant type, request date and status.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user opens the onboarding request "R"
    Then the page shows "{EMAIL:applicant1}"
    And the page shows "Consumer"
    And the page shows text matching "Request date.{0,5}\d"
    And the page shows the request status "In progress"
