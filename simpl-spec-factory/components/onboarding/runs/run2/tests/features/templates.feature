Feature: Onboarding procedure templates
  CRUD of onboarding procedure templates by the T2IAA_M (SIMPL-5114, SIMPL-8410,
  SIMPL-9745, SIMPL-18235, SIMPL-20532, SIMPL-24176, SIMPL-24290, D21, D57, D73).
  Create and delete scenarios use the participant type APPLICATION_PROVIDER, for which
  no onboarding request is ever made.

  @AC_SIMPL-5114_AC4 @AC_SIMPL-8410_AC1 @AC_SIMPL-9745_AC1 @AC_SIMPL-18235_AC1 @D21
  Scenario: The T2IAA_M creates a template with named documents, a time unit and instructions
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Statutes {RID}", "description": "Company statutes", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{CODE:0}"}],
       "expirationTimeframe": 30, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "Upload the statutes {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "expirationTimeframe" is the number 30
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the response field "applicationInstructions" is "Upload the statutes {RID}"
    And the response list "documentTemplates" contains an item with "name" equal to "Statutes {RID}"
    And the response list "documentTemplates" contains an item with "description" equal to "Company statutes"

  @AC_SIMPL-5114_AC1 @AC_SIMPL-8410_AC3 @AC_SIMPL-9745_AC3 @D21
  Scenario: The T2IAA_M reads a template with the name of each document template and the time unit
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents:
      | name            | mandatory |
      | Passport {RID}  | true      |
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response status is 200
    And the response list "documentTemplates" contains an item with "name" equal to "Passport {RID}"
    And the response field "expirationTimeframe" is the number 10
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-5114_AC2 @AC_SIMPL-8410_AC2 @AC_SIMPL-9745_AC2 @AC_SIMPL-18235_AC3 @D21
  Scenario: The T2IAA_M updates a template: document name, time unit and instructions
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents:
      | name          | mandatory |
      | Old {RID}     | true      |
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Old {RID}}", "name": "New {RID}", "description": "Renamed",
                              "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [],
       "expirationTimeframe": 2, "expirationTimeframeTimeUnit": "YEAR",
       "applicationInstructions": "New instructions {RID}"}
      """
    Then the response status is 200
    And the response list "documentTemplates" contains an item with "name" equal to "New {RID}"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"
    And the response field "applicationInstructions" is "New instructions {RID}"

  @AC_SIMPL-5114_AC3 @D21
  Scenario: The T2IAA_M deletes a template that no request references
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response list "$" contains no item with "participantType.value" equal to "APPLICATION_PROVIDER"

  @AC_SIMPL-5114_AC5 @D21
  Scenario: The T2IAA_M lists every template with its id
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "$" contains an item with "participantType.value" equal to "CONSUMER"
    And every item of the response list "$" has the fields "id,participantType"

  @AC_SIMPL-24290_AC1 @D6
  Scenario: The APPLICANT lists the templates
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "applicant1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "$" contains an item with "participantType.value" equal to "CONSUMER"

  @AC_SIMPL-5114_AC6 @D6 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M the template operations answer 403 (D6)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "<user>" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                                                          |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{TPL:CONSUMER}               |
      | notary1    | GET    | /v1/onboardingProcedureTemplates/{TPL:CONSUMER}               |
      | applicant1 | DELETE | /v1/onboardingProcedureTemplates/{TPL:CONSUMER}               |
      | notary1    | DELETE | /v1/onboardingProcedureTemplates/{TPL:CONSUMER}               |
      | other1     | GET    | /v1/onboardingProcedureTemplates                              |

  @AC_SIMPL-5114_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M creating or updating a template answers 403
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "<user>" sends <method> "<path>" with body:
      """
      {"participantType": {"id": "{PTID:CONSUMER}"}, "documentTemplates": [], "identityAttributes": [],
       "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                                              |
      | notary1    | POST   | /v1/onboardingProcedureTemplates                  |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{TPL:CONSUMER}   |

  @D21 @D5 @negative
  Scenario: Reading an unknown template answers 404, not 204 (D5)
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  @D21 @negative
  Scenario Outline: Updating or deleting an unknown template answers 404 (D21)
    When "manager1" sends <method> "/v1/onboardingProcedureTemplates/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | DELETE |

  @D21 @negative
  Scenario: A second template for the same participant type answers 409 duplicateResource (D21)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:CONSUMER}"},
       "documentTemplates": [{"name": "Document A", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409

  @D21 @negative
  Scenario: A template that a request references cannot be deleted (D21)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    And "applicant1" has created an onboarding request for "CONSUMER"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{TPL:CONSUMER}"
    Then the response is a problem "resourceInUse" with status 409
    And the onboarding request still exists

  @D21 @D12 @negative
  Scenario Outline: An invalid template body answers 400 and nothing is stored (D21, D12)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Doc {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], <rest>}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response list "$" contains no item with "participantType.value" equal to "APPLICATION_PROVIDER"

    Examples:
      | rest                                                                  |
      | "expirationTimeframe": 0, "expirationTimeframeTimeUnit": "DAY"        |
      | "expirationTimeframe": 1001, "expirationTimeframeTimeUnit": "DAY"     |
      | "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "WEEK"       |
      | "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY", "applicationInstructions": "{LONG:2001}" |

  @D21 @D11 @negative
  Scenario: A document template with an unknown MIME type id answers 400 (D5 step 6)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Doc {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{UNKNOWN}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @D73 @negative
  Scenario: An unknown identity attribute code at template creation answers 400 (D73)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Doc {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "NO_SUCH_CODE_{RID}"}], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response list "$" contains no item with "participantType.value" equal to "APPLICATION_PROVIDER"

  @D73 @negative
  Scenario: An unknown identity attribute code on a template update answers 400 (D73)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "NO_SUCH_CODE_{RID}"}], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  # ------------------------------------------------------------------ instructions

  @AC_SIMPL-18235_AC2 @D21 @D57
  Scenario Outline: Empty or whitespace-only instructions on create are stored as absent (D21, D57)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Doc {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "<text>"}
      """
    Then the response status is 201
    And the response field "applicationInstructions" is not in the JSON object
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response field "applicationInstructions" is not in the JSON object

    Examples:
      | text       |
      |            |
      | {SPACES:3} |

  @AC_SIMPL-18235_AC4 @D21 @D57
  Scenario: Empty instructions on update empty the stored instructions (D21, D57)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "Something {RID}"}
      """
    Then the response status is 200
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": ""}
      """
    Then the response status is 200
    And the response field "applicationInstructions" is not in the JSON object

  @AC_SIMPL-18235_AC5 @D16 @NFR-04 @negative
  Scenario: Instructions longer than 2000 characters on update answer 400 (D16)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "{LONG:2001}"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response field "expirationTimeframe" is the number 10

  @D16
  Scenario: Instructions of exactly 2000 characters are accepted (D16)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "{LONG:2000}"}
      """
    Then the response status is 200

  @D25 @negative
  Scenario: Instructions with a control character answer 400 (D25)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY",
       "applicationInstructions": "Bell \u0007 {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  # ------------------------------------------------------------------ document template types

  @AC_SIMPL-20532_AC1 @D21 @D24
  Scenario: Each document template is created with the type given (D21)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Upload {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
                             {"name": "Eid {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the response list "documentTemplates" contains an item with "type" equal to "UPLOAD"
    And the response list "documentTemplates" contains an item with "type" equal to "EIDAS"

  @AC_SIMPL-20532_AC2 @D21
  Scenario: A document template with type null on POST becomes UPLOAD (D21)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Untyped {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the response field "documentTemplates[0].type" is "UPLOAD"

  @AC_SIMPL-20532_AC3 @AC_SIMPL-20532_AC7 @D21 @negative
  Scenario Outline: An invalid document template type answers 400 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends <method> "<path>" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Bad {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "EIDAS_REMOTE_FETCH"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "<problem>" with status <code>

    Examples:
      | method | path                                                        | problem           | code |
      | PUT    | /v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER} | invalidInput      | 400  |

  @AC_SIMPL-20532_AC3 @D21 @negative
  Scenario: An invalid document template type on POST answers 400 (D21)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"name": "Bad {RID}", "description": "x", "mandatory": true, "mimeType": {"id": "{MIME:application/pdf}"}, "type": "SCANNED"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-20532_AC4 @D21
  Scenario: A new typed document template is added on PUT (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
                             {"name": "Added {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:image/png}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response list "documentTemplates" contains an item with "name" equal to "Added {RID}"

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: Changing the type of an existing document template answers 400 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/json}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response field "documentTemplates[0].type" is "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: A new document template with type null on PUT answers 400 (D21)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"},
                             {"name": "Untyped {RID}", "description": "x", "mandatory": false, "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @D21
  Scenario: An existing document template sent with type null on PUT keeps its type (D21 refines SIMPL-20532/AC6)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response field "documentTemplates[0].type" is "UPLOAD"

  @AC_SIMPL-24176_AC1 @D21 @D5 @negative
  Scenario: Removing a document template that a rule uses answers 409 resourceInUse (D5 replaces 422)
    Given an onboarding procedure template exists for "APPLICATION_PROVIDER" with the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |
    And the template for "APPLICATION_PROVIDER" has an active presence check rule "onB" on "Document B" with required true and auto approval false
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}" with body:
      """
      {"participantType": {"id": "{PTID:APPLICATION_PROVIDER}"},
       "documentTemplates": [{"id": "{TPLDOC:APPLICATION_PROVIDER|Document A}", "name": "Document A", "description": "x", "mandatory": true,
                              "mimeType": {"id": "{MIME:application/pdf}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "resourceInUse" with status 409
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TPL:APPLICATION_PROVIDER}"
    Then the response list "documentTemplates" contains an item with "name" equal to "Document B"
