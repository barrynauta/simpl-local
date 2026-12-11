@mime-types
Feature: Managed MIME types

  The T2IAA_M manages the list; the NOTARY may read it (route table). Values are unique by exact value (D63).

  @AC_SIMPL-5115_AC4 @D63
  Scenario: The T2IAA_M creates a MIME type from the supported values
    Given a supported MIME value that is not managed yet is saved as "V"
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{V}", "description": "Created {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "value" is "{V}"
    And the response field "description" is "Created {RID}"

  @AC_SIMPL-5115_AC1
  Scenario: The T2IAA_M reads a MIME type by id
    Given a new MIME type "M"
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response status is 200
    And the response field "value" is "{M.value}"
    And the response field "description" is "{M.description}"

  @AC_SIMPL-5115_AC2
  Scenario: The T2IAA_M updates the description of a MIME type
    Given a new MIME type "M"
    When "manager1" sends PUT "/v1/mimeTypes/{M.id}" with the body
      """
      {"id": "{M.id}", "value": "{M.value}", "description": "Updated {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Updated {RID}"
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "description" is "Updated {RID}"

  @AC_SIMPL-5115_AC3
  Scenario: The T2IAA_M deletes an unused MIME type
    Given a new MIME type "M"
    When "manager1" sends DELETE "/v1/mimeTypes/{M.id}"
    Then the response status is 204
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response is a problem "notFound" with status 404

  @AC_SIMPL-5115_AC5
  Scenario: The T2IAA_M lists the MIME types
    Given a new MIME type "M"
    When "manager1" sends GET "/v1/mimeTypes?size=1000"
    Then the response status is 200
    And the response list "content" has an item with "id" "{M.id}"
    And the response field "page.totalElements" is present

  @D26
  Scenario: The NOTARY reads the MIME types to request a document
    When "notary1" sends GET "/v1/mimeTypes"
    Then the response status is 200

  @D63 @negative
  Scenario: A MIME type with a value that is already managed answers 409
    Given a new MIME type "M"
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "{M.value}", "description": "Duplicate {RID}"}
      """
    Then the response is a problem "conflict" with status 409

  @D36 @negative
  Scenario: A MIME value outside the supported list answers 422
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "application/x-onb-{RID}", "description": "Unsupported {RID}"}
      """
    Then the response is a problem "unprocessableEntity" with status 422

  @D5 @negative
  Scenario: Updating a MIME type without a value answers 400
    Given a new MIME type "M"
    When "manager1" sends PUT "/v1/mimeTypes/{M.id}" with the body
      """
      {"id": "{M.id}", "description": "No value {RID}"}
      """
    Then the response is a problem "badRequest" with status 400
    When "manager1" sends GET "/v1/mimeTypes/{M.id}"
    Then the response field "value" is "{M.value}"

  @D5 @negative
  Scenario: A MIME type used by a document template cannot be deleted
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "manager1" sends DELETE "/v1/mimeTypes/{PDF.id}"
    Then the response is a problem "conflict" with status 409

  @D5 @negative
  Scenario: Creating a MIME type without a value answers 400
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"description": "No value {RID}"}
      """
    Then the response is a problem "badRequest" with status 400

  @D63
  Scenario: The supported MIME values are listed for the T2IAA_M
    When "manager1" sends GET "/v1/mimeTypes/supported"
    Then the response status is 200
    And the response list "" has at least 3 items
