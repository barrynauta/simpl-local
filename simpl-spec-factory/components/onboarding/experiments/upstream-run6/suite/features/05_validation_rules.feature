@rules
Feature: Validation rules of a template

  Presence, content, composite and eIDAS rules (D8, D52, D24). Rule names are "Rule <alias> <run id>".

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-10510_AC2
  Scenario: The T2IAA_M creates a presence check rule
    Given the rule body "B" for "P1" is saved with
      """
      {"type": "presence", "document": "Statutes", "required": true}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response status is 201
    And the response field "id" is present
    And the response field "ruleType" is "DOCUMENT_PRESENCE_CHECK"
    And the response field "name" is "Rule P1 {RID}"

  @AC_SIMPL-6364_AC2 @D22
  Scenario: The T2IAA_M creates a content check rule
    Given the rule body "B" for "C1" is saved with
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response status is 201
    And the response field "ruleType" is "DOCUMENT_CONTENT_CHECK"
    And the response field "validationUri" is the field "validationUri" of the saved body "B"

  @AC_SIMPL-8499_AC2 @D8
  Scenario: The T2IAA_M creates a composite rule with two children
    Given the rule body "B" for "K1" is saved with
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"},
        {"type": "content", "document": "Main document", "uri": "ok"}]}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response status is 201
    And the response field "ruleType" is "COMPOSITE"
    And the response list "rules" has 2 items

  @AC_SIMPL-6364_AC1 @AC_SIMPL-10510_AC1 @AC_SIMPL-8499_AC1
  Scenario: The T2IAA_M lists every rule of the template, of every type
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Main document", "uri": "ok"}
      """
    And the template has a rule "K1"
      """
      {"type": "composite", "strategy": "AT_LEAST_ONE", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Extra document"}]}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules"
    Then the response status is 200
    And the response list "content" has an item with "id" "{RULE:P1}" and "ruleType" "DOCUMENT_PRESENCE_CHECK"
    And the response list "content" has an item with "id" "{RULE:C1}" and "ruleType" "DOCUMENT_CONTENT_CHECK"
    And the response list "content" has an item with "id" "{RULE:K1}" and "ruleType" "COMPOSITE"

  @D36
  Scenario: The T2IAA_M reads one rule
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response status is 200
    And the response field "name" is "Rule P1 {RID}"
    And the response field "required" is "true"

  @AC_SIMPL-10510_AC3
  Scenario: The T2IAA_M updates a presence check rule
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    When "manager1" puts the rule "P1" with
      """
      {"type": "presence", "document": "Main document", "required": false, "description": "Changed {RID}"}
      """
    Then the response status is 200
    And the rule list of the template has the rule "P1" with "description" "Changed {RID}"
    And the rule list of the template has the rule "P1" with "required" "false"

  @AC_SIMPL-6364_AC3
  Scenario: The T2IAA_M updates a content check rule
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "content", "document": "Statutes", "uri": "other", "description": "Changed {RID}"}
      """
    Then the response status is 200
    And the rule list of the template has the rule "C1" with "description" "Changed {RID}"

  @AC_SIMPL-8499_AC3 @D8
  Scenario: The T2IAA_M updates a composite rule with two children
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Main document"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "composite", "strategy": "AT_LEAST_ONE", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Extra document"}]}
      """
    Then the response status is 200
    And the rule list of the template has the rule "K1" with "strategy" "AT_LEAST_ONE"

  @AC_SIMPL-10510_AC4 @negative
  Scenario Outline: A presence check rule update with invalid values answers 400: <case>
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And the body of the rule "P1" is saved as "B" with
      """
      <change>
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "P1" with "name" "Rule P1 {RID}"

    Examples:
      | case                  | change                                  |
      | no name               | {"name": null}                          |
      | name too long         | {"name": "{STR:256:n}"}                 |
      | description too long  | {"description": "{STR:501:d}"}          |
      | no validSince         | {"validSince": null}                    |
      | unknown document      | {"documentTemplate": {"id": "{UUID}"}}  |

  @AC_SIMPL-6364_AC4 @negative
  Scenario Outline: A content check rule update with invalid values answers 400: <case>
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    And the body of the rule "C1" is saved as "B" with
      """
      <change>
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:C1}" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "C1" with "name" "Rule C1 {RID}"

    Examples:
      | case             | change                          |
      | no URI           | {"validationUri": null}         |
      | URI not a URI    | {"validationUri": "not a uri"}  |
      | no description   | {"description": null}           |

  @AC_SIMPL-8499_AC4 @negative
  Scenario: A composite rule update with an unknown strategy answers 400
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Main document"}]}
      """
    And the body of the rule "K1" is saved as "B" with
      """
      {"strategy": "MOST"}
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:K1}" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "strategy" "ALL"

  @AC_SIMPL-8499_AC5 @D8 @negative
  Scenario: A composite rule with one child is refused on creation
    Given the rule body "B" for "K1" is saved with
      """
      {"type": "composite", "strategy": "ALL", "children": [{"type": "presence", "document": "Statutes"}]}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the template has no rule named "Rule K1 {RID}"

  @AC_SIMPL-8499_AC5 @D8 @negative
  Scenario: A composite rule cannot be updated down to one child
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Main document"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "composite", "strategy": "ALL", "children": [{"type": "presence", "document": "Statutes"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "strategy" "ALL"

  @D8
  Scenario: A composite rule with eleven children is accepted (no maximum)
    Given the rule body "B" for "K1" is saved with
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Statutes"},
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Statutes"},
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Statutes"},
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Statutes"},
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Statutes"},
        {"type": "presence", "document": "Statutes"}]}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response status is 201

  @AC_SIMPL-10510_AC5 @negative
  Scenario: A presence check rule cannot change its type
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    When "manager1" puts the rule "P1" with
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "P1" with "ruleType" "DOCUMENT_PRESENCE_CHECK"

  @AC_SIMPL-6364_AC5 @negative
  Scenario: A content check rule cannot become a composite rule
    Given the template has the rule "C1" made of
      """
      {"type": "content", "document": "Statutes", "uri": "ok"}
      """
    When "manager1" puts the rule "C1" with
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Main document"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "C1" with "ruleType" "DOCUMENT_CONTENT_CHECK"

  @AC_SIMPL-8499_AC6 @negative
  Scenario: A composite rule cannot change its type
    Given the template has the rule "K1" made of
      """
      {"type": "composite", "strategy": "ALL", "children": [
        {"type": "presence", "document": "Statutes"}, {"type": "presence", "document": "Main document"}]}
      """
    When "manager1" puts the rule "K1" with
      """
      {"type": "presence", "document": "Statutes"}
      """
    Then the response is a problem "badRequest" with status 400
    And the rule list of the template has the rule "K1" with "ruleType" "COMPOSITE"

  @AC_SIMPL-24263_AC1 @D52
  Scenario: A rule used by a request is deleted; the request keeps its snapshot
    Given the template has a presence check rule "P1" on "Extra document" that is not required and not for approval
    And "applicant1" has an onboarding request "R1"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{RULE:P1}"
    Then the response status is 204
    And the template has no rule named "Rule P1 {RID}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  @AC_SIMPL-24263_AC2 @D52
  Scenario: A bulk PUT that leaves out a used rule deletes it and keeps the others listed
    Given the template has a presence check rule "P1" on "Extra document" that is not required and not for approval
    And the template has a presence check rule "P2" on "Main document" that is not required and not for approval
    And "applicant1" has an onboarding request "R1"
    And the body of the rule "P2" is saved as "KEEP" with
      """
      {}
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the body
      """
      {"content": [{KEEP}]}
      """
    Then the response status is 200
    And the template has no rule named "Rule P1 {RID}"
    And the rule list of the template has the rule "P2" with "name" "Rule P2 {RID}"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  @AC_SIMPL-7924_AC4
  Scenario: A disabled rule is not linked to the documents of a new request
    Given the template has a rule "OFF"
      """
      {"type": "presence", "document": "Statutes", "active": false}
      """
    And the template has a presence check rule "ON" on "Statutes" that is not required and not for approval
    When "applicant1" has an onboarding request "R1"
    Then "R1" has no execution of the rule "OFF"
    And the rule "ON" of "R1" has the execution status "NOT_EXECUTED"

  @D8
  Scenario: A rule that is no longer valid is not linked to a new request
    Given the template has a rule "OLD"
      """
      {"type": "presence", "document": "Statutes", "validSince": "{NOW:-3d}", "validTo": "{NOW:-1d}"}
      """
    When "applicant1" has an onboarding request "R1"
    Then "R1" has no execution of the rule "OLD"

  @D8
  Scenario: A rule added after the request was created is not linked to it
    Given "applicant1" has an onboarding request "R1"
    And the template has a presence check rule "LATE" on "Statutes" that is required and not for approval
    Then "R1" has no execution of the rule "LATE"

  @D5 @negative
  Scenario: A rule on an unknown template answers 404
    Given the rule body "B" for "P1" is saved with
      """
      {"type": "presence", "document": "Statutes"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{UUID}/validationRules" with the saved body "B"
    Then the response is a problem "notFound" with status 404

  @D5 @negative
  Scenario: Reading an unknown rule answers 404
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules/{UUID}"
    Then the response is a problem "notFound" with status 404
