Feature: MIME types managed by the governance authority
  The MIME type list is owned by this component (D24). Values are unique by exact value (D63). A value outside the
  supported list answers 422 as published (CORRECTIONS). The scenarios pick a supported value that is not managed
  yet, create it and remove it again.

  @AC_SIMPL-5115_AC4 @AC_SIMPL-5115_AC1 @D63
  Scenario: The T2IAA_M user creates a MIME type and reads it by id
    Given a free supported MIME type is known as "V"
    When manager1 sends POST "/v1/mimeTypes" with body:
      """
      {"value": "{V}", "description": "CSV {RID}"}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "value" is "{V}"
    And I remember the response field "id" as "MT"
    And the MIME type "{MT}" is removed after the scenario
    When manager1 sends GET "/v1/mimeTypes/{MT}"
    Then the response status is 200
    And the response field "value" is "{V}"
    And the response field "description" is "CSV {RID}"

  @AC_SIMPL-5115_AC2 @D63
  Scenario: The T2IAA_M user updates a MIME type
    Given a free supported MIME type is created for this scenario as "MT" with value "V"
    When manager1 sends PUT "/v1/mimeTypes/{MT}" with body:
      """
      {"id": "{MT}", "label": "CSV", "value": "{V}", "description": "Updated {RID}"}
      """
    Then the response status is 200
    And the response field "description" is "Updated {RID}"
    When manager1 sends GET "/v1/mimeTypes/{MT}"
    Then the response field "description" is "Updated {RID}"

  @AC_SIMPL-5115_AC3 @D63
  Scenario: The T2IAA_M user deletes a MIME type
    Given a free supported MIME type is created for this scenario as "MT" with value "V"
    When manager1 sends DELETE "/v1/mimeTypes/{MT}"
    Then the response status is 204
    When manager1 sends GET "/v1/mimeTypes"
    Then the list "content" of the response has no item whose "id" is "{MT}"

  @AC_SIMPL-5115_AC5 @D64
  Scenario: The T2IAA_M user lists all MIME types as a page
    Given a free supported MIME type is created for this scenario as "MT" with value "V"
    When manager1 sends GET "/v1/mimeTypes" with query:
      | name | value |
      | page | 0     |
      | size | 100   |
    Then the response status is 200
    And the response is a page
    And the list "content" of the response has an item whose "id" is "{MT}"

  @D26
  Scenario: The NOTARY reads the MIME type list, as published
    When notary1 sends GET "/v1/mimeTypes"
    Then the response status is 200

  @D63 @negative
  Scenario: A MIME type with a value that exists already is refused
    Given a free supported MIME type is created for this scenario as "MT" with value "V"
    When manager1 sends POST "/v1/mimeTypes" with body:
      """
      {"value": "{V}", "description": "Duplicate {RID}"}
      """
    Then the response status is 409
    And the response is a Simpl problem
    When manager1 sends GET "/v1/mimeTypes" with query:
      | name | value |
      | size | 1000  |
    Then the list "content" of the response has no item whose "description" is "Duplicate {RID}"

  @D36 @negative
  Scenario: A MIME type value that is not supported is refused with 422
    When manager1 sends POST "/v1/mimeTypes" with body:
      """
      {"value": "application/x-not-supported-{RID}", "description": "Unsupported {RID}"}
      """
    Then the response status is 422
    And the response is a Simpl problem
    When manager1 sends GET "/v1/mimeTypes" with query:
      | name | value |
      | size | 1000  |
    Then the list "content" of the response has no item whose "description" is "Unsupported {RID}"

  @D4 @negative
  Scenario: Updating a MIME type without the required fields is refused
    Given a free supported MIME type is created for this scenario as "MT" with value "V"
    When manager1 sends PUT "/v1/mimeTypes/{MT}" with body:
      """
      {"description": "no id and label {RID}"}
      """
    # The MimeType schema marks no field required: a missing value may count as unsupported (422, CORRECTIONS).
    Then the response status is one of 400, 422
    And the response is a Simpl problem
