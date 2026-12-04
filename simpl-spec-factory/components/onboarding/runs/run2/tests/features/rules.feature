Feature: Validation rules of an onboarding procedure template
  Presence check, content check, composite and eIDAS rules managed by the T2IAA_M
  (SIMPL-6364, SIMPL-8499, SIMPL-10510, SIMPL-20251, SIMPL-24263, D8, D22, D24, D52).

  Background:
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |

  # ------------------------------------------------------------------ presence check

  @AC_SIMPL-10510_AC2 @D8
  Scenario: The T2IAA_M creates a presence check rule
    Given a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "Presence {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201
    And the response field "id" is present
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "documentTemplate.id" is "{TPLDOC:DATA_PROVIDER|Document A}"

  @AC_SIMPL-10510_AC1 @AC_SIMPL-6364_AC1 @AC_SIMPL-8499_AC1
  Scenario: The T2IAA_M lists the rules of a template, of every type
    Given the template for "DATA_PROVIDER" has an active presence check rule "listP" on "Document A" with required true and auto approval false
    And the template for "DATA_PROVIDER" has an active content check rule "listC" on "Document A" with required false and auto approval false, and the validation service answers "SUCCESS"
    And the template for "DATA_PROVIDER" has an active composite rule "listX" with strategy "ALL" over presence checks on "Document A,Document B"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules"
    Then the response status is 200
    And the response list "content" contains an item with "name" equal to "listP-{RID}"
    And the response list "content" contains an item with "name" equal to "listC-{RID}"
    And the response list "content" contains an item with "name" equal to "listX-{RID}"

  @D8
  Scenario: The T2IAA_M reads one rule
    Given the template for "DATA_PROVIDER" has an active presence check rule "one" on "Document A" with required true and auto approval true
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:one}"
    Then the response status is 200
    And the response field "name" is "one-{RID}"
    And the response field "required" is true
    And the response field "forApproval" is true

  @AC_SIMPL-10510_AC3 @D8
  Scenario: The T2IAA_M updates a presence check rule
    Given a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "Upd {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field       | value                                           |
      | description | "Updated description {RID}"                     |
      | documentTemplate | {"id": "{TPLDOC:DATA_PROVIDER\|Document B}" } |
    Then the response status is 200
    And the response field "description" is "Updated description {RID}"
    And the response field "documentTemplate.id" is "{TPLDOC:DATA_PROVIDER|Document B}"

  @AC_SIMPL-10510_AC4 @D5 @negative
  Scenario Outline: Updating a presence check rule with invalid values answers 400
    Given a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "Inv {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}"
    Then the response field "name" is "Inv {RID}"

    Examples:
      | field            | value                       |
      | name             | ""                          |
      | name             | null                        |
      | validSince       | "yesterday"                 |
      | documentTemplate | {"id": "{UNKNOWN}"}         |
      | required         | "yes"                       |
      | description      | <absent>                    |

  @AC_SIMPL-10510_AC5 @AC_SIMPL-6364_AC5 @AC_SIMPL-8499_AC6 @negative
  Scenario Outline: Changing the type of a rule on update answers 400
    Given a valid rule of type "<from>" named "Type {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    And a valid rule of type "<to>" named "Type {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "other"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "other"
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}"
    Then the response field "ruleType" is "<from>"

    Examples:
      | from                    | to                      |
      | DOCUMENT_PRESENCE_CHECK | DOCUMENT_CONTENT_CHECK  |
      | DOCUMENT_CONTENT_CHECK  | DOCUMENT_PRESENCE_CHECK |
      | COMPOSITE               | DOCUMENT_PRESENCE_CHECK |

  @AC_SIMPL-10510_AC6 @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-20251_AC4 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M the rule operations answer 403
    Given the template for "DATA_PROVIDER" has an active presence check rule "guarded" on "Document A" with required true and auto approval false
    And a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "Denied {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "<user>" sends <method> "<path>" with the kept rule "rule"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                                                                          |
      | notary1    | POST   | /v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules          |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:guarded} |

  @AC_SIMPL-10510_AC6 @AC_SIMPL-6364_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-20251_AC4 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M reading rules answers 403
    Given the template for "DATA_PROVIDER" has an active presence check rule "guarded" on "Document A" with required true and auto approval false
    When "<user>" sends GET "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | path                                                                                |
      | notary1    | /v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules                |
      | applicant1 | /v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:guarded} |

  @AC_SIMPL-20251_AC5 @D5 @negative
  Scenario Outline: Without a token the rule operations answer 401
    When an anonymous client sends <method> "/v1/onboardingProcedureTemplates/{UUID}/validationRules"
    Then the response is a problem "authenticationRequired" with status 401

    Examples:
      | method |
      | GET    |
      | POST   |
      | PUT    |

  @D5 @negative
  Scenario: An unknown rule id answers 404 (D5)
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  @D5 @negative
  Scenario: A rule on an unknown template answers 404 (D5)
    Given a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "Lost {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{UNKNOWN}/validationRules" with the kept rule "rule"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ content check

  @AC_SIMPL-6364_AC2 @D22
  Scenario: The T2IAA_M creates a content check rule with an allowed https validation URI (D22)
    Given a valid rule of type "DOCUMENT_CONTENT_CHECK" named "Content {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201
    And the response field "validationUri" is "{VALIDATION:Content {RID}}"

  @AC_SIMPL-6364_AC3 @D22
  Scenario: The T2IAA_M updates a content check rule
    Given a valid rule of type "DOCUMENT_CONTENT_CHECK" named "CUpd {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field         | value                              |
      | validationUri | "{VALIDATION:changed}"             |
    Then the response status is 200
    And the response field "validationUri" is "{VALIDATION:changed}"

  @AC_SIMPL-6364_AC4 @D22 @OWA-API7 @OWASP-11 @negative
  Scenario Outline: A validation URI that is not https, has user info or a host off the allow list answers 400 (D22)
    Given a valid rule of type "DOCUMENT_CONTENT_CHECK" named "Uri {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule" changed by:
      | field         | value   |
      | validationUri | "<uri>" |
    Then the response is a problem "invalidInput" with status 400
    And the template of "DATA_PROVIDER" has no rule named "Uri {RID}"

    Examples:
      | uri                                              |
      | http://localhost:8443/validation/x               |
      | https://user:secret@localhost:8443/validation/x  |
      | https://169.254.169.254/latest/meta-data         |
      | https://evil.example.org/validation/x            |
      | ftp://localhost/validation/x                     |
      | not a uri                                        |

  @AC_SIMPL-6364_AC4 @D22 @OWA-API7 @negative
  Scenario: Updating a content check rule to a URI off the allow list answers 400 (D22)
    Given a valid rule of type "DOCUMENT_CONTENT_CHECK" named "UriU {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field         | value                                 |
      | validationUri | "https://evil.example.org/validation" |
    Then the response is a problem "invalidInput" with status 400

  # ------------------------------------------------------------------ composite

  @AC_SIMPL-8499_AC2 @D8
  Scenario: The T2IAA_M creates a composite rule with two children
    Given a valid rule of type "COMPOSITE" named "Comp {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201
    And the response field "rules" has 2 items
    And the response field "strategy" is "ALL"

  @AC_SIMPL-8499_AC3 @D8
  Scenario: The T2IAA_M updates a composite rule
    Given a valid rule of type "COMPOSITE" named "CompU {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field    | value          |
      | strategy | "AT_LEAST_ONE" |
    Then the response status is 200
    And the response field "strategy" is "AT_LEAST_ONE"

  @AC_SIMPL-8499_AC4 @negative
  Scenario Outline: Updating a composite rule with invalid values answers 400
    Given a valid rule of type "COMPOSITE" named "CompI {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | field    | value      |
      | strategy | "SOME"     |
      | rules    | "none"     |
      | name     | ""         |

  @AC_SIMPL-8499_AC5 @D8 @negative
  Scenario Outline: A composite rule with fewer than two children answers 400 (D8)
    Given a valid composite rule named "Small {RID}" with <n> presence check children on "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response is a problem "invalidInput" with status 400
    And the template of "DATA_PROVIDER" has no rule named "Small {RID}"

    Examples:
      | n |
      | 0 |
      | 1 |

  @AC_SIMPL-8499_AC5 @D8 @negative
  Scenario: Updating a composite rule to one child answers 400 (D8)
    Given a valid rule of type "COMPOSITE" named "Shrink {RID}" on the document "Document A" of "DATA_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    And a valid composite rule named "Shrink {RID}" with 1 presence check children on "Document A" of "DATA_PROVIDER" is kept as "small"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "small"
    Then the response is a problem "invalidInput" with status 400

  @D8 @D16 @NFR-04
  Scenario: A composite rule with ten children is accepted (D8)
    Given a valid composite rule named "Ten {RID}" with 10 presence check children on "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201

  @D8 @D16 @NFR-04 @negative
  Scenario: A composite rule with eleven children answers 400 (D8)
    Given a valid composite rule named "Eleven {RID}" with 11 presence check children on "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response is a problem "invalidInput" with status 400
    And the template of "DATA_PROVIDER" has no rule named "Eleven {RID}"

  @D8
  Scenario: Composite rules nest up to depth 3 (D8)
    Given a valid composite rule named "Deep3 {RID}" nested 3 levels deep on "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201

  @D8 @negative
  Scenario: Composite rules nested 4 levels deep answer 400 (D8)
    Given a valid composite rule named "Deep4 {RID}" nested 4 levels deep on "Document A" of "DATA_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response is a problem "invalidInput" with status 400
    And the template of "DATA_PROVIDER" has no rule named "Deep4 {RID}"

  # ------------------------------------------------------------------ eIDAS rules

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The T2IAA_M creates an eIDAS rule on the eIDAS document when the feature is on (D24)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "Eidas {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response status is 201
    And the response field "ruleType" is "EIDAS"
    And the response field "eidasAttributeCondition" is "IS_PRESENT"

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The T2IAA_M updates an eIDAS rule (D24)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "EidasU {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule" changed by:
      | field                   | value       |
      | eidasAttributeCondition | "CONTAINS"  |
      | eidasAttributeValue     | "IT"        |
    Then the response status is 200
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "IT"

  @AC_SIMPL-20251_AC3 @D24 @D4 @negative
  Scenario: Changing the type of an eIDAS rule answers 400 (D24)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "EidasT {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    And a valid rule of type "DOCUMENT_PRESENCE_CHECK" named "EidasT {RID}" on the document "Document A" of "INFRASTRUCTURE_PROVIDER" is kept as "other"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "other"
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "The rule type cannot be modified"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules/{VAR:ruleId}"
    Then the response field "ruleType" is "EIDAS"

  @AC_SIMPL-20251_AC2 @D24 @negative
  Scenario Outline: An eIDAS rule with invalid values answers 400 (D24)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "EidasI {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule" changed by:
      | field   | value   |
      | <field> | <value> |
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | field                   | value                         |
      | eidasAttribute          | {"id": "{UNKNOWN}"}           |
      | eidasAttributeCondition | "EQUALS"                      |
      | eidasPersonType         | "ROBOT"                       |
      | validTo                 | "2000-01-01T00:00:00Z"        |

  @AC_SIMPL-20251_AC6 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, creating an eIDAS rule answers 403 featureDisabled (D24)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "Off {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    And the calls go to the eIDAS-off backend
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule"
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"
    And the template of "INFRASTRUCTURE_PROVIDER" has no rule named "Off {RID}"

  @AC_SIMPL-20251_AC6 @D24 @D68 @eidas_off @negative
  Scenario: With the eIDAS feature off, updating an eIDAS rule answers 403 featureDisabled (D24 extends to PUT)
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And a valid rule of type "EIDAS" named "OffU {RID}" on the document "eIDAS Document" of "INFRASTRUCTURE_PROVIDER" is kept as "rule"
    And "manager1" sends POST "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules" with the kept rule "rule"
    And the value of the response field "id" is kept as "ruleId"
    And the calls go to the eIDAS-off backend
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:INFRASTRUCTURE_PROVIDER}/validationRules/{VAR:ruleId}" with the kept rule "rule"
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  # ------------------------------------------------------------------ deletion and bulk replace

  @D52
  Scenario: The T2IAA_M deletes a rule that no request has run (D52)
    Given the template for "DATA_PROVIDER" has an active presence check rule "unused" on "Document B" with required true and auto approval false
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:unused}"
    Then the response status is 204
    And the template of "DATA_PROVIDER" has no rule named "unused-{RID}"

  @AC_SIMPL-24263_AC1 @D5 @D52 @negative
  Scenario: Deleting a rule that a request has run answers 409 resourceInUse (D5, D52 over SIMPL-24263/AC1)
    Given the template for "DATA_PROVIDER" has an active presence check rule "used" on "Document A" with required true and auto approval false
    And the rule "used" has been run against an onboarding request of "DATA_PROVIDER"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:used}"
    Then the response is a problem "resourceInUse" with status 409
    And the template of "DATA_PROVIDER" has a rule named "used-{RID}"

  @AC_SIMPL-24263_AC2 @D52 @negative
  Scenario: A bulk replace that leaves out a rule a request has run answers 409 and changes nothing (D52)
    Given the template for "DATA_PROVIDER" has an active presence check rule "used" on "Document A" with required true and auto approval false
    And the template for "DATA_PROVIDER" has an active presence check rule "kept" on "Document B" with required false and auto approval false
    And the rule "used" has been run against an onboarding request of "DATA_PROVIDER"
    When "manager1" replaces the validation rules of "DATA_PROVIDER" leaving out the rule "used", adding a presence check "added" on "Document A" and changing every other description to "Changed {RID}"
    Then the response is a problem "resourceInUse" with status 409
    And the template of "DATA_PROVIDER" has a rule named "used-{RID}"
    And the template of "DATA_PROVIDER" has no rule named "added-{RID}"
    And no rule of the template of "DATA_PROVIDER" has the description "Changed {RID}"

  @D52
  Scenario: A bulk replace creates the rules without an id and deletes the unused ones it leaves out (D52)
    Given the template for "DATA_PROVIDER" has an active presence check rule "dropme" on "Document B" with required false and auto approval false
    When "manager1" replaces the validation rules of "DATA_PROVIDER" with the current rules and a new presence check "added" on "Document A"
    Then the response status is 200
    And the template of "DATA_PROVIDER" has a rule named "added-{RID}"
    When "manager1" replaces the validation rules of "DATA_PROVIDER" leaving out the rule "dropme"
    Then the response status is 200
    And the template of "DATA_PROVIDER" has no rule named "dropme-{RID}"

  @D52 @D8
  Scenario: A rule that a request has run is marked as used (D52)
    Given the template for "DATA_PROVIDER" has an active presence check rule "used" on "Document A" with required true and auto approval false
    And the rule "used" has been run against an onboarding request of "DATA_PROVIDER"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:DATA_PROVIDER}/validationRules/{RULE:used}"
    Then the response field "used" is true
