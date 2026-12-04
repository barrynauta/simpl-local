Feature: Onboarding procedure templates
  The T2IAA_M manages one template per participant type (D21): document templates,
  identity attributes, expiration timeframe and application instructions.
  Template CRUD runs on a participant type that has no template (the two free types).

  Background:
    Given a free participant type without a template

  @AC_SIMPL-5114_AC4 @AC_SIMPL-8410_AC1 @AC_SIMPL-9745_AC1 @AC_SIMPL-18235_AC1 @AC_SIMPL-20532_AC1 @D21 @D12 @BLG-oas-rdonly
  Scenario: The T2IAA_M creates a template with named document templates, a time unit and instructions
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"},
       "description": "Template {RID}",
       "documentTemplates": [
         {"name": "Statutes {RID}", "description": "Company statutes", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{CODE1}"}],
       "expirationTimeframe": 12, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "Upload the statutes {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "participantType.value" is "{VAR:FREE_PTYPE}"
    And the response field "expirationTimeframe" is the number 12
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the response field "applicationInstructions" is "Upload the statutes {RID}"
    And the response list "documentTemplates" has an item with "name" "Statutes {RID}" where "type" is "UPLOAD"
    And the response list "documentTemplates" has an item with "name" "Statutes {RID}" where "mimeType.value" is "application/pdf"
    And the response list "identityAttributes" has an item with "code" "{CODE1}"

  @AC_SIMPL-5114_AC1 @AC_SIMPL-8410_AC3 @AC_SIMPL-9745_AC3 @D21
  Scenario: The T2IAA_M reads a template by id with its document template names and time unit
    Given the free participant type has a template with the document "Passport {RID}"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}"
    Then the response status is 200
    And the response field "id" is "{VAR:FREE_TEMPLATE}"
    And the response list "documentTemplates" has an item with "name" "Passport {RID}"
    And the response field "expirationTimeframe" is present
    And the response field "expirationTimeframeTimeUnit" is present

  @AC_SIMPL-5114_AC5 @AC_SIMPL-24290_AC1 @D6 @D21
  Scenario Outline: "<user>" lists the templates
    Given the free participant type has a template with the document "Listed {RID}"
    When "<user>" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the list has an item with "id" "{VAR:FREE_TEMPLATE}"

    Examples:
      | user       |
      | manager1   |
      | applicant1 |

  @AC_SIMPL-5114_AC2 @AC_SIMPL-8410_AC2 @AC_SIMPL-9745_AC2 @AC_SIMPL-18235_AC3 @AC_SIMPL-20532_AC4 @D21 @D12
  Scenario: The T2IAA_M updates a template: renames a document, adds one, changes the timeframe and instructions
    Given the free participant type has a template with the document "Old name {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"},
       "description": "Template {RID} updated",
       "documentTemplates": [
         {"id": "{DOCTPL:Old name {RID}}", "name": "New name {RID}", "description": "renamed", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
         {"name": "Added {RID}", "description": "added", "mandatory": false,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{CODE1}"}],
       "expirationTimeframe": 3, "expirationTimeframeTimeUnit": "HOUR",
       "applicationInstructions": "Changed {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Template {RID} updated"
    And the response field "expirationTimeframe" is the number 3
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "applicationInstructions" is "Changed {RID}"
    And the response list "documentTemplates" has an item with "name" "New name {RID}"
    And the response list "documentTemplates" has an item with "name" "Added {RID}" where "type" is "UPLOAD"
    And the response list "documentTemplates" has no item with "name" "Old name {RID}"

  @AC_SIMPL-5114_AC3 @D21
  Scenario: The T2IAA_M deletes a template no request uses
    Given the free participant type has a template with the document "Gone {RID}"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}"
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the list has no item with "id" "{VAR:FREE_TEMPLATE}"

  @D21 @D5 @negative @API-37
  Scenario Outline: An unknown template id answers 404 on <method>, also on GET
    When "manager1" sends <method> "/v1/onboardingProcedureTemplates/{UUID}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "x", "documentTemplates": [],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |

  @D21 @negative @OWA-API8
  Scenario: A second template for the same participant type answers 409 duplicateResource
    Given the free participant type has a template with the document "First {RID}"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Second {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the list has no item with "description" "Second {RID}"

  @D21 @negative
  Scenario: A template an onboarding request references cannot be deleted
    Given the free participant type has a template with the document "Used {RID}"
    And "applicant1" has created the onboarding request "R1" for "{VAR:FREE_PTYPE}"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}"
    Then the response is a problem "resourceInUse" with status 409

  @AC_SIMPL-18235_AC2 @AC_SIMPL-18235_AC4 @D21
  Scenario Outline: Empty or blank application instructions are stored as absent (<how>)
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Blank {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "<value>"}
      """
    Then the response status is 201
    And the response field "applicationInstructions" is absent, null or empty
    When I save the response field "id" as "tid"
    And "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:tid}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Blank {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "<value>"}
      """
    Then the response status is 200
    And the response field "applicationInstructions" is absent, null or empty

    Examples:
      | how             | value |
      | empty           |       |
      | whitespace only | {SPACES:3} |

  @AC_SIMPL-18235_AC5 @D16 @negative @NFR-04 @BLG-req-valid
  Scenario: Application instructions longer than 2000 characters answer 400 and change nothing
    Given the free participant type has a template with the document "Instr {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Too long {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "{LONG:2001}"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the list has no item with "description" "Too long {RID}"

  @D16 @D21
  Scenario: Application instructions of exactly 2000 characters are accepted
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Max {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "{LONG:2000}"}
      """
    Then the response status is 201

  @AC_SIMPL-20532_AC2 @D21
  Scenario: On POST a document template with type null becomes UPLOAD
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Null type {RID}",
       "documentTemplates": [{"name": "Untyped {RID}", "description": "d", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the response list "documentTemplates" has an item with "name" "Untyped {RID}" where "type" is "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: On PUT a new document template with type null answers 400
    Given the free participant type has a template with the document "Typed {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "x",
       "documentTemplates": [
         {"id": "{DOCTPL:Typed {RID}}", "name": "Typed {RID}", "description": "d", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
         {"name": "New untyped {RID}", "description": "d", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}"
    Then the response list "documentTemplates" has no item with "name" "New untyped {RID}"

  @D21
  Scenario: On PUT an existing document template sent with type null keeps its type
    Given the free participant type has a template with the document "Keeps {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "x",
       "documentTemplates": [
         {"id": "{DOCTPL:Keeps {RID}}", "name": "Keeps {RID}", "description": "d", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response list "documentTemplates" has an item with "name" "Keeps {RID}" where "type" is "UPLOAD"

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: Changing the type of an existing document template answers 400
    Given the free participant type has a template with the document "Fixed {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "x",
       "documentTemplates": [
         {"id": "{DOCTPL:Fixed {RID}}", "name": "Fixed {RID}", "description": "d", "mandatory": false,
          "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-20532_AC3 @AC_SIMPL-20532_AC7 @D21 @negative @BLG-req-valid
  Scenario Outline: An invalid document template type answers 400 on <method>
    Given the free participant type has a template with the document "Base {RID}"
    When "manager1" sends <method> "<path>" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Invalid type {RID}",
       "documentTemplates": [{"name": "Bad {RID}", "description": "d", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "EIDAS_REMOTE_FETCH"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | method | path                                                  |
      | POST   | /v1/onboardingProcedureTemplates                      |
      | PUT    | /v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}  |

  @AC_SIMPL-20519_AC1 @D21 @D24
  Scenario: A template with one EIDAS document template is created with the EIDAS type
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "eIDAS {RID}",
       "documentTemplates": [{"name": "eID {RID}", "description": "eIDAS document", "mandatory": false,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the response list "documentTemplates" has an item with "name" "eID {RID}" where "type" is "EIDAS"

  @AC_SIMPL-20519_AC2 @D21 @negative
  Scenario: Two EIDAS document templates in one template answer 409 and nothing is stored
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Two eIDAS {RID}",
       "documentTemplates": [
         {"name": "eID one {RID}", "description": "d", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"},
         {"name": "eID two {RID}", "description": "d", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the list has no item with "description" "Two eIDAS {RID}"

  @AC_SIMPL-20519_AC3 @D21 @negative
  Scenario: Adding a second EIDAS document template on PUT answers 409
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "eIDAS {RID}",
       "documentTemplates": [{"name": "eID {RID}", "description": "d", "mandatory": false,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    And I save the response field "id" as "tid"
    And I save the response field "documentTemplates[0].id" as "eid_doc"
    And "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:tid}" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "eIDAS {RID}",
       "documentTemplates": [
         {"id": "{VAR:eid_doc}", "name": "eID {RID}", "description": "d", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"},
         {"name": "eID again {RID}", "description": "d", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"

  @wip @AC_SIMPL-20519_AC4 @AC_SIMPL-20519_AC5 @AC_SIMPL-20251_AC6 @D24 @negative
  Scenario: With the eIDAS feature disabled an EIDAS document template answers 403 featureDisabled
    # The build profile enables eIDAS; this needs a deployment with ONBOARDING_EIDAS_ENABLED=false.
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Disabled {RID}",
       "documentTemplates": [{"name": "eID {RID}", "description": "d", "mandatory": false,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "featureDisabled" with status 403
    And the problem detail contains "eIDAS Login feature disabled"

  @AC_SIMPL-24176_AC1 @D21 @D5 @negative
  Scenario: Removing a document template that a rule uses answers 409 resourceInUse (not 422)
    Given the "CONSUMER" onboarding procedure template has the standard content
    And the template has a presence check rule "P1" on "Extra document" that is required and not for approval
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}" with the body
      """
      {"participantType": {"id": "{PTYPE:CONSUMER}"}, "description": "Without extra {RID}",
       "documentTemplates": [
         {"id": "{DOCTPL:Main document}", "name": "Main document", "description": "d", "mandatory": true,
          "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{CODE1}"}], "expirationTimeframe": 1000, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "resourceInUse" with status 409
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}"
    Then the response list "documentTemplates" has an item with "name" "Extra document"

  @D21 @D5 @negative @BLG-req-valid @OWA-API8
  Scenario Outline: An invalid template body answers 400 and stores nothing: <case>
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the list has no item with "description" "Bad {RID}"
    And the list has no item with "participantType.id" "{VAR:FREE_PTYPE_ID}"

    Examples:
      | case                         | body                                                                                                                                                                           |
      | missing description          | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}          |
      | timeframe zero               | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 0, "expirationTimeframeTimeUnit": "DAY"} |
      | timeframe 1001               | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1001, "expirationTimeframeTimeUnit": "DAY"} |
      | unknown time unit            | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "WEEK"} |
      | unknown participant type id  | {"participantType": {"id": "{UUID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"} |
      | unknown mime type id         | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [{"name": "D", "description": "d", "mandatory": true, "mimeType": {"id": "{UUID}"}, "type": "UPLOAD"}], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"} |
      | unknown identity attribute   | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [{"code": "NO_SUCH_CODE_{RID}"}], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"} |
      | unknown property             | {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Bad {RID}", "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY", "colour": "red"} |

  @D16 @negative @NFR-04
  Scenario: More than 50 document templates answer 400
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with 51 document templates
    Then the response is a problem "invalidInput" with status 400

  @D31 @BLG-oas-rdonly
  Scenario: Server-owned template properties sent by the client are ignored
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Owned {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY",
       "id": "00000000-0000-0000-0000-000000000001", "creationTimestamp": "2000-01-01T00:00:00Z"}
      """
    Then the response status is 201
    And the response field "id" differs from "00000000-0000-0000-0000-000000000001"
    And the response field "creationTimestamp" does not start with "2000"

  # ------------------------------------------------------------------ template identity attributes

  @AC_SIMPL-7928_AC1 @D17
  Scenario: A new template without identity attributes lists none
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "No codes {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    And I save the response field "id" as "tid"
    And "manager1" sends GET "/v1/onboardingProcedureTemplates/{VAR:tid}/identityAttributes"
    Then the response status is 200
    And the response field "." is an empty list

  @AC_SIMPL-7928_AC2 @D17
  Scenario: PUT of template identity attributes replaces the selection
    Given the free participant type has a template with the document "Codes {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}/identityAttributes" with the body
      """
      [{"code": "{CODE2}"}]
      """
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}/identityAttributes"
    Then the response list "." has an item with "code" "{CODE2}"
    And the response list "." has no item with "code" "{CODE1}"

  @AC_SIMPL-7928_AC3 @AC_SIMPL-7928_AC4 @D17 @D5 @negative @BLG-req-valid
  Scenario Outline: An invalid identity attribute selection answers 400 and keeps the old one: <case>
    Given the free participant type has a template with the document "Codes {RID}"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}/identityAttributes" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{VAR:FREE_TEMPLATE}/identityAttributes"
    Then the response list "." has an item with "code" "{CODE1}"

    Examples:
      | case              | body                               |
      | unknown code      | [{"code": "NO_SUCH_CODE_{RID}"}]   |
      | missing code      | [{"name": "x"}]                    |
      | wrong type        | {"code": "{CODE2}"}                |
      | malformed JSON    | [{"code": "{CODE2}"                |

  @D16 @negative @NFR-04
  Scenario: More than 100 identity attributes in one PUT answer 400
    Given the free participant type has a template with the document "Many {RID}"
    When "manager1" sets 101 identity attributes on the template
    Then the response is a problem "invalidInput" with status 400

  @D21 @D5 @negative
  Scenario: Template identity attributes of an unknown template answer 404
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{UUID}/identityAttributes"
    Then the response is a problem "resourceNotFound" with status 404
