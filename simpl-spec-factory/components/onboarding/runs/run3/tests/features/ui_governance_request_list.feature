@ui @ui-governance
Feature: Governance UI: the NOTARY's onboarding request list
  The list shows the decided columns: 'Status' with the fixed labels of D28, 'Applicant email'
  (the applicant's e-mail, renamed from 'Requester email', D34), participant type, 'Request date'
  (creationTimestamp), 'Last update date' (lastStatusUpdateTimestamp) and 'Organisation name'.
  Column headings are compared ignoring case.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-273_AC1 @AC_SIMPL-274_AC1 @D34 @D28
  Scenario: The request list has the decided column headings
    Given notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard table has the columns "Status, Applicant email, Participant type, Request date"

  @AC_SIMPL-273_AC2
  Scenario: An empty result shows a message that no requests are available
    Given notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    When on the dashboard the user filters by organisation name "no such organisation {RID}"
    Then the dashboard table has no rows
    And the dashboard shows a message that no onboarding requests are available

  @AC_SIMPL-274_AC2 @D28 @D34
  Scenario: Each row shows status label, applicant email, participant type and request date
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    When on the dashboard the user filters by organisation name "{R1.organization}"
    Then the dashboard table shows a row for "R1"
    And the dashboard row for "R1" shows "In review" in the column "Status"
    And the dashboard row for "R1" shows "{R1.applicant.email}" in the column "Applicant email"
    And the dashboard row for "R1" shows "Consumer" in the column "Participant type"
    And the dashboard row for "R1" shows the request date of "R1"

  @AC_SIMPL-274_AC3 @D16
  Scenario: The NOTARY pages through the request list
    # No decision fixes the UI page size (review SR-08). 18 requests, spread over two applicants
    # to stay within the D15 limit of 10 each, fill more than one page for any page size up to 17.
    Given applicant1 creates 9 onboarding requests
    And applicant2 creates the onboarding requests "M1, M2, M3, M4, M5, M6, M7, M8, M9"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    When on the dashboard the user filters by organisation name "Org {RID}"
    Then the dashboard table shows one full page of rows and I note its size
    When on the dashboard the user goes to the next table page
    Then the dashboard table pages together show all 18 requests once, with no repeat

  @AC_SIMPL-275_AC1 @D34
  Scenario: The list can be sorted by request date or last update date
    Given notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard table can be sorted by the column "Request date"
    And the dashboard table can be sorted by the column "Last update date"

  @AC_SIMPL-275_AC2 @AC_SIMPL-275_AC3 @D34
  Scenario Outline: The list is sorted by a date column in the chosen direction
    Given applicant1 creates the onboarding requests "A, B, C"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    And on the dashboard the user filters by organisation name "Org {RID}"
    When on the dashboard the user sorts the table by "<column>" <direction>
    Then the dashboard table rows are sorted by "<column>" <direction>

    Examples:
      | column           | direction  |
      | Request date     | ascending  |
      | Request date     | descending |
      | Last update date | ascending  |
      | Last update date | descending |

  @AC_SIMPL-275_AC4 @D34 @D16
  Scenario: The sort order holds across pages
    # Spread over two applicants (D15 limit, review SR-07); more than one page for a page size up to 17.
    Given applicant1 creates 9 onboarding requests
    And applicant2 creates the onboarding requests "M1, M2, M3, M4, M5, M6, M7, M8, M9"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    And on the dashboard the user filters by organisation name "Org {RID}"
    When on the dashboard the user sorts the table by "Request date" descending
    And on the dashboard the user goes to the next table page
    Then the dashboard rows of both pages together are sorted by "Request date" descending

  @AC_SIMPL-276_AC1 @D34 @D28
  Scenario: The request list has a filter section
    Given notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard shows a filter for "Status"
    And the dashboard shows a filter for "Applicant email"
    And the dashboard shows a filter for "Organisation name"

  @AC_SIMPL-276_AC2 @D28
  Scenario: The status filter offers the five fixed labels and shows only matching requests
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And applicant1 has an onboarding request "R2" in status "APPROVED"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    Then the dashboard status filter offers exactly "In progress, Evaluating, In review, Approved, Rejected"
    When on the dashboard the user filters by organisation name "Org {RID}"
    And on the dashboard the user filters by status "Approved"
    Then the dashboard table shows a row for "R2"
    And the dashboard table does not show a row for "R1"
    And every dashboard row shows "Approved" in the column "Status"

  @AC_SIMPL-276_AC3 @D34
  Scenario: The email filter matches the applicant email, ignoring case, as a substring
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    When on the dashboard the user filters by organisation name "Org {RID}"
    And on the dashboard the user filters by applicant email with the upper-case user part of the e-mail of "R1"
    Then the dashboard table shows a row for "R1"
    And the dashboard table does not show a row for "R2"

  @AC_SIMPL-276_AC4 @D34 @D28
  Scenario: Several filters apply together
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And applicant1 has an onboarding request "R2"
    And applicant2 has an onboarding request "R3" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    When on the dashboard the user filters by organisation name "Org {RID}"
    And on the dashboard the user filters by status "In review"
    And on the dashboard the user filters by applicant email "{R1.applicant.email}"
    Then the dashboard table shows a row for "R1"
    And the dashboard table does not show a row for "R2"
    And the dashboard table does not show a row for "R3"

  @AC_SIMPL-24268_AC1 @D34
  Scenario: The list shows the organisation name and filters by it, ignoring case, as a substring
    Given applicant1 has an onboarding request "R1" with organisation "Acme Widgets {RID}"
    And applicant1 has an onboarding request "R2" with organisation "Other Org {RID}"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    Then the dashboard table has the columns "Organisation name"
    When on the dashboard the user filters by organisation name "widgets {RID}"
    Then the dashboard table shows a row for "R1"
    And the dashboard row for "R1" shows "Acme Widgets {RID}" in the column "Organisation name"
    And the dashboard table does not show a row for "R2"

  @D35
  Scenario: The request list shows no column for who decided or manages a request
    Given notary1 is logged in to the dashboard
    When notary1 opens the onboarding administration dashboard
    Then the dashboard table has no column naming the user who decided or manages a request
