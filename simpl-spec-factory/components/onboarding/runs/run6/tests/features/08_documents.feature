@documents
Feature: Documents of an onboarding request

  Upload body {id, filename, content (base64)} (D11). Applicant uploads only in IN_PROGRESS, NOTARY requests
  additional documents only in IN_REVIEW, else 409 'Operation not permitted' (D10).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC8 @D11
  Scenario: The applicant uploads a document and sees it on the request
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads the file "statutes.pdf" as the document "Statutes" of "R1"
    Then the response status is 200
    And the document "Statutes" of "R1" has "hasContent" "true"
    And the document "Statutes" of "R1" has "filename" "statutes.pdf"
    And the content of the document "Statutes" of "R1" read by "notary1" is the file "statutes.pdf"
    And the content of the document "Statutes" of "R1" read by "applicant1" is the file "statutes.pdf"

  @AC_SIMPL-5193_AC9 @D11
  Scenario: The applicant replaces an uploaded document
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the file "statutes.pdf" as the document "Statutes" of "R1"
    When "applicant1" uploads the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    Then the response status is 200
    And the content of the document "Statutes" of "R1" read by "notary1" is the file "statutes-v2.pdf"

  @AC_SIMPL-5193_AC2 @D5 @negative
  Scenario: An upload body that is not JSON answers 400
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the raw body "{id: broken" and the content type "application/json"
    Then the response is a problem "badRequest" with status 400
    And the document "Statutes" of "R1" has "hasContent" "false"

  @D11 @D5 @negative
  Scenario Outline: An upload body breaking the schema answers 400: <case>
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the document "Statutes" of "R1" has "hasContent" "false"

    @AC_SIMPL-5193_AC5
    Examples: no content
      | case       | body                                                          |
      | no content | {"id": "{DOC:R1\|Statutes}", "filename": "statutes.pdf"}      |

    Examples: other limits
      | case                 | body                                                                                     |
      | no id                | {"filename": "statutes.pdf", "content": "JVBERi0xLjQK"}                                  |
      | no filename          | {"id": "{DOC:R1\|Statutes}", "content": "JVBERi0xLjQK"}                                  |
      | empty filename       | {"id": "{DOC:R1\|Statutes}", "filename": "", "content": "JVBERi0xLjQK"}                  |
      | filename too long    | {"id": "{DOC:R1\|Statutes}", "filename": "{STR:256:f}", "content": "JVBERi0xLjQK"}       |
      | content not base64   | {"id": "{DOC:R1\|Statutes}", "filename": "statutes.pdf", "content": "%%%not base64%%%"}   |

  @AC_SIMPL-5193_AC7 @D11 @negative
  Scenario Outline: Content that does not match the document's MIME type answers 400: <file>
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads the file "<file>" as the document "Statutes" of "R1"
    Then the response is a problem "badRequest" with status 400
    And the document "Statutes" of "R1" has "hasContent" "false"

    Examples:
      | file      |
      | pixel.png |
      | pixel.jpg |
      | notes.txt |

  @D11
  Scenario: A filename of 255 characters is accepted
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads the document "Statutes" of "R1" with the filename "{STR:251:f}.pdf"
    Then the response status is 200

  @D11 @negative
  Scenario: A document above 10 MiB answers 413 and nothing is stored
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads 10485761 bytes of "statutes.pdf" as the document "Statutes" of "R1"
    Then the response status is 413
    And the document "Statutes" of "R1" has "hasContent" "false"

  @D11
  Scenario: A document of exactly 10 MiB is accepted
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" uploads 10485760 bytes of "statutes.pdf" as the document "Statutes" of "R1"
    Then the response status is 200

  @D54 @negative
  Scenario: An upload to a document id that is not a slot of the request answers 400
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"id": "{UUID}", "filename": "statutes.pdf", "content": "JVBERi0xLjQK"}
      """
    Then the response is a problem "badRequest" with status 400

  @D10 @negative
  Scenario Outline: The applicant cannot upload in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" uploads the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "Operation not permitted"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10 @negative
  Scenario: The applicant cannot upload while the request is evaluating
    Given "applicant1" has an onboarding request "R1" in status "EVALUATING"
    When "applicant1" uploads the file "statutes-v2.pdf" as the document "Statutes" of "R1"
    Then the response is a problem "conflict" with status 409

  @D10
  Scenario: The applicant deletes the content of a document; the slot stays and rule executions reset
    Given the template has a presence check rule "P1" on "Main document" that is not required and not for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Main document" of "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Main document}"
    Then the response status is 204
    And the document "Main document" of "R1" has "hasContent" "false"
    And the request "R1" has the document "Main document"
    And the rule "P1" of "R1" has the execution status "NOT_EXECUTED"

  @D10 @negative
  Scenario: Deleting an unknown document answers 404
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{UUID}"
    Then the response is a problem "notFound" with status 404

  @D10 @negative
  Scenario: The applicant cannot delete document content outside IN_PROGRESS
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response is a problem "conflict" with status 409
    And the document "Statutes" of "R1" has "hasContent" "true"

  @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D10 @D11
  Scenario: The NOTARY requests an additional document; it shows as a mandatory empty slot
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response status is 200
    And the document "Bank statement {RID}" of "R1" has "mandatory" "true"
    And the document "Bank statement {RID}" of "R1" has "hasContent" "false"
    And the request "R1" has status "IN_REVIEW"

  @D10 @D11 @AC_SIMPL-13256_AC2
  Scenario: The applicant fills the requested document after a revision request
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested the additional document "Bank statement {RID}" on "R1"
    And "notary1" has requested a revision of "R1"
    When "applicant1" uploads the file "statutes.pdf" as the document "Bank statement {RID}" of "R1"
    Then the response status is 200
    And the document "Bank statement {RID}" of "R1" has "hasContent" "true"

  @D9 @D10
  Scenario: A requested document that is still empty blocks the next submit
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested the additional document "Bank statement {RID}" on "R1"
    And "notary1" has requested a revision of "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "badRequest" with status 400
    And the problem title or detail contains "Missing mandatory documents"

  @AC_SIMPL-5190_AC1 @AC_SIMPL-5190_AC4 @AC_SIMPL-5190_AC5 @AC_SIMPL-5190_AC6 @D11 @negative
  Scenario Outline: A request for an additional document with <case> answers 400
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" has 3 documents

    Examples:
      | case                     | body                                                                 |
      | an empty body            | {}                                                                   |
      | a null body              | null                                                                 |
      | no MIME type             | {"description": "Doc {RID}"}                                         |
      | no description           | {"mimeType": {"id": "{PDF.id}"}}                                     |
      | an unknown MIME type id  | {"description": "Doc {RID}", "mimeType": {"id": "{UUID}"}}           |
      | a description too long   | {"description": "{STR:256:d}", "mimeType": {"id": "{PDF.id}"}}       |

  @AC_SIMPL-5190_AC2 @D5 @negative
  Scenario: A request for an additional document that is not JSON answers 400
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the raw body "description=x" and the content type "application/json"
    Then the response is a problem "badRequest" with status 400

  @D10 @negative
  Scenario Outline: The NOTARY cannot request a document in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Late {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "Operation not permitted"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D5 @negative
  Scenario: Requesting a document on an unknown request answers 404
    When "notary1" sends POST "/v1/onboardingRequests/{UUID}/documents" with the body
      """
      {"description": "Doc {RID}", "mimeType": {"id": "{PDF.id}"}}
      """
    Then the response is a problem "notFound" with status 404

  @D10
  Scenario Outline: Documents can be read in every status: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC:R1|Statutes}"
    Then the response status is 200
    And the response field "content" is not empty

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |
      | APPROVED    |
      | REJECTED    |
