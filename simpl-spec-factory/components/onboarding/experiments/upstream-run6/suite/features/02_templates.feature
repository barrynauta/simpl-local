@templates
Feature: Onboarding procedure templates

  One template per participant type (D21). The T2IAA_M manages them; the applicant may list them (D6).

  @AC_SIMPL-5114_AC4 @AC_SIMPL-9745_AC1 @AC_SIMPL-18235_AC1 @AC_SIMPL-8410_AC1 @AC_SIMPL-20532_AC1 @D21
  Scenario: The T2IAA_M creates a template with named documents, a time unit and instructions
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And the template body for "INFRASTRUCTURE_PROVIDER" is saved as "B" with
      """
      {"applicationInstructions": "Read this first {RID}", "expirationTimeframe": 12, "expirationTimeframeTimeUnit": "HOUR"}
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response status is 201
    And the response field "id" is present
    And the response field "participantType.value" is "INFRASTRUCTURE_PROVIDER"
    And the response field "expirationTimeframe" is "12"
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "applicationInstructions" is "Read this first {RID}"
    And the response list "documentTemplates" has an item with "name" "Statutes" and "description" "Company statutes"
    And the response list "documentTemplates" has an item with "name" "Main document" and "type" "UPLOAD"

  @AC_SIMPL-5114_AC1 @AC_SIMPL-9745_AC3 @AC_SIMPL-8410_AC3
  Scenario: The T2IAA_M reads a template by id
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}"
    Then the response status is 200
    And the response field "id" is "{TEMPLATE}"
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the response list "documentTemplates" has an item with "name" "Statutes" and "mandatory" "true"
    And the response list "identityAttributes" has an item with "code" "{IA1}"

  @AC_SIMPL-5114_AC5
  Scenario: The T2IAA_M lists all templates with their ids
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" "{TEMPLATE}"
    And every item of the response list "" has the field "id"

  @AC_SIMPL-24290_AC1 @D6
  Scenario: The applicant lists the defined templates
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "applicant1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" "{TEMPLATE}"

  @AC_SIMPL-5114_AC2 @AC_SIMPL-9745_AC2 @AC_SIMPL-8410_AC2 @AC_SIMPL-18235_AC3
  Scenario: The T2IAA_M updates a template: description, names, time unit and instructions
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"description": "Changed {RID}", "expirationTimeframe": 3, "expirationTimeframeTimeUnit": "YEAR",
       "applicationInstructions": "New instructions {RID}",
       "documentChanges": {"Main document": {"name": "Main renamed", "description": "Renamed main"}}}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the response field "description" is "Changed {RID}"
    And the response field "expirationTimeframe" is "3"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"
    And the response field "applicationInstructions" is "New instructions {RID}"
    And the stored template of "CONSUMER" has the document template "Main renamed" with "description" "Renamed main"
    And the stored template of "CONSUMER" has no document template "Main document"

  @AC_SIMPL-5114_AC3 @D21
  Scenario: The T2IAA_M deletes a template that no request uses
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And the template body for "APPLICATION_PROVIDER" is saved as "B"
    And "manager1" sends POST of the saved template body "B"
    And the response status is 201
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response status is 204
    And the template list has no template for "APPLICATION_PROVIDER"

  @D21 @negative
  Scenario: A template that a request references cannot be deleted
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TEMPLATE}"
    Then the response is a problem "conflict" with status 409
    And the request "R1" still exists

  @D21 @negative
  Scenario: A second template for the same participant type answers 409
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template body for "CONSUMER" is saved as "B"
    When "manager1" sends POST of the saved template body "B"
    Then the response is a problem "conflict" with status 409

  @D5
  Scenario: Reading an unknown template answers 204 (D5 amended)
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{UUID}"
    Then the response status is 204
    And the response body is empty

  @AC_SIMPL-18235_AC2 @D57
  Scenario: A template created with empty instructions keeps them empty
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      {"applicationInstructions": ""}
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response status is 201
    And the response field "applicationInstructions" is empty or absent

  @AC_SIMPL-18235_AC4 @D57
  Scenario: Updating a template with empty instructions empties them
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"applicationInstructions": "Old instructions {RID}"}
      """
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"applicationInstructions": ""}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the response field "applicationInstructions" is empty or absent

  @AC_SIMPL-18235_AC5 @negative
  Scenario: Instructions longer than 2000 characters answer 400 and nothing changes
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"applicationInstructions": "Kept {RID}"}
      """
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"applicationInstructions": "{STR:2001:x}"}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the stored template of "CONSUMER" has the field "applicationInstructions" "Kept {RID}"

  @AC_SIMPL-20532_AC2 @D21
  Scenario: A document template without a type is created as UPLOAD
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      {"documentTemplates": [{"name": "Untyped", "description": "No type", "mandatory": true, "mimeType": "application/pdf", "type": null}]}
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response status is 201
    And the response list "documentTemplates" has an item with "name" "Untyped" and "type" "UPLOAD"

  @AC_SIMPL-20532_AC3 @negative
  Scenario: A document template with an unknown type is refused on creation
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      {"documentTemplates": [{"name": "Odd", "description": "Odd type", "mandatory": true, "mimeType": "application/pdf", "type": "FAX"}]}
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response is a problem "badRequest" with status 400
    And the template list has no template for "DATA_PROVIDER"

  @AC_SIMPL-20532_AC4 @D21
  Scenario: A new typed document template is added by PUT
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "Added {RID}", "description": "Added", "mandatory": false, "mime": "application/pdf", "type": "UPLOAD"}]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the stored template of "CONSUMER" has the document template "Added {RID}" with "type" "UPLOAD"

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: The type of an existing document template cannot change by PUT
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"documentChanges": {"Main document": {"type": "EIDAS"}}}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the stored template of "CONSUMER" has the document template "Main document" with "type" "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: A new document template without a type is refused on PUT
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "No type {RID}", "description": "x", "mandatory": false, "mime": "application/pdf", "type": null}]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the stored template of "CONSUMER" has no document template "No type {RID}"

  @D21
  Scenario: An existing document template sent without a type keeps its type
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"documentChanges": {"Main document": {"type": null}}}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the stored template of "CONSUMER" has the document template "Main document" with "type" "UPLOAD"

  @AC_SIMPL-20532_AC7 @negative
  Scenario: A document template with an unknown type is refused on PUT
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"addDocumentTemplates": [{"name": "Odd {RID}", "description": "x", "mandatory": false, "mime": "application/pdf", "type": "FAX"}]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "badRequest" with status 400
    And the stored template of "CONSUMER" has no document template "Odd {RID}"

  @AC_SIMPL-24176_AC1 @D21 @D5 @negative
  Scenario: Removing a document template that a rule uses answers 422 and keeps it
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template has a presence check rule "P1" on "Main document" that is not required and not for approval
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"removeDocuments": ["Main document"]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response is a problem "unprocessableEntity" with status 422
    And the stored template of "CONSUMER" has the document template "Main document" with "type" "UPLOAD"

  @D21
  Scenario: Removing a document template that no rule uses is allowed
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"removeDocuments": ["Extra document"]}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the stored template of "CONSUMER" has no document template "Extra document"

  @D5 @negative @OWA-API3
  Scenario Outline: A template body breaking the schema is refused: <case>
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      <change>
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response is a problem "badRequest" with status 400
    And the template list has no template for "DATA_PROVIDER"

    Examples:
      | case                         | change                                                |
      | timeframe above 1000         | {"expirationTimeframe": 1001}                         |
      | negative timeframe           | {"expirationTimeframe": -1}                           |
      | unknown time unit            | {"expirationTimeframeTimeUnit": "WEEK"}               |
      | missing description          | {"description": null}                                 |
      | missing identity attributes  | {"identityAttributes": null}                          |
      | unknown participant type id  | {"participantType": {"id": "{UUID}"}}                 |
      | unknown MIME type id         | {"documentTemplates": [{"name": "X", "description": "x", "mandatory": true, "mimeType": {"id": "{UUID}"}, "type": "UPLOAD"}]} |
      | document name too long       | {"documentTemplates": [{"name": "{STR:51:n}", "description": "x", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"}]} |

  @D12 @D17
  Scenario Outline: Edge values accepted on a template: <case>
    Given no onboarding procedure template exists for "DATA_PROVIDER"
    And the template body for "DATA_PROVIDER" is saved as "B" with
      """
      <change>
      """
    When "manager1" sends POST of the saved template body "B"
    Then the response status is 201

    Examples:
      | case                          | change                          |
      | timeframe 0                   | {"expirationTimeframe": 0}      |
      | timeframe 1000                | {"expirationTimeframe": 1000}   |
      | empty identity attribute list | {"identityAttributes": []}      |

  @AC_SIMPL-19809_AC1
  Scenario: The applicant reads the instructions of the template on their request
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"applicationInstructions": "Please upload signed statutes {RID}"}
      """
    And "applicant1" has an onboarding request "R1"
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is "Please upload signed statutes {RID}"

  @AC_SIMPL-19809_AC2 @D57
  Scenario: Without instructions on the template the request carries no instructions field
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And "applicant1" has an onboarding request "R1"
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent

  @D25
  Scenario: Instructions with a control character are stored as sent (D25 amended: nothing refused)
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the body of the template of "CONSUMER" is saved as "B" with
      """
      {"applicationInstructions": "Bell \u0007 {RID}"}
      """
    When "manager1" sends PUT for the template of "CONSUMER" with the saved body "B"
    Then the response status is 200
    And the response field "applicationInstructions" is the field "applicationInstructions" of the saved body "B"
