@eidas-off
Feature: The eIDAS switch off (D24, D68)

  The third backend of the stack runs with eidas.enabled=false on the same store, reached directly
  (EIDAS_OFF_API_URL, no gateway). eIDAS operations answer 403 "eIDAS Login feature disabled".

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-20637_AC4 @D24 @negative
  Scenario: The eIDAS attribute catalogue is refused when the feature is off
    When "manager1" sends GET "/v1/eidasAttributes" to the eidas-off backend
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20519_AC4 @D24 @negative
  Scenario: A new template with an eIDAS document template is refused when the feature is off
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "x", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" sends POST of the saved template body "B" to the eidas-off backend
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"
    And the template list has no template for "DATA_PROVIDER"

  @AC_SIMPL-20519_AC5 @D24 @negative
  Scenario: Adding an eIDAS document template by PUT is refused when the feature is off
    Given the body of the template of "CONSUMER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "x", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B" to the eidas-off backend
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"
    And the stored template of "CONSUMER" has no document template "eID"

  @AC_SIMPL-20251_AC6 @D24 @negative
  Scenario: Creating an eIDAS rule is refused when the feature is off
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "x", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the rule body "B" for "E1" is saved with
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" to the eidas-off backend with the saved body "B"
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"
    And the template has no rule named "Rule E1 {RID}"

  @AC_SIMPL-20251_AC6 @D24 @negative
  Scenario: Updating an eIDAS rule by PUT is refused when the feature is off
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "x", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    When "manager1" puts the rule "E1" on the eidas-off backend with
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "CONTAINS", "value": "x{RID}"}
      """
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"
    And the rule list of the template has the rule "E1" with "eidasAttributeCondition" "IS_PRESENT"

  @AC_SIMPL-20251_AC6 @D24 @negative
  Scenario: Bulk update of the rules with an eIDAS rule is refused when the feature is off
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "x", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    And the body of the rule "E1" is saved as "KEEP" with
      """
      {"eidasAttributeCondition": "CONTAINS", "eidasAttributeValue": "x{RID}"}
      """
    And the body saved as "BULK" is
      """
      {"content": [{KEEP}]}
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" to the eidas-off backend with the saved body "BULK"
    Then the response is a problem with status 403
    And the problem title or detail contains "eIDAS Login feature disabled"
    And the rule list of the template has the rule "E1" with "eidasAttributeCondition" "IS_PRESENT"

  @D24
  Scenario: Non-eIDAS operations work as usual when the feature is off
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}" to the eidas-off backend
    Then the response status is 200
    And the response field "id" is "{TEMPLATE}"
