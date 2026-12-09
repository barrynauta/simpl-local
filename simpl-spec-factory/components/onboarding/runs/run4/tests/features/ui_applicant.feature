@ui
Feature: UI pages of the applicant
  Browser scenarios for the APPLICANT: the request list, creation, the detail page, documents, comments, submit
  and delete. Data is prepared through the API where that is shorter. Statuses show with the labels of D28.
  The manager of a request and the deciding user are not shown (D35). A missing requested document shows the
  badge 'Additional documents requested' next to the unchanged status (D75).

  @AC_SIMPL-22676_AC1 @D67
  Scenario: An applicant without requests sees the empty list message and the creation button
    Given in the UI, I am logged in as newuser2 with the APPLICANT role and no requests
    When in the UI, I open the onboarding request list page
    Then in the UI, I see the message "There are no onboarding requests currently available for this profile. To start a request click the button below and fill in the form."
    And in the UI, I see a button to create my first onboarding request

  @AC_SIMPL-22676_AC2 @D67 @D34 @D28
  Scenario: An applicant with requests sees the paginated list with filters and sorting
    Given applicant1 has an onboarding request "R1" for organisation "Alpha {RID}"
    And applicant1 has an onboarding request "R2" for organisation "Beta {RID}"
    When in the UI, I log in as applicant1
    Then in the UI, I am on the onboarding request list page
    And in the UI, I see a button to create a new onboarding request
    And in the UI, the list has the columns Request Status, Organisation Name, Participant Type, Request Date, Last change date, Actions
    And in the UI, filtering by organisation name "Alpha {RID}" shows request "R1" and not request "R2"
    And in the UI, filtering by request status "IN PROGRESS" shows both requests
    And in the UI, I can sort by Organisation Name, Request Date and Last change date

  @AC_SIMPL-22676_AC3
  Scenario: The eye icon opens the request detail page
    Given applicant1 has an onboarding request "R1"
    And in the UI, I am logged in as applicant1 on the onboarding request list page
    When in the UI, I click the eye icon of request "R1"
    Then in the UI, I am on "/onboarding/application/onboarding-requests/{R1}"

  @AC_SIMPL-22676_AC5 @D6 @D27 @negative
  Scenario: The detail page of another applicant's request shows the permission page
    Given applicant2 has an onboarding request "R2"
    And in the UI, I am logged in as applicant1
    When in the UI, I open "/onboarding/application/onboarding-requests/{R2}"
    Then in the UI, I see the page stating that I do not have the permissions to see the page

  @AC_SIMPL-22676_AC5 @D6 @negative
  Scenario: The detail page of an unknown request shows the permission page
    Given in the UI, I am logged in as applicant1
    When in the UI, I open "/onboarding/application/onboarding-requests/00000000-0000-0000-0000-000000000000"
    Then in the UI, I see the page stating that I do not have the permissions to see the page

  @AC_SIMPL-22676_AC6 @AC_SIMPL-22684_AC8 @AC_SIMPL-21608_AC7 @AC_SIMPL-261_AC2 @AC_SIMPL-261_AC3 @AC_SIMPL-261_AC4 @AC_SIMPL-24286_AC3 @D14
  Scenario: Creating a request leads to its detail page
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1 on the new onboarding request creation page
    When in the UI, I fill organisation "UI Org {RID}", contact e-mail "contact-{RID}@example.org" and the flow participant type
    And in the UI, I submit the creation form
    Then in the UI, the creation called POST tier1/v2/onboardingRequests with the onboarding procedure template id
    And in the UI, I am on the detail page of the new request
    And in the UI, the detail page shows organisation "UI Org {RID}" with status "IN PROGRESS"
    And in the UI, the request list shows the new request

  @AC_SIMPL-22684_AC7 @AC_SIMPL-23302_AC1 @AC_SIMPL-24271_AC1 @AC_SIMPL-261_AC1 @D14 @D3
  Scenario: The creation form asks only participant type, organisation and contact e-mail, with nothing prefilled
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1
    When in the UI, I open the new onboarding request creation page
    Then in the UI, I see the fields participant type, organisation name and organisation contact email
    And in the UI, first name, last name and e-mail of the applicant are not asked
    And in the UI, GET v1/user/onboardingData was not called
    And in the UI, the organisation name field is empty

  @AC_SIMPL-22684_AC9 @AC_SIMPL-31308_AC2
  Scenario: The submit button is enabled only when the mandatory fields are valid
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1 on the new onboarding request creation page
    Then in the UI, the "Submit" button is disabled
    When in the UI, I fill organisation "UI Org {RID}" and the flow participant type
    Then in the UI, the "Submit" button is disabled
    When in the UI, I fill contact e-mail "not-an-email"
    Then in the UI, the "Submit" button is disabled
    When in the UI, I fill contact e-mail "contact-{RID}@example.org"
    Then in the UI, the "Submit" button is enabled

  @AC_SIMPL-31308_AC1
  Scenario: The contact e-mail field is mandatory and explained by a tooltip
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1
    When in the UI, I open "/onboarding/application/create-onboarding-request"
    Then in the UI, I see the mandatory field "Organization contact email"
    And in the UI, its label tooltip starts with "This email will be used to contact your organisation once onboarded, and can differ from"

  @AC_SIMPL-23302_AC2 @D14
  Scenario: The applicant data of a created request comes from the account
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1 on the new onboarding request creation page
    When in the UI, I create a request for organisation "UI Org {RID}"
    Then in the UI, the detail page shows the applicant name and e-mail of the applicant1 account

  @AC_SIMPL-24286_AC1 @D33 @wip
  Scenario: Without any onboarding procedure template the creation page says it is not configured
    Given in the UI, no onboarding procedure template exists for any participant type
    And in the UI, I am logged in as applicant1
    When in the UI, I open the new onboarding request creation page
    Then in the UI, I see the message "The onboarding application has not been configured yet. Please try again later"
    And in the UI, the creation form is not shown

  @AC_SIMPL-24286_AC2 @AC_SIMPL-5698_AC1 @D21
  Scenario: The participant type list holds only types with a template
    Given the flow template is prepared
    And in the UI, I am logged in as applicant1
    When in the UI, I open the new onboarding request creation page
    Then in the UI, the participant type list holds exactly the participant types returned by GET /onboardingTemplates

  @AC_SIMPL-5698_AC2 @AC_SIMPL-5698_AC4 @D9
  Scenario: A request is created, filled with the template documents and submitted
    Given the flow template is prepared with documents A and B mandatory
    And in the UI, I am logged in as applicant1
    When in the UI, I create a request for organisation "UI Org {RID}" with the flow participant type
    Then in the UI, the detail page lists the documents of the flow template
    When in the UI, I upload "sample.pdf" to document A and "sample.png" to document B
    And in the UI, I submit the request and confirm
    Then in the UI, I see a confirmation that the request was submitted
    And in the UI, the request leaves the status "IN PROGRESS"

  @AC_SIMPL-5698_AC3 @AC_SIMPL-6284_AC2 @D9 @negative
  Scenario: A request without its mandatory documents cannot be submitted
    Given the flow template is prepared with documents A and B mandatory
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Submit" button is visible but disabled

  @AC_SIMPL-5698_AC5 @D21 @wip
  Scenario: A participant type whose template cannot be loaded halts the creation
    Given in the UI, the template of the chosen participant type cannot be loaded
    And in the UI, I am logged in as applicant1 on the new onboarding request creation page
    When in the UI, I select that participant type
    Then in the UI, I see the message "No onboarding procedure is defined for the selected participant type at the moment"
    And in the UI, I cannot submit the request

  @AC_SIMPL-263_AC1 @AC_SIMPL-263_AC2 @AC_SIMPL-263_AC3 @D28
  Scenario: An open request shows as in progress with its details
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open the request list as applicant1
    Then in the UI, request "R1" shows the status "IN PROGRESS"
    When in the UI, I open the details of request "R1"
    Then in the UI, I see the organisation, participant type, documents and status of request "R1"

  @AC_SIMPL-264_AC1 @AC_SIMPL-264_AC2 @AC_SIMPL-264_AC3 @D28
  Scenario: An approved request shows as approved with its details
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When in the UI, I open the request list as applicant1
    Then in the UI, request "R1" shows the status "APPROVED"
    When in the UI, I open the details of request "R1"
    Then in the UI, I see the organisation, participant type, documents and status of request "R1"

  @AC_SIMPL-266_AC1 @AC_SIMPL-266_AC2 @AC_SIMPL-266_AC3 @AC_SIMPL-4699_AC1 @AC_SIMPL-4699_AC2 @AC_SIMPL-4699_AC3 @AC_SIMPL-4637_AC4 @D28 @D25
  Scenario: A rejected request shows as rejected with the rejection cause
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 rejects request "R1" with cause "Missing <b>stamp</b> {RID}"
    When in the UI, I open the request list as applicant1
    Then in the UI, request "R1" shows the status "REJECTED"
    When in the UI, I open the details of request "R1"
    Then in the UI, I see a rejection cause section with the text "Missing <b>stamp</b> {RID}" shown as plain text

  @AC_SIMPL-4637_AC1 @D35 @D28
  Scenario: The summary page shows participant type, status, last update and all documents
    Given the flow template is prepared with documents A and B mandatory
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And applicant1 has uploaded "sample.png" to document B of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see the participant type, the status "IN REVIEW" and the last update date
    And in the UI, I see documents A and B and the requested document "X"
    And in the UI, no manager or authority user name is shown

  @AC_SIMPL-4637_AC5 @AC_SIMPL-4690_AC1 @AC_SIMPL-4690_AC2 @AC_SIMPL-4690_AC3 @AC_SIMPL-4690_AC4 @AC_SIMPL-4690_AC5 @D25 @D10
  Scenario: The applicant writes comments and sees them with author and time
    Given applicant1 has an onboarding request "R1"
    And in the UI, I open request "R1" as applicant1
    When in the UI, I write the comment "First note {RID}" and save it
    And in the UI, I write the comment "Second note {RID}" and save it
    Then in the UI, both comments are shown in order with their author and timestamp
    And in the UI, after reloading the page both comments are still shown

  @AC_SIMPL-6284_AC1 @D9 @D28
  Scenario: The applicant submits a complete request after confirming
    Given the flow template is prepared
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And applicant1 has uploaded "sample.png" to document B of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see the "Submit" button and the expiration date of the request
    When in the UI, I click "Submit"
    Then in the UI, I am asked to confirm
    When in the UI, I confirm
    Then in the UI, I see feedback that the request was submitted
    And in the UI, the detail page shows the new status of request "R1"

  @AC_SIMPL-6284_AC2 @D10
  Scenario: A request that is not in progress disables submit, comments and uploads
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Submit" button is visible but disabled
    And in the UI, the comment section is disabled
    And in the UI, the document upload is disabled

  @AC_SIMPL-4650_AC1 @AC_SIMPL-4650_AC2 @AC_SIMPL-13257_AC2 @D10 @D75
  Scenario: A requested document is listed with its MIME type and can be uploaded after the revision request
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    And notary1 requests a revision of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see the requested document "X" with its description and expected MIME type
    And in the UI, I see the badge "Additional documents requested" next to the status
    And in the UI, no waiting message is shown on document "X"
    And in the UI, I can upload a file to document "X"

  @AC_SIMPL-13257_AC1 @D10 @D75
  Scenario: A document requested during review shows that upload comes after the review
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, document "X" shows a message that I can upload it only after the review has completed

  @AC_SIMPL-4650_AC3 @D11 @negative
  Scenario: The upload offers only files of the expected MIME type
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open request "R1" as applicant1
    And in the UI, I choose a file for document A
    Then in the UI, the file picker accepts only "application/pdf"

  @AC_SIMPL-4650_AC4 @AC_SIMPL-4650_AC5 @D75
  Scenario: An uploaded document shows its date and name, and the badge goes when all requested slots are filled
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    And notary1 requests a revision of request "R1"
    When in the UI, I open request "R1" as applicant1
    And in the UI, I upload a file of the expected type to document "X"
    Then in the UI, document "X" shows the upload date and the file name
    And in the UI, the badge "Additional documents requested" is gone
    And in the UI, I can submit the request for review

  @AC_SIMPL-4650_AC6 @wip
  Scenario: A failing upload shows an error message
    Given in the UI, the upload call will fail
    And applicant1 has an onboarding request "R1"
    When in the UI, I upload a file of the expected type to document A of request "R1"
    Then in the UI, I see the error message "Error uploading file, try again"

  @AC_SIMPL-4653_AC1 @AC_SIMPL-4653_AC2 @AC_SIMPL-4653_AC3
  Scenario: The applicant downloads an attached document unchanged
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see a section with the attached documents
    When in the UI, I download document A
    Then in the UI, the downloaded file has the original format and the same bytes as "sample.pdf"

  @AC_SIMPL-18329_AC1 @D57 @D25
  Scenario: The applicant reads the application instructions of the template
    Given the flow template is prepared with application instructions "Bring the <i>statutes</i> {RID}"
    And applicant1 has an onboarding request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see the instructions "Bring the <i>statutes</i> {RID}" shown as plain text

  @AC_SIMPL-31476_AC1
  Scenario: The applicant sees the contact e-mail of the request
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open request "R1" as applicant1
    Then in the UI, I see the contact e-mail of request "R1" under the label "Organisation contact email"

  @AC_SIMPL-31018_AC1 @D13
  Scenario Outline: The delete button is enabled for an open request
    Given applicant1 has an onboarding request "R1" in status <status>
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Delete" button is enabled

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31018_AC2 @D13 @negative
  Scenario Outline: The delete button is disabled for a decided request
    Given applicant1 has an onboarding request "R1" in status <status>
    When in the UI, I open request "R1" as applicant1
    Then in the UI, the "Delete" button is disabled

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31018_AC3 @AC_SIMPL-31018_AC4 @D13
  Scenario: The applicant confirms the deletion and returns to the list
    Given applicant1 has an onboarding request "R1" for organisation "Del Org {RID}"
    When in the UI, I open request "R1" as applicant1
    And in the UI, I click "Delete"
    Then in the UI, a confirmation modal starts with "You are about to delete this onboarding request for the organisation Del Org {RID}."
    When in the UI, I confirm the deletion
    Then in the UI, I am on the onboarding request list page
    And request "R1" no longer exists

  @AC_SIMPL-31018_AC5 @D13
  Scenario: The applicant cancels the deletion
    Given applicant1 has an onboarding request "R1"
    When in the UI, I open request "R1" as applicant1
    And in the UI, I click "Delete"
    And in the UI, I cancel the modal
    Then in the UI, I am still on the detail page of request "R1"
    And request "R1" still exists
