Feature: Validation rules of an onboarding procedure template
  The governance authority (T2IAA_M) manages presence check, content check, composite and eIDAS rules per
  template. A rule's type cannot change. PUT of the rule list replaces it (D52); a rule that requests have run
  is deleted for good while the requests keep their snapshot (SIMPL-24263).

  Background:
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER"

  # ------------------------------------------------------------------ content check rules (SIMPL-6364)

  @AC_SIMPL-6364_AC2 @D22
  Scenario: The manager creates a content check rule and gets 201
    When "manager1" posts a rule "C1" with
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"
    And the response field "validationUri" is "{VALIDATION:ok}"
    And the response field "documentTemplate.id" is "{DOCTPL:Statutes}"
    And the rule list of the template has the rule "C1"

  @AC_SIMPL-6364_AC1
  Scenario: The manager lists the content check rules of the template
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "name" "{C1.name}"
    And the response list "content" has an item with "ruleType" "DOCUMENT_CONTENT_CHECK"

  @AC_SIMPL-6364_AC3
  Scenario: The manager updates a content check rule and gets 200
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "content", "document": "Annex", "uri": "ok", "name": "C1 changed {RID}"}
      """
    Then the response status is 200
    And the response field "name" is "C1 changed {RID}"
    And the response field "documentTemplate.id" is "{DOCTPL:Annex}"
    And the rule list of the template has the rule "C1"

  @AC_SIMPL-6364_AC4 @OWT-A05 @negative
  Scenario: A content check rule update with an invalid date is refused and nothing changes
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "content", "document": "Statutes", "uri": "ok", "name": "C1 bad {RID}", "validSince": "not a date"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "C1"

  @AC_SIMPL-6364_AC5 @negative
  Scenario: A content check rule cannot change its type
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "presence", "document": "Statutes"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "C1" with "ruleType" "DOCUMENT_CONTENT_CHECK"

  # ------------------------------------------------------------------ presence check rules (SIMPL-10510)

  @AC_SIMPL-10510_AC2
  Scenario: The manager creates a presence check rule and gets 201
    When "manager1" posts a rule "P1" with
      """
      {"type": "presence", "document": "Statutes", "required": true, "forApproval": false}
      """
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "required" is "true"
    And the response field "forApproval" is "false"
    And the rule list of the template has the rule "P1"

  @AC_SIMPL-10510_AC1
  Scenario: The manager lists the presence check rules of the template
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "name" "{P1.name}"
    And the response list "content" has an item with "ruleType" "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-10510_AC3
  Scenario: The manager updates a presence check rule and gets 200
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" puts the rule "P1" with
      """
      {"type": "presence", "document": "Annex", "name": "P1 changed {RID}", "required": false}
      """
    Then the response status is 200
    And the response field "name" is "P1 changed {RID}"
    And the response field "required" is "false"
    And the response field "documentTemplate.id" is "{DOCTPL:Annex}"

  @AC_SIMPL-10510_AC4 @OWT-A05 @negative
  Scenario: A presence check rule update with a wrong value type is refused and nothing changes
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" puts the rule "P1" with
      """
      {"type": "presence", "document": "Statutes", "name": "P1 bad {RID}", "required": "maybe"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "P1"

  @AC_SIMPL-10510_AC5 @negative
  Scenario: A presence check rule cannot change its type
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" puts the rule "P1" with
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "P1" with "ruleType" "DOCUMENT_PRESENCE_CHECK"

  # ------------------------------------------------------------------ composite rules (SIMPL-8499)

  @AC_SIMPL-8499_AC2
  Scenario: The manager creates a composite rule with two child rules and gets 201
    When "manager1" posts a rule "K1" with
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    Then the response status is 201
    And the response field "ruleType" is "COMPOSITE"
    And the response field "strategy" is "ALL"
    And the response list "rules" has 2 items
    And the rule list of the template has the rule "K1"

  @AC_SIMPL-8499_AC1
  Scenario: The manager lists the composite rules of the template
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "name" "{K1.name}"
    And the response list "content" has an item with "ruleType" "COMPOSITE"

  @AC_SIMPL-8499_AC3
  Scenario: The manager updates a composite rule and gets 200
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "composite", "strategy": "AT_LEAST_ONE",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"},
                    {"type": "content", "document": "Statutes", "uri": "ok"}]}
      """
    Then the response status is 200
    And the response field "strategy" is "AT_LEAST_ONE"
    And the response list "rules" has 3 items

  @AC_SIMPL-8499_AC4 @OWT-A05 @negative
  Scenario: A composite rule update with an unknown strategy is refused and nothing changes
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "composite", "strategy": "SOMETIMES",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "strategy" "ALL"

  @AC_SIMPL-8499_AC5 @negative
  Scenario: A composite rule with one child rule is refused on create
    When "manager1" posts a rule "K9" with
      """
      {"type": "composite", "strategy": "ALL", "children": [{"type": "presence", "document": "Statutes"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has no rule "K9"

  @AC_SIMPL-8499_AC5 @negative
  Scenario: A composite rule with one child rule is refused on update
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "composite", "strategy": "ALL", "children": [{"type": "presence", "document": "Statutes"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "rules[1].ruleType" "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-8499_AC6 @negative
  Scenario: A composite rule cannot change its type
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL",
       "children": [{"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Annex"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "presence", "document": "Statutes"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "ruleType" "COMPOSITE"

  # ------------------------------------------------------------------ roles on the rule operations

  @AC_SIMPL-6364_AC6 @AC_SIMPL-10510_AC6 @AC_SIMPL-8499_AC7 @AC_SIMPL-20251_AC4 @D26 @E2 @SEC-05 @negative
  Scenario Outline: <user>, without the T2IAA_M role, gets 403 on <method> of the rules
    When "<user>" sends <method> "<path>"
    Then the gateway refuses the call with status 403

    Examples:
      | user       | method | path                                                           |
      | notary1    | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | notary1    | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{UUID} |
      | other1     | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | other1     | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | other1     | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{UUID} |
      | other1     | DELETE | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{UUID} |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |

  @AC_SIMPL-20251_AC5 @D26 @E2 @ARCH-32 @negative
  Scenario Outline: A call without a token on the rules answers 401 (<method>)
    When a caller without a token sends <method> "<path>"
    Then the gateway refuses the call with status 401

    Examples:
      | method | path                                                           |
      | GET    | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | POST   | /v1/onboardingProcedureTemplates/{T.id}/validationRules        |
      | PUT    | /v1/onboardingProcedureTemplates/{T.id}/validationRules/{UUID} |

  # ------------------------------------------------------------------ deleting and replacing rules (SIMPL-24263, D52)

  @D5 @API-12
  Scenario: A rule that no request has run is deleted with 204
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" deletes the rule "P1"
    Then the response status is 204
    And the rule list of the template has no rule "P1"

  @AC_SIMPL-24263_AC1 @D52
  Scenario: A rule that a request has run is deleted for good and the request keeps its snapshot
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "SUCCESS"
    When "manager1" deletes the rule "P1"
    Then the response status is 204
    And the rule list of the template has no rule "P1"
    And the rule "P1" of "R1" has the execution status "SUCCESS"

  @AC_SIMPL-24263_AC2 @D52
  Scenario: Replacing the rule list without a rule that a request has run deletes it and keeps the snapshot
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And the template has the rule "P2" made of
      """
      {"type": "presence", "document": "Annex", "required": false}
      """
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And the rule "P1" of "R1" has the execution status "SUCCESS"
    When "manager1" replaces the rule list with the rules "P2"
    Then the response status is 200
    And the rule list of the template has no rule "P1"
    And the rule list of the template has the rule "P2"
    And the rule "P1" of "R1" has the execution status "SUCCESS"

  @D52
  Scenario: Replacing the rule list keeps the rules sent, creates the new ones and deletes the rest
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    And the template has the rule "P2" made of
      """
      {"type": "presence", "document": "Annex", "required": false}
      """
    When "manager1" replaces the rule list with the rules "P1" and the new rules
      """
      [{"alias": "C1", "type": "content", "document": "Statutes", "uri": "ok"}]
      """
    Then the response status is 200
    And the rule list of the template has 2 rules
    And the rule list of the template has the rule "P1"
    And the rule list of the template has the rule "C1"
    And the rule list of the template has no rule "P2"

  @D52
  Scenario: Replacing the rule list with an empty list deletes every rule
    Given the template has the rule "P1" made of
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" replaces the rule list with the rules ""
    Then the response status is 200
    And the rule list of the template has 0 rules

  @D5 @negative
  Scenario Outline: An unknown rule id answers 404 (<method>)
    When "manager1" sends <method> "/v1/onboardingProcedureTemplates/{T.id}/validationRules/{UUID}"
    Then the response is a problem "notFound" with status 404

    Examples:
      | method |
      | GET    |
      | DELETE |

  # ------------------------------------------------------------------ eIDAS rules (SIMPL-20251, D24)

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The manager creates an eIDAS rule with all its parameters and gets 201
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    When "manager1" posts a rule "E1" with
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "CONTAINS", "value": "Test", "validTo": "{NOW:+30d}"}
      """
    Then the response status is 201
    And the response field "ruleType" is "EIDAS"
    And the response field "eidasAttribute.id" is "{A.id}"
    And the response field "eidasAttributeCondition" is "CONTAINS"
    And the response field "eidasAttributeValue" is "Test"
    And the response field "eidasPersonType" is "NATURAL_PERSON"
    And the response field "documentTemplate.id" is "{DOCTPL:eIDAS proof}"
    And the rule list of the template has the rule "E1"

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The manager updates an eIDAS rule and gets 200
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    And the template has the rule "E1" made of
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "CONTAINS", "value": "Test"}
      """
    When "manager1" puts the rule "E1" with
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "IS_PRESENT"}
      """
    Then the response status is 200
    And the response field "eidasAttributeCondition" is "IS_PRESENT"

  @AC_SIMPL-20251_AC3 @D24 @negative
  Scenario: An eIDAS rule cannot change its type
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    And the template has the rule "E1" made of
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "IS_PRESENT"}
      """
    When "manager1" puts the rule "E1" with
      """
      {"type": "presence", "document": "Statutes"}
      """
    Then the response is a problem "badRequest" with status 400
    And the problem detail contains "The rule type cannot be modified"
    And the rule list of the template has the rule "E1" with "ruleType" "EIDAS"

  @D24 @OWT-A05 @negative
  Scenario: An eIDAS rule with an attribute that is not in the catalogue is refused
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" posts a rule "E9" with
      """
      {"type": "eidas", "document": "eIDAS proof", "personType": "NATURAL_PERSON", "condition": "IS_PRESENT",
       "eidasAttribute": {"id": "{UUID}", "uri": "urn:onb:test:unknown:{RID}", "friendlyName": "Unknown{RID}"}}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has no rule "E9"

  @D24 @OWT-A05 @negative
  Scenario: An eIDAS rule whose validTo is not after validSince is refused
    Given a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    And an eIDAS attribute for a natural person is saved as "A"
    When "manager1" posts a rule "E9" with
      """
      {"type": "eidas", "document": "eIDAS proof", "eidasAttribute": "A", "personType": "NATURAL_PERSON",
       "condition": "IS_PRESENT", "validSince": "{NOW}", "validTo": "{NOW:-1d}"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has no rule "E9"
