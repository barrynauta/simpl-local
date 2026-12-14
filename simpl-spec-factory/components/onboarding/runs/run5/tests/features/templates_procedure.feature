Feature: Onboarding procedure templates and their document templates
  The governance authority (T2IAA_M) manages one template per participant type (D21), with document templates,
  identity attributes (D17), an expiration timeframe (D12) and application instructions (D57).
  PUT replaces the whole template (CORRECTIONS). Every scenario starts from a fresh template of its type.

  # ------------------------------------------------------------------ CRUD (SIMPL-5114, D21)

  @AC_SIMPL-5114_AC4 @D21 @D17 @API-12
  Scenario: The manager creates a template and gets 201 with its details
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER"
    Then the response status is 201
    And the response field "id" is present
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the template list has 1 template for "INFRASTRUCTURE_PROVIDER"

  @AC_SIMPL-5114_AC1
  Scenario: The manager reads a template by its id
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 200
    And the response field "id" is "{T.id}"
    And the response field "participantType.value" is "INFRASTRUCTURE_PROVIDER"
    And the response list "documentTemplates" has an item with "name" "Statutes"
    And the response list "identityAttributes" has an item with "code" "{IA:1}"

  @AC_SIMPL-5114_AC2 @D21
  Scenario: The manager updates a template and gets 200 with the new details
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"description": "Changed template {RID}", "expirationTimeframe": 20}
      """
    Then the response status is 200
    And the response field "description" is "Changed template {RID}"
    And the response field "expirationTimeframe" is "20"
    And the template "T" field "description" is "Changed template {RID}"

  @AC_SIMPL-5114_AC3 @D21
  Scenario: The manager deletes a template that no request uses and gets 204
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 204
    And the template list has no template for "INFRASTRUCTURE_PROVIDER"

  @AC_SIMPL-5114_AC5
  Scenario: The manager lists all templates with their ids
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" "{T.id}"
    And every item of the response list "" has the field "id"
    And every item of the response list "" has the field "participantType"

  @AC_SIMPL-5114_AC6 @D26 @E2 @SEC-05 @ARCH-32 @negative
  Scenario Outline: <user>, without the T2IAA_M role, gets 403 on <method> <path>
    # The gateway answers the 403 itself; its body is not fixed (CORRECTIONS), so only the status is checked.
    When "<user>" sends <method> "<path>"
    Then the gateway refuses the call with status 403

    Examples:
      | user       | method | path                                    |
      | notary1    | GET    | /v1/onboardingProcedureTemplates        |
      | notary1    | POST   | /v1/onboardingProcedureTemplates        |
      | notary1    | GET    | /v1/onboardingProcedureTemplates/{UUID} |
      | notary1    | PUT    | /v1/onboardingProcedureTemplates/{UUID} |
      | notary1    | DELETE | /v1/onboardingProcedureTemplates/{UUID} |
      | other1     | GET    | /v1/onboardingProcedureTemplates        |
      | other1     | POST   | /v1/onboardingProcedureTemplates        |
      | other1     | PUT    | /v1/onboardingProcedureTemplates/{UUID} |
      | other1     | DELETE | /v1/onboardingProcedureTemplates/{UUID} |
      | applicant1 | POST   | /v1/onboardingProcedureTemplates        |
      | applicant1 | GET    | /v1/onboardingProcedureTemplates/{UUID} |
      | applicant1 | PUT    | /v1/onboardingProcedureTemplates/{UUID} |
      | applicant1 | DELETE | /v1/onboardingProcedureTemplates/{UUID} |

  @D21 @D26 @E2 @negative
  Scenario: A call without a token on the template list answers 401
    When a caller without a token sends GET "/v1/onboardingProcedureTemplates"
    Then the gateway refuses the call with status 401

  @D21 @negative
  Scenario: A second template for the same participant type answers 409 and is not stored
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"description": "Second template {RID}"}
      """
    Then the response is a problem "conflict" with status 409
    And the template list has 1 template for "INFRASTRUCTURE_PROVIDER"
    And the template "T" field "description" is "{T.description}"

  @D21 @negative
  Scenario: A template that a request references cannot be deleted
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    And "applicant1" has an onboarding request "R1"
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response is a problem "conflict" with status 409
    And the template list has 1 template for "INFRASTRUCTURE_PROVIDER"

  @D5 @D21
  Scenario: Reading an unknown template answers 204 without a body
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{UUID}"
    Then the response status is 204
    And the response body is empty

  @D21 @D5 @negative
  Scenario: Updating an unknown template answers 404
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{UUID}" with the body
      """
      {"participantType": {"id": "{PTID:INFRASTRUCTURE_PROVIDER}"}, "description": "Ghost {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 5,
       "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "notFound" with status 404

  @D21 @D5 @negative
  Scenario: Deleting an unknown template answers 404
    When "manager1" sends DELETE "/v1/onboardingProcedureTemplates/{UUID}"
    Then the response is a problem "notFound" with status 404

  @D21 @D17 @OWT-A05 @negative
  Scenario: A template without identityAttributes is refused with 400 and not stored
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"drop": ["identityAttributes"]}
      """
    Then the response is a problem "badRequest" with status 400
    And the template list has no template for "INFRASTRUCTURE_PROVIDER"

  @D21 @D33 @OWT-A05 @negative
  Scenario: A template for an unknown participant type is refused with 400
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"participantType": {"id": "{UUID}"}}
      """
    Then the response is a problem "badRequest" with status 400
    And the template list has no template for "INFRASTRUCTURE_PROVIDER"

  # ------------------------------------------------------------------ expiration timeframe (SIMPL-9745, D12)

  @AC_SIMPL-9745_AC1 @D12
  Scenario: A template is created with a timeframe and a time unit
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"expirationTimeframe": 3, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 201
    And the response field "expirationTimeframe" is "3"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

  @AC_SIMPL-9745_AC2 @D12
  Scenario: A template is updated with a timeframe and a time unit
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"expirationTimeframe": 48, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is "48"
    And the response field "expirationTimeframeTimeUnit" is "HOUR"

  @AC_SIMPL-9745_AC3 @D12
  Scenario: Reading a template shows the timeframe and the time unit
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER" with
      """
      {"expirationTimeframe": 7, "expirationTimeframeTimeUnit": "DAY"}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 200
    And the response field "expirationTimeframe" is "7"
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @D12
  Scenario Outline: The timeframe accepts the limits 0 and 1000 (<value> <unit>)
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>"}
      """
    Then the response status is 200
    And the template "T" field "expirationTimeframe" is "<value>"

    Examples:
      | value | unit |
      | 0     | HOUR |
      | 1000  | YEAR |

  @D12 @OWT-A05 @negative
  Scenario Outline: A timeframe outside the decided range or with an unknown unit is refused (<value> <unit>)
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>"}
      """
    Then the response is a problem "badRequest" with status 400
    And the template "T" field "expirationTimeframe" is "10"
    And the template "T" field "expirationTimeframeTimeUnit" is "DAY"

    Examples:
      | value | unit   |
      | 1001  | DAY    |
      | -1    | DAY    |
      | 5     | MONTH  |
      | 5     | SECOND |

  # ------------------------------------------------------------------ application instructions (SIMPL-18235, D57)

  @AC_SIMPL-18235_AC1 @D57
  Scenario: A template is created with application instructions
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"applicationInstructions": "Upload the signed statutes {RID}."}
      """
    Then the response status is 201
    And the template "T" field "applicationInstructions" is "Upload the signed statutes {RID}."

  @AC_SIMPL-18235_AC2 @D57
  Scenario: A template is created with empty application instructions, which are stored as sent
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"applicationInstructions": ""}
      """
    Then the response status is 201
    And the template "T" field "applicationInstructions" is ""

  @AC_SIMPL-18235_AC3 @D57
  Scenario: A template is updated with new application instructions
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"applicationInstructions": "New instructions {RID}"}
      """
    Then the response status is 200
    And the template "T" field "applicationInstructions" is "New instructions {RID}"

  @AC_SIMPL-18235_AC4 @D57
  Scenario: Empty application instructions on update empty the stored value
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"applicationInstructions": ""}
      """
    Then the response status is 200
    And the template "T" field "applicationInstructions" is ""

  @AC_SIMPL-18235_AC5 @D57 @OWT-A05 @negative
  Scenario: Application instructions longer than 2000 characters are refused with 400
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"applicationInstructions": "{STRING:2001:a}"}
      """
    Then the response is a problem "badRequest" with status 400
    And the template "T" field "applicationInstructions" is "{T.applicationInstructions}"

  @D57 @D21
  Scenario: Application instructions of exactly 2000 characters are accepted
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"applicationInstructions": "{STRING:2000:b}"}
      """
    Then the response status is 200
    And the template "T" field "applicationInstructions" is "{STRING:2000:b}"

  @D57 @D21
  Scenario: A PUT without application instructions clears them, because PUT replaces the template
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"drop": ["applicationInstructions"]}
      """
    Then the response status is 200
    And the template "T" field "applicationInstructions" is absent or null

  # ------------------------------------------------------------------ identity attributes of a template (SIMPL-7928, D17)

  @AC_SIMPL-7928_AC1 @D17
  Scenario: A template created with no identity attributes lists an empty set
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    And "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"identityAttributes": []}
      """
    And the response status is 201
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response status is 200
    And the response list "" is empty

  @AC_SIMPL-7928_AC2 @D17
  Scenario: Replacing the identity attributes links only the codes sent
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with the body
      """
      [{"code": "{IA:2}"}, {"code": "{IA:3}"}]
      """
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response status is 200
    And the response list "" holds exactly the values "{IA:2}, {IA:3}" in the field "code"

  @D17
  Scenario: Replacing the identity attributes with an empty list unlinks them all
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with the body
      """
      []
      """
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" is empty

  @AC_SIMPL-7928_AC4 @D4 @OWT-A05 @API-45 @negative
  Scenario Outline: A malformed identity attribute body is refused with a 400 problem (<case>)
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the response field "detail" is not empty
    And the response reveals no internals
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" holds exactly the values "{IA:1}" in the field "code"

    Examples:
      | case                  | body                           |
      | an object, no list    | {"code": "{IA:2}"}             |
      | a code that is object | [{"code": {"nested": true}}]   |
      | a list of strings     | ["{IA:2}"]                     |

  @AC_SIMPL-7928_AC4 @D4 @OWT-A05 @negative
  Scenario: An identity attribute body that is not JSON is refused with a 400 problem
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with the raw body "[{code: broken" and the content type "application/json"
    Then the response is a problem "badRequest" with status 400
    And the response reveals no internals
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" holds exactly the values "{IA:1}" in the field "code"

  @AC_SIMPL-7928_AC5 @D26 @E2 @SEC-05 @negative
  Scenario Outline: <user>, without the T2IAA_M role, cannot replace the identity attributes of a template
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "<user>" sends PUT "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes" with the body
      """
      [{"code": "{IA:4}"}]
      """
    Then the gateway refuses the call with status 403
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}/identityAttributes"
    Then the response list "" holds exactly the values "{IA:1}" in the field "code"

    Examples:
      | user       |
      | notary1    |
      | other1     |
      | applicant1 |

  # ------------------------------------------------------------------ document template names (SIMPL-8410)

  @AC_SIMPL-8410_AC1
  Scenario: Document templates are created with a name stored next to the description
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER"
    Then the response status is 201
    And the template "T" has a document template "Statutes" with "description" "Company statutes"
    And the template "T" has a document template "Annex" with "description" "Optional annex"

  @AC_SIMPL-8410_AC2
  Scenario: The name of a document template is updated
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"changeDocumentTemplates": {"Annex": {"name": "Appendix {RID}"}}}
      """
    Then the response status is 200
    And the template "T" has a document template "Appendix {RID}" with "description" "Optional annex"
    And the template "T" has no document template "Annex"

  @AC_SIMPL-8410_AC3
  Scenario: Reading a template shows the name of each document template
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response status is 200
    And the response list "documentTemplates" has an item with "name" "Statutes"
    And the response list "documentTemplates" has an item with "name" "Annex"
    And every item of the response list "documentTemplates" has the field "name"

  # ------------------------------------------------------------------ document template types (SIMPL-20532, SIMPL-20519, D21, D24)

  @AC_SIMPL-20532_AC1 @AC_SIMPL-20519_AC1 @D21 @D24
  Scenario: A template is created with an UPLOAD and an EIDAS document template
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "Attributes of the eIDAS login",
                                 "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    Then the response status is 201
    And the template "T" has a document template "Statutes" with "type" "UPLOAD"
    And the template "T" has a document template "eIDAS proof" with "type" "EIDAS"

  @AC_SIMPL-20532_AC2 @D21
  Scenario: A new document template with type null becomes UPLOAD on create
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "Bank letter", "description": "Letter of the bank",
                                 "mandatory": false, "mimeType": "application/pdf", "type": null}]}
      """
    Then the response status is 201
    And the template "T" has a document template "Bank letter" with "type" "UPLOAD"

  @AC_SIMPL-20532_AC3 @D21 @OWT-A05 @negative
  Scenario: A document template type that does not exist is refused on create and nothing is stored
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "Paper copy", "description": "On paper",
                                 "mandatory": false, "mimeType": "application/pdf", "type": "PAPER"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the template list has no template for "INFRASTRUCTURE_PROVIDER"

  @AC_SIMPL-20532_AC4 @D21
  Scenario: A new document template with a type is added on update
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"addDocumentTemplates": [{"name": "Bank letter", "description": "Letter of the bank",
                                 "mandatory": false, "mimeType": "application/pdf", "type": "UPLOAD"}]}
      """
    Then the response status is 200
    And the template "T" has a document template "Bank letter" with "type" "UPLOAD"
    And the template "T" has 3 document templates

  @AC_SIMPL-20532_AC5 @D21 @negative
  Scenario: Changing the type of an existing document template is refused
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"changeDocumentTemplates": {"Annex": {"type": "EIDAS"}}}
      """
    Then the response is a problem "badRequest" with status 400
    And the template "T" has a document template "Annex" with "type" "UPLOAD"

  @AC_SIMPL-20532_AC6 @D21 @negative
  Scenario: A new document template with type null is refused on update
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"addDocumentTemplates": [{"name": "Bank letter", "description": "Letter of the bank",
                                 "mandatory": false, "mimeType": "application/pdf", "type": null}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the template "T" has no document template "Bank letter"

  @AC_SIMPL-20532_AC7 @D21 @OWT-A05 @negative
  Scenario: A document template type that does not exist is refused on update
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"addDocumentTemplates": [{"name": "Paper copy", "description": "On paper",
                                 "mandatory": false, "mimeType": "application/pdf", "type": "PAPER"}]}
      """
    Then the response is a problem "badRequest" with status 400
    And the template "T" has no document template "Paper copy"

  @D21
  Scenario: An existing document template sent with type null keeps its stored type
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"changeDocumentTemplates": {"Annex": {"type": null}}}
      """
    Then the response status is 200
    And the template "T" has a document template "Annex" with "type" "UPLOAD"

  @AC_SIMPL-20519_AC2 @D21 @D24 @negative
  Scenario: Two EIDAS document templates in one new template answer 409 and nothing is stored
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "manager1" posts a template for "INFRASTRUCTURE_PROVIDER" with
      """
      {"addDocumentTemplates": [
        {"name": "eIDAS proof", "description": "First", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"},
        {"name": "eIDAS proof 2", "description": "Second", "mandatory": false, "mimeType": "application/json", "type": "EIDAS"}]}
      """
    Then the response is a problem "conflict" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    And the template list has no template for "INFRASTRUCTURE_PROVIDER"

  @AC_SIMPL-20519_AC3 @D21 @D24 @negative
  Scenario: Adding a second EIDAS document template on update answers 409
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof", "description": "First", "mandatory": false,
                                 "mimeType": "application/json", "type": "EIDAS"}]}
      """
    When "manager1" puts the template "T" with
      """
      {"addDocumentTemplates": [{"name": "eIDAS proof 2", "description": "Second", "mandatory": false,
                                 "mimeType": "application/json", "type": "EIDAS"}]}
      """
    Then the response is a problem "conflict" with status 409
    And the problem detail contains "There can be only one document template of type eIDAS for each onboarding template"
    And the template "T" has 1 document template of type "EIDAS"

  # ------------------------------------------------------------------ removing a document template (SIMPL-24176, D21)

  @AC_SIMPL-24176_AC1 @D21 @D5 @negative
  Scenario: Removing a document template that a validation rule uses answers 422
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    And the template has a presence check rule "P1" on "Annex" that is not required and not for approval
    When "manager1" puts the template "T" with
      """
      {"removeDocumentTemplates": ["Annex"]}
      """
    Then the response is a problem "unprocessableEntity" with status 422
    And the response field "detail" is not empty
    And the template "T" has a document template "Annex" with "mandatory" "false"

  @D21
  Scenario: Removing a document template that no rule uses is accepted
    Given a fresh onboarding procedure template "T" for "INFRASTRUCTURE_PROVIDER"
    When "manager1" puts the template "T" with
      """
      {"removeDocumentTemplates": ["Annex"]}
      """
    Then the response status is 200
    And the template "T" has no document template "Annex"
    And the template "T" has 1 document templates
