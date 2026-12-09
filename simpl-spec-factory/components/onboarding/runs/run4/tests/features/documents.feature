Feature: Documents of an onboarding request
  The applicant fills document slots with PATCH .../documents {id, filename, content}; the MIME type comes from the
  slot and the content must match it (D11). The NOTARY asks for more documents with POST .../documents
  {description, mimeType}. Per status windows of D10: applicant upload and delete only in IN_PROGRESS, NOTARY request
  only in IN_REVIEW; other statuses answer 409 'Operation not permitted'.

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC8 @D11 @D10
  Scenario: The applicant uploads a PDF to a PDF slot and reads it back
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads "sample.pdf" to document A of request "R1"
    Then the response status is 200
    And document A of request "R1" has content
    When applicant1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is 200
    And the response field "mimeType.value" is "application/pdf"
    And the response field "filename" is "sample-{RID}.pdf"
    And the downloaded document equals the uploaded file
    When notary1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is 200
    And the downloaded document equals the uploaded file

  @AC_SIMPL-5193_AC9 @D11
  Scenario: The applicant uploads a document again and the new content replaces the old one
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 uploads "sample2.pdf" to document A of request "R1"
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response field "filename" is "sample2-{RID}.pdf"
    And the downloaded document equals the uploaded file

  @AC_SIMPL-5193_AC2 @D4 @negative
  Scenario: An upload body that is not JSON is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}/documents" with the raw body:
      """
      {"id": "{R1.A}", "content":
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    And document A of request "R1" has no content

  @AC_SIMPL-5193_AC4 @D11 @D54 @negative
  Scenario: An upload that does not name the document slot is refused
    # SIMPL-5193/AC4 asks for a mimeType field; D11 takes the MIME type from the slot, so the required field is the slot id.
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"filename": "x-{RID}.pdf", "content": "JVBERi0xLjQK"}
      """
    Then the response status is 400
    And the response is a Simpl problem

  @D54 @negative
  Scenario: An upload to an unknown document slot is refused with 400
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"id": "{UNKNOWN}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQK"}
      """
    Then the response status is 400
    And the response is a Simpl problem

  @AC_SIMPL-5193_AC5 @D11 @negative
  Scenario: An upload without content is refused
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"id": "{R1.A}", "filename": "empty-{RID}.pdf"}
      """
    Then the response status is 400
    And the problem mentions "content"
    And document A of request "R1" has no content

  @D11
  Scenario: A document of exactly 10 MiB is accepted
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads a generated PDF of 10 MiB to document A of request "R1"
    Then the response status is 200
    And document A of request "R1" has content

  @D11 @negative
  Scenario: A document above 10 MiB is refused with 413 and nothing is stored
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads a generated PDF of 10 MiB plus 1 byte to document A of request "R1"
    Then the response status is 413
    And document A of request "R1" has no content

  @D11 @negative
  Scenario: An empty document is refused with 400 and nothing is stored
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads a generated PDF of 0 bytes to document A of request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And document A of request "R1" has no content

  @AC_SIMPL-5193_AC6 @AC_SIMPL-5193_AC7 @D11 @negative
  Scenario Outline: Content that does not match the MIME type of the slot is refused
    # SIMPL-5193/AC6 (an invalid mimeType field) is read through D11: the slot's MIME type is checked against the content.
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads "<file>" to document <slot> of request "R1"
    Then the response status is 400
    And the response is a Simpl problem
    And document <slot> of request "R1" has no content

    Examples:
      | file       | slot |
      | sample.png | A    |
      | sample.txt | A    |
      | sample.pdf | B    |

  @D11
  Scenario: A PNG goes into the PNG slot
    Given applicant1 has an onboarding request "R1"
    When applicant1 uploads "sample.png" to document B of request "R1"
    Then the response status is 200
    And document B of request "R1" has content

  @AC_SIMPL-5193_AC10 @D6 @OWASP-02 @negative
  Scenario: An applicant cannot upload to a foreign request
    Given applicant1 has an onboarding request "R1"
    When applicant2 uploads "sample.pdf" to document A of request "R1"
    Then the response status is 404
    And document A of request "R1" has no content

  @D10 @negative
  Scenario Outline: The applicant can upload only while the request is IN_PROGRESS
    Given applicant1 has an onboarding request "R1" in status <status>
    When applicant1 uploads "sample2.pdf" to document A of request "R1"
    Then the response status is 409
    And the response is a Simpl problem
    And the problem detail contains "Operation not permitted"
    And request "R1" has status <status>

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @D7 @negative
  Scenario: The applicant can neither upload nor comment while the request is EVALUATING
    Given the flow template is prepared with rules:
      | name | type                   | document | validator    |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | slow-success |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" has status EVALUATING
    When applicant1 uploads "sample2.pdf" to document A of request "R1"
    Then the response status is 409
    And the problem detail contains "Operation not permitted"
    When applicant1 adds the comment "during evaluation {RID}" to request "R1"
    Then the response status is 409
    And request "R1" reaches status IN_REVIEW
    And request "R1" does not have the comment "during evaluation {RID}"

  @D10
  Scenario: The applicant deletes the content of a document; the slot stays
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is one of 200, 204
    And document A of request "R1" has no content
    And request "R1" field "documents" is present

  @D10 @negative
  Scenario: Deleting the content of an unknown document answers 404
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1}/documents/{UNKNOWN}"
    Then the response status is 404

  @D10 @negative
  Scenario: The applicant cannot delete a document once the request is IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is 409
    And the problem detail contains "Operation not permitted"
    And document A of request "R1" has content

  @AC_SIMPL-5190_AC1 @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D10
  Scenario: The NOTARY asks for an additional document; a mandatory empty slot appears and the status stays
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And the MIME type "application/pdf" is known as "M"
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{M}"}}
      """
    Then the response status is one of 200, 201
    When notary1 reads request "R1"
    Then the list "documents" of the response has an item whose "description" is "Bank statement {RID}"
    And request "R1" has status IN_REVIEW
    When applicant1 reads request "R1"
    Then the list "documents" of the response has an item whose "description" is "Bank statement {RID}"

  @D10 @AC_SIMPL-5190_AC7
  Scenario: The requested slot is mandatory and empty, and the applicant fills it after a revision request
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And notary1 has requested an additional document "X" on request "R1"
    Then request "R1" field "documents" is present
    And document X of request "R1" has no content
    And document X of request "R1" is mandatory
    When notary1 requests a revision of request "R1"
    Then the response status is 200
    And request "R1" has status IN_PROGRESS
    When applicant1 uploads "sample.pdf" to document X of request "R1"
    Then the response status is 200
    And document X of request "R1" has content

  @AC_SIMPL-5190_AC1 @D4 @negative
  Scenario: An empty or null request for an additional document is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      null
      """
    Then the response status is 400
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with the raw body:
      """
      """
    Then the response status is 400
    And the response is a Simpl problem

  @AC_SIMPL-5190_AC2 @D4 @negative
  Scenario: A malformed request for an additional document is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with the raw body:
      """
      {"description": "x",
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"

  @AC_SIMPL-5190_AC4 @negative
  Scenario: A request for an additional document without MIME type is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"description": "No type {RID}"}
      """
    Then the response status is 400
    And the problem mentions "mimeType"
    When notary1 reads request "R1"
    Then the list "documents" of the response has no item whose "description" is "No type {RID}"

  @AC_SIMPL-5190_AC5 @negative
  Scenario: A request for an additional document without description is refused
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    And the MIME type "application/pdf" is known as "M"
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"mimeType": {"id": "{M}"}}
      """
    Then the response status is 400
    And the problem mentions "description"

  @AC_SIMPL-5190_AC6 @AC_SIMPL-5190_AC8 @D11 @negative
  Scenario Outline: A request for an additional document with an invalid or unknown MIME type is refused with 400
    # SIMPL-5190/AC8 says 404 for an unresolvable reference; D11 decides 400 for an unknown MIME type id.
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"description": "Bad type <n> {RID}", "mimeType": {"id": "<id>"}}
      """
    Then the response status is 400
    When notary1 reads request "R1"
    Then the list "documents" of the response has no item whose "description" is "Bad type <n> {RID}"

    Examples:
      | n | id         |
      | 1 | not/a-uuid |
      | 2 | {UNKNOWN}  |

  @AC_SIMPL-5190_AC9 @wip
  Scenario: An unexpected error while requesting an additional document answers 500
    # Not runnable: no test control makes the component fail inside this operation (E6 offers no fault switch).
    Given the component fails internally while storing an additional document request
    When notary1 sends POST "/v1/onboardingRequests/{UNKNOWN}/documents" with body:
      """
      {"description": "x"}
      """
    Then the response status is 500

  @D10 @negative
  Scenario Outline: The NOTARY can ask for documents only while the request is IN_REVIEW
    Given applicant1 has an onboarding request "R1" in status <status>
    And the MIME type "application/pdf" is known as "M"
    When notary1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"description": "Too late {RID}", "mimeType": {"id": "{M}"}}
      """
    Then the response status is 409
    And the problem detail contains "Operation not permitted"
    When notary1 reads request "R1"
    Then the list "documents" of the response has no item whose "description" is "Too late {RID}"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D26 @negative
  Scenario: The applicant cannot ask for additional documents
    Given applicant1 has an onboarding request "R1"
    And the MIME type "application/pdf" is known as "M"
    When applicant1 sends POST "/v1/onboardingRequests/{R1}/documents" with body:
      """
      {"description": "Self {RID}", "mimeType": {"id": "{M}"}}
      """
    Then the response status is one of 403, 404
