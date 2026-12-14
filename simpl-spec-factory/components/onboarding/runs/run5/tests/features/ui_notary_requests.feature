@ui
Feature: UI for the NOTARY: request list, detail, review actions, comments, documents, identity attributes, delete
  Gherkin only. Step 60 adds the browser steps. Data is set up through the API steps of the suite.
  List columns and filters follow D34 as built: 'Requester email' column, email filter exact and
  case-insensitive on the applicant e-mail, organisation filter a case-insensitive substring.
  Status labels are compared ignoring case (D28). NOTARY comments and document requests only in
  IN_REVIEW (D10). Every 'ERROR' rule state means FAULT (D8). Who decided is not shown (D35).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ list (SIMPL-273 to 276, 24268)

  @ui @AC_SIMPL-273_AC1 @AC_SIMPL-274_AC1 @AC_SIMPL-24268_AC1 @D34
  Scenario: The request table has the columns Status, Requester Email, Participant Type, Request Date and Organisation name
    Given "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    Then the request table has the columns "Status, Requester Email, Participant Type, Request Date, Organisation name"

  @ui @AC_SIMPL-273_AC2
  Scenario: A filter that matches nothing shows the no-requests message
    Given "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the organisation "no-such-org-{RID}"
    Then the request table shows a message that no requests are available

  @ui @AC_SIMPL-274_AC2 @D28 @D34
  Scenario: Each row shows the status, requester e-mail, participant type and request date of its request
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} list"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the organisation "Org {RID} list"
    Then the request table has a row with the organisation "Org {RID} list" and the status label "In progress"
    And that row shows the requester e-mail "applicant1@example.org", the participant type "Consumer" and the request date of "R1"

  @ui @AC_SIMPL-274_AC3 @AC_SIMPL-275_AC4 @D64
  Scenario: Paging through the list keeps the chosen sort order
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} page a"
    And "applicant1" has an onboarding request "R2" for the organisation "Org {RID} page b"
    And "applicant1" has an onboarding request "R3" for the organisation "Org {RID} page c"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the organisation "Org {RID} page"
    And "notary1" sets the page size of the request list to its smallest value
    And "notary1" sorts the request list by "Request Date" descending
    Then the rows over all pages are sorted by "Request Date" descending
    And every request "R1, R2, R3" appears on exactly one page

  @ui @AC_SIMPL-275_AC1 @AC_SIMPL-275_AC2 @AC_SIMPL-275_AC3 @D34
  Scenario Outline: The list sorts by <column> <direction>
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} sort a"
    And "applicant1" has an onboarding request "R2" for the organisation "Org {RID} sort b"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    Then the request list offers sorting by "Request Date" and "Last update date"
    When "notary1" filters the request list by the organisation "Org {RID} sort"
    And "notary1" sorts the request list by "<column>" <direction>
    Then the rows are sorted by "<column>" <direction>

    Examples:
      | column           | direction  |
      | Request Date     | ascending  |
      | Request Date     | descending |
      | Last update date | ascending  |
      | Last update date | descending |

  @ui @AC_SIMPL-276_AC1 @AC_SIMPL-276_AC2 @D34 @D28
  Scenario: The filter section filters by status
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} st"
    And "applicant2" has an onboarding request "R2" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    Then the request list has a filter section
    When "notary1" filters the request list by the status "In review"
    Then every row of the request table has the status label "In review"
    And the request table has no row with the organisation "Org {RID} st"

  @ui @AC_SIMPL-276_AC3 @D34
  Scenario: The e-mail filter matches the applicant e-mail exactly, ignoring case
    Given "applicant1" has an onboarding request "R1"
    And "applicant2" has an onboarding request "R2"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the requester e-mail "APPLICANT2@example.org"
    Then every row of the request table has the requester e-mail "applicant2@example.org"
    And the request table has a row with the organisation "Org {RID} R2"

  @ui @AC_SIMPL-276_AC4 @D34
  Scenario: Status and e-mail filters together show only requests that match both
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "applicant1" has an onboarding request "R2"
    And "applicant2" has an onboarding request "R3" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the status "In review" and the requester e-mail "applicant1@example.org"
    Then the request table has a row with the organisation "Org {RID} R1"
    And the request table has no row with the organisation "Org {RID} R2"
    And the request table has no row with the organisation "Org {RID} R3"

  @ui @AC_SIMPL-24268_AC1 @D34
  Scenario: The organisation filter matches part of the name, ignoring case
    Given "applicant1" has an onboarding request "R1" for the organisation "Acme {RID} Holding"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the organisation "acme {RID}"
    Then the request table has a row with the organisation "Acme {RID} Holding"

  # ------------------------------------------------------------------ detail (SIMPL-277, 24268, 31016)

  @ui @AC_SIMPL-277_AC1 @AC_SIMPL-277_AC2 @AC_SIMPL-277_AC3 @AC_SIMPL-24268_AC2 @AC_SIMPL-31016_AC1 @D28 @D34
  Scenario: Clicking a row opens the detail page with e-mails, type, date, status and organisation
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} detail"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the administration request list
    And "notary1" filters the request list by the organisation "Org {RID} detail"
    And "notary1" clicks the row with the organisation "Org {RID} detail"
    Then the browser shows the NOTARY detail page of "R1"
    And the detail page shows the requester e-mail "applicant1@example.org"
    And the detail page shows the participant type "Consumer"
    And the detail page shows the request date of "R1"
    And the detail page shows the status label "In progress"
    And the detail page shows the organisation "Org {RID} detail"
    And the detail page shows the contact e-mail "contact-{RID}-R1@example.org"

  # ------------------------------------------------------------------ approve and reject (SIMPL-278, 4697)

  @ui @AC_SIMPL-278_AC1 @AC_SIMPL-4697_AC1
  Scenario: A request in review shows the buttons "Approve" and "Reject"
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the button "Approve" is enabled
    And the button "Reject" is enabled

  @ui @AC_SIMPL-278_AC2 @AC_SIMPL-278_AC4 @D17 @D28
  Scenario: Approving asks for confirmation, then shows feedback and the status "Approved"
    # SIMPL-278 has 6 unnumbered lines and 4 ids: AC1 buttons, AC2 approve (confirm and process),
    # AC3 reject (confirm and process), AC4 feedback. See coverage/ui.md.
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to "ONB_TEST_ALPHA"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Approve"
    Then a confirmation dialog is shown
    And the request "R1" has the status "IN_REVIEW"
    When "notary1" confirms the dialog
    Then the page confirms that the request was approved
    And the detail page shows the status label "Approved"
    And the request "R1" has the status "APPROVED"

  @ui @AC_SIMPL-278_AC3 @AC_SIMPL-278_AC4 @AC_SIMPL-4697_AC2 @AC_SIMPL-4697_AC3 @AC_SIMPL-4697_AC4 @AC_SIMPL-4697_AC5 @D7 @D28 @D35
  Scenario: Rejecting asks for a cause and confirmation, then shows the status "Rejected", the cause and the time
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Reject"
    Then a dialog with a text area for the rejection cause is shown
    When "notary1" types the rejection cause "Cause {RID}" and confirms the dialog
    Then the page confirms that the request was rejected
    And the detail page shows the status label "Rejected"
    And the detail page shows the rejection cause "Cause {RID}" with the decision time
    And the request "R1" field "rejectionCause" is "Cause {RID}"

  @ui @AC_SIMPL-278_AC3 @D7 @negative
  Scenario: Rejecting with an empty cause is not possible
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Reject"
    Then the confirm button of the dialog is disabled while the rejection cause is empty
    When "notary1" cancels the dialog
    Then the request "R1" has the status "IN_REVIEW"

  @ui @AC_SIMPL-8228_AC6 @D17
  Scenario: Approving without identity attributes warns that the participant gets none
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to ""
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Approve"
    Then a pop-up warns that the participant will be onboarded without identity attributes

  @ui @AC_SIMPL-8228_AC7 @D17 @negative
  Scenario: Approving with attributes no longer in the data space warns and names them
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to "ONB_TEST_ALPHA,ONB_TEST_DELTA"
    And the Security Attributes Provider no longer lists the identity attribute "ONB_TEST_DELTA"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Approve"
    Then a pop-up shows "Attributes ONB_TEST_DELTA are no longer valid for this data space. Do you wish to continue without these attributes"

  # ------------------------------------------------------------------ revision (SIMPL-6283, 13256)

  @ui @AC_SIMPL-6283_AC1 @AC_SIMPL-6283_AC2 @AC_SIMPL-6283_AC3 @AC_SIMPL-6283_AC4 @D7 @D28
  Scenario: Requesting a revision asks for confirmation, then shows feedback and the status "In progress"
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the button "Request Revision" is enabled
    When "notary1" clicks the button "Request Revision"
    Then a confirmation dialog is shown
    When "notary1" confirms the dialog
    Then the page confirms that a revision was requested
    And the detail page shows the status label "In progress"
    And the request "R1" has the status "IN_PROGRESS"

  @ui @AC_SIMPL-6283_AC5 @AC_SIMPL-6283_AC6 @D10 @D7 @negative
  Scenario Outline: Outside IN_REVIEW (<status>) revision, comments and document requests are disabled for the NOTARY
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the button "Request Revision" is visible and disabled
    And the comment area is disabled or absent
    And the action to request an additional document is disabled or absent

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @ui @AC_SIMPL-13256_AC1 @AC_SIMPL-13256_AC2 @D10
  Scenario: In review, requesting a document tells the NOTARY that a revision must be requested
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" opens the dialog to request an additional document
    Then the dialog shows a message that a revision must be requested so the applicant can upload the document
    When "notary1" requests the additional document "Bank statement {RID}" with the MIME type "application/pdf" in the dialog
    Then the document "Bank statement {RID}" in the list shows a message that a revision must be requested so the applicant can upload it

  @ui @AC_SIMPL-13256_AC3 @D10
  Scenario: Outside review, a requested document without content shows that the applicant has not uploaded it
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    And "notary1" has requested a revision of "R1"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the document "Bank statement {RID}" in the list shows a message that the applicant has not uploaded it

  # ------------------------------------------------------------------ additional documents (SIMPL-4649)

  @ui @AC_SIMPL-4649_AC1 @AC_SIMPL-4649_AC2 @D11 @D10
  Scenario: The form to request documents asks for the MIME type and a description of each document
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" opens the dialog to request an additional document
    Then the dialog has the fields "MIME type, description"

  @ui @AC_SIMPL-4649_AC3 @negative
  Scenario: The document request cannot be sent while a field is empty
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" opens the dialog to request an additional document
    And "notary1" fills only the description "Bank statement {RID}" in the dialog
    Then the confirm button of the dialog is disabled
    And the request "R1" has 2 documents

  @ui @AC_SIMPL-4649_AC4 @D10 @D75
  Scenario: After the request the page shows the new document slot and the status stays "In review"
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" requests the additional document "Bank statement {RID}" with the MIME type "application/pdf" in the dialog
    Then the document list shows the document "Bank statement {RID}" as requested and without content
    And the detail page shows the status label "In review"

  # ------------------------------------------------------------------ documents (SIMPL-4652)

  @ui @AC_SIMPL-4652_AC1 @AC_SIMPL-4652_AC2 @AC_SIMPL-4652_AC3
  Scenario: The NOTARY sees every attached document and downloads it in its original form
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the document section lists "Statutes, Annex"
    When "notary1" clicks the download link of the document "Statutes"
    Then the browser downloads a file equal to the fixture "pdf"

  @ui @AC_SIMPL-4652_AC4
  Scenario: After reviewing a document the NOTARY can change the status, comment or ask for more documents
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the button "Approve" is enabled
    And the button "Reject" is enabled
    And the button "Request Revision" is enabled
    And the comment area is enabled
    And the action to request an additional document is enabled

  # ------------------------------------------------------------------ comments (SIMPL-4655)

  @ui @AC_SIMPL-4655_AC1 @AC_SIMPL-4655_AC2 @AC_SIMPL-4655_AC3 @AC_SIMPL-4655_AC4 @D25 @D77 @D10
  Scenario: The NOTARY writes a plain text comment and sees it with a timestamp and the username
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the detail page shows a comment text area and a submit button
    When "notary1" types the comment "Notary comment {RID}" and submits it
    Then the comment "Notary comment {RID}" is shown below the comment area with a timestamp and the author "notary1"
    When "notary1" refreshes the page
    Then the comment "Notary comment {RID}" is still shown

  @ui @AC_SIMPL-4655_AC5 @D77
  Scenario: The NOTARY sees the comment history of the applicant and of other NOTARY users
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has added the comment "Applicant comment {RID}" to "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "both1" has added the comment "Other notary {RID}" to "R1"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the comment history shows "Applicant comment {RID}" by "applicant1" before "Other notary {RID}" by "both1"

  # ------------------------------------------------------------------ retry failed rules (SIMPL-8226)

  @ui @AC_SIMPL-8226_AC1 @D8 @D7
  Scenario: With a FAULT execution in review the NOTARY retries the failed rules
    Given the template has a rule "CC"
      """
      {"type": "content", "document": "Statutes", "uri": "{VALIDATION:fault}"}
      """
    And the validation service answers "FAULT" for "fault"
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service answers "SUCCESS" after 9000 ms for "fault"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the documents tab of the NOTARY detail page of "R1"
    Then the button "Retry Failed Rules" is enabled
    When "notary1" clicks the button "Retry Failed Rules"
    Then the detail page shows the status label "Evaluating"
    And the rule "CC" is shown as "IN PROGRESS"

  @ui @AC_SIMPL-8226_AC2 @D8
  Scenario: Without FAULT executions the retry button is not shown
    # The AC says 'SUCCESS or FAULT'; with D8 (ERROR means FAULT) this is read as SUCCESS or REJECTED.
    Given the template has a rule "CC"
      """
      {"type": "content", "document": "Statutes", "uri": "{VALIDATION:ok}", "required": false}
      """
    And the validation service answers "SUCCESS" for "ok"
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the documents tab of the NOTARY detail page of "R1"
    Then the page does not show the button "Retry Failed Rules"

  @ui @AC_SIMPL-8226_AC3
  Scenario: Without rules the retry button is not shown
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the documents tab of the NOTARY detail page of "R1"
    Then the page does not show the button "Retry Failed Rules"

  # ------------------------------------------------------------------ identity attributes on a request (SIMPL-8228)

  @ui @AC_SIMPL-8228_AC1 @D17
  Scenario: The Recap tab shows the default identity attributes of the template
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the Recap tab of the NOTARY detail page of "R1"
    Then the Recap tab lists the identity attribute "ONB_TEST_ALPHA"

  @ui @AC_SIMPL-8228_AC2 @AC_SIMPL-8228_AC3 @AC_SIMPL-8228_AC4 @D17
  Scenario: The NOTARY adds a data space attribute that the request does not have yet and saves
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the Identity Attributes tab of the NOTARY detail page of "R1"
    And "notary1" clicks the button "Add Attribute"
    Then the pop-up lists "ONB_TEST_BETA, ONB_TEST_GAMMA, ONB_TEST_DELTA" and not "ONB_TEST_ALPHA"
    When "notary1" selects "ONB_TEST_BETA" in the pop-up and adds it
    And "notary1" clicks the button "SAVE"
    Then the Identity Attributes tab lists "ONB_TEST_ALPHA, ONB_TEST_BETA"
    And the identity attributes of "R1" are "ONB_TEST_ALPHA, ONB_TEST_BETA"

  @ui @AC_SIMPL-8228_AC5 @D17
  Scenario: The NOTARY removes an attribute from the request with the trash icon and saves
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has set the identity attributes of "R1" to "ONB_TEST_ALPHA,ONB_TEST_BETA"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the Identity Attributes tab of the NOTARY detail page of "R1"
    And "notary1" clicks the trash icon of the identity attribute "ONB_TEST_BETA"
    And "notary1" clicks the button "SAVE"
    Then the identity attributes of "R1" are "ONB_TEST_ALPHA"

  # ------------------------------------------------------------------ eIDAS data (SIMPL-21599)

  @ui @AC_SIMPL-21599_AC1 @D24 @D68
  Scenario: The NOTARY views the eIDAS attributes of the fetched eIDAS document
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    And the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "E"
    And "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document" of "R1"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the document list shows the document "eIDAS Document"
    When "notary1" clicks the button "View eIDAS Data"
    Then a pop-up shows the eIDAS attribute "{E.presentName}" with the value "{E.presentValue}"

  # ------------------------------------------------------------------ delete (SIMPL-31019, D13, D2)

  @ui @AC_SIMPL-31019_AC1 @AC_SIMPL-31019_AC2 @D13
  Scenario Outline: The NOTARY "Delete" button is <state> for a request in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    Then the button "Delete" is <state>

    Examples:
      | status      | state    |
      | APPROVED    | enabled  |
      | REJECTED    | enabled  |
      | IN_PROGRESS | disabled |
      | EVALUATING  | disabled |
      | IN_REVIEW   | disabled |

  @ui @AC_SIMPL-31019_AC3 @AC_SIMPL-31019_AC5 @D13 @D2
  Scenario: Deleting a rejected request shows its message and returns to the list after success
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} rej"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "notary1" has rejected "R1" with the cause "Cause {RID}"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Delete"
    Then a confirmation dialog shows "You are about to delete a rejected onboarding request for the organisation Org {RID} rej. Do you wish to proceed?"
    When "notary1" confirms the dialog
    Then the UI called "DELETE /v1/onboardingRequests/{R1.id}"
    And the browser shows the administration request list
    And the request "R1" no longer exists

  @ui @AC_SIMPL-31019_AC4 @AC_SIMPL-31019_AC5 @D13
  Scenario: Deleting an approved request warns that the participant keeps operating
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} appr"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And "notary1" has approved "R1"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Delete"
    Then a confirmation dialog shows "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation Org {RID} appr will keep operating in the data space. Do you wish to proceed?"
    When "notary1" confirms the dialog
    Then the browser shows the administration request list
    And the request "R1" no longer exists

  @ui @AC_SIMPL-31019_AC6 @D13
  Scenario: Cancelling the deletion keeps the request and the NOTARY detail page
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    And "notary1" is logged in to the onboarding UI
    When "notary1" opens the NOTARY detail page of "R1"
    And "notary1" clicks the button "Delete"
    And "notary1" cancels the dialog
    Then the browser shows the NOTARY detail page of "R1"
    And the request "R1" still exists
