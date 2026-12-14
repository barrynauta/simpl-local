Feature: Documents of an onboarding request
  The applicant uploads with PATCH /v1/onboardingRequests/{id}/documents and a body {id, filename, content}
  (D1, D11): the mime type comes from the document slot, the content is base64 of 1 byte to 10 MiB, and for pdf,
  png and jpeg the first bytes must match the type. An unknown slot id answers 400 (D54). The applicant uploads
  and deletes content only in IN_PROGRESS (D10). The NOTARY requests an additional document with POST on the same
  path, only in IN_REVIEW, with a description and a managed mime type id (SIMPL-5190, D10, D11).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ upload (SIMPL-5193)

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC8 @D11
  Scenario: The applicant uploads a PDF to a document slot of its request
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads "pdf" as the document "Statutes" of "R1" with the file name "statutes-{RID}.pdf"
    Then the response status is 200
    And the document "Statutes" of "R1" has content
    When "applicant1" reads "R1"
    Then the item of the response list "documents" with "documentTemplate.name" "Statutes" has "filename" "statutes-{RID}.pdf"
    And the item of the response list "documents" with "documentTemplate.name" "Statutes" has "hasContent" "true"

  @AC_SIMPL-5193_AC8 @D10
  Scenario: The applicant and the NOTARY read one document of the request
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response status is 200
    And the response field "id" is "{DOC:R1|Statutes}"
    And the response field "hasContent" is "true"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response status is 200
    And the response field "id" is "{DOC:R1|Statutes}"

  @AC_SIMPL-5193_AC9 @D11
  Scenario: The applicant uploads the same document again
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    When "applicant1" uploads "pdf" as the document "Statutes" of "R1" with the file name "second-{RID}.pdf"
    Then the response status is 200
    When "applicant1" reads "R1"
    Then the item of the response list "documents" with "documentTemplate.name" "Statutes" has "filename" "second-{RID}.pdf"

  @AC_SIMPL-5193_AC2 @D5 @negative
  Scenario: A body that is not valid JSON answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the body and the content type "application/json"
      """
      {"id": "{DOC:R1|Statutes}", "filename": "broken.pdf", "content":
      """
    Then the response is a problem "invalidInput" with status 400
    And the response reveals no internals
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-5193_AC5 @D11 @OWT-A05 @negative
  Scenario Outline: An upload with <what> answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

    Examples:
      | what                  | body                                                                        |
      | no content            | {"id": "{DOC:R1\|Statutes}", "filename": "statutes.pdf"}                     |
      | a null content        | {"id": "{DOC:R1\|Statutes}", "filename": "statutes.pdf", "content": null}    |
      | content not in base64 | {"id": "{DOC:R1\|Statutes}", "filename": "statutes.pdf", "content": "%%% not base64 %%%"} |
      | no file name          | {"id": "{DOC:R1\|Statutes}", "content": "JVBERi0xLjQK"}                      |

  @D11 @NFR-04 @negative
  Scenario: An empty document answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads "empty" as the document "Statutes" of "R1"
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

  @D11 @NFR-04 @negative
  Scenario: A document above 10 MiB answers 413 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads "oversized" as the document "Statutes" of "R1"
    Then the response status is 413
    And the document "Statutes" of "R1" has no content

  @D11 @NFR-04
  Scenario: A document of exactly 10 MiB is accepted
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads "10 MiB" as the document "Statutes" of "R1"
    Then the response status is 200
    And the document "Statutes" of "R1" has content

  @AC_SIMPL-5193_AC7 @D11 @OWT-A05 @negative
  Scenario Outline: Content that does not match the PDF slot (<fixture>) answers 400 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads "<fixture>" as the document "Statutes" of "R1"
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

    Examples:
      | fixture |
      | png     |
      | jpeg    |
      | text    |

  @D54 @negative
  Scenario: An upload to a slot id that the request does not have answers 400
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"id": "{UUID}", "filename": "statutes.pdf", "content": "JVBERi0xLjQK"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-5193_AC10 @D6 @OWASP-02 @negative
  Scenario: The applicant uploads to someone else's request and gets 404
    # SIMPL-5193/AC10 says 403; D6 replaces it with 404 so that existence is never revealed.
    Given "applicant2" has an onboarding request "R1"
    When "applicant1" uploads "pdf" as the document "Statutes" of "R1"
    Then the response is a problem "resourceNotFound" with status 404
    And the document "Statutes" of "R1" has no content

  @D10 @negative
  Scenario Outline: The applicant cannot upload while the request is <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" uploads "pdf" as the document "Annex" of "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Annex" of "R1" has no content

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  # ------------------------------------------------------------------ delete the content of a document (D10)

  @D10
  Scenario: The applicant deletes the content of a document and the slot stays
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response status is 204
    And the document "Statutes" of "R1" has no content
    And the request "R1" has a document "Statutes"

  @D10 @negative
  Scenario: Deleting an unknown document of the request answers 404
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @negative
  Scenario: The applicant cannot delete document content while the request is in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response is a problem "invalidState" with status 409
    And the document "Statutes" of "R1" has content

  # ------------------------------------------------------------------ additional documents (SIMPL-5190)

  @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D10 @D11
  Scenario: The NOTARY requests an additional document on a request in review
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response status is 200
    And the request "R1" has a document "Bank statement {RID}"
    And the request "R1" has 3 documents
    And the request "R1" has the status "IN_REVIEW"
    When "applicant1" reads "R1"
    Then the item of the response list "documents" with "description" "Bank statement {RID}" has "hasContent" "false"
    And the item of the response list "documents" with "description" "Bank statement {RID}" has "mandatory" "true"
    And the item of the response list "documents" with "description" "Bank statement {RID}" has "mimeType.value" "application/pdf"

  @AC_SIMPL-5190_AC1 @OWT-A05 @negative
  Scenario Outline: An empty request for an additional document (<body>) answers 400 and adds nothing
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has 2 documents

    Examples:
      | body |
      | {}   |
      | null |

  @AC_SIMPL-5190_AC2 @D5 @negative
  Scenario: A request for an additional document that is not valid JSON answers 400 and adds nothing
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body and the content type "application/json"
      """
      {"description": "Broken {RID}", "mimeType":
      """
    Then the response is a problem "invalidInput" with status 400
    And the response reveals no internals
    And the request "R1" has 2 documents

  @AC_SIMPL-5190_AC4 @AC_SIMPL-5190_AC5 @AC_SIMPL-5190_AC6 @D11 @OWT-A05 @negative
  Scenario Outline: A request for an additional document with <what> answers 400 and adds nothing
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has 2 documents

    Examples:
      | what                    | body                                                                       |
      | no mime type            | {"description": "Missing mime {RID}"}                                      |
      | no description          | {"mimeType": {"id": "{MIME:application/pdf}"}}                             |
      | an unknown mime type id | {"description": "Unknown mime {RID}", "mimeType": {"id": "{UUID}"}}        |
      | a mime type without id  | {"description": "No id {RID}", "mimeType": {"value": "not a mime type"}}   |

  @D10 @negative
  Scenario Outline: The NOTARY cannot request an additional document while the request is <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Too late {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R1" has 2 documents

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D5 @negative
  Scenario: A request for an additional document on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/documents" with the body
      """
      {"description": "Nowhere {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "resourceNotFound" with status 404
