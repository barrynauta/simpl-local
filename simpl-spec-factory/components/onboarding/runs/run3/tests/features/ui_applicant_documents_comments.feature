@ui
Feature: The applicant uploads documents, comments and submits (UI)
  The applicant may upload, delete content and comment only in IN_PROGRESS (D10); the request
  is submitted with a separate button (D9); a NOTARY-requested slot without content shows the
  badge 'Additional documents requested' (D75); comments are plain text (D25) and their
  author is the username (D77).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And I save the managed MIME type "application/pdf" as "PDF"

  # ---- submit (SIMPL-6284) ------------------------------------------------------------

  @AC_SIMPL-6284_AC1 @D9 @D7
  Scenario: An in progress request with its mandatory documents is submitted after confirmation
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    And the page shows the button "Submit" enabled
    When the user clicks the button "Submit"
    Then a confirmation dialog is shown
    When the user confirms the dialog
    Then the page shows a success message
    And the page shows the status label "In review" for the request "R1"
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-6284_AC1 @D9 @negative
  Scenario: Cancelling the submit confirmation leaves the request in progress
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Submit"
    And the user cancels the dialog
    Then the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-6284_AC1 @D12
  Scenario: An in progress request shows its expiration date
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    # The glossary retires "expiration date" and no decision fixes the label (review SR-35)
    Then the page shows the expiry instant of the request "R1", whatever its label

  @AC_SIMPL-6284_AC2 @D9 @negative
  Scenario: The submit button is disabled while a mandatory document is missing
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the button "Submit" disabled

  @AC_SIMPL-6284_AC2 @AC_SIMPL-4690_AC1 @D10 @negative
  Scenario Outline: Outside IN_PROGRESS submit, upload and comments are disabled for the applicant
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the button "Submit" disabled
    And the upload controls of the document "Statutes" are disabled
    And the comment input is disabled

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  # ---- documents (SIMPL-4653, SIMPL-4650, SIMPL-13257) -------------------------------

  @AC_SIMPL-4653_AC1 @D10
  Scenario: The detail page lists every document of the request
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Statutes" in the document list
    And the page shows the document "Statutes" with its upload date and file name

  @AC_SIMPL-4653_AC2 @AC_SIMPL-4653_AC3 @D10
  Scenario: A document is downloaded in its original format and content
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user downloads the document "Statutes"
    Then the downloaded file has the original content of the document "Statutes" of "R1"

  @AC_SIMPL-4650_AC1 @AC_SIMPL-4650_AC2 @AC_SIMPL-13257_AC2 @D10 @D75
  Scenario: After a revision is requested the applicant sees the requested document and can upload it
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Bank statement {RID}" in the document list
    And the page shows the document "Bank statement {RID}" with its expected MIME type "application/pdf"
    And the upload controls of the document "Bank statement {RID}" are enabled
    And the page does not show the text "only after the review has completed"
    And the page shows the badge "Additional documents requested" next to the status

  @AC_SIMPL-13257_AC1 @D10 @D75
  Scenario: While the request is in review the applicant is told the upload comes after the review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "Bank statement {RID}" in the document list
    And the page shows the text "only after the review has completed"
    And the upload controls of the document "Bank statement {RID}" are disabled
    And the page shows the status label "In review" for the request "R1"

  @AC_SIMPL-4650_AC3 @D11 @negative
  Scenario: The file chooser accepts only the expected MIME type
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the file chooser of the document "Statutes" accepts only "application/pdf"

  @AC_SIMPL-4650_AC4 @D10 @D75
  Scenario: An uploaded document shows its upload date and file name and the badge disappears
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user chooses the file "sample.pdf" for the document "Bank statement {RID}"
    Then the page shows the document "Bank statement {RID}" with its upload date and file name
    And the document "Bank statement {RID}" of "R1" has content
    And the page does not show the badge "Additional documents requested"

  @AC_SIMPL-4650_AC5 @D9
  Scenario: With all requested documents uploaded the request is submitted for review again
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    And applicant1 has uploaded the document "Bank statement {RID}" of "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Submit"
    And the user confirms the dialog
    Then the request "R1" reaches status "IN_REVIEW"

  @AC_SIMPL-4650_AC6 @D10 @negative
  Scenario: A failing upload shows the retry message
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    And the UI's call to "uploadDocument" fails
    When the user chooses the file "sample.pdf" for the document "Statutes"
    Then the page shows the text "Error uploading file, try again"
    And the document "Statutes" of "R1" has no content

  # ---- comments (SIMPL-4690, SIMPL-4637) ------------------------------------------------

  @AC_SIMPL-4690_AC1 @AC_SIMPL-4690_AC2 @AC_SIMPL-4637_AC4 @D10 @D25
  Scenario: An in progress request offers a plain text comment box and a submit button
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the comment input is enabled
    And the page shows the button "Add comment" enabled

  @AC_SIMPL-4690_AC3 @AC_SIMPL-4690_AC4 @AC_SIMPL-4637_AC5 @D77 @D25
  Scenario: A saved comment is shown with the username and a timestamp
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user fills the field "Comment" with "Question about the statutes {RID}"
    And the user clicks the button "Add comment"
    Then the page shows the comment "Question about the statutes {RID}" with the author "applicant1" and a timestamp

  @AC_SIMPL-4690_AC3 @D25 @negative
  Scenario: Markup in a comment is shown as text
    Given applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user fills the field "Comment" with "<script>alert('{RID}')</script> <i>x</i>"
    And the user clicks the button "Add comment"
    Then the page shows the text "<script>alert('{RID}')</script> <i>x</i>" literally, without interpreting markup

  @AC_SIMPL-4690_AC5 @D77 @D10
  Scenario: The comment history shows the comments of the applicant and of the NOTARY
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Please add the bank statement {RID}"}
      """
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Bank statement follows {RID}"}
      """
    And the response status is 200
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the comment "Please add the bank statement {RID}" with the author "notary1" and a timestamp
    And the page shows the comment "Bank statement follows {RID}" with the author "applicant1" and a timestamp
