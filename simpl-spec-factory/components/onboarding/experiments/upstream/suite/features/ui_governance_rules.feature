@ui @ui-governance
Feature: Governance UI: validation rules on an onboarding procedure template
  The Rules tab of a template lists the rules and has an editor for presence check, content
  check, composite and eIDAS rules (D8, D22, D24). Rule flags use the API names in the build
  and the UI labels enabled, required and autoapprove. Composite rules hold 2 to 10 children
  with a nesting depth of at most 3 (D8). The bulk save replaces the list (D52).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  # ---- Rules tab, read-only ------------------------------------------------------------

  @AC_SIMPL-7923_AC1 @AC_SIMPL-10511_AC1
  Scenario: A template without rules says that no rules have been created
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Rules"
    Then the template page shows the message "No rules have been created"

  @AC_SIMPL-7923_AC2 @AC_SIMPL-10511_AC2 @D8
  Scenario: The Rules tab lists the existing rules
    Given the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And the template "T" has a rule "C1"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "name": "Content {RID}", "uri": "list"}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Rules"
    Then the template page rule list shows "Presence {RID}"
    And the template page rule list shows "Content {RID}"

  @AC_SIMPL-7923_AC3 @AC_SIMPL-10511_AC3 @negative
  Scenario: Without document templates the Rules tab says that no rules can be created
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": []}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Rules"
    Then the template page says that no rules can be created without documents
    And on the template page the button "Edit Rules" is absent

  @AC_SIMPL-7923_AC4 @AC_SIMPL-10511_AC4
  Scenario: With a document template the Rules tab offers Edit Rules
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    When on the template page the user opens the tab "Rules"
    Then on the template page the button "Edit Rules" is enabled

  # ---- creating rules -----------------------------------------------------------------

  @AC_SIMPL-7923_AC5 @AC_SIMPL-10511_AC5 @AC_SIMPL-8500_AC12
  Scenario Outline: The rule editor offers to create each rule type
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules" and then "Add Rules"
    Then the rule form type list offers "<label>"

    Examples:
      | label          |
      | Presence check |
      | Content check  |
      | Composite      |

  @AC_SIMPL-10511_AC6 @D8
  Scenario: The presence check rule form has its fields
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    When on the rule form the user picks the rule type "Presence check"
    Then the rule form has the fields "Rule Name, Rule Description, Document, Valid since, Valid to, Enabled, Required, Auto approval"

  @AC_SIMPL-7923_AC6 @D22
  Scenario: The content check rule form has its fields, including the validation endpoint
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    When on the rule form the user picks the rule type "Content check"
    Then the rule form has the fields "Rule Name, Rule Description, Document, Valid since, Valid to, Enabled, Required, Auto approval, Validation endpoint"

  @AC_SIMPL-7923_AC6 @D22 @negative
  Scenario Outline: The content check rule form refuses an endpoint that is not https or not allowed
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "Content check"
    When on the rule form the user fills a valid content check rule with the endpoint "<uri>"
    And on the rule form the user clicks "Save Changes"
    Then the rule form shows an error for "Validation endpoint"
    And the template "T" still has no rules for the rule form

    Examples:
      | uri                                         |
      | http://localhost:8443/validation/{RID}      |
      | https://user:pw@localhost:8443/validation/x |
      | https://not-allowed.example.org/validate    |

  @AC_SIMPL-8500_AC12 @D8
  Scenario: The composite rule form has its heading fields
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    When on the rule form the user picks the rule type "Composite"
    Then the rule form has the fields "Rule Name, Rule Description, Enabled, Required, Auto approval"

  # ---- updating rules -----------------------------------------------------------------

  @AC_SIMPL-7923_AC7 @AC_SIMPL-10511_AC7 @D8
  Scenario Outline: Every field of an existing rule but its type can be changed
    Given the template "T" has a rule "R"
      """
      {"type": "<type>", "document": "Statutes", "uri": "edit"}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules"
    Then the rule form of "{R.name}" lets every field be changed except the rule type

    Examples:
      | type                    |
      | DOCUMENT_PRESENCE_CHECK |
      | DOCUMENT_CONTENT_CHECK  |

  @AC_SIMPL-7923_AC8 @AC_SIMPL-10511_AC8 @D52
  Scenario: Save Changes updates the existing rules and creates the new ones
    Given the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user renames the rule "Presence {RID}" to "Presence renamed {RID}"
    And on the rule form the user adds a presence check rule "New presence {RID}" on the document "Statutes"
    And on the rule form the user clicks "Save Changes"
    Then the template page rule list shows "Presence renamed {RID}"
    And the template page rule list shows "New presence {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response list "content" has an item with "name" equal to "Presence renamed {RID}"
    And the response list "content" has an item with "name" equal to "New presence {RID}"
    And the response field "content" has 2 items

  # ---- composite rules (D8) -----------------------------------------------------------

  @AC_SIMPL-8500_AC1 @AC_SIMPL-8500_AC2 @D8
  Scenario: A composite rule can be expanded to show its child rules
    Given the template "T" has a rule "K"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL",
       "rules": [{"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child A {RID}"},
                 {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "name": "Child B {RID}", "uri": "child"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user expands the rule "Composite {RID}"
    Then the template page rule list shows the child rules "Child A {RID}, Child B {RID}" under "Composite {RID}"

  @AC_SIMPL-8500_AC3 @D8
  Scenario: The heading fields of a composite rule can be changed in edit mode
    Given the template "T" has a rule "K"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}",
       "rules": [{"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes"},
                 {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules"
    Then the rule form of "Composite {RID}" lets the fields "Rule Name, Rule Description, Enabled, Required, Auto approval" be changed

  @AC_SIMPL-8500_AC4 @D8
  Scenario: Editing a child rule highlights it in the rule menu
    Given the template "T" has a rule "K"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}",
       "rules": [{"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child A {RID}"},
                 {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child B {RID}"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user clicks the edit icon of the child rule "Child B {RID}"
    Then the rule form shows "Child B {RID}" in edit mode and highlights it in the rule menu

  @AC_SIMPL-8500_AC5 @D8
  Scenario Outline: A child rule of each type can be added to a composite rule
    Given the template "T" has a rule "K"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}",
       "rules": [{"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes"},
                 {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user adds a child rule to "Composite {RID}"
    Then the rule form child type list offers "<label>"

    Examples:
      | label          |
      | Presence check |
      | Content check  |
      | Composite      |

  @AC_SIMPL-8500_AC6 @D8
  Scenario: Removing a child rule asks for confirmation
    Given the template "T" has a rule "K"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}",
       "rules": [{"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child A {RID}"},
                 {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child B {RID}"},
                 {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child C {RID}"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user clicks the trash icon of the child rule "Child C {RID}"
    Then the rule form asks to confirm the removal of the child rule

  @AC_SIMPL-8500_AC7 @AC_SIMPL-8500_AC8 @AC_SIMPL-8500_AC9 @D8 @negative
  Scenario Outline: A validation error at any level is highlighted and disables saving
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "Composite"
    When on the rule form the user builds a composite rule whose <child> has <error>
    Then the rule form highlights the error
    And on the rule form the button "Save Changes" is disabled

    Examples:
      | child                        | error                                  |
      | presence check child         | no name                                |
      | presence check child         | no document template                   |
      | presence check child         | a Valid to before its Valid since       |
      | content check child          | no description                         |
      | content check child          | no external validation endpoint        |
      | nested composite child       | only one child rule                    |
      | nested composite child       | no name                                |

  @AC_SIMPL-8500_AC10 @D8 @negative
  Scenario: No child rule can be added beyond the maximum nesting depth of 3
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "Composite"
    # D8 does not say how levels are counted; like the API scenarios, two composite levels must be
    # accepted and a fourth refused (review SR-36)
    When on the rule form the user nests composite rules down to depth 2
    Then the rule form lets a child rule be added to the composite rule at depth 2
    When on the rule form the user nests composite rules down to depth 3
    Then the rule form does not let a child rule be added to the composite rule at depth 3

  @AC_SIMPL-8500_AC11 @D8
  Scenario: A valid composite rule is saved and the tab returns to read-only
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "Composite"
    When on the rule form the user builds a valid composite rule "Composite {RID}" with two presence check children on "Statutes"
    And on the rule form the user clicks "Save Changes"
    Then the template page rule list shows "Composite {RID}"
    And on the template page the button "Edit Rules" is enabled
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response list "content" has an item with "name" equal to "Composite {RID}"

  # ---- eIDAS rules (D24, D68) ---------------------------------------------------------

  @AC_SIMPL-20250_AC1 @D24 @D68
  Scenario: With eIDAS enabled the rule type list contains the eIDAS rule
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules" and then "Add Rules"
    Then the rule form type list offers "eIDAS"

  @AC_SIMPL-20250_AC2 @D24 @negative
  Scenario: Without an eIDAS document template the eIDAS rule cannot be picked
    Given manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules" and then "Add Rules"
    Then the rule form type item "eIDAS" is disabled
    And the rule form shows "Please create an eIDAS document template to enable eIDAS rules" below the eIDAS document label

  @AC_SIMPL-20250_AC3 @AC_SIMPL-20250_AC4 @D24
  Scenario: With an eIDAS document template the eIDAS rule form has its fields
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    Then the rule form type item "eIDAS" is enabled
    When on the rule form the user picks the rule type "eIDAS"
    Then the rule form has the fields "Rule Name, Rule Description, Document, Valid since, Valid to, eIDAS person type, eIDAS attribute, Condition, Value, Enabled, Auto approval, Required"
    And the rule form field "Document" holds "eIDAS Document"
    And the rule form offers the eIDAS person types "Natural person, Legal person"
    And the rule form offers the conditions "Is present, Contains"
    And the rule form eIDAS attribute list holds only attributes of the chosen eIDAS person type
    And the rule form field "Value" is enabled and required only when the condition is "Contains"
    And the rule form limits "Rule Name" to 255 and "Rule Description" to 500 characters

  @AC_SIMPL-20250_AC5 @AC_SIMPL-20250_AC7 @D24
  Scenario: A complete eIDAS rule enables Save Changes and is saved
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "eIDAS"
    When on the rule form the user fills a valid eIDAS rule "eIDAS {RID}" with the condition "Contains" and the value "Rossi"
    Then on the rule form the button "Save Changes" is enabled
    When on the rule form the user clicks "Save Changes"
    Then the template page rule list shows "eIDAS {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response list "content" has an item with "name" equal to "eIDAS {RID}"

  @AC_SIMPL-20250_AC4 @D24 @negative
  Scenario: Valid to must lie after Valid since
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules" and then "Add Rules"
    And on the rule form the user picks the rule type "eIDAS"
    When on the rule form the user fills a valid eIDAS rule "eIDAS {RID}" with Valid to before Valid since
    Then the rule form shows an error for "Valid to"
    And on the rule form the button "Save Changes" is disabled

  @AC_SIMPL-20250_AC6 @AC_SIMPL-20250_AC7 @D24
  Scenario: An existing eIDAS rule is updated
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "eIDAS Document", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    And the template "T" has a rule "E1"
      """
      {"type": "EIDAS", "document": "eIDAS Document", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user changes the condition of "eIDAS {RID}" to "Contains" with the value "Rossi"
    Then on the rule form the button "Save Changes" is enabled
    When on the rule form the user clicks "Save Changes"
    And manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{E1.id}"
    Then the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "Rossi"

  @AC_SIMPL-20250_AC8 @D24 @D68 @eidas-off
  Scenario: With eIDAS disabled the rule type list has no eIDAS rule
    Given manager1 is logged in to the dashboard of the eIDAS-off deployment
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    When on the template page the user clicks "Edit Rules" and then "Add Rules"
    Then the rule form type list does not offer "eIDAS"

  @AC_SIMPL-20250_AC9 @D68 @wip
  Scenario: The deployment documentation names the eIDAS switch and its default for the rule form
    Given the deployment documentation of the onboarding UI is read for the template page
    Then the template page documentation names the property ONBOARDING_EIDAS_ENABLED and its default

  # ---- deleting rules (D52, D5) -------------------------------------------------------

  @AC_SIMPL-24262_AC1 @D52 @D8
  Scenario: Deleting a rule linked to an existing request asks for confirmation and deletes it
    Given the template "T" has a rule "P1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And applicant1 has an onboarding request "R1"
    And manager1 is logged in to the dashboard
    And manager1 opens the template page for "CONSUMER"
    And on the template page the user opens the tab "Rules"
    And on the template page the user clicks "Edit Rules"
    When on the rule form the user clicks the trash icon of the rule "Presence {RID}"
    Then the rule form asks to confirm the deletion of the rule
    When the dashboard confirmation is accepted
    And on the rule form the user clicks "Save Changes"
    # D52 and SIMPL-24262 disagree on a rule only snapshotted into a request: either outcome,
    # but consistent with the rule list (review SR-01)
    Then the template page either no longer lists the rule "Presence {RID}", or shows a rule-in-use message and still lists it
