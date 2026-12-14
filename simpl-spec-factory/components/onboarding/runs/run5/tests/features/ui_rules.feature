@ui
Feature: UI for the template manager: validation rules (presence, content, composite, eIDAS)
  Gherkin only. Step 60 adds the browser steps. Rule types and labels follow the glossary (D8, D24).
  A composite rule needs at least two children (D8 as built; no maximum of 10 and no depth limit in
  the build, so the 'configured maximum' of SIMPL-8500/AC10 is a UI setting). The 'validation interval'
  is validSince and validTo (D8). eIDAS items depend on the UI switch EIDAS_ENABLED (D68).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "manager1" is logged in to the onboarding UI

  # ------------------------------------------------------------------ rules tab, read-only (SIMPL-7923, 10511, 8500)

  @ui @AC_SIMPL-7923_AC1 @AC_SIMPL-10511_AC1
  Scenario: Without rules the Rules tab says "No rules have been created"
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    Then the page shows the text "No rules have been created"

  @ui @AC_SIMPL-7923_AC2 @AC_SIMPL-10511_AC2
  Scenario: With rules the Rules tab lists them
    Given the template has a presence check rule "P {RID}" on "Statutes" that is required and not for approval
    And the template has a rule "C {RID}"
      """
      {"type": "content", "document": "Annex", "uri": "{VALIDATION:ok}"}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    Then the rule list shows "P {RID}, C {RID}"

  @ui @AC_SIMPL-7923_AC3 @AC_SIMPL-10511_AC3 @negative
  Scenario: Without document templates the Rules tab says no rules can be created
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documentTemplates": []}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    Then the page shows a message that no rules can be created without documents
    And the page does not show the button "Edit Rules"

  @ui @AC_SIMPL-7923_AC4 @AC_SIMPL-10511_AC4
  Scenario: With a document template the Rules tab shows "Edit Rules"
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    Then the button "Edit Rules" is enabled

  @ui @AC_SIMPL-8500_AC1 @AC_SIMPL-8500_AC2 @D8
  Scenario: A composite rule can be expanded and previewed with its children
    Given the template has a rule "COMP {RID}"
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes", "name": "Child A {RID}"},
        {"type": "presence", "document": "Annex", "name": "Child B {RID}", "required": false}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" expands the rule "COMP {RID}"
    Then the rule "COMP {RID}" shows the children "Child A {RID}, Child B {RID}"
    When "manager1" clicks the preview title of the rule "COMP {RID}"
    Then the preview of "COMP {RID}" shows its details and the children "Child A {RID}, Child B {RID}"

  # ------------------------------------------------------------------ creating presence and content rules (SIMPL-7923, 10511)

  @ui @AC_SIMPL-10511_AC5 @AC_SIMPL-10511_AC6 @AC_SIMPL-10511_AC8 @D8
  Scenario: The manager creates a presence check rule with all its fields
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    Then the page offers to create a rule of type "Presence check"
    When "manager1" starts a new rule of type "Presence check"
    Then the rule form has the fields "rule name, rule description, document template, enabled, required, autoapprove"
    When "manager1" fills the rule form with the name "P {RID}", the description "Statutes present" and the document "Statutes"
    And "manager1" clicks the button "Save Changes"
    Then the rule list shows "P {RID}"
    And the template has a rule named "P {RID}" of type "DOCUMENT_PRESENCE_CHECK"

  @ui @AC_SIMPL-7923_AC5 @AC_SIMPL-7923_AC6 @AC_SIMPL-7923_AC8 @D8 @D22
  Scenario: The manager creates a content check rule with the endpoint of the validation service
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    Then the page offers to create a rule of type "Content check"
    When "manager1" starts a new rule of type "Content check"
    Then the rule form has the fields "rule name, rule description, document template, enabled, required, autoapprove, validation service endpoint"
    When "manager1" fills the rule form with the name "C {RID}", the description "Statutes valid" and the document "Statutes"
    And "manager1" fills the validation service endpoint with "{VALIDATION:ok}"
    And "manager1" clicks the button "Save Changes"
    Then the rule list shows "C {RID}"
    And the template has a rule named "C {RID}" of type "DOCUMENT_CONTENT_CHECK"

  @ui @AC_SIMPL-7923_AC7 @AC_SIMPL-10511_AC7 @AC_SIMPL-7923_AC8 @AC_SIMPL-10511_AC8 @D52
  Scenario Outline: Editing a <kind> rule allows every field but the type, and saving updates it
    Given the template has a rule "<name>"
      """
      <rule>
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    Then the form of the rule "<name>" has every field editable except the rule type
    When "manager1" changes the description of the rule "<name>" to "Changed {RID}"
    And "manager1" clicks the button "Save Changes"
    Then the template has a rule named "<name>" with the description "Changed {RID}"

    Examples:
      | kind     | name      | rule                                                                 |
      | presence | P {RID}   | {"type": "presence", "document": "Statutes"}                         |
      | content  | C {RID}   | {"type": "content", "document": "Statutes", "uri": "{VALIDATION:ok}"} |

  # ------------------------------------------------------------------ composite rules (SIMPL-8500)

  @ui @AC_SIMPL-8500_AC12 @AC_SIMPL-8500_AC5 @AC_SIMPL-8500_AC11 @D8
  Scenario: The manager creates a composite rule with two children and saves it
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" starts a new rule of type "Composite"
    Then the rule form has the fields "rule name, rule description, enabled, required, autoapprove"
    When "manager1" fills the rule form with the name "COMP {RID}" and the description "Both documents"
    And "manager1" clicks the action to add a child rule
    Then the child rule types offered are "Presence check, Content check, Composite"
    When "manager1" adds a child rule of type "Presence check" named "Child A {RID}" on "Statutes"
    And "manager1" adds a child rule of type "Presence check" named "Child B {RID}" on "Annex"
    And "manager1" clicks the button "Save Changes"
    Then the Rules tab is read-only again
    And the template has a rule named "COMP {RID}" of type "COMPOSITE" with 2 children

  @ui @AC_SIMPL-8500_AC3 @AC_SIMPL-8500_AC4 @AC_SIMPL-8500_AC6 @D8
  Scenario: Editing a composite rule: heading fields, child edit with highlight, and child removal with confirmation
    Given the template has a rule "COMP {RID}"
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes", "name": "Child A {RID}"},
        {"type": "presence", "document": "Annex", "name": "Child B {RID}"},
        {"type": "presence", "document": "Annex", "name": "Child C {RID}"}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    Then the heading of "COMP {RID}" has editable fields "rule name, rule description, enabled, required, autoapprove"
    When "manager1" clicks the edit icon of the child rule "Child B {RID}"
    Then the child rule "Child B {RID}" is in edit mode
    And the rule menu highlights "Child B {RID}"
    When "manager1" clicks the trash icon of the child rule "Child C {RID}"
    Then a confirmation dialog is shown

  @ui @AC_SIMPL-8500_AC7 @AC_SIMPL-8500_AC8 @AC_SIMPL-8500_AC9 @D8 @negative
  Scenario Outline: A validation error in a <level> highlights the field and disables saving
    Given the template has a rule "COMP {RID}"
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes", "name": "Child P {RID}"},
        {"type": "content", "document": "Annex", "name": "Child C {RID}", "uri": "{VALIDATION:ok}"}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" <breaks>
    Then the invalid field is highlighted
    And the button "Save Changes" is disabled

    Examples:
      | level                     | breaks                                                       |
      | presence child            | clears the name of the child rule "Child P {RID}"            |
      | presence child            | sets a "Valid To" before "Valid From" on "Child P {RID}"     |
      | content child             | clears the validation service endpoint of "Child C {RID}"    |
      | content child             | clears the description of the child rule "Child C {RID}"    |
      | composite rule            | clears the name of the rule "COMP {RID}"                     |
      | composite with one child  | removes the child rule "Child C {RID}" after confirming      |

  # @manual (step 60): the maximum nesting level is a UI setting that no decision gives (D8 as built has no
  # depth limit on the API), so the suite cannot build the set-up rule or know which level to check.
  # Question for the owners in COVERAGE.md.
  @ui @manual @AC_SIMPL-8500_AC10 @D8
  Scenario: At the configured maximum nesting level no further child rule can be added
    Given the template has a composite rule "COMP {RID}" nested to the maximum level the UI allows
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" opens the deepest composite child of "COMP {RID}"
    Then the action to add a child rule is disabled or absent

  # ------------------------------------------------------------------ deleting a rule (SIMPL-24262)

  @ui @AC_SIMPL-24262_AC1 @D8
  Scenario: A rule used by an existing request is deleted after confirmation
    Given the template has a presence check rule "P {RID}" on "Statutes" that is required and not for approval
    And "applicant1" has an onboarding request "R1"
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" clicks the trash icon of the rule "P {RID}"
    Then a confirmation dialog is shown
    When "manager1" confirms the dialog
    And "manager1" clicks the button "Save Changes"
    Then the template has no rule named "P {RID}"

  # ------------------------------------------------------------------ eIDAS rules (SIMPL-20250)

  @ui @AC_SIMPL-20250_AC1 @AC_SIMPL-20250_AC3 @D24 @D68
  Scenario: With eIDAS enabled and an eIDAS document the "eIDAS rule" item is offered and clickable
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" clicks the button "Add Rules"
    Then the dropdown list contains the item "eIDAS rule"
    And the item "eIDAS rule" of the dropdown list is enabled

  @ui @AC_SIMPL-20250_AC2 @D24 @D68 @negative
  Scenario: Without an eIDAS document the "eIDAS rule" item is not clickable and says why
    Given the UI runs with the eIDAS feature enabled
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" clicks the button "Add Rules"
    Then the item "eIDAS rule" of the dropdown list is disabled
    And the page shows the text "Please create an eIDAS document template to enable eIDAS rules"

  @ui @AC_SIMPL-20250_AC4 @D24
  Scenario: The eIDAS rule form has the eIDAS fields
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" starts a new rule of type "eIDAS rule"
    Then the rule form has a required "Rule Name" of at most 255 characters
    And the rule form has a required "Rule Description" of at most 500 characters
    And the rule form has a required "Document" set to "eIDAS Document"
    And the rule form has a required "Valid From" and an optional "Valid To"
    And the rule form has a required "Applicable To" choice with "Natural Person" and "Legal Person"
    And the rule form has a required "eIDAS Attribute" list filtered by the chosen person type
    And the rule form has a required "Condition" list with "IS PRESENT" and "CONTAINS"
    And the "Value" field is enabled and required only when the condition is "CONTAINS"
    And the rule form has the checkboxes "enabled, Autoapprove, Required"

  @ui @AC_SIMPL-20250_AC5 @AC_SIMPL-20250_AC7 @D24
  Scenario: A complete eIDAS rule form enables "Save Changes" and the rule is saved
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" starts a new rule of type "eIDAS rule"
    And "manager1" fills the eIDAS rule form with the name "E {RID}", the person type "Natural Person", the first offered attribute and the condition "IS PRESENT"
    Then the button "Save Changes" is enabled
    When "manager1" clicks the button "Save Changes"
    Then the template has a rule named "E {RID}" of type "EIDAS"

  @ui @AC_SIMPL-20250_AC6 @AC_SIMPL-20250_AC7 @D24
  Scenario: Updating an existing eIDAS rule enables "Save Changes" and saves the change
    Given the UI runs with the eIDAS feature enabled
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS Document", "description": "eIDAS Document. Upload your eID identity", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And the template has a rule "E {RID}"
      """
      {"type": "eidas", "document": "eIDAS Document", "eidasAttribute": "PersonIdentifier", "personType": "NATURAL_PERSON", "condition": "IS_PRESENT"}
      """
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" changes the description of the rule "E {RID}" to "Changed {RID}"
    Then the button "Save Changes" is enabled
    When "manager1" clicks the button "Save Changes"
    Then the template has a rule named "E {RID}" with the description "Changed {RID}"

  @ui @AC_SIMPL-20250_AC8 @D68 @D24
  Scenario: With eIDAS disabled the "eIDAS rule" item is not offered
    Given the UI runs with the eIDAS feature disabled
    When "manager1" opens the Rules tab of the template for "CONSUMER"
    And "manager1" clicks the button "Edit Rules"
    And "manager1" clicks the button "Add Rules"
    Then the dropdown list does not contain the item "eIDAS rule"
