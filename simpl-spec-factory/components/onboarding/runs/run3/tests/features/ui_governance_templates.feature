@ui @ui-governance
Feature: Governance UI: the T2IAA_M template manager manages onboarding procedure templates
  One onboarding procedure template per participant type (D21), shown in a tab per participant
  type with the labels of D33. Document templates have a name, a description, a mandatory flag,
  a managed MIME type and a document type shown as 'User Upload' or 'eIDAS document' (D24).
  The expiration timeframe is a number with the unit Hours, Days or Years (D12). Application
  instructions are optional plain text (D25, D57).

  # ---- summary page -------------------------------------------------------------------

  @AC_SIMPL-4746_AC1 @AC_SIMPL-4746_AC5 @D33 @D21
  Scenario: The summary page has one tab per participant type
    Given manager1 is logged in to the dashboard
    When manager1 opens the template management dashboard
    Then the dashboard shows the template page tabs "Consumer, Data Provider, Infrastructure Provider, Application Provider"

  @AC_SIMPL-4746_AC2 @AC_SIMPL-4746_AC5 @D21
  Scenario: A tab shows the template of its participant type with the documents to submit
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"documents": [{"name": "Statutes", "description": "Company statutes {RID}", "mandatory": true, "mime": "application/pdf"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    When on the template page the user opens the tab "Data Provider"
    Then the template page shows the document template "Statutes" with description "Company statutes {RID}" and MIME type "application/pdf"

  @AC_SIMPL-4746_AC3 @D21
  Scenario: The summary page offers editing of an existing template
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    When on the template page the user opens the tab "Consumer"
    Then the template page offers to edit the template

  @AC_SIMPL-4746_AC4 @AC_SIMPL-4747_AC1 @D21
  Scenario: A participant type without a template offers the creation interface
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    When on the template page the user opens the tab "Application Provider"
    Then the template page offers to create a template

  @D21 @negative
  Scenario: A participant type that already has a template offers no second creation
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    When on the template page the user opens the tab "Consumer"
    Then the template page does not offer to create a template

  # ---- creation -----------------------------------------------------------------------

  @AC_SIMPL-4747_AC2 @AC_SIMPL-4747_AC3 @AC_SIMPL-4747_AC4 @AC_SIMPL-8887_AC1 @D11
  Scenario: The creation form defines documents with name, description and a managed MIME type
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user starts creating a template
    And on the template page the user adds a document template
    Then the template page document form has the required field "Name"
    And the template page document form has the field "Description"
    And the template page document form offers the managed MIME types including "application/pdf, image/jpeg"

  @AC_SIMPL-8887_AC1 @D65 @negative
  Scenario: A document template cannot be saved without a name
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user starts creating a template
    And on the template page the user adds a document template without a name
    Then the template page does not let the changes be saved

  @AC_SIMPL-4747_AC5 @AC_SIMPL-4747_AC6 @AC_SIMPL-4747_AC7 @AC_SIMPL-9746_AC2 @D21 @D12
  Scenario: The manager creates a template and sees it under its participant type tab
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user creates a template with expiration timeframe 30 "Days" and the mandatory document "Licence {RID}" described "Business licence {RID}" of MIME type "application/pdf"
    Then the template page shows the document template "Licence {RID}" with description "Business licence {RID}" and MIME type "application/pdf"
    And the template list holds a template for "APPLICATION_PROVIDER" with expiration timeframe 30 "DAY" for the template page

  @AC_SIMPL-9746_AC1 @D12
  Scenario: Defining a template asks for a mandatory time unit
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user clicks "Define Onboarding Procedure"
    Then the template page has a required time unit field offering "Hours, Days, Years"

  @D12 @negative
  Scenario Outline: The expiration timeframe must be a whole number from 1 to 1000
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user clicks "Define Onboarding Procedure"
    And on the template page the user enters the expiration timeframe "<value>"
    # D12 fixes the range, not how the field shows it: a clamping input is also correct (review SR-33)
    Then the template page never saves a template with the expiration timeframe "<value>" for "APPLICATION_PROVIDER"

    Examples:
      | value |
      | 0     |
      | 1001  |
      | 2.5   |

  @AC_SIMPL-9746_AC3 @D12
  Scenario: The template details show the timeframe with its unit
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"timeframe": [12, "HOUR"]}
      """
    And manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the template page shows the expiration timeframe "12" with the unit "Hours"

  # ---- document templates -------------------------------------------------------------

  @AC_SIMPL-8887_AC2
  Scenario: The manager renames a document template
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user renames the document template "Statutes" to "Articles {RID}" and saves
    Then the template page shows the document template "Articles {RID}"
    And the template page does not show the document template "Statutes"

  @AC_SIMPL-8887_AC3
  Scenario: The document list shows the name of every document template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "Logo", "mandatory": false, "mime": "image/png"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Documents"
    Then the template page shows the document template "Statutes"
    And the template page shows the document template "Logo"

  @AC_SIMPL-20517_AC1 @D24
  Scenario: The Add Documents list offers at least 'User Upload'
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user clicks "Edit Documents" and then "Add Documents"
    Then the template page Add Documents list offers "User Upload"

  @AC_SIMPL-18911_AC1 @D21 @D5 @negative
  Scenario: A document template used by a rule cannot be deleted
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user deletes the document template "Statutes" and saves
    Then the template page says that the document cannot be deleted because it is linked to one or more validation rules
    And the template page shows the document template "Statutes"

  # ---- eIDAS document template (D24, D68) ---------------------------------------------

  @AC_SIMPL-20516_AC1 @D24 @D68
  Scenario: With eIDAS enabled the Add Documents list offers 'eIDAS document'
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user clicks "Edit Documents" and then "Add Documents"
    Then the template page Add Documents list offers "eIDAS document"

  @AC_SIMPL-20516_AC2 @D24
  Scenario: The eIDAS document form is prefilled
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    And on the template page the user clicks "Edit Documents" and then "Add Documents"
    When on the template page the user picks "eIDAS document" in the Add Documents list
    Then the template page document form field "Document Name" holds "eIDAS Document"
    And the template page document form field "Document Description" holds "eIDAS Document. Upload your eID identity"
    And the template page document form toggle "Mandatory" is off
    And the template page document form field "Document Type" is read-only and holds "eIDAS document"

  @AC_SIMPL-20516_AC3 @D21 @D24 @negative
  Scenario: Only one eIDAS document per template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user clicks "Edit Documents" and then "Add Documents"
    Then the template page Add Documents item "eIDAS document" is disabled
    And the template page shows "Only one eIDAS document is allowed for each onboarding procedure template" below the "eIDAS document" item

  @AC_SIMPL-20516_AC4 @D24 @D68 @eidas-off
  Scenario: With eIDAS disabled the Add Documents list has no 'eIDAS document'
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard of the eIDAS-off deployment
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Documents"
    When on the template page the user clicks "Edit Documents" and then "Add Documents"
    Then the template page Add Documents list does not offer "eIDAS document"
    And the template page Add Documents list offers "User Upload"

  @AC_SIMPL-20516_AC5 @D68 @wip
  Scenario: The deployment documentation names the eIDAS switch and its default
    Given the deployment documentation of the onboarding UI is read for the template page
    Then the template page documentation names the property ONBOARDING_EIDAS_ENABLED and its default

  # ---- identity attributes of the template (D17, D73) ---------------------------------

  @AC_SIMPL-8227_AC1 @D17
  Scenario: A new template without identity attributes shows an empty list and an Edit Attributes button
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Identity Attributes"
    Then the template page identity attribute list is empty
    And on the template page the button "Edit Attributes" is enabled

  @AC_SIMPL-8227_AC2 @D17
  Scenario: Edit mode shows the Add Attribute button
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    When on the template page the user clicks "Edit Attributes"
    Then the template page identity attribute list is empty
    And on the template page the button "Add Attribute" is enabled

  @AC_SIMPL-8227_AC3 @D17 @D73
  Scenario: The Add Attribute pop-up offers the data space identity attributes
    Given I save identity attribute code number 1 as "IA1"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    And on the template page the user clicks "Edit Attributes"
    When on the template page the user clicks "Add Attribute"
    Then the template page pop-up lists the item "{IA1}"

  @AC_SIMPL-8227_AC4 @D17 @D73
  Scenario: Selected attributes are added and saved on the template
    Given I save identity attribute code number 1 as "IA1"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    And on the template page the user clicks "Edit Attributes"
    And on the template page the user clicks "Add Attribute"
    When on the template page the user selects "{IA1}" in the pop-up and adds it
    And on the template page the user clicks "Save"
    Then the template page identity attribute list shows "{IA1}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA1}"

  @AC_SIMPL-8227_AC5 @D17
  Scenario: Removing an attribute and saving unlinks it and returns to the read-only view
    Given I save identity attribute code number 1 as "IA1"
    And I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}", "{IA2}"]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Identity Attributes"
    And on the template page the user clicks "Edit Attributes"
    When on the template page the user clicks the trash icon of "{IA2}"
    And on the template page the user clicks "Save"
    Then the template page identity attribute list does not show "{IA2}"
    And on the template page the button "Edit Attributes" is enabled
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has no item with "code" equal to "{IA2}"

  # ---- application instructions (D25, D57) --------------------------------------------

  @AC_SIMPL-18234_AC1 @D25 @D16
  Scenario: The creation page has an optional multiline instructions field
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user starts creating a template
    Then the template page has an optional multiline field "Application instructions"

  @AC_SIMPL-18234_AC2 @D25
  Scenario: A template is created with multiline application instructions
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template management dashboard
    And on the template page the user opens the tab "Application Provider"
    When on the template page the user creates a template with the application instructions "Line one {RID}" and "Line two"
    Then the template list holds a template for "APPLICATION_PROVIDER" whose instructions contain "Line one {RID}" for the template page

  @AC_SIMPL-18234_AC3 @AC_SIMPL-18234_AC4 @D25
  Scenario: The update page changes the application instructions
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Old instructions {RID}"}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user edits the template
    Then the template page has an optional multiline field "Application instructions"
    When on the template page the user replaces the application instructions with "New instructions {RID}" and saves
    Then the template page shows the application instructions "New instructions {RID}"

  @AC_SIMPL-18234_AC5
  Scenario Outline: The documents and rules tabs warn to keep the instructions accurate
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user edits the template
    And on the template page the user opens the tab "<tab>"
    Then the template page shows the warning "Make sure the application instructions info accurately explains the required documents and rules defined in this section."

    Examples:
      | tab       |
      | Documents |
      | Rules     |

  @AC_SIMPL-18234_AC6 @D25
  Scenario: The detail page shows filled application instructions as text
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Send <b>signed</b> statutes {RID}"}
      """
    And manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the template page shows the application instructions "Send <b>signed</b> statutes {RID}" as literal text

  @D57
  Scenario: Whitespace-only instructions are not shown
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "   "}
      """
    And manager1 is logged in to the dashboard
    When manager1 opens the template page for "CONSUMER"
    Then the template page shows no application instructions
