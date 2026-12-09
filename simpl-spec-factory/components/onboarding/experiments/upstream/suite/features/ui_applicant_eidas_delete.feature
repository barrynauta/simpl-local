@ui
Feature: The applicant fetches its eIDAS document and deletes requests (UI)
  Only an eIDAS session may fetch the eIDAS document, and only in IN_PROGRESS (D10); eIDAS
  attribute values are shown as text (D25). The owner deletes a request that is not final
  (D13); the redirect happens only after the deletion succeeded (D2).

  # ---- eIDAS document (SIMPL-20243) ---------------------------------------------------

  @AC_SIMPL-20243_AC1 @D24
  Scenario: The eIDAS document is listed among the documents of the request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "eIDAS" in the document list

  @AC_SIMPL-20243_AC2 @D10 @D24
  Scenario: An eIDAS session sees an enabled 'Retrieve My eIDAS Data' button in progress
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "eIDAS" in the document list
    And the page shows the button "Retrieve My eIDAS Data" enabled

  @AC_SIMPL-20243_AC3 @D10 @D24
  Scenario: Retrieving the eIDAS data stores the document and offers to view it
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And eidas1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Retrieve My eIDAS Data"
    Then the page shows the button "View My eIDAS Data" enabled
    And the document "eIDAS" of "R1" has content

  @AC_SIMPL-20243_AC4 @D24 @D25
  Scenario: Viewing the eIDAS data shows the attributes in a pop-up
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And I save the id of document "eIDAS" of "R1" as "DOC"
    And eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC}/eidasAttributes"
    And the response status is 204
    And eidas1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "View My eIDAS Data"
    Then a pop-up shows the eIDAS attributes of the document "eIDAS" of "R1"

  @AC_SIMPL-20243_AC5 @D10 @negative
  Scenario: A session not logged in with eIDAS sees the note and cannot fetch
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the document "eIDAS" in the document list
    And the UI called the operation "getUserSessionData"
    And the page shows the text "Only users authenticated via eIDAS can upload this document."
    And the page does not show the button "Retrieve My eIDAS Data"

  @AC_SIMPL-20243_AC6 @D23 @negative
  Scenario: An error while retrieving the eIDAS data is shown
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And the Tier 1 authentication provider answers status 500 for eidas1
    And eidas1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Retrieve My eIDAS Data"
    Then the page shows an error message
    And the document "eIDAS" of "R1" has no content

  @AC_SIMPL-20243_AC7 @negative
  Scenario: An error while reading the eIDAS data is shown
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS", "mandatory": true, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And I save the id of document "eIDAS" of "R1" as "DOC"
    And eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{DOC}/eidasAttributes"
    And the response status is 204
    And eidas1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    And the UI's call to "getEidasDocumentAttributes" fails
    When the user clicks the button "View My eIDAS Data"
    Then the page shows an error message

  # ---- deletion (SIMPL-31018) ---------------------------------------------------------

  @AC_SIMPL-31018_AC1 @D13
  Scenario Outline: The Delete button is enabled while the request is not final
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1" in status "<status>"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the button "Delete" enabled

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31018_AC1 @D13
  Scenario: The Delete button is enabled while the request is evaluating
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "slow", "required": true}
      """
    And the validation service answers "SUCCESS" for "slow" after 8000 ms
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    # Log in before the submit and check the status first, so the button is read while EVALUATING (review SR-31)
    And applicant1 is logged in to the onboarding UI
    And applicant1 has submitted "R1"
    When the user opens the detail page of the request "R1"
    Then the page shows the status label "Evaluating" for the request "R1"
    And the page shows the button "Delete" enabled

  @AC_SIMPL-31018_AC2 @D13 @negative
  Scenario Outline: The Delete button is disabled for a final request
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1" in status "<status>"
    And applicant1 is logged in to the onboarding UI
    When the user opens the detail page of the request "R1"
    Then the page shows the button "Delete" disabled

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31018_AC3 @D13
  Scenario: Deleting asks for confirmation naming the organisation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Delete"
    Then a confirmation dialog shows the text "You are about to delete this onboarding request for the organisation {R1.organization}. The onboarding request and all the linked documents will be deleted. Do you wish to proceed?"

  @AC_SIMPL-31018_AC4 @D13 @D2
  Scenario: Confirming the deletion deletes the request and returns to the list
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Delete"
    And the user confirms the dialog
    Then the UI called the operation "deleteOnboardingRequest"
    And the page "/onboarding/application/onboarding-requests" is shown
    And the request "R1" no longer exists
    And the table does not list the request "R1"

  @AC_SIMPL-31018_AC5 @D13 @negative
  Scenario: Cancelling the deletion keeps the request and the detail page
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1"
    And applicant1 is logged in to the onboarding UI
    And the user opens the detail page of the request "R1"
    When the user clicks the button "Delete"
    And the user cancels the dialog
    Then the request "R1" still exists
    And the detail page of the request "R1" is shown
