@area-documents
Feature: The NOTARY requests an additional document
  Request additional document is POST .../documents by the NOTARY while the request is
  IN_REVIEW (D1, D10). Body: description (1 to 255) and mimeType by id from the managed list
  (D11). It adds a slot with hasContent false and mandatory true; the status does not change.

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And I save the managed MIME type "application/pdf" as "PDF"
    And applicant1 has an onboarding request "R1" in status "IN_REVIEW"

  @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D1 @D10 @D11
  Scenario: The NOTARY requests an additional document and it is listed on the request
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response status is 200
    And the request "R1" holds 2 documents
    And the document "Bank statement {RID}" of "R1" has no content
    And the document "Bank statement {RID}" of "R1" is mandatory
    And the request "R1" has status "IN_REVIEW"

  @AC_SIMPL-5190_AC1 @D11 @negative
  Scenario: A null payload is refused and nothing is added
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with a JSON null body
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @AC_SIMPL-5190_AC1 @D11 @negative
  Scenario: An empty payload is refused and nothing is added
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @AC_SIMPL-5190_AC2 @D5 @negative
  Scenario: A payload that is not a JSON object is refused
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with raw body "description=bank" and content type "application/json"
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @AC_SIMPL-5190_AC4 @D11 @negative
  Scenario: A payload without mimeType is refused
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "No type {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @AC_SIMPL-5190_AC5 @D11 @negative
  Scenario Outline: A payload without a valid description is refused
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

    Examples:
      | body                                                             |
      | {"mimeType": {"id": "{PDF.id}"}}                                 |
      | {"description": "", "mimeType": {"id": "{PDF.id}"}}              |
      | {"description": "{repeat:d:256}", "mimeType": {"id": "{PDF.id}"}} |

  @D11
  Scenario: A description of 255 characters is accepted
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "{repeat:d:255}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response status is 200
    And the request "R1" holds 2 documents

  @AC_SIMPL-5190_AC6 @D11 @D5 @negative
  Scenario: A mimeType reference that is not a valid id is refused
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bad type {RID}", "mimeType": {"id": "application/pdf"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  # SIMPL-5190/AC8 says 404; D11 and D36 make an unknown id inside a body 400 (review SR-45)
  @AC_SIMPL-5190_AC8 @D11 @D36 @D5 @negative
  Scenario: A mimeType id that names no managed MIME type answers 400, not 404
    Given the value "NOMIME" is a random UUID
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Unknown type {RID}", "mimeType": {"id": "{NOMIME}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @D31 @negative
  Scenario: A payload with an unknown property is refused
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Extra {RID}", "mimeType": {"id": "{PDF.id}"}, "deadline": "tomorrow"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" holds 1 documents

  @D26 @OWASP-02 @negative
  Scenario Outline: Only the NOTARY requests additional documents
    When <user> sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Not allowed {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" holds 1 documents

    Examples:
      | user       |
      | applicant1 |
      | manager1   |
      | other1     |

  @D5 @negative
  Scenario: Requesting a document on an unknown request answers 404
    Given the value "UNKNOWN" is a random UUID
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/documents" with body
      """
      {"description": "Nowhere {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @negative
  Scenario Outline: The NOTARY cannot request a document outside IN_REVIEW
    Given applicant1 has an onboarding request "R2" in status "<status>"
    When notary1 sends POST "/v1/onboardingRequests/{R2.id}/documents" with body
      """
      {"description": "Too late {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R2" holds 1 documents

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D10 @D9 @D7
  Scenario: The applicant fills the requested slot after the NOTARY requests a revision
    Given notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    And notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    And the response status is 200
    When applicant1 submits "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    When applicant1 uploads the document "Bank statement {RID}" of "R1"
    Then the response status is 200
    And the document "Bank statement {RID}" of "R1" has content
    When applicant1 submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"

  @D10 @negative
  Scenario: The applicant cannot fill the requested slot while the request is in review
    Given notary1 sends POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    And the response status is 200
    When applicant1 uploads the document "Bank statement {RID}" of "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Bank statement {RID}" of "R1" has no content

  @D61
  Scenario: Concurrent requests for additional documents all succeed
    When notary1 sends 4 concurrent comment or document calls POST "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"description": "Concurrent #N# {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then every concurrent comment or document call answered 200
    And the request "R1" holds 5 documents
