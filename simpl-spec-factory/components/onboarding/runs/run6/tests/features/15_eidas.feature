@eidas
Feature: eIDAS documents, attributes and rules (feature enabled on the main backend)

  The eIDAS data are fetched from the Tier 1 authentication provider of the stack. Which attributes that
  provider returns for eidas1 is learnt from a probe request ("present" and "absent" attributes).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"addDocumentTemplates": [{"name": "eID", "description": "eIDAS identity document", "mandatory": false,
                                 "mimeType": "application/json", "type": "EIDAS"}]}
      """

  @AC_SIMPL-20519_AC1 @D21 @D24
  Scenario: A template with an eIDAS document template is created
    Then the stored template of "CONSUMER" has the document template "eID" with "type" "EIDAS"

  @AC_SIMPL-20519_AC2 @D21 @negative
  Scenario: Two eIDAS document templates in one new template answer 409
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      {"addDocumentTemplates": [
        {"name": "eID 1", "description": "x", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"},
        {"name": "eID 2", "description": "y", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "There can be only one document template of type eIDAS for each onboarding template"
    And the template list has no template for "DATA_PROVIDER"

  @AC_SIMPL-20519_AC3 @D21 @negative
  Scenario: Adding a second eIDAS document template by PUT answers 409
    Given the body of the template of "CONSUMER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "eID 2", "description": "y", "mandatory": false, "mime": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "There can be only one document template of type eIDAS for each onboarding template"
    And the stored template of "CONSUMER" has no document template "eID 2"

  @AC_SIMPL-20637_AC1 @D24
  Scenario: The T2IAA_M lists the eIDAS attribute catalogue
    When "manager1" sends GET "/v1/eidasAttributes"
    Then the response status is 200
    And the response list "" has at least 1 items
    And every item of the response list "" has the field "uri"
    And every item of the response list "" has the field "friendlyName"
    And every item of the response list "" has the field "humanReadableName"
    And every item of the response list "" has the field "personType"
    And every item of the response list "" has the field "category"

  @AC_SIMPL-20249_AC1 @AC_SIMPL-20596_AC1 @D10 @D24
  Scenario: An eIDAS applicant fetches the eIDAS document and reads its attributes
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    When "eidas1" fetches the eIDAS data into the document "eID" of "R1"
    Then the response status is 204
    And the document "eID" of "R1" has "hasContent" "true"
    When "eidas1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" has at least 1 items
    And every item of the response list "" has the field "value"

  @AC_SIMPL-20596_AC2 @D24
  Scenario: The NOTARY reads the eIDAS attributes of a request
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has fetched the eIDAS data into the document "eID" of "R1"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" has at least 1 items

  @D53
  Scenario Outline: Reading eIDAS attributes before any fetch answers 200 with an empty list (<user>)
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|eID}/eidasAttributes"
    Then the response status is 200
    And the response list "" is empty

    Examples:
      | user    |
      | eidas1  |
      | notary1 |

  @AC_SIMPL-20596_AC6 @D53 @negative
  Scenario: The NOTARY reading eIDAS attributes of a document that is not eIDAS gets 400
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}/eidasAttributes"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "eIDAS attributes are available only on documents of type eIDAS"

  @AC_SIMPL-20249_AC2 @D10 @negative
  Scenario: An applicant who did not log in with eIDAS cannot fetch eIDAS data
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" fetches the eIDAS data into the document "eID" of "R1"
    Then the response is a problem "conflict" with status 409
    And the problem title contains "Only users authenticated via eIDAS can upload this document"
    And the document "eID" of "R1" has "hasContent" "false"

  @AC_SIMPL-20249_AC3 @D4 @negative
  Scenario: Fetching eIDAS data into a document that is not eIDAS answers 400
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    When "eidas1" fetches the eIDAS data into the document "Statutes" of "R1"
    Then the response is a problem "badRequest" with status 400
    And the problem title contains "This operation is allowed only on a document of type eIDAS"

  @D10 @negative
  Scenario: Fetching eIDAS data outside IN_PROGRESS answers 409
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1" in status "IN_REVIEW"
    When "eidas1" fetches the eIDAS data into the document "eID" of "R1"
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "Operation not permitted"

  @AC_SIMPL-20251_AC1 @D24
  Scenario: The T2IAA_M creates an eIDAS rule
    Given I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the rule body "B" for "E1" is saved with
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response status is 201
    And the response field "ruleType" is "EIDAS"
    And the response field "eidasAttributeCondition" is "IS_PRESENT"

  @AC_SIMPL-20251_AC1 @D24 @negative
  Scenario: An eIDAS rule with the CONTAINS condition and no value answers 400
    Given I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the rule body "B" for "E1" is saved with
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "CONTAINS"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response is a problem "badRequest" with status 400

  @D24 @D5 @negative
  Scenario: An eIDAS rule naming an unknown eIDAS attribute answers 400
    Given the rule body "B" for "E1" is saved with
      """
      {"type": "eidas", "document": "eID", "attribute": "{UUID}", "condition": "IS_PRESENT"}
      """
    When "manager1" sends POST "/v1/onboardingProcedureTemplates/{TEMPLATE}/validationRules" with the saved body "B"
    Then the response is a problem "badRequest" with status 400

  @AC_SIMPL-20251_AC2 @D24
  Scenario: The T2IAA_M updates an eIDAS rule
    Given I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    When "manager1" puts the rule "E1" with
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "CONTAINS", "value": "x{RID}"}
      """
    Then the response status is 200
    And the rule list of the template has the rule "E1" with "eidasAttributeCondition" "CONTAINS"

  @AC_SIMPL-20251_AC3 @negative
  Scenario: An eIDAS rule cannot change its type
    Given I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    When "manager1" puts the rule "E1" with
      """
      {"type": "presence", "document": "eID"}
      """
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "The rule type cannot be modified"
    And the rule list of the template has the rule "E1" with "ruleType" "EIDAS"

  @AC_SIMPL-20623_AC1 @AC_SIMPL-20623_AC2 @AC_SIMPL-20623_AC3 @AC_SIMPL-20623_AC4 @D24 @D8
  Scenario Outline: An eIDAS rule <condition> on a <which> attribute evaluates to <outcome>
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "PROBE"
    And "eidas1" has fetched the eIDAS data into the document "eID" of "PROBE"
    And I save an eIDAS attribute present in the document "eID" of "PROBE" as "PRESENT"
    And I save an eIDAS attribute absent from the document "eID" of "PROBE" as "ABSENT"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{<attr>}", "personType": "{<attr>_PT}", "condition": "<condition>", "value": <value>, "required": false}
      """
    And "eidas1" has an onboarding request "R1" with the organisation "Eval {RID}"
    And "eidas1" has fetched the eIDAS data into the document "eID" of "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    When "eidas1" submits "R1"
    Then the request "R1" reaches status "IN_REVIEW"
    And the rule "E1" of "R1" has the execution status "<outcome>"

    Examples:
      | condition  | which                  | attr    | value                 | outcome  |
      | IS_PRESENT | present                | PRESENT | null                  | SUCCESS  |
      | IS_PRESENT | absent                 | ABSENT  | null                  | REJECTED |
      | CONTAINS   | present, matching      | PRESENT | "{PRESENT_VALUE}"     | SUCCESS  |
      | CONTAINS   | present, not matching  | PRESENT | "zz-no-match-{RID}"   | REJECTED |

  @D10
  Scenario: A second fetch overwrites the eIDAS document and resets its rule executions
    Given "eidas1" has no onboarding request
    And I save the id of the first eIDAS attribute of the catalogue as "EA"
    And the template has a rule "E1"
      """
      {"type": "eidas", "document": "eID", "attribute": "{EA}", "personType": "{EA_PT}", "condition": "IS_PRESENT"}
      """
    And the template has a rule "P1"
      """
      {"type": "presence", "document": "Main document", "required": true}
      """
    And "eidas1" has an onboarding request "R1"
    And "eidas1" has fetched the eIDAS data into the document "eID" of "R1"
    And "eidas1" has uploaded all mandatory documents of "R1"
    And "eidas1" has submitted "R1"
    And the request "R1" reaches status "IN_PROGRESS"
    And the rule "E1" of "R1" has an execution status other than "NOT_EXECUTED"
    When "eidas1" fetches the eIDAS data into the document "eID" of "R1"
    Then the response status is 204
    And the rule "E1" of "R1" has the execution status "NOT_EXECUTED"

  @AC_SIMPL-20623_AC5 @D24 @wip
  Scenario: An unexpected error during eIDAS evaluation gives a FAULT
    # No way to provoke an internal error of the eIDAS evaluation through the API (COVERAGE.md).
    Given "eidas1" has no onboarding request
    And "eidas1" has an onboarding request "R1"
    When an unexpected error is forced in the eIDAS evaluation of "R1"
    Then the request "R1" reaches status "IN_REVIEW"
