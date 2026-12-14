@ui
Feature: UI for the applicant: create, view, comment, upload, submit and delete onboarding requests
  Gherkin only. Step 60 adds the browser steps. Data is set up through the API steps of the suite.
  Status labels are compared ignoring case (D28: 'In progress' in the glossary, 'IN PROGRESS' in the
  settled build text). Comments and instructions are plain text (D25). The author of a comment is the
  username (D77). Who decided a request is not shown, only the decision time (D35).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ creation page (SIMPL-261, 5698, 22684, 23302, 24271, 24286, 31308)

  @ui @AC_SIMPL-261_AC1 @AC_SIMPL-22684_AC7 @AC_SIMPL-23302_AC1 @AC_SIMPL-31308_AC1 @D14
  Scenario: The creation form has labelled fields for organisation, contact e-mail and participant type only
    Given "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    Then the creation form has the fields "organisation name, organisation contact email, participant type"
    And every field of the creation form has a visible label
    And the creation form does not ask for first name, last name or e-mail
    And the label "Organization contact email" has the tooltip "This email will be used to contact your organisation once onboarded, and can differ from your own account email."

  @ui @AC_SIMPL-24271_AC1 @D2
  Scenario: The creation page does not prefill the organisation name and does not call GET /user/onboardingData
    Given "eidas1" is logged in to the onboarding UI through eIDAS
    When "eidas1" opens the onboarding request creation page
    Then the UI made no call to "GET /v1/user/onboardingData"
    And the field "organisation name" of the creation form is empty and editable

  @ui @AC_SIMPL-22684_AC9 @AC_SIMPL-31308_AC2 @negative
  Scenario: The submit button stays disabled until every mandatory field holds a valid value
    Given "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    Then the button "Submit" is disabled
    When "newuser1" fills the creation form with the organisation "Org {RID}", the contact email "not-an-email" and the participant type "Consumer"
    Then the button "Submit" is disabled
    When "newuser1" fills the field "organisation contact email" with "contact-{RID}@example.org"
    Then the button "Submit" is enabled

  @ui @AC_SIMPL-24286_AC1 @D21 @negative
  Scenario: Without any template the creation page shows a message and no form
    Given no onboarding procedure template exists for "CONSUMER"
    And no onboarding procedure template exists for "DATA_PROVIDER"
    And no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    Then the page shows the text "The onboarding application has not been configured yet. Please try again later"
    And the page does not show the creation form

  @ui @AC_SIMPL-24286_AC2 @AC_SIMPL-5698_AC5 @D21 @D33
  Scenario: The participant type list holds only the types that have a template
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    Then the participant type choice offers "Consumer"
    And the participant type choice does not offer "Data Provider"

  @ui @AC_SIMPL-24286_AC3 @AC_SIMPL-23302_AC2 @AC_SIMPL-21608_AC7 @AC_SIMPL-22684_AC8 @AC_SIMPL-22676_AC6 @AC_SIMPL-261_AC2 @AC_SIMPL-261_AC3 @AC_SIMPL-261_AC4 @AC_SIMPL-5698_AC4 @D14 @D74
  Scenario: Submitting the creation form creates the request by template id and opens its detail page
    # SIMPL-24286/AC3 is in the D74 retire list but D74 says 'un-retire SIMPL-24286/AC3': kept live here.
    Given "newuser1" has no onboarding request
    And "newuser1" is logged in to the onboarding UI
    When "newuser1" opens the onboarding request creation page
    And "newuser1" fills the creation form with the organisation "Org {RID}", the contact email "contact-{RID}@example.org" and the participant type "Consumer"
    And "newuser1" clicks the button "Submit"
    Then the UI called "POST /tier1/v2/onboardingRequests" with the template id of "CONSUMER" and no participant type id
    And the page shows a confirmation that the onboarding request was created
    And the browser shows the detail page of the new request
    And the detail page shows the organisation "Org {RID}" and the status label "In progress"
    And the requests of "newuser1" are removed after the scenario

  @ui @AC_SIMPL-5698_AC1 @AC_SIMPL-5698_AC2 @D9 @D14
  Scenario: The detail page of a new request lists the documents of the template for the chosen type
    Given "applicant1" has an onboarding request "R1" for "CONSUMER"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the document list shows the document "Statutes" as mandatory with the MIME type "application/pdf"
    And the document list shows the document "Annex" as optional

  @ui @AC_SIMPL-5698_AC3 @AC_SIMPL-6284_AC2 @D9 @negative
  Scenario: Without all mandatory documents the "Submit" button is visible but disabled
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the button "Submit" is disabled

  # ------------------------------------------------------------------ list and detail (SIMPL-263, 264, 266, 4637, 22676, 31476)

  @ui @AC_SIMPL-263_AC1 @AC_SIMPL-263_AC2 @AC_SIMPL-263_AC3 @AC_SIMPL-4637_AC1 @AC_SIMPL-31476_AC1 @D28 @D34 @D35
  Scenario: The detail page of a request in progress shows type, status, dates, documents and contact e-mail
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the applicant request list
    And "applicant1" clicks the eye icon of "R1"
    Then the detail page shows the status label "In progress"
    And the detail page shows the participant type "Consumer"
    And the detail page shows the request date of "R1"
    And the detail page shows the last update date of "R1"
    And the detail page shows "contact-{RID}-R1@example.org" under the label "Organisation contact email"
    And the detail page lists the documents "Statutes, Annex"
    And the detail page does not show a CSR link or a credential download
    And the detail page does not show the name of a Governance Authority user

  @ui @AC_SIMPL-22676_AC3
  Scenario: The eye icon in the Actions column opens the detail page
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the applicant request list
    And "applicant1" clicks the eye icon of "R1"
    Then the browser shows the page "/onboarding/application/onboarding-requests/{R1.id}"

  @ui @AC_SIMPL-264_AC1 @AC_SIMPL-264_AC2 @AC_SIMPL-264_AC3 @D28 @D35
  Scenario: An approved request shows "Approved" and the decision time, not the approver
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the detail page shows the status label "Approved"
    And the detail page shows the decision time of "R1"
    And the detail page does not show the name of a Governance Authority user

  @ui @AC_SIMPL-266_AC1 @AC_SIMPL-266_AC2 @AC_SIMPL-266_AC3 @AC_SIMPL-4637_AC3 @AC_SIMPL-4699_AC1 @AC_SIMPL-4699_AC2 @AC_SIMPL-4699_AC3 @D28 @D35
  Scenario: A rejected request shows "Rejected", the rejection cause and the decision time
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "notary1" rejects "R1" with the cause "Cause {RID}"
    And "applicant1" refreshes the page
    Then the detail page shows the status label "Rejected"
    And the detail page shows the rejection cause "Cause {RID}"
    And the detail page shows the decision time of "R1"
    And the detail page does not show the name of a Governance Authority user

  @ui @AC_SIMPL-22676_AC5 @D6 @negative
  Scenario Outline: The detail page of a request that is <whose> shows a no-permission page
    Given "applicant2" has an onboarding request "R2"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the page "/onboarding/application/onboarding-requests/<id>"
    Then the page states that the user does not have the permissions to see the page
    And the page does not show the organisation "Org {RID} R2"

    Examples:
      | whose                    | id        |
      | owned by someone else    | {R2.id}   |
      | unknown                  | {UUID}    |

  @ui @AC_SIMPL-18329_AC1 @D57 @D25
  Scenario: The detail page shows the application instructions of the template as plain text
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"applicationInstructions": "Line one {RID}\n<b>Line two</b>"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the detail page shows the text "Line one {RID}"
    And the detail page shows the literal text "<b>Line two</b>"

  # ------------------------------------------------------------------ comments (SIMPL-4637, 4690)

  @ui @AC_SIMPL-4637_AC4 @AC_SIMPL-4637_AC5 @AC_SIMPL-4690_AC1 @AC_SIMPL-4690_AC2 @AC_SIMPL-4690_AC3 @AC_SIMPL-4690_AC4 @D25 @D77 @D10
  Scenario: The applicant writes a plain text comment and sees it with a timestamp and the username
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the detail page shows a comment text area and a submit button
    When "applicant1" types the comment "Applicant comment {RID}" and submits it
    Then the comment "Applicant comment {RID}" is shown below the comment area with a timestamp and the author "applicant1"
    When "applicant1" refreshes the page
    Then the comment "Applicant comment {RID}" is still shown

  @ui @AC_SIMPL-4690_AC5 @D77
  Scenario: The applicant sees the comment history of both sides
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has added the comment "Notary comment {RID}" to "R1"
    And "notary1" has requested a revision of "R1"
    And "applicant1" has added the comment "Applicant answer {RID}" to "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the comment history shows "Notary comment {RID}" by "notary1" before "Applicant answer {RID}" by "applicant1"

  # ------------------------------------------------------------------ documents (SIMPL-4650, 4653, 13257, D75)

  @ui @AC_SIMPL-4653_AC1 @AC_SIMPL-4653_AC2 @AC_SIMPL-4653_AC3
  Scenario: The applicant downloads an attached document with its original name and content
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the document section lists "Statutes" with its file name
    When "applicant1" clicks the download link of the document "Statutes"
    Then the browser downloads a file equal to the fixture "pdf"

  @ui @AC_SIMPL-4650_AC1 @AC_SIMPL-4650_AC2 @AC_SIMPL-13257_AC2 @D75 @D10
  Scenario: After a revision the applicant sees the requested document with its MIME type and can upload it
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    And "notary1" has requested a revision of "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the document section shows the requested document "Bank statement {RID}" with its MIME type
    And the document "Bank statement {RID}" has an enabled upload control
    And the page shows no message about waiting for the review
    And the page shows the badge "Additional documents requested" next to the status label "In progress"

  @ui @AC_SIMPL-13257_AC1 @D10 @D75
  Scenario: While the request is in review the applicant is told the requested document can be uploaded after the review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the document "Bank statement {RID}" shows a message that it can be uploaded only after the review has completed
    And the document "Bank statement {RID}" has no enabled upload control

  @ui @D75
  Scenario: The request list shows the badge "Additional documents requested" until every requested slot has content
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the applicant request list
    Then the row of "R1" shows the badge "Additional documents requested"
    When "notary1" requests a revision of "R1"
    And "applicant1" uploads "pdf" as the document "Bank statement {RID}" of "R1"
    And "applicant1" opens the applicant request list
    Then the row of "R1" does not show the badge "Additional documents requested"

  @ui @AC_SIMPL-4650_AC3 @D11 @negative
  Scenario: The file chooser accepts only the expected MIME type of the document
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the upload control of "Statutes" accepts only "application/pdf"
    When "applicant1" picks the fixture "png" for the document "Statutes"
    Then the document "Statutes" of "R1" has no content

  @ui @AC_SIMPL-4650_AC4 @AC_SIMPL-4650_AC5
  Scenario: After an upload the document shows the upload date and file name, and the request can be submitted
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" picks the fixture "pdf" with the file name "statutes-{RID}.pdf" for the document "Statutes"
    Then the document "Statutes" shows the file name "statutes-{RID}.pdf" and an upload date
    And the button "Submit" is enabled

  @ui @AC_SIMPL-4650_AC6 @negative
  Scenario: A failed upload shows "Error uploading file, try again"
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    And the upload call of the UI will fail
    When "applicant1" opens the detail page of "R1"
    And "applicant1" picks the fixture "pdf" for the document "Statutes"
    Then the page shows the text "Error uploading file, try again"

  # ------------------------------------------------------------------ submit (SIMPL-6284)

  @ui @AC_SIMPL-6284_AC1 @D7 @D9 @D28
  Scenario: The applicant submits a complete request after confirming, and sees the new status
    # SIMPL-6284 has 8 unnumbered lines and 2 ids: AC1 = the submit flow (lines 1 to 4), AC2 = the
    # disabled states and the expiry date (lines 5 to 8). See coverage/ui.md.
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the button "Submit" is enabled
    When "applicant1" clicks the button "Submit"
    Then a confirmation dialog is shown
    When "applicant1" confirms the dialog
    Then the page confirms that the request was submitted
    And the detail page shows the status label "In review"

  @ui @AC_SIMPL-6284_AC2 @D12
  Scenario: A request in progress shows its expiration date
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the detail page shows the expiration date of "R1"

  @ui @AC_SIMPL-6284_AC2 @D10 @negative
  Scenario Outline: In status <status> submit, comments and uploads are disabled for the applicant
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the button "Submit" is disabled
    And the comment area is disabled or absent
    And no document has an enabled upload control

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  # ------------------------------------------------------------------ eIDAS document (SIMPL-20243)

  @ui @AC_SIMPL-20243_AC1 @AC_SIMPL-20243_AC2 @D24 @D68
  Scenario: An eIDAS user sees the eIDAS document and an enabled "Retrieve My eIDAS Data" button
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" is logged in to the onboarding UI through eIDAS
    When "eidas1" opens the detail page of "R1"
    Then the document list shows the document "eIDAS Document"
    And the button "Retrieve My eIDAS Data" is enabled

  @ui @AC_SIMPL-20243_AC3 @AC_SIMPL-20243_AC4 @D24
  Scenario: Retrieving the eIDAS data shows "View My eIDAS Data" and a pop-up with the attributes
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    And the eIDAS attributes that the eIDAS stub gives "eidas1" are saved as "E"
    And "eidas1" is logged in to the onboarding UI through eIDAS
    When "eidas1" opens the detail page of "R1"
    And "eidas1" clicks the button "Retrieve My eIDAS Data"
    Then the button "View My eIDAS Data" is shown
    When "eidas1" clicks the button "View My eIDAS Data"
    Then a pop-up shows the eIDAS attribute "{E.presentName}" with the value "{E.presentValue}"

  @ui @AC_SIMPL-20243_AC5 @D10 @D24 @negative
  Scenario: A user not logged in with eIDAS sees the note on the eIDAS document
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the document list shows the document "eIDAS Document"
    And the document "eIDAS Document" shows the note "Only users authenticated via eIDAS can upload this document."

  @ui @AC_SIMPL-20243_AC6 @AC_SIMPL-20243_AC7 @D24 @negative
  Scenario Outline: An error of the API behind "<button>" shows an error message
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "eidas1" has an onboarding request "R1"
    And <setup>
    And "eidas1" is logged in to the onboarding UI through eIDAS
    And the UI call "<call>" will fail
    When "eidas1" opens the detail page of "R1"
    And "eidas1" clicks the button "<button>"
    Then the page shows an error message

    Examples:
      | button                  | call                                                 | setup                                                                    |
      | Retrieve My eIDAS Data  | POST /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|eIDAS Document}/eidasAttributes | the eIDAS data of "R1" has not been retrieved yet      |
      | View My eIDAS Data      | GET /v1/onboardingRequests/{R1.id}/documents/{DOC:R1\|eIDAS Document}/eidasAttributes  | "eidas1" has fetched the eIDAS attributes into the document "eIDAS Document" of "R1" |

  # ------------------------------------------------------------------ delete (SIMPL-31018, D13)

  @ui @AC_SIMPL-31018_AC1 @AC_SIMPL-31018_AC2 @D13
  Scenario Outline: The "Delete" button is <state> for a request in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    Then the button "Delete" is <state>

    Examples:
      | status      | state    |
      | IN_PROGRESS | enabled  |
      | EVALUATING  | enabled  |
      | IN_REVIEW   | enabled  |
      | APPROVED    | disabled |
      | REJECTED    | disabled |

  @ui @AC_SIMPL-31018_AC3 @AC_SIMPL-31018_AC4 @D13
  Scenario: The applicant confirms the deletion and returns to the list without the request
    Given "applicant1" has an onboarding request "R1" for the organisation "Org {RID} del"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" clicks the button "Delete"
    Then a confirmation dialog shows "You are about to delete this onboarding request for the organisation Org {RID} del. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"
    When "applicant1" confirms the dialog
    Then the UI called "DELETE /v1/onboardingRequests/{R1.id}"
    And the browser shows the applicant request list
    And the request table has no row with the organisation "Org {RID} del"

  @ui @AC_SIMPL-31018_AC5 @D13
  Scenario: Cancelling the deletion keeps the request and the detail page
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" is logged in to the onboarding UI
    When "applicant1" opens the detail page of "R1"
    And "applicant1" clicks the button "Delete"
    And "applicant1" cancels the dialog
    Then the browser shows the detail page of "R1"
    And the request "R1" still exists
