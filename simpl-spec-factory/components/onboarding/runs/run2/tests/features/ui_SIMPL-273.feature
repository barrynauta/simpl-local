@ui
Feature: Onboarding administration dashboard for NOTARY role - no requests
  UI criteria of SIMPL-273. Browser steps (Playwright, step 60) find elements by the texts of the
  criteria and decisions only; @manual scenarios are explained in COVERAGE.md. Decision D27 (pages
  per role), D28 (status labels) and the decision tags below fix the reading.

  @ui @AC_SIMPL-273_AC1 @D27
  Scenario: SIMPL-273 AC1 Given that I am a dataspace governance authority user with the NOTARY role, when I access the o
    # Decision override (D34, D28): the column is 'Applicant email'; status labels exactly 'In progress', 'Evaluating', 'In review', 'Approved', 'Rejected' ('accepted' is retired).
    # Given that I am a dataspace governance authority user with the NOTARY role, when I
    # access the onboarding administration dashboard, I should see a table with the
    # following headings: "Status", "Requester Email", "Participant Type", and "Request
    # Date".
    Given "notary1" is logged in to the onboarding UI
    Then the table shows the columns "Status, Applicant email, Participant Type, Request Date"

  @ui @AC_SIMPL-273_AC2 @D27
  Scenario: SIMPL-273 AC2 Given that I am viewing the onboarding administration dashboard, when there are no onboarding r
    # Decision override (Data (D6, D16)): use a dedicated user and state the request count; do not assume an empty store.
    # Given that I am viewing the onboarding administration dashboard, when there are no
    # onboarding requests present, the table should display a message indicating that
    # there are no requests available, ensuring clarity for the user.
    Given "newuser2" has no onboarding request
    And "notary1" is logged in to the onboarding UI
    When the user fills "Applicant email" with "{EMAIL:newuser2}"
    Then the table shows no row with "{EMAIL:newuser2}"
    And the page shows text matching "no (onboarding )?requests"
