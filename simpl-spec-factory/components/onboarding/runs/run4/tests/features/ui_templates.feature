@ui
Feature: UI pages of the T2IAA_M user for onboarding procedure templates
  Browser scenarios for the template summary, template creation and editing, document templates, identity
  attributes and validation rules. The eIDAS document and eIDAS rule items depend on the eIDAS switch of the UI,
  read at container start (D68); the off case runs on EIDAS_OFF_UI_URL. Template rules follow D21, D24 and D52.

  @AC_SIMPL-4746_AC1 @AC_SIMPL-4746_AC2 @AC_SIMPL-4746_AC5 @D33
  Scenario: The summary page has one tab per participant type with its procedure
    Given the flow template is prepared
    And in the UI, I am logged in as manager1
    When in the UI, I open the onboarding procedure templates page
    Then in the UI, I see one tab for each of the four participant types
    When in the UI, I click the tab of the flow participant type
    Then in the UI, I see the participant type name and the document templates of the flow template

  @AC_SIMPL-4746_AC3 @AC_SIMPL-4746_AC4 @AC_SIMPL-4747_AC1
  Scenario: The summary page offers editing for a defined procedure and creation for a missing one
    Given the flow template is prepared
    And no scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the tab of the flow participant type
    Then in the UI, I see an edit button
    When in the UI, I open the tab of the scratch participant type
    Then in the UI, I see the button "Define Onboarding Procedure"

  @AC_SIMPL-4747_AC2 @AC_SIMPL-4747_AC3 @AC_SIMPL-4747_AC4 @AC_SIMPL-4747_AC5 @AC_SIMPL-4747_AC6 @AC_SIMPL-4747_AC7 @AC_SIMPL-8887_AC1 @AC_SIMPL-9746_AC1 @AC_SIMPL-9746_AC2 @D12 @D21
  Scenario: The manager creates a procedure with documents, MIME types and a timeframe
    Given no scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I click "Define Onboarding Procedure" on the tab of the scratch participant type
    Then in the UI, I see a mandatory time unit select with the units HOUR and DAY
    When in the UI, I set the expiration timeframe to 3 DAY
    And in the UI, I add a document template with name "Licence {RID}", description "Business licence" and MIME type "application/pdf"
    And in the UI, I add a document template with name "Id {RID}", description "Proof of identity" and MIME type "image/png"
    And in the UI, I save the procedure
    Then in the UI, the tab of the scratch participant type shows both documents with description and MIME type
    And in the UI, the procedure shows the expiration timeframe 3 DAY

  @AC_SIMPL-9746_AC3 @D12
  Scenario: The detail page shows the timeframe with its unit
    Given the flow template is prepared with expiration timeframe 7 DAY
    And in the UI, I am logged in as manager1
    When in the UI, I open the procedure details of the flow participant type
    Then in the UI, I see the expiration timeframe 7 with the unit DAY

  @AC_SIMPL-8887_AC2 @AC_SIMPL-8887_AC3
  Scenario: The manager renames a document template and the list shows the names
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the documents tab of the scratch template and click "Edit Documents"
    Then in the UI, every document template has a mandatory name field
    When in the UI, I change the name of document A to "Renamed {RID}" and save
    Then in the UI, the document list shows the name "Renamed {RID}"

  @AC_SIMPL-8887_AC1 @negative
  Scenario: A document template without a name cannot be saved
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the documents tab of the scratch template and click "Edit Documents"
    And in the UI, I add a document template without a name
    Then in the UI, the save button is disabled

  @AC_SIMPL-18234_AC1 @AC_SIMPL-18234_AC2 @D57 @D25
  Scenario: The manager saves multiline application instructions on a new procedure
    Given no scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I click "Define Onboarding Procedure" on the tab of the scratch participant type
    Then in the UI, I see an optional multiline field for application instructions
    When in the UI, I fill the instructions "Line one {RID}" and "Line two" on two lines, add a document template and save
    Then in the UI, the procedure shows both instruction lines

  @AC_SIMPL-18234_AC3 @AC_SIMPL-18234_AC4 @AC_SIMPL-18234_AC6 @D57
  Scenario: The manager updates the application instructions and reads them on the detail page
    Given the flow template is prepared with application instructions "Old {RID}"
    And in the UI, I am logged in as manager1
    When in the UI, I open the update page of the flow template
    Then in the UI, I see an optional multiline field with the instructions "Old {RID}"
    When in the UI, I replace the instructions with "New {RID}" and save
    Then in the UI, the detail page of the flow template shows the instructions "New {RID}"

  @AC_SIMPL-18234_AC5
  Scenario: The documents and rules tabs warn to keep the instructions in line
    Given the flow template is prepared
    And in the UI, I am logged in as manager1
    When in the UI, I open the update page of the flow template and the documents tab
    Then in the UI, I see the warning "Make sure the application instructions info accurately explains the required documents and rules defined in this"
    When in the UI, I open the rules tab
    Then in the UI, I see the same warning

  @AC_SIMPL-18911_AC1 @D21 @negative
  Scenario: A document template used by a rule cannot be deleted
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And in the UI, I am logged in as manager1
    When in the UI, I try to delete document A of the scratch template
    Then in the UI, I see a message that the document cannot be deleted because it is linked to one or more validation rules

  @AC_SIMPL-20517_AC1
  Scenario: The add documents list offers the default item User Upload
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I click "Edit Documents" and "Add Documents" on the scratch template
    Then in the UI, the list contains "User Upload"

  @AC_SIMPL-20516_AC1 @AC_SIMPL-20516_AC2 @D24 @D68
  Scenario: With eIDAS enabled the manager adds an eIDAS document template
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I click "Edit Documents" and "Add Documents" on the scratch template
    Then in the UI, the list contains "eIDAS document"
    When in the UI, I click "eIDAS document"
    Then in the UI, I see a document template creation form for the eIDAS document

  @AC_SIMPL-20516_AC3 @D21 @D24
  Scenario: A second eIDAS document template is not offered
    Given a scratch template with an eIDAS document template exists
    And in the UI, I am logged in as manager1
    When in the UI, I click "Edit Documents" and "Add Documents" on the scratch template
    Then in the UI, the item "eIDAS Document" is disabled
    And in the UI, I see the message "Only one eIDAS document is allowed for each onboarding procedure template"

  @AC_SIMPL-20516_AC4 @D24 @D68
  Scenario: With eIDAS disabled the eIDAS document item is not offered
    Given in the UI, I am logged in as manager1 on the eIDAS-off UI
    When in the UI, I click "Edit Documents" and "Add Documents" on a template
    Then in the UI, the list does not contain "eIDAS document"

  @AC_SIMPL-20516_AC5 @AC_SIMPL-20250_AC9 @D68 @wip
  Scenario: The deployment documentation names the eIDAS switch and its default
    Given in the UI, I read the deployment documentation of the onboarding frontend
    Then in the UI, I see the property that enables or disables the eIDAS login
    And in the UI, I see that the feature is disabled by default

  @AC_SIMPL-20250_AC1 @AC_SIMPL-20250_AC3 @D24 @D68
  Scenario: With an eIDAS document template the eIDAS rule item is offered and clickable
    Given a scratch template with an eIDAS document template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template and click "Edit Rules" and "Add Rules"
    Then in the UI, the list contains "eIDAS rule" and it is clickable

  @AC_SIMPL-20250_AC2 @D24 @negative
  Scenario: Without an eIDAS document template the eIDAS rule item is not clickable
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template and click "Edit Rules" and "Add Rules"
    Then in the UI, the item "eIDAS rule" is not clickable
    And in the UI, I see the message "Please create an eIDAS document template to enable eIDAS rules"

  @AC_SIMPL-20250_AC4 @D24
  Scenario: The eIDAS rule form has the eIDAS fields
    Given a scratch template with an eIDAS document template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new eIDAS rule on the scratch template
    Then in the UI, the form has rule name, description, document prefilled with the eIDAS document, valid from and valid to
    And in the UI, the form has "Applicable To" with "Natural Person" and "Legal Person"
    And in the UI, the form has an "eIDAS Attribute" list filtered by the chosen person type
    And in the UI, the form has a "Condition" list with "IS PRESENT" and "CONTAINS"
    And in the UI, the "Value" field is enabled and required only for "CONTAINS"
    And in the UI, the form has the checkboxes enabled, Autoapprove and Required

  @AC_SIMPL-20250_AC5 @AC_SIMPL-20250_AC7 @D24
  Scenario: A complete eIDAS rule enables saving and is saved
    Given a scratch template with an eIDAS document template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new eIDAS rule on the scratch template
    And in the UI, I fill all required fields with valid data and condition "IS PRESENT"
    Then in the UI, the "Save Changes" button is enabled
    When in the UI, I click "Save Changes"
    Then in the UI, the rules tab lists the new eIDAS rule after a reload

  @AC_SIMPL-20250_AC6 @D24
  Scenario: An existing eIDAS rule can be updated
    Given a scratch template with an eIDAS document template exists
    And in the UI, the scratch template has an eIDAS rule "E1 {RID}"
    And in the UI, I am logged in as manager1
    When in the UI, I edit the rules and change the description of "E1 {RID}"
    Then in the UI, the "Save Changes" button is enabled
    When in the UI, I click "Save Changes"
    Then in the UI, the rule shows the new description after a reload

  @AC_SIMPL-20250_AC8 @D24 @D68
  Scenario: With eIDAS disabled the eIDAS rule item is not offered
    Given in the UI, I am logged in as manager1 on the eIDAS-off UI
    When in the UI, I open the rules tab of a template and click "Edit Rules" and "Add Rules"
    Then in the UI, the list does not contain "eIDAS rule"

  @AC_SIMPL-7923_AC1 @AC_SIMPL-10511_AC1
  Scenario: A template without rules says that no rules have been created
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template
    Then in the UI, I see the message "No rules have been created"
    And in the UI, I see the button "Edit Rules"

  @AC_SIMPL-7923_AC2 @AC_SIMPL-10511_AC2 @AC_SIMPL-8500_AC1 @AC_SIMPL-8500_AC2
  Scenario: The rules tab lists existing rules and expands a composite rule
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document | validator | children |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |           |          |
      | C1   | DOCUMENT_CONTENT_CHECK  | A        | success   |          |
      | K1   | COMPOSITE               |          |           | A,B      |
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template
    Then in the UI, I see the rules P1, C1 and K1
    When in the UI, I click the title of the composite rule K1
    Then in the UI, I see the detail of K1 with its two child rules

  @AC_SIMPL-7923_AC3 @AC_SIMPL-10511_AC3 @negative
  Scenario: A template without document templates says that no rules can be created
    Given in the UI, a template without document templates exists
    And in the UI, I am logged in as manager1
    When in the UI, I open its rules tab
    Then in the UI, I see a message that no rules can be created without documents

  @AC_SIMPL-7923_AC4 @AC_SIMPL-7923_AC5 @AC_SIMPL-10511_AC4 @AC_SIMPL-10511_AC5
  Scenario: The edit mode offers creating each rule type
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template
    Then in the UI, I see the button "Edit Rules"
    When in the UI, I click "Edit Rules"
    Then in the UI, I can create a content check rule, a presence check rule and a composite rule

  @AC_SIMPL-7923_AC6 @D22
  Scenario: The content check form has the validator endpoint
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new content check rule on the scratch template
    Then in the UI, the form has rule name, description, document template, enabled, required, autoapprove and the validation service endpoint

  @AC_SIMPL-10511_AC6
  Scenario: The presence check form has no endpoint
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new presence check rule on the scratch template
    Then in the UI, the form has rule name, description, document template, enabled, required and autoapprove
    And in the UI, the form has no validation service endpoint

  @AC_SIMPL-8500_AC12
  Scenario: The composite form has the heading fields
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new composite rule on the scratch template
    Then in the UI, the form has rule name, description, enabled, required and autoapprove

  @AC_SIMPL-7923_AC7 @AC_SIMPL-10511_AC7 @AC_SIMPL-8500_AC3
  Scenario: Editing a rule allows every field except the type
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template and click "Edit Rules"
    Then in the UI, I can change the name, description, flags and document of P1
    And in the UI, the type of P1 cannot be changed

  @AC_SIMPL-7923_AC8 @AC_SIMPL-10511_AC8 @AC_SIMPL-8500_AC11 @D52
  Scenario: Save changes updates existing rules and creates new ones
    Given a scratch template exists
    And the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the scratch template and click "Edit Rules"
    And in the UI, I change the description of P1 and add a presence check rule "P2 {RID}" on document B
    And in the UI, I click "Save Changes"
    Then in the UI, the rules tab is read only again and shows P1 with the new description and "P2 {RID}"

  @AC_SIMPL-8500_AC4 @AC_SIMPL-8500_AC5 @AC_SIMPL-8500_AC6 @manual
  Scenario: Child rules of a composite rule are edited, added and removed after a confirmation
    Given a scratch template exists
    And the scratch template has rules:
      | name | type      | children |
      | K1   | COMPOSITE | A,B      |
    And in the UI, I am logged in as manager1
    When in the UI, I edit composite rule K1 and click the edit icon of its first child
    Then in the UI, the child is in edit mode and the side menu highlights it
    When in the UI, I click "add child rule"
    Then in the UI, I can choose a child of type PRESENCE, CONTENT or COMPOSITE
    When in the UI, I click the trash icon of a child
    Then in the UI, I am asked to confirm the removal

  @AC_SIMPL-8500_AC7 @AC_SIMPL-8500_AC8 @AC_SIMPL-8500_AC9 @negative @manual
  Scenario Outline: An invalid child or composite rule is highlighted and blocks saving
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I start a new composite rule on the scratch template
    And in the UI, I make <problem>
    Then in the UI, the error is highlighted
    And in the UI, the "Save Changes" button is disabled

    Examples:
      | problem                                              |
      | a presence check child without a document template   |
      | a content check child without a validation endpoint  |
      | a nested composite child with only one child rule    |
      | a composite rule with a validity end before its start |

  @AC_SIMPL-8500_AC10 @wip
  Scenario: No child can be added at the maximum nesting level
    Given in the UI, the configured maximum nesting level of composite rules is known
    And in the UI, I am editing a composite rule nested to that level
    Then in the UI, I cannot add a child rule

  @AC_SIMPL-24262_AC1 @D21
  Scenario: A rule used by a request is deleted after a confirmation
    Given the flow template is prepared with rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And in the UI, I am logged in as manager1
    When in the UI, I open the rules tab of the flow template in edit mode and click the trash icon of P1
    Then in the UI, I am asked to confirm the deletion
    When in the UI, I confirm
    Then in the UI, P1 is no longer listed

  @AC_SIMPL-8227_AC1 @AC_SIMPL-8227_AC2 @D17
  Scenario: A new template has an empty identity attribute list with edit and add buttons
    Given a scratch template exists
    And in the UI, I am logged in as manager1
    When in the UI, I open the identity attributes tab of the scratch template
    Then in the UI, the list is empty and I see the button "Edit Attributes"
    When in the UI, I click "Edit Attributes"
    Then in the UI, I see the button "Add Attribute"

  @AC_SIMPL-8227_AC3 @AC_SIMPL-8227_AC4 @D17
  Scenario: The manager adds identity attributes from the data space list
    Given a scratch template exists
    And the identity attribute codes are known
    And in the UI, I am logged in as manager1
    When in the UI, I open the identity attributes tab of the scratch template and click "Edit Attributes" and "Add Attribute"
    Then in the UI, a popup lists the identity attributes of the data space
    When in the UI, I select two attributes, click add and click "Save"
    Then in the UI, the template shows the two attributes after a reload

  @AC_SIMPL-8227_AC5 @D17
  Scenario: The manager removes an identity attribute and the section returns to read only
    Given the flow template is prepared with 2 identity attributes
    And in the UI, I am logged in as manager1
    When in the UI, I open the identity attributes tab of the flow template in edit mode
    And in the UI, I click the trash icon of one attribute and click "Save"
    Then in the UI, the template shows 1 identity attribute
    And in the UI, I see the button "Edit Attributes"
