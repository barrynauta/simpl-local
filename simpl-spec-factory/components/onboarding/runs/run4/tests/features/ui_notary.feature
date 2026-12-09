@ui
Feature: UI pages of the NOTARY
  Browser scenarios for the request administration list and detail page: filters, sorting, review actions,
  additional documents, comments, identity attributes, rule retry and deletion. Review actions are allowed per
  status as D10 and D13 say. Statuses show with the labels of D28.

  @AC_SIMPL-273_AC1 @AC_SIMPL-273_AC2 @wip
  Scenario: The administration list shows an empty message when no requests exist
    Given in the UI, the store holds no onboarding requests
    And in the UI, I am logged in as notary1
    When in the UI, I open the onboarding request administration list
    Then in the UI, I see the table with its columns
    And in the UI, the table shows a message that there are no onboarding requests

  @AC_SIMPL-274_AC1 @AC_SIMPL-274_AC2 @AC_SIMPL-24268_AC1 @D34 @D28
  Scenario: The administration list shows requests with organisation, e-mail and status
    Given applicant1 has an onboarding request "R1" for organisation "Notary View {RID}"
    And in the UI, I am logged in as notary1
    When in the UI, I open the onboarding request administration list
    And in the UI, I filter by organisation name "Notary View {RID}"
    Then in the UI, the table shows request "R1" with columns Organisation name, requester e-mail, status "IN PROGRESS", request date and last update date

  @AC_SIMPL-274_AC3 @D64 @manual
  Scenario: The administration list pages through the requests
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    And in the UI, I am logged in as notary1
    When in the UI, I open the onboarding request administration list with a page size of 1
    Then in the UI, I can move to the next page and back
    And in the UI, each page shows one request

  @AC_SIMPL-275_AC1 @AC_SIMPL-275_AC2 @AC_SIMPL-275_AC3 @AC_SIMPL-275_AC4
  Scenario Outline: The administration list sorts by a date column in both directions across pages
    Given applicant1 has an onboarding request "R1" for organisation "Sort {RID} a"
    And applicant2 has an onboarding request "R2" for organisation "Sort {RID} b"
    And in the UI, I am logged in as notary1
    When in the UI, I open the onboarding request administration list
    And in the UI, I sort by "<column>" <direction>
    Then in the UI, the rows are ordered by "<column>" <direction>
    And in the UI, the order holds on the next page

    Examples:
      | column           | direction  |
      | request date     | ascending  |
      | request date     | descending |
      | last update date | ascending  |
      | last update date | descending |

  @AC_SIMPL-276_AC1 @AC_SIMPL-276_AC2 @AC_SIMPL-276_AC3 @AC_SIMPL-276_AC4 @D34 @D28
  Scenario: The administration list filters by status, e-mail and both
    Given applicant1 has an onboarding request "R1" for organisation "Filter {RID} a"
    And applicant2 has an onboarding request "R2" for organisation "Filter {RID} b"
    And applicant2 has uploaded "sample.pdf" to document A of request "R2"
    And request "R2" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1
    When in the UI, I open the onboarding request administration list
    And in the UI, I filter by status "IN REVIEW"
    Then in the UI, every row shows the status "IN REVIEW"
    When in the UI, I filter by the requester e-mail of applicant2
    Then in the UI, every row shows the requester e-mail of applicant2
    When in the UI, I filter by status "IN PROGRESS" and the requester e-mail of applicant2
    Then in the UI, request "R2" is not shown

  @AC_SIMPL-277_AC1 @AC_SIMPL-277_AC2 @AC_SIMPL-277_AC3 @AC_SIMPL-24268_AC2 @AC_SIMPL-31016_AC1 @D35
  Scenario: A row opens the detail page with the request details
    Given applicant1 has an onboarding request "R1" for organisation "Detail {RID}"
    And in the UI, I am logged in as notary1 on the onboarding request administration list
    When in the UI, I click the row of request "R1"
    Then in the UI, I am on the detail page of request "R1"
    And in the UI, I see the requester e-mail, participant type, organisation "Detail {RID}", contact e-mail, status and dates

  @AC_SIMPL-278_AC1 @AC_SIMPL-278_AC2 @AC_SIMPL-278_AC4 @D17 @D28
  Scenario: The NOTARY approves a request after confirming
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    Then in the UI, I see the buttons "Approve" and "Reject"
    When in the UI, I click "Approve"
    Then in the UI, I am asked to confirm
    When in the UI, I confirm
    Then in the UI, I see feedback that the request was approved
    And in the UI, the detail page shows the status "APPROVED"

  @AC_SIMPL-278_AC3 @AC_SIMPL-278_AC4 @AC_SIMPL-4697_AC1 @AC_SIMPL-4697_AC2 @AC_SIMPL-4697_AC3 @AC_SIMPL-4697_AC4 @AC_SIMPL-4697_AC5 @D25 @D28
  Scenario: The NOTARY rejects a request with a cause after confirming
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    When in the UI, I click "Reject"
    Then in the UI, I see a text area for the rejection cause and am asked to confirm
    When in the UI, I type the cause "Wrong <b>stamp</b> {RID}" and confirm
    Then in the UI, I see feedback that the request was rejected
    And in the UI, the detail page shows the status "REJECTED"
    And in the UI, the detail page shows the cause "Wrong <b>stamp</b> {RID}" as plain text

  @AC_SIMPL-6283_AC1 @AC_SIMPL-6283_AC2 @AC_SIMPL-6283_AC3 @AC_SIMPL-6283_AC4 @D10 @D28
  Scenario: The NOTARY requests a revision after confirming
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    When in the UI, I click "Request Revision"
    Then in the UI, I am asked to confirm
    When in the UI, I confirm
    Then in the UI, I see feedback that a revision was requested
    And in the UI, the detail page shows the status "IN PROGRESS"

  @AC_SIMPL-6283_AC5 @AC_SIMPL-6283_AC6 @D10 @negative
  Scenario: Outside IN REVIEW the revision, comment and document request controls are disabled
    Given applicant1 has an onboarding request "R1"
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    Then in the UI, the "Request Revision" button is visible but disabled
    And in the UI, I cannot add a comment
    And in the UI, I cannot request an additional document

  @AC_SIMPL-4649_AC1 @AC_SIMPL-4649_AC2 @AC_SIMPL-4649_AC4 @AC_SIMPL-13256_AC1 @AC_SIMPL-13256_AC2 @D10 @D11 @D75
  Scenario: The NOTARY requests an additional document with MIME type and description
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    When in the UI, I open the form to request an additional document
    Then in the UI, the popup says that a revision request must be triggered so that the applicant can upload the document
    When in the UI, I enter the MIME type "application/pdf" and the description "Extra proof {RID}" and save
    Then in the UI, the document list shows "Extra proof {RID}" with a message that a revision request is needed for the upload
    And in the UI, the detail page shows that additional documents are requested

  @AC_SIMPL-4649_AC3 @negative
  Scenario: The additional document form cannot be finished with an empty field
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    When in the UI, I open the form to request an additional document
    And in the UI, I leave the description empty
    Then in the UI, I cannot save the form

  @AC_SIMPL-13256_AC3 @D10
  Scenario: A requested document after the revision request shows that it is not uploaded yet
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    And notary1 requests a revision of request "R1"
    When in the UI, I open request "R1" as notary1
    Then in the UI, document "X" shows a message that the applicant has not uploaded the document

  @AC_SIMPL-4652_AC1 @AC_SIMPL-4652_AC2 @AC_SIMPL-4652_AC3 @AC_SIMPL-4652_AC4
  Scenario: The NOTARY sees and downloads the attached documents and can act on them
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open request "R1" as notary1
    Then in the UI, I see a section with the attached documents
    When in the UI, I download document A
    Then in the UI, the downloaded file has the original format and the same bytes as "sample.pdf"
    And in the UI, I can approve, reject, comment or request an additional document

  @AC_SIMPL-4655_AC1 @AC_SIMPL-4655_AC2 @AC_SIMPL-4655_AC3 @AC_SIMPL-4655_AC4 @AC_SIMPL-4655_AC5 @D25 @D10
  Scenario: The NOTARY writes comments and sees the comment history
    Given applicant1 has an onboarding request "R1"
    And applicant1 has added the comment "Applicant note {RID}" to request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as notary1 on the detail page of request "R1"
    When in the UI, I write the comment "Notary note {RID}" and save it
    Then in the UI, the comment history shows "Applicant note {RID}" and "Notary note {RID}" with author and timestamp
    And in the UI, after reloading the page both comments are still shown

  @AC_SIMPL-8228_AC1 @D17
  Scenario: The recap tab shows the default identity attributes of the template
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1"
    When in the UI, I open the recap tab of request "R1" as notary1
    Then in the UI, I see the 2 identity attributes of the flow template

  @AC_SIMPL-8228_AC2 @AC_SIMPL-8228_AC3 @AC_SIMPL-8228_AC4 @D17
  Scenario: The NOTARY adds an identity attribute that is not yet assigned
    Given the flow template is prepared with 1 identity attribute
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open the identity attributes tab of request "R1" as notary1
    And in the UI, I click "Add Attribute"
    Then in the UI, the popup lists only the identity attributes not assigned to request "R1"
    When in the UI, I select one attribute, add it and click "Save"
    Then in the UI, the request shows 2 identity attributes after a reload

  @AC_SIMPL-8228_AC5 @D17
  Scenario: The NOTARY removes an identity attribute from the request
    Given the flow template is prepared with 2 identity attributes
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open the identity attributes tab of request "R1" as notary1
    And in the UI, I click the trash icon of one attribute and click "Save"
    Then in the UI, the request shows 1 identity attribute after a reload

  @AC_SIMPL-8228_AC6 @D17
  Scenario: Approving without identity attributes shows a warning first
    Given the flow template is prepared with 0 identity attributes
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open request "R1" as notary1 and click "Approve"
    Then in the UI, a popup warns that the participant will be onboarded without identity attributes

  @AC_SIMPL-8228_AC7 @wip
  Scenario: Approving with disabled identity attributes names them in a warning
    Given in the UI, an identity attribute of request "R1" has been disabled in the data space
    When in the UI, I open request "R1" as notary1 and click "Approve"
    Then in the UI, a popup says "Attributes X, Y, Z are no longer valid for this data space. Do you wish to continue without these attributes"

  @AC_SIMPL-8226_AC1 @D22
  Scenario: Rules that ended in error can be retried from the documents tab
    Given the flow template is prepared with rules:
      | name | type                   | document | validator |
      | CC1  | DOCUMENT_CONTENT_CHECK | A        | fault     |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And the validator of rule "CC1" now answers success
    When in the UI, I open the documents tab of request "R1" as notary1
    And in the UI, I click "Retry Failed Rules"
    Then in the UI, the request shows the status "EVALUATING" and the failed rule as in progress

  @AC_SIMPL-8226_AC2 @D22
  Scenario: Without failed rules the retry button is not shown
    Given the flow template is prepared with rules:
      | name | type                    | document |
      | PC1  | DOCUMENT_PRESENCE_CHECK | A        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open the documents tab of request "R1" as notary1
    Then in the UI, the "Retry Failed Rules" button is not shown

  @AC_SIMPL-8226_AC3
  Scenario: Without rules the retry button is not shown
    Given the flow template is prepared
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open the documents tab of request "R1" as notary1
    Then in the UI, the "Retry Failed Rules" button is not shown

  @AC_SIMPL-21599_AC1 @D53
  Scenario: The NOTARY views the eIDAS attributes of the uploaded eIDAS document
    Given the flow template is prepared
    And eidas1 has an onboarding request "R1"
    And eidas1 has fetched the eIDAS attributes for request "R1"
    And eidas1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open request "R1" as notary1
    And in the UI, I click "View eIDAS Data" on the eIDAS document
    Then in the UI, a popup shows the eIDAS identity attributes of eidas1

  @AC_SIMPL-31019_AC1 @D13
  Scenario Outline: The NOTARY delete button is enabled for a decided request
    Given applicant1 has an onboarding request "R1" in status <status>
    When in the UI, I open request "R1" as notary1
    Then in the UI, the "Delete" button is enabled

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31019_AC2 @D13 @negative
  Scenario Outline: The NOTARY delete button is disabled for an open request
    Given applicant1 has an onboarding request "R1" in status <status>
    When in the UI, I open request "R1" as notary1
    Then in the UI, the "Delete" button is disabled

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31019_AC3 @AC_SIMPL-31019_AC5 @D13
  Scenario: The NOTARY deletes a rejected request after the confirmation
    Given applicant1 has an onboarding request "R1" for organisation "Rej Org {RID}"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 rejects request "R1" with cause "No {RID}"
    When in the UI, I open request "R1" as notary1
    And in the UI, I click "Delete"
    Then in the UI, a confirmation modal starts with "You are about to delete a rejected onboarding request for the organisation Rej Org {RID}."
    When in the UI, I confirm the deletion
    Then in the UI, I am on the onboarding request administration list
    And request "R1" no longer exists

  @AC_SIMPL-31019_AC4 @AC_SIMPL-31019_AC5 @D13
  Scenario: The NOTARY deletes an approved request after the confirmation
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When in the UI, I open request "R1" as notary1
    And in the UI, I click "Delete"
    Then in the UI, a confirmation modal starts with "You are about to delete an onboarding request for an onboarded participant."
    When in the UI, I confirm the deletion
    Then in the UI, I am on the onboarding request administration list
    And request "R1" no longer exists

  @AC_SIMPL-31019_AC6 @D13
  Scenario: The NOTARY cancels the deletion
    Given applicant1 has an onboarding request "R1" in status REJECTED
    When in the UI, I open request "R1" as notary1
    And in the UI, I click "Delete"
    And in the UI, I cancel the modal
    Then in the UI, I am still on the detail page of request "R1"
    And request "R1" still exists
