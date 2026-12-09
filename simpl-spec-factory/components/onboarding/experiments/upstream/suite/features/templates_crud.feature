Feature: Onboarding procedure templates (API)
  The onboarding template manager (T2IAA_M) creates, reads, updates and deletes the
  onboarding procedure template of a participant type, with its document templates,
  identity attributes, expiration timeframe and application instructions.

  Background:
    Given I save identity attribute code number 1 as "IA1"
    And I save the managed MIME type "application/pdf" as "PDF"

  # ---- SIMPL-5114: CRUD -------------------------------------------------------------------

  @AC_SIMPL-5114_AC1 @AC_SIMPL-8410_AC3 @AC_SIMPL-9745_AC3 @D21 @D12
  Scenario: The template manager reads a template by id, with document names and the timeframe unit
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 200
    And the response field "id" is "{T.id}"
    And the response field "participantType.value" is "CONSUMER"
    And the response list "documentTemplates" has an item with "name" equal to "Statutes"
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

  @AC_SIMPL-5114_AC2 @AC_SIMPL-8410_AC2 @AC_SIMPL-9745_AC2 @D21 @D12
  Scenario: The template manager updates a template, its document template name and its timeframe
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Articles", "description": "Articles of association",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response list "documentTemplates" has an item with "name" equal to "Articles"
    And the response list "documentTemplates" has an item with "description" equal to "Articles of association"
    And the response field "expirationTimeframe" is "5"
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response list "documentTemplates" has an item with "name" equal to "Articles"
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-5114_AC3 @D21
  Scenario: The template manager deletes a template that no request references
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 204
    And the template with id "{T.id}" is not listed
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5114_AC4 @AC_SIMPL-8410_AC1 @AC_SIMPL-9745_AC1 @D21 @D12
  Scenario: The template manager creates a template with named document templates and a timeframe unit
    Given I save the template body for "DATA_PROVIDER" as "B"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {B}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    And the response field "id" is a UUID
    And the response field "participantType.value" is "DATA_PROVIDER"
    And the response list "documentTemplates" has an item with "name" equal to "Statutes"
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

  @AC_SIMPL-5114_AC5 @D21 @D33
  Scenario: The template manager lists every template with its id
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" equal to "{T.id}"
    And every item of the response list "" has the field "id"
    And the response field "" has at most 4 items

  @AC_SIMPL-5114_AC6 @D6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot manage templates (<user> <method>)
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When <user> sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                                         |
      | notary1    | GET    | /v1/onboardingProcedureTemplates/{T.id}       |
      | notary1    | DELETE | /v1/onboardingProcedureTemplates/{T.id}       |
      | notary1    | GET    | /v1/onboardingProcedureTemplates              |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{T.id}       |
      | applicant1 | DELETE | /v1/onboardingProcedureTemplates/{T.id}       |
      | other1     | GET    | /v1/onboardingProcedureTemplates              |

  @AC_SIMPL-5114_AC6 @D6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot create or update a template (<user> <method>)
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And I save the template body for "APPLICATION_PROVIDER" as "B"
    When <user> sends <method> "<path>" with body
      """
      {B}
      """
    Then the response is a problem "accessDenied" with status 403
    And the template list has no template for "APPLICATION_PROVIDER"

    Examples:
      | user       | method | path                                    |
      | notary1    | POST   | /v1/onboardingProcedureTemplates        |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates        |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{T.id} |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{T.id} |

  @D6 @D26
  Scenario: An APPLICANT may list the templates
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When applicant1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" equal to "{T.id}"

  @D21 @D26 @negative
  Scenario: Template operations without a token answer 401
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When an anonymous caller sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response is a problem "authenticationRequired" with status 401

  # ---- D21: one template per participant type, delete rules, unknown ids -------------------

  @D21 @negative
  Scenario: A second template for the same participant type is refused
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Second {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the template "T" is still listed

  @D21 @negative
  Scenario: A template that an onboarding request references cannot be deleted
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R"
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response is a problem "resourceInUse" with status 409
    And the template "T" is still listed
    And the request "R" still exists

  @D21
  Scenario: A template with rules can be deleted
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes"}
      """
    When manager1 sends DELETE "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 204
    And the template with id "{T.id}" is not listed

  @D21 @D5 @negative
  Scenario Outline: An unknown template id answers 404 (<method>)
    Given the value "X" is a random UUID
    When manager1 sends <method> "/v1/onboardingProcedureTemplates/{X}<suffix>"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method | suffix              |
      | GET    |                     |
      | DELETE |                     |
      | GET    | /identityAttributes |
      | GET    | /validationRules    |

  @D21 @D5 @negative
  Scenario: Updating an unknown template id answers 404
    Given the value "X" is a random UUID
    And I save the template body for "APPLICATION_PROVIDER" as "B"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{X}" with body
      """
      {B}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the template list has no template for "APPLICATION_PROVIDER"

  @D21 @D5 @D33 @negative
  Scenario: A template for an unknown participant type id is refused with 400
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{uuid}"}, "description": "Unknown type {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @D11 @D5 @negative
  Scenario: A document template with an unknown MIME type id is refused with 400
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Unknown mime {RID}",
       "documentTemplates": [{"name": "Statutes", "description": "d", "mandatory": true, "mimeType": {"id": "{uuid}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  @D31 @negative
  Scenario: An unknown property in a template body is refused with 400
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Unknown prop {RID}", "active": true,
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  # ---- D12: timeframe limits on templates -------------------------------------------------

  @D12 @NFR-04 @negative
  Scenario Outline: A template timeframe outside 1 to 1000 or with an unknown unit is refused (<value> <unit>)
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Timeframe {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

    Examples:
      | value | unit  |
      | 0     | DAY   |
      | 1001  | HOUR  |
      | 6     | MONTH |
      | -1    | YEAR  |

  @D12
  Scenario Outline: The timeframe bounds 1 and 1000 are accepted (<value> <unit>)
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Bounds {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    And the response field "expirationTimeframe" is "<value>"
    And the response field "expirationTimeframeTimeUnit" is "<unit>"

    Examples:
      | value | unit |
      | 1     | HOUR |
      | 1000  | YEAR |

  # ---- SIMPL-18235, SIMPL-19809, D21, D25, D57: application instructions --------------------

  @AC_SIMPL-18235_AC1 @D21 @D25
  Scenario: A template is created with application instructions
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Instructions {RID}", "applicationInstructions": "Upload the statutes.\nThen submit.",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{NEW}"
    Then the response field "applicationInstructions" equals JSON "Upload the statutes.\nThen submit."

  @AC_SIMPL-18235_AC2 @D21 @D57
  Scenario Outline: A template created with empty application instructions omits the field (<label>)
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Empty instructions {RID}", "applicationInstructions": "<value>",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    And the response field "applicationInstructions" is absent
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{NEW}"
    Then the response field "applicationInstructions" is absent

    Examples:
      | label           | value |
      | empty           |       |
      | whitespace only | \\t \\n  |

  @AC_SIMPL-18235_AC3 @D21
  Scenario: A template update sets new application instructions
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Old instructions"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}", "applicationInstructions": "New instructions {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the response field "applicationInstructions" is "New instructions {RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" is "New instructions {RID}"

  @AC_SIMPL-18235_AC4 @D21 @D57
  Scenario: A template update with empty application instructions removes them
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Old instructions"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}", "applicationInstructions": "",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the response field "applicationInstructions" is absent
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" is absent

  @AC_SIMPL-18235_AC5 @D16 @NFR-04 @negative
  Scenario: Application instructions longer than 2000 characters are refused
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Old instructions"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}", "applicationInstructions": "{repeat:a:2001}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" is "Old instructions"

  @D16
  Scenario: Application instructions of exactly 2000 characters are accepted
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "{repeat:b:2000}"}
      """
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" is "{repeat:b:2000}"

  @D25 @negative
  Scenario: Application instructions with a control character are refused
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Old instructions"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}", "applicationInstructions": "Bell \u0007 here",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" is "Old instructions"

  @D25
  Scenario: Application instructions with markup are stored and returned as plain text
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "<b>Bold</b>\tand a tab"}
      """
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "applicationInstructions" equals JSON "<b>Bold</b>\tand a tab"

  @AC_SIMPL-19809_AC1 @D21
  Scenario: The applicant reads the application instructions of the request's template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"instructions": "Upload the statutes {RID}"}
      """
    And applicant1 has an onboarding request "R"
    When applicant1 sends GET "/v1/onboardingRequests/{R.id}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the statutes {RID}"

  @AC_SIMPL-19809_AC2 @D21 @D57
  Scenario: Without application instructions the request omits the field
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R"
    When applicant1 sends GET "/v1/onboardingRequests/{R.id}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent

  # ---- SIMPL-7928, D73: identity attributes of a template ----------------------------------

  @AC_SIMPL-7928_AC1 @D17
  Scenario: A template just created without identity attributes has an empty list
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": 0}
      """
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response status is 200
    And the response body is a list of 0 items

  @AC_SIMPL-7928_AC2 @D17 @D73
  Scenario: Putting identity attributes replaces the template's list
    Given I save identity attribute code number 2 as "IA2"
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with body
      """
      [{"code": "{IA2}"}]
      """
    Then the response status is 204
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response body is a list of 1 items
    And the response list "" has an item with "code" equal to "{IA2}"
    And the response list "" has no item with "code" equal to "{IA1}"

  @AC_SIMPL-7928_AC3 @D73 @D17 @negative
  Scenario: An identity attribute code unknown to the Security Attributes Provider is refused
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with body
      """
      [{"code": "UNKNOWN-{RID}"}]
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "UNKNOWN-{RID}"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response body is a list of 1 items
    And the response list "" has an item with "code" equal to "{IA1}"

  @AC_SIMPL-7928_AC4 @D31 @negative
  Scenario Outline: A malformed identity attribute body is refused (<label>)
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with body and content type "application/json"
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA1}"

    Examples:
      | label          | body                       |
      | missing code   | [{}]                       |
      | wrong type     | [{"code": 12}]             |
      | not an array   | {"code": "x"}              |
      | malformed JSON | [{"code": "x"             |
      | unknown member | [{"code": "{IA1}", "x": 1}] |

  @D16 @NFR-04 @negative
  Scenario: More than 100 identity attributes in one PUT are refused
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And I save 101 copies of the template JSON entry as "L"
      """
      {"code": "{IA1}"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with body
      """
      {L}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-7928_AC5 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot set template identity attributes (<user>)
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    When <user> sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with body
      """
      []
      """
    Then the response is a problem "accessDenied" with status 403
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response body is a list of 1 items

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @D73 @negative
  Scenario: Creating a template with an unknown identity attribute code is refused
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Unknown code {RID}",
       "documentTemplates": [], "identityAttributes": [{"code": "UNKNOWN-{RID}"}], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  @D73 @negative
  Scenario: Updating a template with an unknown identity attribute code is refused
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": ["{IA1}"]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "UNKNOWN-{RID}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" has an item with "code" equal to "{IA1}"

  # ---- SIMPL-20532, D21: document template types --------------------------------------------

  @AC_SIMPL-20532_AC1 @D24
  Scenario: Each document template is created with the type given
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "EidasDoc", "mandatory": false, "mime": "application/pdf", "type": "EIDAS"}]}
      """
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 200
    And the template "T" document template "Statutes" has the type "UPLOAD"
    And the template "T" document template "EidasDoc" has the type "EIDAS"

  @AC_SIMPL-20532_AC2 @D21
  Scenario: A document template created with type null becomes UPLOAD
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Null type {RID}",
       "documentTemplates": [{"name": "Statutes", "description": "d", "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": null}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    And the response field "documentTemplates.0.type" is "UPLOAD"

  @AC_SIMPL-20532_AC3 @D24 @negative
  Scenario: A document template with an invalid type is refused on create
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Bad type {RID}",
       "documentTemplates": [{"name": "Statutes", "description": "d", "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS_REMOTE_FETCH"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  @AC_SIMPL-20532_AC4 @D21
  Scenario: A template update adds a new document template with its type
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
        {"name": "Balance", "description": "Balance sheet", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the response field "documentTemplates" has 2 items
    And the template "T" document template "Balance" has the type "UPLOAD"

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: Changing the type of an existing document template is refused
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template "T" document template "Statutes" has the type "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: A new document template with type null is refused on update
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
        {"name": "Balance", "description": "Balance sheet", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": null}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "documentTemplates" has 1 items

  @D21
  Scenario: An existing document template sent with type null keeps its stored type
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf", "type": "UPLOAD"},
                     {"name": "EidasDoc", "mandatory": false, "mime": "application/pdf", "type": "EIDAS"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
        {"id": "{T_doc.EidasDoc.id}", "name": "EidasDoc", "description": "EidasDoc document",
         "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": null}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the template "T" document template "EidasDoc" has the type "EIDAS"

  @AC_SIMPL-20532_AC7 @D24 @negative
  Scenario: A document template with an invalid type is refused on update
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"},
        {"name": "Balance", "description": "Balance sheet", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "PAPER"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "documentTemplates" has 1 items

  @D65 @negative
  Scenario Outline: A document template name that is blank or longer than 50 characters is refused (<label>)
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Name {RID}",
       "documentTemplates": [{"name": "<name>", "description": "d", "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

    Examples:
      | label       | name              |
      | empty       |                   |
      | 51 chars    | {repeat:n:51}     |

  @D65 @negative
  Scenario: A document template name of spaces only is refused
    # the spaces sit in the docstring: a Gherkin table cell would trim them (review SR-49)
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Name {RID}",
       "documentTemplates": [{"name": "   ", "description": "d", "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  @D16 @NFR-04 @negative
  Scenario: More than 50 document templates in one template are refused
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    And I save 51 copies of the template JSON entry as "L"
      """
      {"name": "Doc", "description": "d", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}
      """
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Many docs {RID}",
       "documentTemplates": {L},
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the template list has no template for "APPLICATION_PROVIDER"

  # ---- SIMPL-20519: eIDAS document template (feature enabled) --------------------------------

  @AC_SIMPL-20519_AC1 @D24
  Scenario: A template is created with one document template of type EIDAS
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "eIDAS {RID}",
       "documentTemplates": [{"name": "EidasDoc", "description": "eIDAS document", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the template with id "{NEW}" is removed after the scenario
    And the response field "documentTemplates.0.type" is "EIDAS"

  @AC_SIMPL-20519_AC2 @D21 @negative
  Scenario: Two EIDAS document templates in one template are refused on create
    Given I save the id of participant type "APPLICATION_PROVIDER" as "PT"
    And no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with body
      """
      {"participantType": {"id": "{PT}"}, "description": "Two eIDAS {RID}",
       "documentTemplates": [{"name": "EidasOne", "description": "eIDAS 1", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"},
                             {"name": "EidasTwo", "description": "eIDAS 2", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    And the template list has no template for "APPLICATION_PROVIDER"

  @AC_SIMPL-20519_AC3 @D21 @negative
  Scenario: Adding a second EIDAS document template on update is refused
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "EidasDoc", "mandatory": false, "mime": "application/pdf", "type": "EIDAS"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.EidasDoc.id}", "name": "EidasDoc", "description": "EidasDoc document",
         "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"},
        {"name": "EidasTwo", "description": "eIDAS 2", "mandatory": false, "mimeType": {"id": "{PDF.id}"}, "type": "EIDAS"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response field "documentTemplates" has 1 items

  # ---- SIMPL-24176, D5, D21: document template used by a rule --------------------------------

  @AC_SIMPL-24176_AC1 @D5 @D21 @negative
  Scenario: Removing a document template that a rule uses is refused with 409
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "Balance", "mandatory": false, "mime": "application/pdf"}]}
      """
    And the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Balance"}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response is a problem "resourceInUse" with status 409
    When manager1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response list "documentTemplates" has an item with "name" equal to "Balance"

  @D21
  Scenario: Removing a document template that no rule uses is allowed
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "application/pdf"},
                     {"name": "Balance", "mandatory": false, "mime": "application/pdf"}]}
      """
    When manager1 sends PUT "/v1/onboardingProcedureTemplates/{T.id}" with body
      """
      {"participantType": {"id": "{T.participantType.id}"}, "description": "Updated {RID}",
       "documentTemplates": [{"id": "{T_doc.Statutes.id}", "name": "Statutes", "description": "Statutes document",
         "mandatory": true, "mimeType": {"id": "{PDF.id}"}, "type": "UPLOAD"}],
       "identityAttributes": [{"code": "{IA1}"}], "expirationTimeframe": 10, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    And the response field "documentTemplates" has 1 items
