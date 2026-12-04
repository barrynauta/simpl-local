Feature: MIME types
  The managed list of MIME types (SIMPL-5115, D5, D11, D26, D63). Creating and
  changing is for the T2IAA_M; the NOTARY may read (D26). Values follow RFC 6838 and
  are unique ignoring case (D63).

  @AC_SIMPL-5115_AC4 @D11
  Scenario: The T2IAA_M creates a MIME type
    When "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-test-{RID}", "description": "Test type {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "value" is "application/x-test-{RID}"
    And the response field "description" is "Test type {RID}"
    And the value of the response field "id" is kept as "mime"
    When "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"
    Then the response status is 204

  @AC_SIMPL-5115_AC1 @D26
  Scenario Outline: The T2IAA_M and the NOTARY read one MIME type
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-read-{RID}", "description": "Read {RID}"}
      """
    And the value of the response field "id" is kept as "mime"
    When "<user>" sends GET "/v1/mimeTypes/{VAR:mime}"
    Then the response status is 200
    And the response field "value" is "application/x-read-{RID}"
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"

    Examples:
      | user     |
      | manager1 |
      | notary1  |

  @AC_SIMPL-5115_AC2 @D11
  Scenario: The T2IAA_M updates a MIME type
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-old-{RID}", "description": "Old {RID}"}
      """
    And the value of the response field "id" is kept as "mime"
    When "manager1" sends PUT "/v1/mimeTypes/{VAR:mime}" with body:
      """
      {"id": "{VAR:mime}", "value": "application/x-new-{RID}", "description": "New {RID}"}
      """
    Then the response status is 200
    And the response field "value" is "application/x-new-{RID}"
    And the response field "description" is "New {RID}"
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"

  @AC_SIMPL-5115_AC3 @D5
  Scenario: The T2IAA_M deletes an unused MIME type
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-del-{RID}", "description": "Delete {RID}"}
      """
    And the value of the response field "id" is kept as "mime"
    When "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"
    Then the response status is 204
    When "manager1" sends GET "/v1/mimeTypes/{VAR:mime}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5115_AC5 @D16 @BLG-col-paging
  Scenario Outline: The T2IAA_M and the NOTARY list the MIME types page by page
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-list-{RID}", "description": "List {RID}"}
      """
    And the value of the response field "id" is kept as "mime"
    When "<user>" sends GET "/v1/mimeTypes?size=100"
    Then the response status is 200
    And the response field "content" is a non-empty list
    And the response field "page.totalElements" is present
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"

    Examples:
      | user     |
      | manager1 |
      | notary1  |

  @D26
  Scenario: The T2IAA_M reads the supported MIME types (D26)
    When "manager1" sends GET "/v1/mimeTypes/supported"
    Then the response status is 200
    And the response body is a list

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: Without the operation's role the MIME type operations answer 403 (D26)
    When "<user>" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                     |
      | applicant1 | GET    | /v1/mimeTypes            |
      | applicant1 | GET    | /v1/mimeTypes/{UUID}     |
      | other1     | GET    | /v1/mimeTypes            |
      | notary1    | DELETE | /v1/mimeTypes/{UUID}     |
      | applicant1 | DELETE | /v1/mimeTypes/{UUID}     |

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: Without T2IAA_M creating or updating a MIME type answers 403 (D26)
    When "<user>" sends <method> "<path>" with body:
      """
      {"value": "application/x-denied-{RID}", "description": "Denied"}
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user       | method | path                 |
      | notary1    | POST   | /v1/mimeTypes        |
      | applicant1 | POST   | /v1/mimeTypes        |
      | notary1    | PUT    | /v1/mimeTypes/{UUID} |

  @D5 @negative
  Scenario Outline: An unknown MIME type id answers 404 (D5)
    When "manager1" sends <method> "/v1/mimeTypes/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | GET    |
      | DELETE |

  @D5 @negative
  Scenario: Updating an unknown MIME type answers 404 (D5)
    Given the value "{UNKNOWN}" is kept as "ghost"
    When "manager1" sends PUT "/v1/mimeTypes/{VAR:ghost}" with body:
      """
      {"id": "{VAR:ghost}", "value": "application/x-ghost-{RID}", "description": "Ghost"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @D11 @D65 @BLG-req-valid @negative
  Scenario Outline: A MIME value that does not follow RFC 6838 answers 400 (D11)
    When "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "<value>", "description": "Invalid {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "manager1" sends GET "/v1/mimeTypes?size=100"
    Then the response list "content" contains no item with "value" equal to "<value>"

    Examples:
      | value               |
      | pdf                 |
      | application/        |
      | /pdf                |
      | application/p df    |
      | text/plain;x=1      |

  @D63 @negative
  Scenario Outline: A MIME value that exists, ignoring case, answers 409 duplicateResource (D63)
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-dup-{RID}", "description": "Original {RID}"}
      """
    And the value of the response field "id" is kept as "mime"
    When "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "<value>", "description": "Copy {RID}"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:mime}"

    Examples:
      | value                    |
      | application/x-dup-{RID}  |
      | APPLICATION/X-DUP-{RID}  |

  @D63 @negative
  Scenario: Updating a MIME type to the value of another one answers 409 (D63)
    Given "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-one-{RID}", "description": "One {RID}"}
      """
    And the value of the response field "id" is kept as "one"
    And "manager1" sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-two-{RID}", "description": "Two {RID}"}
      """
    And the value of the response field "id" is kept as "two"
    When "manager1" sends PUT "/v1/mimeTypes/{VAR:two}" with body:
      """
      {"id": "{VAR:two}", "value": "Application/X-One-{RID}", "description": "Two {RID}"}
      """
    Then the response is a problem "duplicateResource" with status 409
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:one}"
    And "manager1" sends DELETE "/v1/mimeTypes/{VAR:two}"

  @D5 @negative
  Scenario: A MIME type that a document template uses cannot be deleted (D5)
    Given the onboarding procedure template for "CONSUMER" has the standard configuration
    When "manager1" sends DELETE "/v1/mimeTypes/{MIME:application/pdf}"
    Then the response is a problem "resourceInUse" with status 409
