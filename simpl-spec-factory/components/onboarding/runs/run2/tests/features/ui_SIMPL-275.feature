@ui
Feature: Onboarding administration dashboard for NOTARY role - requests ordering
  UI criteria of SIMPL-275. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-275_AC1 @D27 @D34
  Scenario: SIMPL-275 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access the o
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # access the onboarding administration dashboard and view the onboarding requests
    # table list, I should see options to select the sort order by "request date" or "last
    # update date" columns.
    Given "notary1" is logged in to the onboarding UI
    Then the page offers sorting by "Request Date"
    And the page offers sorting by "Last update date"

  @ui @AC_SIMPL-275_AC2 @D27 @D34
  Scenario: SIMPL-275 AC2 Given that I have selected the "request date" or "last update date" as the sort criterion, when
    # Given that I have selected the "request date" or "last update date" as the sort
    # criterion, when I choose the ascending direction, the onboarding requests table list
    # should be sorted in ascending order based on the selected date column.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And 1 seconds have passed
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And 1 seconds have passed
    And "applicant1" has created an onboarding request "R3" for "CONSUMER"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user sorts by "Request Date" ascending
    Then the rows of the table are ordered by the column "Request Date" ascending
    When the user sorts by "Last update date" ascending
    Then the rows of the table are ordered by the column "Last update date" ascending

  @ui @AC_SIMPL-275_AC3 @D27 @D34
  Scenario: SIMPL-275 AC3 Given that I have selected the "request date" or "last update date" as the sort criterion, when
    # Given that I have selected the "request date" or "last update date" as the sort
    # criterion, when I choose the descending direction, the onboarding requests table
    # list should be sorted in descending order based on the selected date column.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request "R1" for "CONSUMER"
    And 1 seconds have passed
    And "applicant1" has created an onboarding request "R2" for "CONSUMER"
    And 1 seconds have passed
    And "applicant1" has created an onboarding request "R3" for "CONSUMER"
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user sorts by "Request Date" descending
    Then the rows of the table are ordered by the column "Request Date" descending
    When the user sorts by "Last update date" descending
    Then the rows of the table are ordered by the column "Last update date" descending

  @ui @AC_SIMPL-275_AC4 @D27 @D34
  Scenario: SIMPL-275 AC4 Given that I have sorted the onboarding requests table list based on the selected date column a
    # Decision override (Data (D6)): state the exact request count of a dedicated user.
    # Given that I have sorted the onboarding requests table list based on the selected
    # date column and direction, when I navigate through the paginated list, the sorting
    # order should be maintained consistently across all pages, ensuring that the selected
    # sort criterion applies uniformly to all displayed requests.
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has 6 onboarding requests for "CONSUMER" named after the run
    And "applicant2" has 6 onboarding requests for "CONSUMER" named after the run
    And "notary1" is logged in to the onboarding UI
    When the user fills "Organisation name" with "{RID}"
    And the user sorts by "Request Date" ascending
    Then the rows of the table are ordered by the column "Request Date" ascending
    When the user goes to the next page
    Then the rows of the table are ordered by the column "Request Date" ascending
    And the order by "Request Date" ascending continues across the pages
