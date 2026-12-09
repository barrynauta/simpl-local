@ui
Feature: The applicant views the list and the details of its onboarding requests (UI)
  Status labels are fixed (D28); 'Request date' is creationTimestamp and 'Last update date' is
  lastStatusUpdateTimestamp (D34); who decided a request is not shown (D35); the credential
  phase belongs to the Identity Provider (D18).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-263_AC1 @AC_SIMPL-263_AC2 @D28
  Scenario: An in progress request shows the label 'In progress'
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the detail page of the request "R1" is shown
    And the page shows the status label "In progress" for the request "R1"

  @AC_SIMPL-263_AC3 @D34
  Scenario: The details of an in progress request show its request date
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the request list page
    When the user clicks the view icon of the request "R1" in the list
    Then the detail page of the request "R1" is shown
    And the page shows the field "Request date"

  @AC_SIMPL-264_AC1 @AC_SIMPL-264_AC2 @D28
  Scenario: An approved request shows the label 'Approved'
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the status label "Approved" for the request "R1"
    And the page does not show the text "accepted"

  @AC_SIMPL-264_AC3 @D35 @D34
  Scenario: The details of an approved request show the decision time but not who decided
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the field "Last update date"
    And the page does not show the text "notary1"

  @AC_SIMPL-266_AC1 @AC_SIMPL-266_AC2 @AC_SIMPL-4699_AC1 @D28
  Scenario: A rejected request shows the label 'Rejected'
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the status label "Rejected" for the request "R1"

  @AC_SIMPL-266_AC3 @AC_SIMPL-4699_AC2 @AC_SIMPL-4699_AC3 @AC_SIMPL-4637_AC3 @D35 @D34 @D25
  Scenario: A rejected request shows the rejection cause and its time, not who rejected it
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the text "Rejected by test {RID}"
    And the page shows the field "Last update date"
    And the page does not show the text "notary1"

  @AC_SIMPL-4637_AC3 @D7
  Scenario: A request that is not rejected shows no rejection cause
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page does not show the field "Rejection cause"

  @AC_SIMPL-4637_AC1 @D18 @D28 @D34 @D35
  Scenario: The request summary shows participant type, status, last update date and all documents
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And I save the managed MIME type "application/pdf" as "PDF"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the text "Consumer"
    And the page shows the status label "In review" for the request "R1"
    And the page shows the field "Last update date"
    And the page shows the document "Statutes" in the document list
    And the page shows the document "Bank statement {RID}" in the document list
    And the page does not show the text "CSR"
    And the page does not show the button "Download credentials"

  @AC_SIMPL-4637_AC1 @D18
  Scenario: An approved request shows no CSR link and no credential download
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page does not show the text "CSR"
    And the page does not show the button "Download credentials"

  @AC_SIMPL-31476_AC1 @D34
  Scenario: The details show the organisation contact email
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the field "Organisation contact email" with the value "contact-{RID}@example.org"

  @AC_SIMPL-18329_AC1 @D21 @D25
  Scenario: The application instructions of the template are shown on the request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Upload the statutes signed by two directors. <b>{RID}</b>"}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the text "Upload the statutes signed by two directors. <b>{RID}</b>" literally, without interpreting markup

  @AC_SIMPL-18329_AC1 @D21 @D57
  Scenario: Without application instructions no instructions section is shown
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page does not show the field "Application instructions"

  @AC_SIMPL-22676_AC3 @D34
  Scenario: The view icon in the list opens the request details
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the request list page
    When the user clicks the view icon of the request "R1" in the list
    Then the page "/onboarding/application/onboarding-requests/{R1.id}" is shown

  @AC_SIMPL-22676_AC2 @D34 @D28
  Scenario: The list of an applicant shows only its own requests and can be filtered by status and organisation
    Given applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2" in status "IN_REVIEW"
    And applicant2 has an onboarding request "X1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the request list page
    When the user filters the list by "Request Status" with "In review"
    Then the table lists the request "R2"
    And the table does not list the request "R1"
    And the table does not list the request "X1"
    When the user filters the list by "Organisation name" with "{RID} r1"
    Then the table lists the request "R1"
    And the table does not list the request "R2"

  @AC_SIMPL-22676_AC5 @D6 @negative
  Scenario: The details of a request of another applicant are not shown
    Given applicant2 has an onboarding request "X1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/onboarding-requests/{X1.id}"
    Then the page shows a message that the user may not see this page
    And the page does not show the text "{X1.organization}"

  @AC_SIMPL-22676_AC5 @D6 @negative
  Scenario: The details of a request that does not exist are not shown
    Given the value "unknown" is a random UUID
    And applicant1 is logged in to the onboarding UI
    When the user opens the page "/onboarding/application/onboarding-requests/{unknown}"
    Then the page shows a message that the user may not see this page
