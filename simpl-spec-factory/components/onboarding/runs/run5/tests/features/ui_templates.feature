@ui
Feature: UI for the template manager: onboarding procedure templates, document templates and template identity attributes
  Gherkin only. Step 60 adds the browser steps. The T2IAA_M user manager1 works on the template pages (D27).
  Value sets and UI labels follow the glossary: time units Hours, Days, Years (D12); document types
  'User Upload' and 'eIDAS document' (D24). eIDAS items depend on the UI switch EIDAS_ENABLED (D68).

  # ------------------------------------------------------------------ summary page (SIMPL-4746)

  @ui @AC_SIMPL-4746_AC1 @AC_SIMPL-4746_AC2 @AC_SIMPL-4746_AC5 @D33
  Scenario: The summary page has one tab per participant type and shows the procedure of the selected type
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the administration template list
    Then the page has the tabs "Consumer, Data Provider, Infrastructure Provider, Application Provider"
    When "manager1" opens the tab "Consumer"
    Then the tab shows the participant type name "Consumer"
    And the tab shows the documents "Statutes, Annex"

  @ui @AC_SIMPL-4746_AC3
  Scenario: The summary page offers editing of an existing procedure
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the administration template list
    And "manager1" opens the tab "Consumer"
    Then the page shows an enabled action to edit the procedure

  @ui @AC_SIMPL-4746_AC4 @AC_SIMPL-4747_AC1
  Scenario: A participant type without a procedure offers its creation
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the administration template list
    And "manager1" opens the tab "Infrastructure Provider"
    Then the page shows the button "Define Onboarding Procedure"
    And the standard "INFRASTRUCTURE_PROVIDER" template is restored after the scenario

  # ------------------------------------------------------------------ creating a template (SIMPL-4747, 9746, 18234, 8887)

  @ui @AC_SIMPL-4747_AC2 @AC_SIMPL-4747_AC3 @AC_SIMPL-4747_AC4 @AC_SIMPL-4747_AC5 @AC_SIMPL-4747_AC6 @AC_SIMPL-4747_AC7 @AC_SIMPL-8887_AC1 @AC_SIMPL-9746_AC1 @AC_SIMPL-9746_AC2 @AC_SIMPL-18234_AC1 @AC_SIMPL-18234_AC2 @D12 @D21 @D57
  Scenario: The manager creates a procedure with documents, a timeframe with unit and application instructions
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the administration template list
    And "manager1" opens the tab "Infrastructure Provider"
    And "manager1" clicks the button "Define Onboarding Procedure"
    Then the form has a mandatory time unit choice with the options "Hours, Days, Years"
    And the form has an optional multiline field "Application instructions"
    When "manager1" sets the expiration timeframe to "6" "Days"
    And "manager1" fills the application instructions with "Step one {RID}" and "Step two {RID}" on two lines
    And "manager1" adds a document with the name "Licence {RID}", the description "Business licence of the company" and the MIME type "application/pdf"
    Then every new document has a mandatory name field
    When "manager1" clicks the button "Save Changes"
    Then the page confirms that the procedure was saved
    And the tab "Infrastructure Provider" shows the document "Licence {RID}" with the description "Business licence of the company" and the MIME type "application/pdf"
    And the template for "INFRASTRUCTURE_PROVIDER" has the expiration timeframe 6 "DAY"
    And the template for "INFRASTRUCTURE_PROVIDER" has the application instructions "Step one {RID}\nStep two {RID}"
    And the standard "INFRASTRUCTURE_PROVIDER" template is restored after the scenario

  @ui @AC_SIMPL-8887_AC1 @negative
  Scenario: A document without a name cannot be saved
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER" in edit mode
    And "manager1" adds a document with the name "", the description "No name {RID}" and the MIME type "application/pdf"
    Then the name field of the new document shows a required-field error
    And the button "Save Changes" is disabled

  @ui @AC_SIMPL-9746_AC3 @D12
  Scenario: The detail page shows the timeframe with its unit
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"expirationTimeframe": 3, "expirationTimeframeTimeUnit": "YEAR"}
      """
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the detail page of the template for "CONSUMER"
    Then the page shows the expiration timeframe "3" with the unit "Years"

  # ------------------------------------------------------------------ updating a template (SIMPL-8887, 18234)

  @ui @AC_SIMPL-8887_AC2 @AC_SIMPL-8887_AC3
  Scenario: The manager renames a document template and sees the name in the list
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER" in edit mode
    And "manager1" changes the name of the document "Annex" to "Annex {RID}"
    And "manager1" clicks the button "Save Changes"
    Then the documents tab lists the names "Statutes, Annex {RID}"
    And the template for "CONSUMER" has a document template named "Annex {RID}"
    And the standard "CONSUMER" template is restored after the scenario

  @ui @AC_SIMPL-18234_AC3 @AC_SIMPL-18234_AC4 @AC_SIMPL-18234_AC6 @D57 @D25
  Scenario: The manager updates the application instructions and sees them on the detail page
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the update page of the template for "CONSUMER"
    Then the form has an optional multiline field "Application instructions"
    When "manager1" fills the application instructions with "Updated {RID}" and "Second line" on two lines
    And "manager1" clicks the button "Save Changes"
    And "manager1" opens the detail page of the template for "CONSUMER"
    Then the page shows the application instructions "Updated {RID}" and "Second line"
    And the template for "CONSUMER" has the application instructions "Updated {RID}\nSecond line"
    And the standard "CONSUMER" template is restored after the scenario

  @ui @AC_SIMPL-18234_AC5
  Scenario Outline: The <tab> tab of the update page warns to keep the instructions in line
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the update page of the template for "CONSUMER"
    And "manager1" opens the tab "<tab>"
    Then the page shows the text "Make sure the application instructions info accurately explains the required documents and rules defined in this section."

    Examples:
      | tab       |
      | Documents |
      | Rules     |

  @ui @AC_SIMPL-18911_AC1 @D21 @negative
  Scenario: A document template used by a rule cannot be deleted and the UI says why
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And the template has a presence check rule "P" on "Statutes" that is required and not for approval
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER" in edit mode
    And "manager1" tries to delete the document "Statutes"
    Then the page shows a message that the document cannot be deleted because it is linked to one or more validation rules
    And the template for "CONSUMER" has a document template named "Statutes"

  # ------------------------------------------------------------------ document types and the eIDAS document (SIMPL-20517, 20516)

  @ui @AC_SIMPL-20517_AC1 @D24
  Scenario: The "Add Documents" button opens a list with at least "User Upload"
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Documents"
    And "manager1" clicks the button "Add Documents"
    Then the dropdown list contains the item "User Upload"

  @ui @AC_SIMPL-20516_AC1 @AC_SIMPL-20516_AC2 @D24 @D68
  Scenario: With eIDAS enabled the manager adds an eIDAS document with prefilled values
    Given the UI runs with the eIDAS feature enabled
    And the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Documents"
    And "manager1" clicks the button "Add Documents"
    Then the dropdown list contains the item "eIDAS document"
    When "manager1" chooses the item "eIDAS document"
    Then the new document form has "Document Name" set to "eIDAS Document"
    And the new document form has "Document Description" set to "eIDAS Document. Upload your eID identity"
    And the new document form has the toggle "Mandatory" off
    And the new document form shows the read-only "Document Type" "eIDAS"

  @ui @AC_SIMPL-20516_AC3 @D21 @D24 @negative
  Scenario: Once an eIDAS document is saved the item is disabled with a message
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Documents"
    And "manager1" clicks the button "Add Documents"
    Then the item "eIDAS document" of the dropdown list is disabled
    And the page shows the text "Only one eIDAS document is allowed for each onboarding procedure template"

  @ui @AC_SIMPL-20516_AC4 @D68 @D24
  Scenario: With eIDAS disabled the eIDAS document item is not offered
    Given the UI runs with the eIDAS feature disabled
    And the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the documents tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Documents"
    And "manager1" clicks the button "Add Documents"
    Then the dropdown list does not contain the item "eIDAS document"

  @ui @wip @AC_SIMPL-20516_AC5 @AC_SIMPL-20250_AC9 @D68
  Scenario: The deployment guide names the eIDAS switch and says it is off by default
    # A documentation check, not a browser or API check: kept @wip, see coverage/ui.md.
    Given the deployment guide of the onboarding frontend
    When an administrator reads the configuration section
    Then the guide names the property "EIDAS_ENABLED" that switches the eIDAS login feature
    And the guide states that the feature is disabled by default

  # ------------------------------------------------------------------ template identity attributes (SIMPL-8227)

  @ui @AC_SIMPL-8227_AC1 @AC_SIMPL-8227_AC2 @D17
  Scenario: A new template has an empty identity attribute list with "Edit Attributes" and "Add Attribute"
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the Identity Attributes tab of the template for "CONSUMER"
    Then the identity attribute list is empty
    And the button "Edit Attributes" is enabled
    When "manager1" clicks the button "Edit Attributes"
    Then the identity attribute list is empty
    And the button "Add Attribute" is enabled

  @ui @AC_SIMPL-8227_AC3 @AC_SIMPL-8227_AC4 @D17
  Scenario: The manager picks attributes from the data space catalogue in a pop-up and saves them
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the Identity Attributes tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Attributes"
    And "manager1" clicks the button "Add Attribute"
    Then the pop-up lists "ONB_TEST_ALPHA, ONB_TEST_BETA, ONB_TEST_GAMMA, ONB_TEST_DELTA"
    When "manager1" selects "ONB_TEST_BETA, ONB_TEST_GAMMA" in the pop-up and adds them
    Then the pop-up is closed
    When "manager1" clicks the button "SAVE"
    Then the identity attributes of the template for "CONSUMER" are "ONB_TEST_BETA, ONB_TEST_GAMMA"

  @ui @AC_SIMPL-8227_AC5 @D17
  Scenario: Removing an attribute with the trash icon and saving unlinks it and returns to read-only
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI
    When "manager1" opens the Identity Attributes tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Attributes"
    And "manager1" clicks the trash icon of the identity attribute "ONB_TEST_ALPHA"
    And "manager1" clicks the button "SAVE"
    Then the identity attributes of the template for "CONSUMER" are ""
    And the button "Edit Attributes" is enabled
    And the standard "CONSUMER" template is restored after the scenario
