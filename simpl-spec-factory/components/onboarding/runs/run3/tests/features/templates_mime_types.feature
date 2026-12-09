Feature: Managed MIME types (API)
  The onboarding template manager (T2IAA_M) manages the list of MIME types that document
  templates refer to. MIME type values are managed values, unique ignoring case.

  @AC_SIMPL-5115_AC4 @D11 @D63
  Scenario: The template manager creates a MIME type from the supported list
    Given I save a supported MIME value that is not managed yet as "V"
    When manager1 sends POST "/v1/mimeTypes" with body
      """
      {"value": "{V}", "description": "Test MIME type {RID}"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEW"
    And the MIME type with id "{NEW}" is removed after the scenario
    And the response field "id" is a UUID
    And the response field "value" is "{V}"
    And the response field "description" is "Test MIME type {RID}"

  @AC_SIMPL-5115_AC1 @D11
  Scenario: The template manager reads a MIME type by id
    Given I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    When manager1 sends GET "/v1/mimeTypes/{M.id}"
    Then the response status is 200
    And the response field "id" is "{M.id}"
    And the response field "value" is "{V}"
    And the response field "description" is "test {RID}"

  @AC_SIMPL-5115_AC2 @D11
  Scenario: The template manager updates a MIME type
    Given I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    When manager1 sends PUT "/v1/mimeTypes/{M.id}" with body
      """
      {"id": "{M.id}", "value": "{V}", "description": "Updated {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Updated {RID}"
    When manager1 sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "description" is "Updated {RID}"

  @AC_SIMPL-5115_AC3 @D11
  Scenario: The template manager deletes an unused MIME type
    Given I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    When manager1 sends DELETE "/v1/mimeTypes/{M.id}"
    Then the response status is 204
    And no MIME type with value "{V}" exists
    When manager1 sends GET "/v1/mimeTypes/{M.id}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5115_AC5 @D16
  Scenario: The template manager lists the MIME types page by page
    Given I save the managed MIME type "application/pdf" as "PDF"
    When manager1 sends GET "/v1/mimeTypes?page=0&size=100"
    Then the response status is 200
    And the response field "page.totalElements" is present
    And every item of the response list "content" has the field "id"
    And every item of the response list "content" has the field "value"

  @AC_SIMPL-5115_AC5 @D26
  Scenario: A NOTARY may list and read MIME types
    Given I save the managed MIME type "application/pdf" as "PDF"
    When notary1 sends GET "/v1/mimeTypes/{PDF.id}"
    Then the response status is 200
    And the response field "value" is "application/pdf"

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot change MIME types (<user> <method>)
    Given I save the managed MIME type "application/pdf" as "PDF"
    When <user> sends <method> "<path>" with body
      """
      {"id": "{PDF.id}", "value": "application/pdf", "description": "Changed by {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403
    When manager1 sends GET "/v1/mimeTypes/{PDF.id}"
    Then the response field "description" is not "Changed by {RID}"

    Examples:
      | user       | method | path                |
      | notary1    | PUT    | /v1/mimeTypes/{PDF.id} |
      | applicant1 | PUT    | /v1/mimeTypes/{PDF.id} |
      | other1     | PUT    | /v1/mimeTypes/{PDF.id} |

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot create a MIME type (<user>)
    Given I save a supported MIME value that is not managed yet as "V"
    When <user> sends POST "/v1/mimeTypes" with body
      """
      {"value": "{V}", "description": "By {RID}"}
      """
    Then the response is a problem "accessDenied" with status 403
    And no MIME type with value "{V}" exists

    Examples:
      | user       |
      | notary1    |
      | applicant1 |
      | other1     |

  @AC_SIMPL-5115_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without T2IAA_M cannot read or delete MIME types (<user> <method>)
    Given I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    When <user> sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403
    And a MIME type with value "{V}" is managed

    Examples:
      | user       | method | path                    |
      | notary1    | DELETE | /v1/mimeTypes/{M.id}    |
      | applicant1 | DELETE | /v1/mimeTypes/{M.id}    |
      | applicant1 | GET    | /v1/mimeTypes/{M.id}    |
      | applicant1 | GET    | /v1/mimeTypes           |
      | other1     | GET    | /v1/mimeTypes           |
      | notary1    | GET    | /v1/mimeTypes/supported |

  @D26 @negative
  Scenario: MIME type operations without a token answer 401
    When an anonymous caller sends GET "/v1/mimeTypes"
    Then the response is a problem "authenticationRequired" with status 401

  @D63 @negative
  Scenario: A MIME value that differs only in case from a managed one is refused
    Given I save the managed MIME type "application/pdf" as "PDF"
    When manager1 sends POST "/v1/mimeTypes" with body
      """
      {"value": "APPLICATION/PDF", "description": "Duplicate {RID}"}
      """
    # D63 gives 409; a build that checks /mimeTypes/supported by exact match answers 400 first (D5)
    Then the response status is one of 400, 409
    And the response is a problem
    And no second MIME type with the value "application/pdf" ignoring case exists

  @D63 @negative
  Scenario: Updating a MIME type to a value another one already has is refused
    Given I save the managed MIME type "application/pdf" as "PDF"
    And I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    When manager1 sends PUT "/v1/mimeTypes/{M.id}" with body
      """
      {"id": "{M.id}", "value": "Application/Pdf", "description": "Duplicate {RID}"}
      """
    # D63 gives 409; a build that checks /mimeTypes/supported by exact match answers 400 first (D5)
    Then the response status is one of 400, 409
    And the response is a problem
    And no second MIME type with the value "application/pdf" ignoring case exists
    When manager1 sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "value" is "{V}"

  @D5 @D36 @negative
  Scenario: A MIME value that is not on the supported list is refused with 400
    When manager1 sends POST "/v1/mimeTypes" with body
      """
      {"value": "application/x-unsupported-{RID}", "description": "Unsupported {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And no MIME type with value "application/x-unsupported-{RID}" exists

  @D11 @D65 @negative
  Scenario: A MIME value that is not a type/subtype pair is refused with 400
    When manager1 sends POST "/v1/mimeTypes" with body
      """
      {"value": "not a mime {RID}", "description": "Bad {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And no MIME type with value "not a mime {RID}" exists

  @D5 @negative
  Scenario: Deleting a MIME type that a document template uses is refused
    Given I save a supported MIME value that is not managed yet as "V"
    And a MIME type "M" with value "{V}" created by the test
    And a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [{"name": "Statutes", "mandatory": true, "mime": "{V}"}]}
      """
    When manager1 sends DELETE "/v1/mimeTypes/{M.id}"
    Then the response is a problem "resourceInUse" with status 409
    And a MIME type with value "{V}" is managed

  @D5 @negative
  Scenario Outline: An unknown MIME type id answers 404 (<method>)
    Given the value "X" is a random UUID
    When manager1 sends <method> "/v1/mimeTypes/{X}"
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | GET    |
      | DELETE |

  @D5 @negative
  Scenario: Updating an unknown MIME type id answers 404
    Given the value "X" is a random UUID
    And I save a supported MIME value that is not managed yet as "V"
    When manager1 sends PUT "/v1/mimeTypes/{X}" with body
      """
      {"id": "{X}", "value": "{V}", "description": "Unknown {RID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And no MIME type with value "{V}" exists

  @D16
  Scenario: The supported MIME values list is bounded
    When manager1 sends GET "/v1/mimeTypes/supported"
    Then the response status is 200
    And the response field "" has at most 500 items

  @D16 @NFR-04 @negative
  Scenario: A MIME type page size above 100 is refused
    When manager1 sends GET "/v1/mimeTypes?size=101"
    Then the response is a problem "invalidInput" with status 400

  @D64
  Scenario: A MIME type page past the last one is empty with the real totals
    When manager1 sends GET "/v1/mimeTypes?page=100000&size=10"
    Then the response status is 200
    And the response field "content" has 0 items
    And the response field "page.totalElements" is present
