@ui
Feature: Onboarding administration dashboard for NOTARY role - requests filtering
  UI criteria of SIMPL-276. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-276_AC1 @D27 @D34
  Scenario: SIMPL-276 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access the o
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # access the onboarding administration dashboard and view the onboarding requests
    # table list, there should be a filter section available.
    Given "notary1" is logged in to the onboarding UI
    Then the page shows the fields "Status, Applicant email, Organisation name"

  @ui @AC_SIMPL-276_AC2 @D27 @D34
  Scenario: SIMPL-276 AC2 Given the filter section, when I specify a particular status (e.g., "in progress", "accepted"
    # Decision override (D28): the D28 labels exactly ('Approved', not 'accepted').
    # Given the filter section, when I specify a particular status (e.g., "in progress",
    # "accepted", "rejected") and apply the filter, the onboarding requests table list
    # should display only the requests that match the specified status.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
    And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user selects "In review" in "Status"
    Then the table shows a row with "{ORG:R2}"
    And every row of the table shows "In review"
    And the table shows no row with "{ORG:R1}"

  @ui @AC_SIMPL-276_AC3 @D27 @D34
  Scenario: SIMPL-276 AC3 Given the filter section, when I specify a particular requester email and apply the filter, the
    # Given the filter section, when I specify a particular requester email and apply the
    # filter, the onboarding requests table list should display only the requests
    # submitted by the specified requester email.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
    And "applicant2" has an onboarding request "R2" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user fills "Applicant email" with "{EMAIL:applicant2}"
    Then the table shows a row with "{ORG:R2}"
    And every row of the table shows "{EMAIL:applicant2}"
    And the table shows no row with "{ORG:R1}"

  @ui @AC_SIMPL-276_AC4 @D27 @D34
  Scenario: SIMPL-276 AC4 Given the filter section, when I apply multiple filters simultaneously (e.g., status and reques
    # Given the filter section, when I apply multiple filters simultaneously (e.g., status
    # and requester email), the onboarding requests table list should display only the
    # requests that satisfy all specified filter criteria, allowing for more refined
    # search results.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R1" in status "IN_PROGRESS"
    And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    And "applicant2" has an onboarding request "R3" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user selects "In review" in "Status"
    And the user fills "Applicant email" with "{EMAIL:applicant1}"
    Then the table shows a row with "{ORG:R2}"
    And the table shows 1 rows
    And the table shows no row with "{ORG:R1}"
    And the table shows no row with "{ORG:R3}"
