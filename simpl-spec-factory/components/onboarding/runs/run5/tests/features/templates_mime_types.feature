Feature: MIME types managed by the governance authority
  The MIME types are a managed list owned by this component (D24), unique by exact value (D63), limited to
  supported values (createMimeType answers 422 otherwise, CORRECTIONS), and PUT replaces the whole resource
  (CORRECTIONS). Every created MIME type is deleted again after the scenario.

  @AC_SIMPL-5115_AC4 @D63 @API-12
  Scenario: The manager creates a MIME type and gets 201 with its details
    Given a free supported MIME value is saved as "M"
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{M.value}", "description": "Created {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "value" is "{M.value}"
    And the response field "description" is "Created {RID}"
    And the MIME list has 1 type with the value "{M.value}"

  @AC_SIMPL-5115_AC1
  Scenario: The manager reads a MIME type by its id
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response status is 200
    And the response field "id" is "{M.id}"
    And the response field "value" is "{M.value}"
    And the response field "description" is "{M.description}"

  @AC_SIMPL-5115_AC2
  Scenario: The manager updates a MIME type and gets 200 with the new details
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends PUT "/v1/mimeTypes/{M.id}" with the body
      """
      {"id": "{M.id}", "value": "{M.value}", "description": "Changed {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Changed {RID}"
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "description" is "Changed {RID}"

  @AC_SIMPL-5115_AC3
  Scenario: The manager deletes a MIME type and gets 204
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends DELETE "/v1/mimeTypes/{M.id}"
    Then the response status is 204
    And the MIME list has no type with the value "{M.value}"

  @AC_SIMPL-5115_AC5
  Scenario: The manager lists the MIME types
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends GET "/v1/mimeTypes"
    Then the response status is 200
    And the response list "content" is not empty
    And every item of the response list "content" has the field "id"
    And every item of the response list "content" has the field "value"
    And the MIME list has 1 type with the value "{M.value}"

  @AC_SIMPL-5115_AC6 @D26 @E2 @SEC-05 @negative
  Scenario Outline: <user>, without the T2IAA_M role, gets 403 on <method> <path>
    # Route table 3.0.5 (D26 as amended) lets the NOTARY read and create MIME types; those calls are not
    # in this list. The gateway answers the 403 itself; only the status is fixed.
    When "<user>" sends <method> "<path>"
    Then the gateway refuses the call with status 403

    Examples:
      | user       | method | path                    |
      | other1     | GET    | /v1/mimeTypes           |
      | other1     | POST   | /v1/mimeTypes           |
      | other1     | GET    | /v1/mimeTypes/{UUID}    |
      | other1     | PUT    | /v1/mimeTypes/{UUID}    |
      | other1     | DELETE | /v1/mimeTypes/{UUID}    |
      | notary1    | PUT    | /v1/mimeTypes/{UUID}    |
      | notary1    | DELETE | /v1/mimeTypes/{UUID}    |
      | notary1    | GET    | /v1/mimeTypes/supported |
      | applicant1 | GET    | /v1/mimeTypes           |
      | applicant1 | POST   | /v1/mimeTypes           |
      | applicant1 | PUT    | /v1/mimeTypes/{UUID}    |
      | applicant1 | DELETE | /v1/mimeTypes/{UUID}    |

  @D26 @E2 @negative
  Scenario: A call without a token on the MIME list answers 401
    When a caller without a token sends GET "/v1/mimeTypes"
    Then the gateway refuses the call with status 401

  @D26 @D11 @negative
  Scenario: A user without any role cannot delete a MIME type, which stays stored
    Given a MIME type with a free supported value exists as "M"
    When "other1" sends DELETE "/v1/mimeTypes/{M.id}"
    Then the gateway refuses the call with status 403
    And the MIME list has 1 type with the value "{M.value}"

  @D36 @D11 @OWT-A05 @negative
  Scenario: A MIME value that is not supported is refused with 422 and not stored
    Given an unsupported MIME value is saved as "U"
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{U.value}", "description": "Unsupported {RID}"}
      """
    Then the response is a problem with status 422
    And the MIME list has no type with the value "{U.value}"

  @D63 @negative
  Scenario: Creating a MIME type with a value that already exists answers 409
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{M.value}", "description": "Duplicate {RID}"}
      """
    Then the response is a problem "conflict" with status 409
    And the MIME list has 1 type with the value "{M.value}"

  @D63 @negative
  Scenario: Updating a MIME type to the value of another one answers 409
    Given a MIME type with a free supported value exists as "M"
    And a MIME type with a free supported value exists as "N"
    When "manager1" sends PUT "/v1/mimeTypes/{N.id}" with the body
      """
      {"id": "{N.id}", "value": "{M.value}", "description": "Clash {RID}"}
      """
    Then the response is a problem "conflict" with status 409
    And the MIME list has 1 type with the value "{M.value}"
    And the MIME list has 1 type with the value "{N.value}"

  @D4 @OWT-A05 @negative
  Scenario: A PUT without a value is refused with 400, because PUT replaces the MIME type
    Given a MIME type with a free supported value exists as "M"
    When "manager1" sends PUT "/v1/mimeTypes/{M.id}" with the body
      """
      {"id": "{M.id}", "description": "No value {RID}"}
      """
    Then the response is a problem "badRequest" with status 400
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "value" is "{M.value}"
    And the response field "description" is "{M.description}"

  @D4 @OWT-A05 @negative
  Scenario: A MIME type without a value is refused on create
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"description": "No value {RID}"}
      """
    Then the response is a problem "badRequest" with status 400

  @D5 @negative
  Scenario Outline: An unknown MIME type id answers 404 (<method>)
    When "manager1" sends <method> "/v1/mimeTypes/{UUID}"
    Then the response is a problem "notFound" with status 404

    Examples:
      | method |
      | GET    |
      | DELETE |

  @D5 @negative
  Scenario: Updating an unknown MIME type answers 404
    Given a free supported MIME value is saved as "M"
    When "manager1" sends PUT "/v1/mimeTypes/{UUID}" with the body
      """
      {"value": "{M.value}", "description": "Ghost {RID}"}
      """
    Then the response is a problem "notFound" with status 404
    And the MIME list has no type with the value "{M.value}"

  @D5 @D21 @negative
  Scenario: A MIME type that a document template uses cannot be deleted
    Given a MIME type with a free supported value exists as "M"
    And the "DATA_PROVIDER" template is reset to the standard content after the scenario
    And a fresh onboarding procedure template "T" for "DATA_PROVIDER" with
      """
      {"addDocumentTemplates": [{"name": "Extra", "description": "Extra file", "mandatory": false,
                                 "mimeType": {"id": "{M.id}"}, "type": "UPLOAD"}]}
      """
    When "manager1" sends DELETE "/v1/mimeTypes/{M.id}"
    Then the response is a problem "conflict" with status 409
    And the MIME list has 1 type with the value "{M.value}"

  @D26 @E2
  Scenario: The NOTARY reads a MIME type (route table 3.0.5)
    Given a MIME type with a free supported value exists as "M"
    When "notary1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response status is 200
    And the response field "value" is "{M.value}"
