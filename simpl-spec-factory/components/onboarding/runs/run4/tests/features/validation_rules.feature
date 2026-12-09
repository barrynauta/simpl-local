Feature: Validation rules on onboarding procedure templates
  The T2IAA_M user manages presence check, content check, composite and eIDAS rules (D8, D22, D24). The bulk PUT
  replaces the whole list (D52). Deleting a rule that requests have run keeps their snapshot (SIMPL-24263, D8).

  Background:
    Given a scratch template with an eIDAS document template exists

  @AC_SIMPL-10510_AC2 @AC_SIMPL-10510_AC1 @D8
  Scenario: The T2IAA_M user creates a presence check rule and finds it in the list
    Given the rule body "B" is built from:
      | name | type                    | document | required | forApproval |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        | true     | false       |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "name" is "P1 {RID}"
    And the response field "documentTemplate.id" is "{STPL.A}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the response status is 200
    And the list "content" of the response has an item whose "name" is "P1 {RID}"
    And the list "content" of the response has an item whose "ruleType" is "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-10510_AC3 @D8
  Scenario: The T2IAA_M user updates a presence check rule
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And the rule body "B" is built from:
      | name | type                    | document | required | active |
      | P1   | DOCUMENT_PRESENCE_CHECK | B        | false    | false  |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}" with body:
      """
      {B}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}"
    Then the response status is 200
    And the response field "documentTemplate.id" is "{STPL.B}"
    And the response field "required" is false
    And the response field "active" is false

  @AC_SIMPL-10510_AC4 @D4 @negative
  Scenario: A presence check rule update with invalid parameters is refused
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}" with body:
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "", "validSince": "not a date", "documentTemplate": {"id": "{UNKNOWN}"}}
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}"
    Then the response field "name" is "P1 {RID}"
    And the response field "documentTemplate.id" is "{STPL.A}"

  @AC_SIMPL-10510_AC5 @negative
  Scenario: The type of a presence check rule cannot be changed
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    And the rule body "B" is built from:
      | name | type                   | document | validator |
      | P1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}" with body:
      """
      {B}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}"
    Then the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-6364_AC2 @AC_SIMPL-6364_AC1 @D22
  Scenario: The T2IAA_M user creates a content check rule with a validation URI
    Given the rule body "B" is built from:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"
    And the response field "validationUri" contains "/validator/{RID}-C1"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has an item whose "name" is "C1 {RID}"
    And the list "content" of the response has an item whose "ruleType" is "DOCUMENT_CONTENT_CHECK"

  @AC_SIMPL-6364_AC3 @D22
  Scenario: The T2IAA_M user updates a content check rule
    Given the scratch template has rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And the rule body "B" is built from:
      | name | type                   | document | validator | forApproval |
      | C1   | DOCUMENT_CONTENT_CHECK | B        | rejected  | true        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}" with body:
      """
      {B}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}"
    Then the response field "documentTemplate.id" is "{STPL.B}"
    And the response field "forApproval" is true

  @AC_SIMPL-6364_AC4 @D22 @negative
  Scenario: A content check rule without a valid validation URI is refused
    Given the scratch template has rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}" with body:
      """
      {"ruleType": "DOCUMENT_CONTENT_CHECK", "name": "C1 {RID}", "description": "d", "validSince": "{NOW}", "active": true,
       "forApproval": false, "required": true, "documentTemplate": {"id": "{STPL.A}"}, "validationUri": "not a uri"}
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}"
    Then the response field "validationUri" contains "/validator/{RID}-C1"

  @AC_SIMPL-6364_AC5 @negative
  Scenario: The type of a content check rule cannot be changed
    Given the scratch template has rules:
      | name | type                   | document | validator |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | success   |
    And the rule body "B" is built from:
      | name | type                    | document |
      | C1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}" with body:
      """
      {B}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.C1}"
    Then the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"

  @AC_SIMPL-8499_AC2 @AC_SIMPL-8499_AC1 @D8
  Scenario: The T2IAA_M user creates a composite rule of two child rules
    Given the rule body "B" is built from:
      | name | type      | strategy     | children |
      | K1   | COMPOSITE | AT_LEAST_ONE | A,B      |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "COMPOSITE"
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response field "rules" has 2 items
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has an item whose "name" is "K1 {RID}"
    And the list "content" of the response has an item whose "ruleType" is "COMPOSITE"

  @AC_SIMPL-8499_AC3 @D8
  Scenario: The T2IAA_M user updates a composite rule
    Given the scratch template has rules:
      | name | type      | strategy | children |
      | K1   | COMPOSITE | ALL      | A,B      |
    And the rule body "B" is built from:
      | name | type      | strategy     | children |
      | K1   | COMPOSITE | AT_LEAST_ONE | B,A      |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}" with body:
      """
      {B}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}"
    Then the response field "strategy" is "AT_LEAST_ONE"

  @AC_SIMPL-8499_AC4 @negative
  Scenario: A composite rule update with invalid parameters is refused
    Given the scratch template has rules:
      | name | type      | strategy | children |
      | K1   | COMPOSITE | ALL      | A,B      |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}" with body:
      """
      {"ruleType": "COMPOSITE", "name": "K1 {RID}", "description": "d", "validSince": "{NOW}", "active": true,
       "forApproval": false, "required": true, "strategy": "SOMETIMES", "rules": []}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}"
    Then the response field "strategy" is "ALL"

  @AC_SIMPL-8499_AC5 @negative
  Scenario: A composite rule with fewer than two child rules is refused on create and update
    Given the scratch template has rules:
      | name | type      | strategy | children |
      | K1   | COMPOSITE | ALL      | A,B      |
    And the rule body "ONE" is built from:
      | name | type      | strategy | children |
      | K2   | COMPOSITE | ALL      | A        |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {ONE}
      """
    Then the response status is 400
    Given the rule body "ONE_UPD" is built from:
      | name | type      | strategy | children |
      | K1   | COMPOSITE | ALL      | B        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}" with body:
      """
      {ONE_UPD}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "K2 {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}"
    Then the response field "rules" has 2 items

  @AC_SIMPL-8499_AC6 @negative
  Scenario: The type of a composite rule cannot be changed
    Given the scratch template has rules:
      | name | type      | strategy | children |
      | K1   | COMPOSITE | ALL      | A,B      |
    And the rule body "B" is built from:
      | name | type                    | document |
      | K1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}" with body:
      """
      {B}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.K1}"
    Then the response field "ruleType" is "COMPOSITE"

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The T2IAA_M user creates an eIDAS rule on the eIDAS document template
    Given the eIDAS attributes of eidas1 are known
    And the rule body "B" is built from:
      | name | type  | document | attribute       | condition | value       | personType     |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | CONTAINS  | {EIDAS.PART} | {EIDAS.PERSON} |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "EIDAS"
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "{EIDAS.PART}"
    And the response field "eidasPersonType" is "{EIDAS.PERSON}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has an item whose "name" is "E1 {RID}"

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The T2IAA_M user updates an eIDAS rule
    Given the eIDAS attributes of eidas1 are known
    And the scratch template has rules:
      | name | type  | document | attribute       | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} |
    And the rule body "B" is built from:
      | name | type  | document | attribute      | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.ABSENT} | IS_PRESENT | {EIDAS.PERSON} |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.E1}" with body:
      """
      {B}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.E1}"
    Then the response field "eidasAttribute.id" is "{EIDAS.ABSENT}"

  @AC_SIMPL-20251_AC3 @D24 @negative
  Scenario: The type of an eIDAS rule cannot be changed
    Given the eIDAS attributes of eidas1 are known
    And the scratch template has rules:
      | name | type  | document | attribute       | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} |
    And the rule body "B" is built from:
      | name | type                    | document |
      | E1   | DOCUMENT_PRESENCE_CHECK | E        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.E1}" with body:
      """
      {B}
      """
    Then the response status is 400
    And the problem detail contains "The rule type cannot be modified"

  @D24 @negative
  Scenario: An eIDAS rule with an unknown eIDAS attribute or a validity end before its start is refused
    Given the eIDAS attributes of eidas1 are known
    And the rule body "B" is built from:
      | name | type  | document | attribute | condition  | personType     |
      | E9   | EIDAS | E        | {UNKNOWN} | IS_PRESENT | {EIDAS.PERSON} |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 400
    Given the rule body "C" is built from:
      | name | type                    | document | validSince | validTo              |
      | P9   | DOCUMENT_PRESENCE_CHECK | A        | future     | 2020-01-01T00:00:00Z |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {C}
      """
    Then the response status is 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "E9 {RID}"
    And the list "content" of the response has no item whose "name" is "P9 {RID}"

  @D24 @negative
  Scenario: A CONTAINS eIDAS rule without a value is refused
    Given the eIDAS attributes of eidas1 are known
    And the rule body "B" is built from:
      | name | type  | document | attribute       | condition | personType     |
      | E8   | EIDAS | E        | {EIDAS.PRESENT} | CONTAINS  | {EIDAS.PERSON} |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {B}
      """
    Then the response status is 400

  @AC_SIMPL-20251_AC6 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, creating an eIDAS rule is refused
    Given the eIDAS attributes of eidas1 are known
    And the rule body "B" is built from:
      | name | type  | document | attribute       | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{STPL}/validationRules" to the eidas-off backend with body:
      """
      {B}
      """
    Then the response status is 403
    And the problem detail contains "eIDAS Login feature disabled"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "E1 {RID}"

  @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, updating an eIDAS rule is refused
    Given the eIDAS attributes of eidas1 are known
    And the scratch template has rules:
      | name | type  | document | attribute       | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.PRESENT} | IS_PRESENT | {EIDAS.PERSON} |
    And the rule body "B" is built from:
      | name | type  | document | attribute      | condition  | personType     |
      | E1   | EIDAS | E        | {EIDAS.ABSENT} | IS_PRESENT | {EIDAS.PERSON} |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.E1}" to the eidas-off backend with body:
      """
      {B}
      """
    Then the response status is 403
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-20251_AC7 @wip
  Scenario: The deployment documentation names the eIDAS rule switch and its default
    # Documentation criterion: reviewed in the build documents, not over HTTP.
    Given in the UI, the deployment documentation of the onboarding backend is open
    Then in the UI, it names the eIDAS switch for rules and says it is off by default

  @D52
  Scenario: The bulk update replaces the whole rule list
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
      | P2   | DOCUMENT_PRESENCE_CHECK | B        |
    And the rule body "B" is built from:
      | name | type                    | document |
      | P3   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {"content": [{B}]}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the response field "content" has 1 item
    And the list "content" of the response has an item whose "name" is "P3 {RID}"

  @D52
  Scenario: A bulk update with an empty list removes every rule
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{STPL}/validationRules" with body:
      """
      {"content": []}
      """
    Then the response status is 200
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the response field "content" has 0 items

  @D8 @D52
  Scenario: Deleting a rule that is not used removes it
    Given the scratch template has rules:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{STPL}/validationRules/{RULE.P1}"
    Then the response status is 204
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{STPL}/validationRules"
    Then the list "content" of the response has no item whose "name" is "P1 {RID}"

  @D21 @negative
  Scenario: A rule on an unknown template is refused
    Given the rule body "B" is built from:
      | name | type                    | document |
      | P1   | DOCUMENT_PRESENCE_CHECK | A        |
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{UNKNOWN}/validationRules" with body:
      """
      {B}
      """
    Then the response status is one of 400, 404
    And the response is a Simpl problem
