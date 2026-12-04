@ui
Feature: Onboarding administration dashboard for NOTARY role - requests are present
  UI criteria of SIMPL-274. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-274_AC1 @D27
  Scenario: SIMPL-274 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access the o
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # access the onboarding administration dashboard, I should see a table with the
    # following headings: "Status", "Requester Email", "Participant Type", and "Request
    # Date".
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    Then the table shows the columns "Status, Applicant email, Participant Type, Request Date"

  @ui @AC_SIMPL-274_AC2 @D27
  Scenario: SIMPL-274 AC2 Given that the onboarding administration dashboard displays a list of onboarding requests, when
    # Decision override (D34, D28): 'Applicant email'; the D28 labels exactly.
    # Given that the onboarding administration dashboard displays a list of onboarding
    # requests, when there are requests present, the table should populate with relevant
    # data for each request, including the status (in progress/accepted/rejected),
    # requester email, participant type, and request date.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has an onboarding request "R" in status "IN_PROGRESS"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{ORG:R}"
    Then the row of the onboarding request "R" shows "In progress"
    And the row of the onboarding request "R" shows "{EMAIL:applicant1}"
    And the row of the onboarding request "R" shows "Consumer"

  @ui @AC_SIMPL-274_AC3 @D27
  Scenario: SIMPL-274 AC3 Given that the onboarding administration dashboard displays a list of onboarding requests, when
    # Decision override (Data (D16)): paging needs more than 10 requests of one dedicated user; D15 allows 10 per applicant, so spread over applicant1 and applicant2 as the NOTARY sees them.
    # Given that the onboarding administration dashboard displays a list of onboarding
    # requests, when I navigate to subsequent pages of the paginated list, if pagination
    # is implemented, I should be able to view additional requests on each page, ensuring
    # that all requests are accessible and manageable within the dashboard.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has 6 onboarding requests for "CONSUMER" named after the run
    And "applicant2" has 6 onboarding requests for "CONSUMER" named after the run
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    Then the table shows 10 rows
    When the user goes to the next page
    Then the table shows 2 rows
    And every row of the table shows "{RID}"
