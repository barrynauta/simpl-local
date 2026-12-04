Feature: Documents of an onboarding request
  The applicant uploads document content (PATCH .../documents), the NOTARY requests
  additional documents (POST .../documents), documents are read and their content
  deleted (SIMPL-5190, SIMPL-5193, D10, D11, D54, D61).

  Background:
    Given the onboarding procedure template for "CONSUMER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |

  # ------------------------------------------------------------------ upload

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC8 @D11
  Scenario: The APPLICANT uploads a document to its request IN_PROGRESS and sees it on the request
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "register-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response status is 200
    And the document "Document A" has content
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response list "documents" contains an item with "filename" equal to "register-{RID}.pdf"

  @AC_SIMPL-5193_AC8 @D11
  Scenario: The uploaded content is read back unchanged
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "register-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response status is 200
    And the response field "content" is "JVBERi0xLjQKJSVFT0YK"
    And the response field "filename" is "register-{RID}.pdf"
    And the response field "hasContent" is true

  @AC_SIMPL-5193_AC9 @D11
  Scenario: The APPLICANT replaces the content of a document it already uploaded
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded a valid file to the document "Document A"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "second-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response field "filename" is "second-{RID}.pdf"

  @AC_SIMPL-5193_AC2 @D5 @negative
  Scenario: An upload body that is not JSON answers 400
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with the raw body "{id: broken" as "application/json"
    Then the response is a problem "invalidInput" with status 400
    And the document "Document A" has no content

  @AC_SIMPL-5193_AC5 @D11 @negative
  Scenario Outline: An upload without content or with empty content answers 400 (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Document A" has no content

    Examples:
      | body                                                                        |
      | {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf"}                        |
      | {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": null}       |
      | {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": ""}         |
      | {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "%%%"}      |

  @AC_SIMPL-5193_AC7 @D11 @OWASP-09 @negative
  Scenario: Content that does not match the document's MIME type answers 400 (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" uploads the fixture "not-a-pdf.txt" as "fake-{RID}.pdf" to the document "Document A"
    Then the response is a problem "invalidInput" with status 400
    And the document "Document A" has no content

  @AC_SIMPL-5193_AC7 @D11 @negative
  Scenario: A PNG uploaded to a PDF document answers 400 (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" uploads the fixture "sample.png" as "image-{RID}.pdf" to the document "Document A"
    Then the response is a problem "invalidInput" with status 400

  @D11 @Q3 @NFR-04
  Scenario: A document of exactly 10 MiB is accepted (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" uploads a PDF of 10485760 bytes to the document "Document A"
    Then the response status is 200

  @D11 @Q3 @NFR-04 @negative
  Scenario: A document above 10 MiB answers 413 (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" uploads a PDF of 10485761 bytes to the document "Document A"
    Then the response is a problem "payloadTooLarge" with status 413
    And the document "Document A" has no content

  @D11 @negative
  Scenario: A document of 0 bytes answers 400 (D11)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "empty-{RID}.pdf", "content": ""}
      """
    Then the response is a problem "invalidInput" with status 400

  @D11 @D31 @negative
  Scenario: A MIME type in the upload body is readOnly and ignored (D11, D31, D65)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK", "mimeType": {"value": "image/png"}}
      """
    Then the response status is 200
    And the document "Document A" has the MIME type "application/pdf"

  @D31 @negative
  Scenario: A property the upload schema does not define answers 400 (D31)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK", "foo": 1}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Document A" has no content

  @D54 @D5 @negative
  Scenario: An upload whose id names no document of the request answers 400 (D54)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{UNKNOWN}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response is a problem "invalidInput" with status 400

  @D54 @D6 @negative
  Scenario: An upload naming a document of another request answers 400 (D54)
    Given "applicant1" has created an onboarding request "other" for "CONSUMER"
    And "applicant1" has created an onboarding request "mine" for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ:mine}/documents" with body:
      """
      {"id": "{DOC:other|Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5193_AC10 @D6 @OWASP-02 @negative
  Scenario: An APPLICANT cannot upload to another applicant's request (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant2" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the document "Document A" has no content

  @D26 @negative
  Scenario: The NOTARY cannot upload document content (D26)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response is a problem "accessDenied" with status 403

  @AC_SIMPL-5193_AC1 @D10 @D7 @negative
  Scenario Outline: Uploads are allowed only while the request is IN_PROGRESS (D10)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"id": "{DOC:Document A}", "filename": "x-{RID}.pdf", "content": "JVBERi0xLjQKJSVFT0YK"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

    Examples:
      | status     |
      | EVALUATING |
      | IN_REVIEW  |
      | APPROVED   |
      | REJECTED   |

  # ------------------------------------------------------------------ delete content

  @D10
  Scenario: The APPLICANT deletes the content of a document; the slot stays (D10)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded a valid file to the document "Document A"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response status is 204
    And the document "Document A" has no content
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response status is 200
    And the response field "filename" is absent

  @D10 @negative
  Scenario: Deleting an unknown document answers 404 (D10)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}/documents/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @D7 @negative
  Scenario: Deleting document content outside IN_PROGRESS answers 409 (D10)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response is a problem "invalidState" with status 409
    And the document "Document A" has content

  @D10 @D8
  Scenario: Deleting document content resets its rule executions to NOT_EXECUTED (D10)
    Given the onboarding procedure template for "DATA_PROVIDER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | false     |
    And the template for "DATA_PROVIDER" has an active presence check rule "needsB" on "Document B" with required true and auto approval false
    And "applicant1" has created an onboarding request for "DATA_PROVIDER"
    And "applicant1" has uploaded all mandatory documents
    And "applicant1" has uploaded a valid file to the document "Document B"
    And "applicant1" has submitted the onboarding request
    And the onboarding request status becomes "IN_REVIEW"
    And the NOTARY has requested a revision
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}/documents/{DOC:Document B}"
    Then the response status is 204
    And the rule execution of "needsB" on the document "Document B" is "NOT_EXECUTED"

  # ------------------------------------------------------------------ read

  @D10 @D6
  Scenario Outline: A document can be read in every status (D10)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response status is 200
    And the response field "hasContent" is true

    Examples:
      | status    |
      | EVALUATING|
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D6 @OWASP-02 @negative
  Scenario: An APPLICANT cannot read a document of another applicant's request (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded a valid file to the document "Document A"
    When "applicant2" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Document A}"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ additional documents

  @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D10
  Scenario: The NOTARY requests an additional document on a request IN_REVIEW (D10)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response status is 200
    And the onboarding request status is "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response list "documents" contains an item with "description" equal to "Bank statement {RID}"

  @AC_SIMPL-5190_AC7 @D10
  Scenario: The requested document is a mandatory slot without content (D10)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Bank statement {RID}" of MIME type "application/pdf"
    Then the document "Bank statement {RID}" has no content
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}/documents/{DOC:Bank statement {RID}}"
    Then the response field "mandatory" is true

  @D10 @D9
  Scenario: The applicant fills the requested document after a revision and can submit again (D10)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the NOTARY has requested an additional document "Bank statement {RID}" of MIME type "application/pdf"
    And the NOTARY has requested a revision
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response is a problem "preconditionNotMet" with status 400
    When "applicant1" uploads a valid file to the document "Bank statement {RID}"
    Then the response status is 200
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200

  @AC_SIMPL-5190_AC1 @D5 @negative
  Scenario Outline: An empty or null body for an additional document answers 400
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | body |
      | {}   |

  @AC_SIMPL-5190_AC1 @D5 @negative
  Scenario: A JSON null body for an additional document answers 400
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with a JSON null body
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5190_AC2 @D5 @negative
  Scenario: A body for an additional document that is not JSON answers 400
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with the raw body "[[[" as "application/json"
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5190_AC4 @negative
  Scenario: An additional document without a MIME type answers 400
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"description": "No type {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5190_AC5 @negative
  Scenario: An additional document without a description answers 400
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-5190_AC6 @D11 @D5 @negative
  Scenario: An unknown MIME type id for an additional document answers 400 (D11)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"description": "Unknown type {RID}", "mimeType": {"id": "{UNKNOWN}"}}
      """
    Then the response is a problem "invalidInput" with status 400

  @D10 @D7 @negative
  Scenario Outline: The NOTARY requests additional documents only while the request is IN_REVIEW (D10)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"description": "Too late {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"

    Examples:
      | status      |
      | EVALUATING  |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D26 @OWASP-02 @negative
  Scenario: The APPLICANT cannot request additional documents (D26)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/documents" with body:
      """
      {"description": "Self request {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "accessDenied" with status 403

  # ------------------------------------------------------------------ concurrent additive writes

  @D61
  Scenario: Uploads to different documents of one request at the same time all succeed (D61)
    Given the onboarding procedure template for "CONSUMER" asks for the documents:
      | name       | mandatory |
      | Document A | true      |
      | Document B | true      |
      | Document C | true      |
    And "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" uploads a valid file to each of the documents "Document A, Document B, Document C" at the same time
    Then every one of the parallel calls answered 200
    And the document "Document A" has content
    And the document "Document B" has content
    And the document "Document C" has content

  @D61
  Scenario: Additional documents requested at the same time are all added (D61)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When the NOTARY requests 5 additional documents at the same time
    Then every one of the parallel calls answered 200
    And the onboarding request has 5 documents whose description contains "{RID}"
    And the onboarding request status is "IN_REVIEW"
