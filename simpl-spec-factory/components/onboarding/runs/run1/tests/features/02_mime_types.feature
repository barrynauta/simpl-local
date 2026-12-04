Feature: Managed MIME types
  The T2IAA_M manages the list of MIME types that document templates use (D24:
  a managed list owned by this component). The NOTARY may read them.

  @AC_SIMPL-5115_AC4 @D26 @BLG-oas-rdonly
  Scenario: The T2IAA_M creates a MIME type
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "application/x-bt-{RID}", "description": "Created {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "value" is "application/x-bt-{RID}"
    And the response field "description" is "Created {RID}"

  @AC_SIMPL-5115_AC1 @D26
  Scenario Outline: "<user>" reads a MIME type by id
    Given the T2IAA_M has created the MIME type "application/x-bt-read-{RID}"
    When "<user>" sends GET "/v1/mimeTypes/{VAR:mime_id}"
    Then the response status is 200
    And the response field "value" is "application/x-bt-read-{RID}"

    Examples:
      | user     |
      | manager1 |
      | notary1  |

  @AC_SIMPL-5115_AC2 @D26 @D36
  Scenario: The T2IAA_M updates a MIME type
    Given the T2IAA_M has created the MIME type "application/x-bt-upd-{RID}"
    When "manager1" sends PUT "/v1/mimeTypes/{VAR:mime_id}" with the body
      """
      {"id": "{VAR:mime_id}", "value": "application/x-bt-upd-{RID}", "description": "Updated {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Updated {RID}"

  @AC_SIMPL-5115_AC3 @D26
  Scenario: The T2IAA_M deletes an unused MIME type
    Given the T2IAA_M has created the MIME type "application/x-bt-del-{RID}"
    When "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime_id}"
    Then the response status is 204
    And no MIME type "application/x-bt-del-{RID}" is listed

  @AC_SIMPL-5115_AC5 @D16 @BLG-col-paging @API-38
  Scenario: The T2IAA_M lists the MIME types as a page
    Given the T2IAA_M has created the MIME type "application/x-bt-list-{RID}"
    When "manager1" sends GET "/v1/mimeTypes" with the query "size=100"
    Then the response status is 200
    And the response body is a page with the fields "content" and "page"
    And the page size is 100

  @D16 @BLG-col-paging
  Scenario: The default page size of the MIME type list is 10
    When "manager1" sends GET "/v1/mimeTypes"
    Then the response status is 200
    And the page size is 10

  @D16 @D26
  Scenario: The T2IAA_M reads the supported MIME types as a bare list
    When "manager1" sends GET "/v1/mimeTypes/supported"
    Then the response status is 200
    And the response body is a list of at most 500 strings

  @D5 @negative @API-37
  Scenario Outline: An unknown MIME type id answers 404 on <method>
    When "manager1" sends <method> "/v1/mimeTypes/{UUID}" with the body
      """
      {"value": "application/x-bt-none-{RID}", "description": "none"}
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |

  @D5 @negative
  Scenario: A MIME type that a document template uses cannot be deleted
    Given the T2IAA_M has created the MIME type "application/x-bt-used-{RID}"
    And a free participant type without a template
    And "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Mime user {RID}",
       "documentTemplates": [{"name": "Uses mime {RID}", "description": "d", "mandatory": true,
                              "mimeType": {"id": "{VAR:mime_id}"}, "type": "UPLOAD"}],
       "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    And the response status is 201
    When "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime_id}"
    Then the response is a problem "resourceInUse" with status 409
    And a MIME type "application/x-bt-used-{RID}" is listed

  @D5 @D31 @negative @BLG-req-valid @OWA-API8
  Scenario Outline: An invalid MIME type body answers 400 and stores nothing: <case>
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And no MIME type "application/x-bt-bad-{RID}" is listed

    Examples:
      | case                | body                                                                         |
      | missing value       | {"description": "application/x-bt-bad-{RID}"}                                |
      | missing description | {"value": "application/x-bt-bad-{RID}"}                                      |
      | unknown property    | {"value": "application/x-bt-bad-{RID}", "description": "d", "label": "x"}    |
      | value not a string  | {"value": 42, "description": "application/x-bt-bad-{RID}"}                   |
