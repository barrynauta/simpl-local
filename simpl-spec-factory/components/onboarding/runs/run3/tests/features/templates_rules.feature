Feature: Validation rules of an onboarding procedure template (API)
  The onboarding template manager (T2IAA_M) manages presence check, content check,
  composite and eIDAS rules on a template.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "Balance", "mandatory": false, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "EidasDoc", "mandatory": false, "mime": "application/pdf", "type": "EIDAS"}]}
      """

  # ---- list ---------------------------------------------------------------------------------

  @AC_SIMPL-6364_AC1 @AC_SIMPL-10510_AC1 @AC_SIMPL-8499_AC1 @D8
  Scenario: The template manager lists the presence, content and composite rules of a template
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "list", "name": "Content {RID}"}
      """
    And the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "name" equal to "Presence {RID}"
    And the response list "content" has an item with "name" equal to "Content {RID}"
    And the response list "content" has an item with "name" equal to "Composite {RID}"
    And the response list "content" has an item with "ruleType" equal to "DOCUMENT_CONTENT_CHECK"
    And the response list "content" has an item with "ruleType" equal to "COMPOSITE"

  # ---- presence check (SIMPL-10510) ---------------------------------------------------------

  @AC_SIMPL-10510_AC2 @D8
  Scenario: The template manager creates a presence check rule
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}", "required": true, "forApproval": false}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "id" is a UUID
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "documentTemplate.id" is "{T_doc.Statutes.id}"
    And the response field "required" is "true"
    And the response field "forApproval" is "false"
    And the template "T" has a validation rule named "Presence {RID}"

  @AC_SIMPL-10510_AC3 @D8
  Scenario: The template manager updates a presence check rule
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "P" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Presence renamed {RID}", "required": false}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}" with body
      """
      {B}
      """
    Then the response status is 200
    And the response field "name" is "Presence renamed {RID}"
    And the response field "documentTemplate.id" is "{T_doc.Balance.id}"
    And the template "T" has a validation rule named "Presence renamed {RID}"
    And the template "T" has no validation rule named "Presence {RID}"

  @AC_SIMPL-10510_AC4 @D8 @D5 @negative
  Scenario Outline: A presence check rule update with invalid parameters is refused (<label>)
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}" with body
      """
      {"id": "{P.id}", "ruleType": "DOCUMENT_PRESENCE_CHECK", "name": <name>, "description": "d",
       "validSince": "{now-1h}", "active": true, "forApproval": false, "required": true, "documentTemplate": <doc>}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has a validation rule named "Presence {RID}"

    Examples:
      | label                    | name               | doc                         |
      | blank name               | "   "              | {"id": "{T_doc.Statutes.id}"} |
      | no document template     | "Bad {RID}"        | null                        |
      | unknown document template | "Bad {RID}"       | {"id": "{uuid}"}            |

  @AC_SIMPL-10510_AC5 @D8 @negative
  Scenario: Changing a presence check rule into another rule type is refused
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "P" as "B"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "change", "name": "Presence {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}"
    Then the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-10510_AC6 @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-20251_AC4 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot read rules (<user>)
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When <user> sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response is a problem "accessDenied" with status 403
    When <user> sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       |
      | notary1    |
      | applicant1 |
      | other1     |

  @AC_SIMPL-10510_AC6 @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-20251_AC4 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot create or update rules (<user> <method>)
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "P" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Intruder {RID}"}
      """
    When <user> sends <method> "<path>" with body
      """
      {B}
      """
    Then the response is a problem "accessDenied" with status 403
    And the template "T" has no validation rule named "Intruder {RID}"

    Examples:
      | user       | method | path                                                              |
      | notary1    | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules           |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}    |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules           |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}    |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules           |

  @AC_SIMPL-20251_AC5 @D26 @OWASP-08 @negative
  Scenario Outline: Rule operations without a token answer 401 (<method>)
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When an anonymous caller sends <method> "<path>" with body
      """
      {"content": []}
      """
    Then the response is a problem "authenticationRequired" with status 401
    And the template "T" has 1 validation rules

    Examples:
      | method | path                                                           |
      | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id} |

  # ---- content check (SIMPL-6364, D22, D60) ---------------------------------------------------

  @AC_SIMPL-6364_AC2 @D22 @D60 @OWA-API7
  Scenario: The template manager creates a content check rule with an allow-listed https URI
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "create", "name": "Content {RID}"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"
    And the response field "validationUri" is "{B.validationUri}"
    And the template "T" has a validation rule named "Content {RID}"

  @AC_SIMPL-6364_AC3 @D22
  Scenario: The template manager updates a content check rule
    Given the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "first", "name": "Content {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "C" as "B"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "second", "name": "Content updated {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{C.id}" with body
      """
      {B}
      """
    Then the response status is 200
    And the response field "validationUri" is "{B.validationUri}"
    And the template "T" has a validation rule named "Content updated {RID}"

  @AC_SIMPL-6364_AC4 @D22 @OWA-API7 @OWASP-11 @negative
  Scenario Outline: A content check rule update with a URI that is not allowed is refused (<label>)
    Given the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "first", "name": "Content {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "C" as "B"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "validationUri": "<uri>", "name": "Content bad {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{C.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has a validation rule named "Content {RID}"

    Examples:
      | label             | uri                                          |
      | plain http        | http://localhost:8443/validation/x           |
      | user information  | https://user:secret@localhost:8443/validation/x |
      | host not allowed  | https://validation.example.org/x             |
      | not a URI         | not a uri                                    |

  @D22 @OWA-API7 @OWASP-11 @negative
  Scenario Outline: A content check rule with a URI that is not allowed is not created (<label>)
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "validationUri": "<uri>", "name": "Content bad {RID}"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

    Examples:
      | label            | uri                                             |
      | plain http       | http://localhost:8443/validation/x              |
      | user information | https://user:secret@localhost:8443/validation/x |
      | host not allowed | https://169.254.169.254/latest/meta-data        |

  @AC_SIMPL-6364_AC5 @D8 @negative
  Scenario: Changing a content check rule into another rule type is refused
    Given the template "T" has a rule "C"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "first", "name": "Content {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "C" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Content {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{C.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{C.id}"
    Then the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"

  # ---- composite (SIMPL-8499, D8) -------------------------------------------------------------

  @AC_SIMPL-8499_AC2 @D8
  Scenario: The template manager creates a composite rule with two children
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "AT_LEAST_ONE", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "child", "name": "Child two {RID}"}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "COMPOSITE"
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response field "rules" has 2 items
    And the template "T" has a validation rule named "Composite {RID}"

  @AC_SIMPL-8499_AC3 @D8
  Scenario: The template manager updates a composite rule
    Given the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    And I save the rule body for template "T" with the id of rule "X" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite updated {RID}", "strategy": "AT_LEAST_ONE", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"},
        {"type": "DOCUMENT_CONTENT_CHECK", "document": "Balance", "uri": "child", "name": "Child three {RID}"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}" with body
      """
      {B}
      """
    Then the response status is 200
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response field "rules" has 3 items
    And the template "T" has a validation rule named "Composite updated {RID}"

  @AC_SIMPL-8499_AC4 @D8 @negative
  Scenario: A composite rule update with an invalid strategy is refused
    Given the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    And I save the rule body for template "T" with the id of rule "X" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "MOST", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}"
    Then the response field "strategy" is "ALL"

  @AC_SIMPL-8499_AC5 @D8 @D16 @negative
  Scenario: A composite rule with fewer than two children is refused on create
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Only child {RID}"}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  @AC_SIMPL-8499_AC5 @D8 @D16 @negative
  Scenario: A composite rule with fewer than two children is refused on update
    Given the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    And I save the rule body for template "T" with the id of rule "X" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}"
    Then the response field "rules" has 2 items

  @D8 @D16 @NFR-04 @negative
  Scenario: A composite rule with eleven children is refused
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C1 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C2 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C3 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C4 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C5 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C6 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C7 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C8 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C9 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C10 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C11 {RID}"}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  @D8 @D16
  Scenario: A composite rule with ten children is accepted
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C1 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C2 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C3 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C4 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C5 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C6 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C7 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C8 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C9 {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "C10 {RID}"}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "rules" has 10 items

  @D8 @negative
  Scenario: A composite rule nested four levels deep is refused
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Level 1 {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L1 leaf {RID}"},
        {"type": "COMPOSITE", "name": "Level 2 {RID}", "strategy": "ALL", "rules": [
          {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L2 leaf {RID}"},
          {"type": "COMPOSITE", "name": "Level 3 {RID}", "strategy": "ALL", "rules": [
            {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L3 leaf {RID}"},
            {"type": "COMPOSITE", "name": "Level 4 {RID}", "strategy": "ALL", "rules": [
              {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L4 leaf a {RID}"},
              {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "L4 leaf b {RID}"}]}]}]}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  @D8
  Scenario: A composite rule with a nested composite child is accepted
    Given I save the rule body for template "T" as "B"
      """
      {"type": "COMPOSITE", "name": "Level 1 {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L1 leaf {RID}"},
        {"type": "COMPOSITE", "name": "Level 2 {RID}", "strategy": "AT_LEAST_ONE", "rules": [
          {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "L2 leaf a {RID}"},
          {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "L2 leaf b {RID}"}]}]}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "rules" has 2 items

  @AC_SIMPL-8499_AC6 @D8 @negative
  Scenario: Changing a composite rule into another rule type is refused
    Given the template "T" has a rule "X"
      """
      {"type": "COMPOSITE", "name": "Composite {RID}", "strategy": "ALL", "rules": [
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Child one {RID}"},
        {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Child two {RID}"}]}
      """
    And I save the rule body for template "T" with the id of rule "X" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Composite {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{X.id}"
    Then the response field "ruleType" is "COMPOSITE"

  # ---- eIDAS rules (SIMPL-20251, D24) -----------------------------------------------------------

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The template manager creates an eIDAS rule on the EIDAS document template
    Given I save the rule body for template "T" as "B"
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName",
       "condition": "CONTAINS", "value": "Rossi", "required": true, "forApproval": false}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response status is 201
    And the response field "ruleType" is "EIDAS"
    And the response field "eidasAttribute.id" is "{B.eidasAttribute.id}"
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "Rossi"
    And the response field "eidasPersonType" is "{B.eidasPersonType}"
    And the response field "documentTemplate.id" is "{T_doc.EidasDoc.id}"
    And the template "T" has a validation rule named "eIDAS {RID}"

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The template manager updates an eIDAS rule
    Given the template "T" has a rule "E"
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    And I save the rule body for template "T" with the id of rule "E" as "B"
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS updated {RID}", "attribute": "FamilyName",
       "condition": "CONTAINS", "value": "Bianchi"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{E.id}" with body
      """
      {B}
      """
    Then the response status is 200
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "Bianchi"
    And the template "T" has a validation rule named "eIDAS updated {RID}"

  @AC_SIMPL-20251_AC3 @D24 @negative
  Scenario: Changing an eIDAS rule into another rule type is refused
    Given the template "T" has a rule "E"
      """
      {"type": "EIDAS", "document": "EidasDoc", "name": "eIDAS {RID}", "attribute": "FamilyName", "condition": "IS_PRESENT"}
      """
    And I save the rule body for template "T" with the id of rule "E" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "EidasDoc", "name": "eIDAS {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{E.id}" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "The rule type cannot be modified"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{E.id}"
    Then the response field "ruleType" is "EIDAS"

  @D24 @D5 @negative
  Scenario: An eIDAS rule with an unknown eIDAS attribute id is refused
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"ruleType": "EIDAS", "name": "eIDAS {RID}", "description": "d", "validSince": "{now-1h}", "active": true,
       "forApproval": false, "required": true, "documentTemplate": {"id": "{T_doc.EidasDoc.id}"},
       "eidasAttribute": {"id": "{uuid}"}, "eidasPersonType": "NATURAL_PERSON", "eidasAttributeCondition": "IS_PRESENT"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  @D24 @D8 @negative
  Scenario: A rule whose validTo is not after validSince is refused
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Interval {RID}",
       "validSince": "{now}", "validTo": "{now-1d}"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  @D24 @D8 @negative
  Scenario: A rule whose validTo equals validSince is refused
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Interval {RID}",
       "validSince": "2030-01-01T00:00:00Z", "validTo": "2030-01-01T00:00:00Z"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  # ---- unknown ids, unknown properties --------------------------------------------------------

  @D5 @D36 @negative
  Scenario Outline: An unknown rule or template id answers 404 (<label>)
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When manager1 sends <method> "<path>"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | label                 | method | path                                                             |
      | rule GET              | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{uuid}   |
      | rule DELETE           | DELETE | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{uuid}   |
      | template of rule list | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules          |
      | template of rule GET  | GET    | /v1/onboardingProcedureTemplates/{uuid}/validationRules/{P.id}   |

  @D5 @D36 @negative
  Scenario: Creating a rule on an unknown template answers 404
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{uuid}/validationRules" with body
      """
      {B}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the template "T" has 0 validation rules

  @D31 @negative
  Scenario: An unknown property in a rule body is refused
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"ruleType": "DOCUMENT_PRESENCE_CHECK", "name": "Presence {RID}", "description": "d", "validSince": "{now-1h}",
       "active": true, "forApproval": false, "required": true, "documentTemplate": {"id": "{T_doc.Statutes.id}"},
       "priority": 1}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules

  # ---- delete (SIMPL-24263, D5, D52) ----------------------------------------------------------

  @D8 @D52
  Scenario: The template manager deletes a rule that no request ever ran
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}"
    Then the response status is 204
    And the template "T" has 0 validation rules

  @AC_SIMPL-24263_AC1 @D8 @D52
  Scenario: A rule snapshotted into a request but not yet run is deleted, and the request keeps its snapshot
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And applicant1 has an onboarding request "R"
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}"
    # D52 ("a rule execution exists") and SIMPL-24263 disagree on a never-run snapshot: accept
    # 204 or 409 resourceInUse, but the outcome must be consistent
    Then the rule deletion either removed the rule "Presence {RID}" from template "T" while "R" keeps its snapshot, or was refused as resourceInUse

  @D5 @D52 @negative
  Scenario: A rule that a request has run cannot be deleted
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And applicant1 has an onboarding request "R" in status "IN_REVIEW"
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{P.id}"
    Then the response is a problem "resourceInUse" with status 409
    And the template "T" has a validation rule named "Presence {RID}"

  # ---- bulk PUT (SIMPL-24263/AC2, D52) --------------------------------------------------------

  @D52
  Scenario: A bulk PUT updates rules with an id, creates rules without one and deletes the rest
    Given the template "T" has a rule "KEEP"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Keep {RID}"}
      """
    And the template "T" has a rule "DROP"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "Drop {RID}"}
      """
    And I save the rule body for template "T" with the id of rule "KEEP" as "B1"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Kept and renamed {RID}"}
      """
    And I save the rule body for template "T" as "B2"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Balance", "uri": "bulk", "name": "New {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"content": [{B1}, {B2}]}
      """
    Then the response status is 200
    And the response field "content" has 2 items
    And the template "T" has 2 validation rules
    And the template "T" has a validation rule named "Kept and renamed {RID}"
    And the template "T" has a validation rule named "New {RID}"
    And the template "T" has no validation rule named "Drop {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{KEEP.id}"
    Then the response field "name" is "Kept and renamed {RID}"

  @AC_SIMPL-24263_AC2 @D8 @D52
  Scenario: A bulk PUT deletes a rule snapshotted into a request but not yet run, and the request keeps its snapshot
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And applicant1 has an onboarding request "R"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"content": []}
      """
    # D52 and SIMPL-24263 disagree on a never-run snapshot: accept 200 or 409 resourceInUse,
    # but the outcome must be consistent
    Then the rule deletion either removed the rule "Presence {RID}" from template "T" while "R" keeps its snapshot, or was refused as resourceInUse

  @D52 @negative
  Scenario: A bulk PUT that would delete a rule a request has run changes nothing
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Presence {RID}"}
      """
    And applicant1 has an onboarding request "R" in status "IN_REVIEW"
    And I save the rule body for template "T" as "B2"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance", "name": "New {RID}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"content": [{B2}]}
      """
    Then the response is a problem "resourceInUse" with status 409
    And the template "T" has 1 validation rules
    And the template "T" has a validation rule named "Presence {RID}"
    And the template "T" has no validation rule named "New {RID}"

  @D16 @D52 @NFR-04 @negative
  Scenario: A bulk PUT with more than 100 rules is refused
    Given I save the rule body for template "T" as "B"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "name": "Many {RID}"}
      """
    And I save 101 copies of the template JSON entry as "L"
      """
      {B}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with body
      """
      {"content": {L}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" has 0 validation rules
