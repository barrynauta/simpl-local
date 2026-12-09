@ui @ui-governance
Feature: Governance UI: the NOTARY reviews one onboarding request
  The detail page shows the request, its documents and comments, and offers the review actions
  of the state table (D7, D10): approve, reject (with a cause), request revision, request an
  additional document, comment, retry failed rules, identity attributes (D17) and deletion of a
  final request (D13). Status labels are the fixed labels of D28.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  # ---- navigation and details ---------------------------------------------------------

  @AC_SIMPL-277_AC1 @AC_SIMPL-277_AC2
  Scenario: A row of the request list opens the request's detail page
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the onboarding administration dashboard
    And on the dashboard the user filters by organisation name "{R1.organization}"
    When on the dashboard the user clicks the row for "R1"
    Then the dashboard shows the notary detail page of "R1"

  @AC_SIMPL-277_AC3 @AC_SIMPL-24268_AC2 @AC_SIMPL-31016_AC1 @D34 @D28
  Scenario: The detail page shows applicant email, organisation, contact email, participant type, request date and status
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then the dashboard shows the field "Applicant email" with value "{R1.applicant.email}"
    And the dashboard shows the field "Organisation name" with value "{R1.organization}"
    And the dashboard shows the field "Organisation contact email" with value "{R1.contactEmail}"
    And the dashboard shows the field "Participant type" with value "Consumer"
    And the dashboard shows the field "Status" with value "In review"
    And the dashboard shows the request date of "R1"

  @D35
  Scenario: The detail page shows no user who decided the request, only the decision time
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then the dashboard shows the field "Status" with value "Approved"
    And the dashboard shows the last update date of "R1"
    And the dashboard shows no name or role of the user who decided the request

  # ---- approve and reject -------------------------------------------------------------

  @AC_SIMPL-278_AC1 @D7
  Scenario: A request in review offers the Approve and Reject buttons
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Approve" is enabled
    And on the dashboard the button "Reject" is enabled

  @AC_SIMPL-278_AC2 @D7 @D17 @D28
  Scenario: The NOTARY confirms the approval and the status becomes Approved
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Approve"
    Then the dashboard asks for confirmation
    When the dashboard confirmation is accepted
    Then the dashboard shows the field "Status" with value "Approved"
    And the request "R1" has status "APPROVED"

  @AC_SIMPL-278_AC2 @D7
  Scenario: Cancelling the approval confirmation changes nothing
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Approve"
    And the dashboard confirmation is cancelled
    Then the dashboard shows the field "Status" with value "In review"
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-278_AC3 @AC_SIMPL-4697_AC1 @AC_SIMPL-4697_AC2 @AC_SIMPL-4697_AC3 @AC_SIMPL-4697_AC4 @D7 @D28
  Scenario: The NOTARY rejects with a cause after confirming, and the status becomes Rejected
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Reject"
    Then the dashboard shows a text area for the rejection cause
    When on the dashboard the user fills "Rejection cause" with "Statutes are not signed {RID}"
    And the dashboard confirmation is accepted
    Then the dashboard shows the field "Status" with value "Rejected"
    And the request "R1" has status "REJECTED"
    And the request "R1" field "rejectionCause" is "Statutes are not signed {RID}"

  @AC_SIMPL-4697_AC4 @D7 @negative
  Scenario: A rejection without a cause cannot be confirmed
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Reject"
    Then the dashboard does not let the rejection be confirmed while the rejection cause is empty
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-4697_AC4 @D7 @negative
  Scenario: The rejection cause is limited to 255 characters
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Reject"
    And on the dashboard the user fills "Rejection cause" with "{repeat:x:256}"
    # A maxlength field never shows an invalid state; what D7 fixes is that no longer cause is stored (review SR-34)
    Then the dashboard never stores a rejection cause longer than 255 characters for "R1"

  @AC_SIMPL-4697_AC5 @D35 @D7
  Scenario: The rejection cause is shown with the decision time and without the deciding user
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then the dashboard shows the text "Rejected by test {RID}"
    And the dashboard shows the last update date of "R1"
    And the dashboard shows no name or role of the user who decided the request

  @AC_SIMPL-278_AC4 @D28
  Scenario: After a decision the page confirms the action and shows the new status
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Approve"
    And the dashboard confirmation is accepted
    Then the dashboard shows a confirmation message for the action
    And the dashboard shows the field "Status" with value "Approved"

  @AC_SIMPL-4697_AC1 @D7 @negative
  Scenario Outline: A final request offers no review actions
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Approve" is not usable
    And on the dashboard the button "Reject" is not usable

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  # ---- identity attributes (D17) ------------------------------------------------------

  @AC_SIMPL-8228_AC1 @D17
  Scenario: The recap tab shows the identity attributes copied from the template
    Given I save identity attribute code number 1 as "IA1"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    And applicant1 has an onboarding request "R1"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Recap"
    Then the dashboard list "Identity attributes" shows the item "{IA1}"

  @AC_SIMPL-8228_AC2 @D17
  Scenario: The Add Attribute pop-up lists only data space attributes not yet on the request
    Given I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Identity Attributes"
    When on the dashboard the user clicks "Add Attribute"
    Then the dashboard pop-up lists the item "{IA2}"
    And the dashboard pop-up does not list the item "{IA1}"

  @AC_SIMPL-8228_AC3 @AC_SIMPL-8228_AC4 @D17
  Scenario: The NOTARY adds an identity attribute while the request is in review and saves
    Given I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Identity Attributes"
    When on the dashboard the user clicks "Add Attribute"
    And on the dashboard the user selects "{IA2}" in the pop-up and adds it
    And on the dashboard the user clicks "Save"
    Then the dashboard list "Identity attributes" shows the item "{IA1}"
    And the dashboard list "Identity attributes" shows the item "{IA2}"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA2}"

  @AC_SIMPL-8228_AC5 @D17
  Scenario: The NOTARY removes an identity attribute and saves
    Given I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}", "{IA2}"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Identity Attributes"
    When on the dashboard the user clicks the trash icon of "{IA2}"
    And on the dashboard the user clicks "Save"
    Then the dashboard list "Identity attributes" does not show the item "{IA2}"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" has no item with "code" equal to "{IA2}"

  @D17 @negative
  Scenario: Identity attributes cannot be edited outside IN_REVIEW
    Given applicant1 has an onboarding request "R1"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Identity Attributes"
    Then on the dashboard the button "Add Attribute" is not usable

  @AC_SIMPL-8228_AC6 @D17 @negative
  Scenario: Approval without identity attributes is refused with a warning
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Approve"
    Then the dashboard shows a warning that the request has no identity attributes
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-8228_AC7 @D17 @D73 @negative
  Scenario: Approval warns about identity attributes that are no longer in the data space
    Given I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}", "{IA2}"]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And for the review the Security Attributes Provider catalogue no longer holds "{IA2}"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Approve"
    Then the dashboard pop-up warns that "{IA2}" is no longer valid for this data space and asks whether to continue without it

  # ---- request revision (D7, D10) -----------------------------------------------------

  @AC_SIMPL-6283_AC1 @D7
  Scenario: A request in review offers the Request Revision button
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Request Revision" is enabled

  @AC_SIMPL-6283_AC2 @AC_SIMPL-6283_AC3 @AC_SIMPL-6283_AC4 @D7 @D28
  Scenario: The NOTARY confirms a revision request and the status becomes In progress
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Request Revision"
    Then the dashboard asks for confirmation
    When the dashboard confirmation is accepted
    Then the dashboard shows a confirmation message for the action
    And the dashboard shows the field "Status" with value "In progress"
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-6283_AC5 @D7 @negative
  Scenario Outline: Outside IN_REVIEW the Request Revision button is visible but disabled
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Request Revision" is disabled

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @AC_SIMPL-6283_AC6 @AC_SIMPL-4655_AC1 @D10 @negative
  Scenario Outline: Outside IN_REVIEW the NOTARY can neither comment nor request documents
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then the dashboard offers the notary no comment box
    And on the dashboard the button "Request additional document" is not usable

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  # ---- documents ----------------------------------------------------------------------

  @AC_SIMPL-4652_AC1
  Scenario: The detail page lists every document of the request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "Logo", "mandatory": false, "mime": "image/png"}]}
      """
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    Then the dashboard list "Documents" shows the item "Statutes"
    And the dashboard list "Documents" shows the item "Logo"

  @AC_SIMPL-4652_AC2 @AC_SIMPL-4652_AC3
  Scenario: The NOTARY downloads a document in its original format and content
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    When on the dashboard the user downloads the document "Statutes"
    Then the dashboard download equals the uploaded document "Statutes" of "R1" with type "application/pdf"

  @AC_SIMPL-4652_AC4 @D7 @D10
  Scenario: After reviewing documents the NOTARY can decide, comment or ask for more documents
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Approve" is enabled
    And on the dashboard the button "Reject" is enabled
    And on the dashboard the button "Request Revision" is enabled
    And on the dashboard the button "Request additional document" is enabled
    And the dashboard offers the notary a comment box

  @AC_SIMPL-4649_AC1 @AC_SIMPL-4649_AC2 @D11 @D10
  Scenario: The additional document form asks for a managed MIME type and a description
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Request additional document"
    Then the dashboard shows the additional document form with the fields "MIME type, Description"
    And the dashboard MIME type field of the additional document form offers the managed MIME types

  @AC_SIMPL-4649_AC3 @D11 @negative
  Scenario Outline: The additional document form cannot be sent with an empty field
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user clicks "Request additional document"
    When on the dashboard the user fills only "<filled>" of the additional document form
    Then the dashboard does not let the additional document form be sent
    And the notary review of "R1" still lists 1 document

    Examples:
      | filled      |
      | MIME type   |
      | Description |

  @AC_SIMPL-4649_AC4 @D10 @D75 @D28
  Scenario: After the request the slot is listed as requested and the status is unchanged
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user clicks "Request additional document"
    When on the dashboard the user requests the additional document "Bank statement {RID}" of type "application/pdf"
    Then the dashboard list "Documents" shows the item "Bank statement {RID}"
    And the dashboard shows the field "Status" with value "In review"
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-13256_AC1 @D10
  Scenario: The additional document pop-up tells the NOTARY that a revision request is needed
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Request additional document"
    Then the dashboard pop-up says that the "Request Revision" button must be clicked to let the applicant upload the document

  @AC_SIMPL-13256_AC2 @D10
  Scenario: A requested document in review carries the revision hint
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And I save the managed MIME type "application/pdf" as "PDF"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then next to the dashboard document "Bank statement {RID}" a message says that the "Request Revision" button must be clicked to let the applicant upload it

  @AC_SIMPL-13256_AC3 @D10
  Scenario: Outside review a requested document carries the not-uploaded hint
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And I save the managed MIME type "application/pdf" as "PDF"
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then next to the dashboard document "Bank statement {RID}" a message says that the applicant has not uploaded it

  @AC_SIMPL-21599_AC1 @D24
  Scenario: The NOTARY views the eIDAS attributes of an eIDAS document in a pop-up, as text
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And eidas1 has an onboarding request "R1"
    And I save the id of document "eIDAS Document" of "R1" as "EID"
    And eidas1 sends POST "/v1/onboardingRequests/{R1.id}/documents/{EID}/eidasAttributes"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user clicks "View eIDAS Data" for the document "eIDAS Document"
    Then the dashboard pop-up shows the eIDAS attributes of document "EID" of "R1" as text

  # ---- retry failed rules (D7, D8) ----------------------------------------------------

  @AC_SIMPL-8226_AC1 @D7 @D8
  Scenario: Retry Failed Rules sends a request with FAULT executions back to evaluation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "fault", "required": true}
      """
    And the validation service answers status 500 for "fault"
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And the validation service answers "SUCCESS" for "fault" after 8000 ms
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    When on the dashboard the user clicks "Retry Failed Rules"
    Then the dashboard shows the field "Status" with value "Evaluating"
    And the dashboard shows the rule "{C1.name}" as running

  @AC_SIMPL-8226_AC2 @D8 @negative
  Scenario: No Retry Failed Rules button when no execution ended in FAULT
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "ok", "required": true}
      """
    And the validation service answers "SUCCESS" for "ok"
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    Then on the dashboard the button "Retry Failed Rules" is absent

  @AC_SIMPL-8226_AC3 @D8 @negative
  Scenario: No Retry Failed Rules button when the request has no rules
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    And on the dashboard the user opens the tab "Documents"
    Then on the dashboard the button "Retry Failed Rules" is absent

  # ---- comments (D10, D25, D77) -------------------------------------------------------

  @AC_SIMPL-4655_AC1 @AC_SIMPL-4655_AC2 @AC_SIMPL-4655_AC3 @D10 @D25
  Scenario: The NOTARY writes a plain text comment on a request in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    Then the dashboard offers the notary a comment box
    When on the dashboard the notary writes the comment "Please check the statutes {RID}"
    Then the dashboard comment list shows "Please check the statutes {RID}"

  @AC_SIMPL-4655_AC4 @D77
  Scenario: A saved comment shows its timestamp and the author's username
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the notary writes the comment "Checked {RID}"
    Then the dashboard comment "Checked {RID}" shows the author "notary1" and a timestamp

  @AC_SIMPL-4655_AC5 @D77
  Scenario: The comment history shows comments of the applicant and of NOTARY users, newest first
    Given applicant1 has an onboarding request "R1"
    And applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Applicant note {RID}"}
      """
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And both1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Other notary note {RID}"}
      """
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the notary writes the comment "Notary note {RID}"
    Then the dashboard comment list shows "Notary note {RID}, Other notary note {RID}, Applicant note {RID}" in this order
    And the dashboard comment "Applicant note {RID}" shows the author "applicant1" and a timestamp
    And the dashboard comment "Other notary note {RID}" shows the author "both1" and a timestamp

  @D25
  Scenario: Markup in a comment is shown as text, never as HTML
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the notary writes the comment "<b>bold</b> <img src=x onerror=alert(1)> {RID}"
    Then the dashboard comment list shows the literal text "<b>bold</b> <img src=x onerror=alert(1)> {RID}"

  # ---- deletion (D13, D2) -------------------------------------------------------------

  @AC_SIMPL-31019_AC1 @D13
  Scenario Outline: The Delete button is enabled on a final request
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Delete" is enabled

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31019_AC2 @D13 @negative
  Scenario Outline: The Delete button is disabled on a request that is not final
    Given applicant1 has an onboarding request "R1" in status "<status>"
    And notary1 is logged in to the dashboard
    When notary1 opens the notary detail page of "R1"
    Then on the dashboard the button "Delete" is disabled

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31019_AC2 @D13 @negative
  Scenario: The Delete button is disabled while the request is evaluating
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "slow", "required": true}
      """
    And the validation service answers "SUCCESS" for "slow" after 9000 ms
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    # Log in before the submit, so the 9 s evaluation window is spent on the page, not the login (review SR-30)
    And notary1 is logged in to the dashboard
    And applicant1 has submitted "R1"
    When notary1 opens the notary detail page of "R1"
    Then the dashboard shows the field "Status" with value "Evaluating"
    And on the dashboard the button "Delete" is disabled

  @AC_SIMPL-31019_AC3 @AC_SIMPL-31019_AC5 @D13 @D2
  Scenario: Deleting a rejected request asks for confirmation, then deletes and returns to the list
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Delete"
    Then the dashboard confirmation dialog shows "You are about to delete a rejected onboarding request for the organisation {R1.organization}. Do you wish to proceed?"
    And the dashboard still shows the notary detail page of "R1"
    When the dashboard confirmation is accepted
    Then the dashboard shows the request management page
    And the request "R1" no longer exists

  @AC_SIMPL-31019_AC4 @AC_SIMPL-31019_AC5 @D13 @D2
  Scenario: Deleting an approved request warns that the participant keeps operating
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    And the stub journal is marked
    When on the dashboard the user clicks "Delete"
    Then the dashboard confirmation dialog shows "You are about to delete an onboarding request for an onboarded participant. The onboarding request and all the linked documents will be deleted, but the participant for the organisation {R1.organization} will keep operating in the data space. Do you wish to proceed?"
    When the dashboard confirmation is accepted
    Then the dashboard shows the request management page
    And the request "R1" no longer exists
    And the Identity Provider received no participant deletion

  @AC_SIMPL-31019_AC6 @D13 @D2
  Scenario: Cancelling the deletion keeps the request and the page
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And notary1 is logged in to the dashboard
    And notary1 opens the notary detail page of "R1"
    When on the dashboard the user clicks "Delete"
    And the dashboard confirmation is cancelled
    Then the dashboard still shows the notary detail page of "R1"
    And the request "R1" still exists
