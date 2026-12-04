Feature: Validation rules on onboarding procedure templates
  The T2IAA_M manages presence check, content check, composite and eIDAS rules
  (D8, D22, D24). Rules are snapshotted into a request at its creation.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-10510_AC2 @D8 @BLG-oas-rdonly
  Scenario: The T2IAA_M creates a presence check rule
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Presence {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "name" is "Presence {RID}"

  @AC_SIMPL-10510_AC1 @AC_SIMPL-6364_AC1 @AC_SIMPL-8499_AC1 @D8
  Scenario: The T2IAA_M lists the rules of a template, of every type
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    And the template has a content check rule "C1" on "Main document" that is not required and not for approval
    And the template has a composite rule "K1" with the strategy "ALL" over presence checks on "Main document" and "Extra document" that is not required and not for approval
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "id" "{RULE:P1}" where "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response list "content" has an item with "id" "{RULE:C1}" where "ruleType" is "DOCUMENT_CONTENT_CHECK"
    And the response list "content" has an item with "id" "{RULE:K1}" where "ruleType" is "COMPOSITE"

  @D8
  Scenario: The T2IAA_M reads one rule by id
    Given the template has a presence check rule "P1" on "Main document" that is required and for approval
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response status is 200
    And the response field "required" is "True"
    And the response field "forApproval" is "True"

  @AC_SIMPL-10510_AC3 @D8
  Scenario: The T2IAA_M updates a presence check rule
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Presence renamed {RID}", "description": "changed",
       "validSince": "{NOW:-1d}", "active": true, "required": false, "forApproval": true,
       "documentTemplate": {"id": "{DOCTPL:Extra document}"}}
      """
    Then the response status is 200
    And the response field "name" is "Presence renamed {RID}"
    And the response field "required" is "False"
    And the response field "forApproval" is "True"

  @AC_SIMPL-10510_AC4 @AC_SIMPL-6364_AC4 @AC_SIMPL-8499_AC4 @D8 @D24 @negative @BLG-req-valid
  Scenario Outline: An invalid rule update answers 400 and keeps the rule: <case>
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response field "name" is "Rule P1 {RID}"

    Examples:
      | case                         | body                                                                                                                                                                                        |
      | missing name                 | {"ruleType": "DOCUMENT_PRESENCE_CHECK", "description": "d", "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Main document}"}} |
      | validTo before validSince    | {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bad {RID}", "description": "d", "validSince": "{NOW:+2d}", "validTo": "{NOW:+1d}", "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Main document}"}} |
      | unknown document template    | {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bad {RID}", "description": "d", "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{UUID}"}} |
      | unknown property             | {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bad {RID}", "description": "d", "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Main document}"}, "weight": 3} |
      | wrong type for required      | {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bad {RID}", "description": "d", "validSince": "{NOW:-1d}", "active": true, "required": "yes", "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Main document}"}} |

  @AC_SIMPL-10510_AC5 @AC_SIMPL-20251_AC3 @D8 @negative
  Scenario: Changing the type of a presence check rule answers 400
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}" with the body
      """
      {"ruleType": "DOCUMENT_CONTENT_CHECK", "name": "Rule P1 {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}, "validationUri": "{VALIDATION_URI:P1}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-6364_AC2 @D22
  Scenario: The T2IAA_M creates a content check rule with an allowed https validation URI
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "DOCUMENT_CONTENT_CHECK", "name": "Content {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": false, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}, "validationUri": "{VALIDATION_URI:C9}"}
      """
    Then the response status is 201
    And the response field "validationUri" is "{VALIDATION_URI:C9}"

  @AC_SIMPL-6364_AC3 @D22
  Scenario: The T2IAA_M updates a content check rule
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:C1}" with the body
      """
      {"ruleType": "DOCUMENT_CONTENT_CHECK", "name": "Content renamed {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}, "validationUri": "{VALIDATION_URI:C1b}"}
      """
    Then the response status is 200
    And the response field "name" is "Content renamed {RID}"

  @AC_SIMPL-6364_AC5 @D8 @negative
  Scenario: Changing the type of a content check rule answers 400
    Given the template has a content check rule "C1" on "Main document" that is not required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:C1}" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Rule C1 {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}}
      """
    Then the response is a problem "invalidInput" with status 400

  @D22 @negative @OWA-API7 @OWT-A10 @BLG-req-valid
  Scenario Outline: A validation URI that is not allowed answers 400 and stores nothing: <case>
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "DOCUMENT_CONTENT_CHECK", "name": "Bad uri {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": false, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}, "validationUri": "<uri>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template has no rule named "Bad uri {RID}"

    Examples:
      | case                  | uri                                         |
      | plain http            | http://localhost/validation/{RID}           |
      | user information      | https://user:secret@localhost/validation    |
      | host not allowed      | https://evil.example.org/validation/{RID}   |
      | cloud metadata host   | https://169.254.169.254/latest/meta-data/   |
      | not a URI             | not a uri                                   |

  @AC_SIMPL-8499_AC2 @D8
  Scenario: The T2IAA_M creates a composite rule with two children
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "COMPOSITE", "name": "Composite {RID}", "description": "d", "strategy": "AT_LEAST_ONE",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "rules": [
         {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Child one {RID}", "description": "d", "validSince": "{NOW:-1d}",
          "documentTemplate": {"id": "{DOCTPL:Main document}"}},
         {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Child two {RID}", "description": "d", "validSince": "{NOW:-1d}",
          "documentTemplate": {"id": "{DOCTPL:Extra document}"}}]}
      """
    Then the response status is 201
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response field "rules" has 2 items

  @AC_SIMPL-8499_AC3 @D8
  Scenario: The T2IAA_M updates a composite rule
    Given the template has a composite rule "K1" with the strategy "ALL" over presence checks on "Main document" and "Extra document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:K1}" with the body
      """
      {"ruleType": "COMPOSITE", "name": "Composite changed {RID}", "description": "d", "strategy": "AT_LEAST_ONE",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "rules": [
         {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "C a {RID}", "description": "d", "validSince": "{NOW:-1d}",
          "documentTemplate": {"id": "{DOCTPL:Main document}"}},
         {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "C b {RID}", "description": "d", "validSince": "{NOW:-1d}",
          "documentTemplate": {"id": "{DOCTPL:Main document}"}}]}
      """
    Then the response status is 200
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response field "name" is "Composite changed {RID}"

  @AC_SIMPL-8499_AC5 @D8 @D16 @negative @NFR-04
  Scenario Outline: A composite rule with <count> children answers 400 and stores nothing
    When "manager1" creates a composite rule "Wrong size {RID}" with <count> presence check children
    Then the response is a problem "invalidInput" with status 400
    And the template has no rule named "Wrong size {RID}"

    Examples:
      | count |
      | 0     |
      | 1     |
      | 11    |

  @D8 @D16
  Scenario: A composite rule with 10 children is accepted
    When "manager1" creates a composite rule "Ten {RID}" with 10 presence check children
    Then the response status is 201

  @D8 @D16 @negative @NFR-04
  Scenario: A composite rule with four composite levels is deeper than 3 and answers 400
    When "manager1" creates a composite rule "Deep {RID}" nested 4 levels deep
    Then the response is a problem "invalidInput" with status 400
    And the template has no rule named "Deep {RID}"

  @D8 @D16
  Scenario: A composite rule with two composite levels is within depth 3 and accepted
    # Two composite levels are within depth 3 whether or not the leaf rules count as a level.
    When "manager1" creates a composite rule "Two levels {RID}" nested 2 levels deep
    Then the response status is 201

  @AC_SIMPL-8499_AC6 @D8 @negative
  Scenario: Changing the type of a composite rule answers 400
    Given the template has a composite rule "K1" with the strategy "ALL" over presence checks on "Main document" and "Extra document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:K1}" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Rule K1 {RID}", "description": "d",
       "validSince": "{NOW:-1d}", "active": true, "required": true, "forApproval": false,
       "documentTemplate": {"id": "{DOCTPL:Main document}"}}
      """
    Then the response is a problem "invalidInput" with status 400

  @D8
  Scenario: The T2IAA_M replaces the whole rule list with a bulk PUT
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": [
        {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Bulk {RID}", "description": "d", "validSince": "{NOW:-1d}",
         "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Extra document}"}}]}
      """
    Then the response status is 200
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response list "content" has an item with "name" "Bulk {RID}"
    And the response list "content" has no item with "id" "{RULE:P1}"

  @D16 @negative @NFR-04
  Scenario: A bulk PUT with more than 100 rules answers 400 and keeps the old list
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" puts 101 presence check rules on the template
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response list "content" has an item with "id" "{RULE:P1}"

  @D8
  Scenario: The T2IAA_M deletes an unused rule
    Given the template has a presence check rule "P1" on "Main document" that is required and not for approval
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response status is 204
    And the template has no rule named "Rule P1 {RID}"

  @AC_SIMPL-24263_AC1 @D8 @D5 @D36 @negative
  Scenario: Deleting a rule a request uses answers 409 resourceInUse, the request keeps its snapshot
    # D5 and D36 ("deleteValidationRule in-use 400 becomes 409") win over SIMPL-24263/AC1 (D1).
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response is a problem "resourceInUse" with status 409
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response list "content" has an item with "id" "{RULE:P1}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  @AC_SIMPL-24263_AC2 @D8
  Scenario: A bulk PUT that leaves out a used rule deletes it, the request keeps its snapshot
    Given the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    And "applicant1" has created the onboarding request "R1"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": []}
      """
    Then the response status is 200
    And the template has no rule named "Rule P1 {RID}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  @D5 @negative @API-37
  Scenario Outline: An unknown template or rule id answers 404: <method> <path>
    When "manager1" sends <method> "<path>" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Nowhere {RID}", "description": "d", "validSince": "{NOW:-1d}",
       "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:Main document}"}}
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method | path                                                               |
      | GET    | /v1/onboardingProcedureTemplates/{UUID}/validationRules            |
      | POST   | /v1/onboardingProcedureTemplates/{UUID}/validationRules            |
      | GET    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID} |
      | PUT    | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID} |
      | DELETE | /v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID} |

  # ------------------------------------------------------------------ eIDAS rules

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The T2IAA_M creates an eIDAS rule on the eIDAS document template
    Given the template also has an optional eIDAS document "eID document"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "EIDAS", "name": "eIDAS {RID}", "description": "d", "validSince": "{NOW:-1d}",
       "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:eID document}"},
       "eidasPersonType": "NATURAL_PERSON", "eidasAttribute": {"id": "{EIDAS_ATTR}"},
       "eidasAttributeCondition": "IS_PRESENT"}
      """
    Then the response status is 201
    And the response field "eidasAttributeCondition" is "IS_PRESENT"
    And I save the response field "id" as "eidas_rule"

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The T2IAA_M updates an eIDAS rule
    Given the template also has an optional eIDAS document "eID document"
    And the T2IAA_M has an eIDAS rule "E1" checking that the catalogue attribute is present
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:E1}" with the body
      """
      {"ruleType": "EIDAS", "name": "eIDAS changed {RID}", "description": "d", "validSince": "{NOW:-1d}",
       "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:eID document}"},
       "eidasPersonType": "NATURAL_PERSON", "eidasAttribute": {"id": "{EIDAS_ATTR}"},
       "eidasAttributeCondition": "CONTAINS", "eidasAttributeValue": "IT"}
      """
    Then the response status is 200
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "IT"

  @AC_SIMPL-20251_AC3 @D24 @negative
  Scenario: Changing the type of an eIDAS rule answers 400 'The rule type cannot be modified'
    Given the template also has an optional eIDAS document "eID document"
    And the T2IAA_M has an eIDAS rule "E1" checking that the catalogue attribute is present
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:E1}" with the body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Rule E1 {RID}", "description": "d", "validSince": "{NOW:-1d}",
       "active": true, "required": true, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:eID document}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "The rule type cannot be modified"

  @D24 @D5 @negative @BLG-req-valid
  Scenario Outline: An invalid eIDAS rule answers 400 and stores nothing: <case>
    Given the template also has an optional eIDAS document "eID document"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"ruleType": "EIDAS", "name": "Bad eIDAS {RID}", "description": "d", "validSince": "{NOW:-1d}",
       "active": true, "required": false, "forApproval": false, "documentTemplate": {"id": "{DOCTPL:eID document}"},
       "eidasPersonType": "NATURAL_PERSON", "eidasAttribute": {"id": "<attribute>"},
       "eidasAttributeCondition": "<condition>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template has no rule named "Bad eIDAS {RID}"

    Examples:
      | case                 | attribute     | condition  |
      | unknown attribute    | {UUID}        | IS_PRESENT |
      | unknown condition    | {EIDAS_ATTR}  | EQUALS     |
      | condition lower case | {EIDAS_ATTR}  | is_present |

  @AC_SIMPL-20637_AC1 @D24
  Scenario: The T2IAA_M reads the eIDAS attribute catalogue
    When "manager1" sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response body is a list where every item has the fields "id, uri, friendlyName, humanReadableName, personType, category"
