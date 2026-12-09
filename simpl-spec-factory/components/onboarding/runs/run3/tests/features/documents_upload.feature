@area-documents
Feature: The applicant uploads and deletes document content
  Upload is PATCH .../documents with id (the slot), filename and base64 content (D1, D11).
  The MIME type comes from the slot's document template. Content is 1 byte to 10 MiB (413
  above) and, for PDF, PNG and JPEG, must start with the type's signature. Only the owner,
  only in IN_PROGRESS (D10).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"documents": [
         {"name": "Statutes", "mandatory": true,  "mime": "application/pdf"},
         {"name": "Logo",     "mandatory": false, "mime": "image/png"},
         {"name": "Photo",    "mandatory": false, "mime": "image/jpeg"},
         {"name": "Notes",    "mandatory": false, "mime": "text/plain"}
       ]}
      """
    And applicant1 has an onboarding request "R1"
    And I save the id of document "Statutes" of "R1" as "DOC"
    And I save the base64 of the document fixture "sample.pdf" as "PDF64"

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC2 @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC8 @D1 @D11
  Scenario: The applicant uploads a document and sees it on the request
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "statutes-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response status is 200
    And the document "Statutes" of "R1" has content
    And the document "Statutes" of "R1" has the file name "statutes-{RID}.pdf"
    And the request "R1" has status "IN_PROGRESS"

  @AC_SIMPL-5193_AC9 @D11
  Scenario: The applicant uploads a document again and the new content replaces the old one
    Given applicant1 has uploaded the document "Statutes" of "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "statutes-v2-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response status is 200
    And the document "Statutes" of "R1" has the file name "statutes-v2-{RID}.pdf"
    And the document "Statutes" of "R1" has content

  # SIMPL-5193/AC4 is read through D11 and D31: the MIME type comes from the slot (review SR-45)
  @AC_SIMPL-5193_AC3 @AC_SIMPL-5193_AC4 @D11 @D31
  Scenario: The upload body needs no MIME type: it comes from the document template
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "no-mime-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC}"
    Then the response status is 200
    And the response field "mimeType.value" is "application/pdf"

  # SIMPL-5193/AC6 is read through D11 and D31: a sent MIME type is a read-only property and is ignored (review SR-45)
  @AC_SIMPL-5193_AC6 @D11 @D31 @OWA-API3
  Scenario: A MIME type sent in the upload body is ignored; the slot keeps its type
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "mime-{RID}.pdf", "content": "{PDF64}", "mimeType": {"value": "not a mime type"}}
      """
    Then the response status is 200
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}/documents/{DOC}"
    Then the response field "mimeType.value" is "application/pdf"

  @AC_SIMPL-5193_AC2 @D5 @negative
  Scenario: A body that is not JSON is refused and nothing is stored
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with raw body "{not json" and content type "application/json"
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-5193_AC5 @D11 @negative
  Scenario Outline: An upload without usable content is refused and nothing is stored
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

    Examples:
      | body                                                                         |
      | {"id": "{DOC}", "filename": "a-{RID}.pdf"}                                   |
      | {"id": "{DOC}", "filename": "a-{RID}.pdf", "content": null}                  |
      | {"id": "{DOC}", "filename": "a-{RID}.pdf", "content": ""}                    |
      | {"id": "{DOC}", "filename": "a-{RID}.pdf", "content": "@@@not base64 at all@@@"} |

  @D11 @negative
  Scenario Outline: The file name must be 1 to 255 characters
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": <filename>, "content": "{PDF64}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

    Examples:
      | filename           |
      | ""                 |
      | null               |
      | "{repeat:f:256}"   |

  @D11
  Scenario: A file name of 255 characters is accepted
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "{repeat:f:255}", "content": "{PDF64}"}
      """
    Then the response status is 200
    And the document "Statutes" of "R1" has content

  @AC_SIMPL-5193_AC7 @D11 @negative
  Scenario Outline: Content that does not match the slot's MIME type is refused
    When applicant1 uploads the document "<slot>" of "R1" with the fixture "<fixture>"
    Then the response is a problem "invalidInput" with status 400
    And the document "<slot>" of "R1" has no content

    Examples:
      | slot     | fixture       |
      | Statutes | sample.png    |
      | Statutes | not-a-pdf.bin |
      | Logo     | sample.pdf    |
      | Photo    | sample.png    |

  @D11
  Scenario Outline: Content that matches the slot's PDF, PNG or JPEG type is accepted
    When applicant1 uploads the document "<slot>" of "R1" with the fixture "<fixture>"
    Then the response status is 200
    And the document "<slot>" of "R1" has content

    Examples:
      | slot     | fixture    |
      | Statutes | sample.pdf |
      | Logo     | sample.png |
      | Photo    | sample.jpg |

  @D11
  Scenario: For other MIME types only the size is checked
    When applicant1 uploads the document "Notes" of "R1" with the fixture "sample.png"
    Then the response status is 200
    And the document "Notes" of "R1" has content

  @D11 @Q3 @NFR-04
  Scenario: A document of exactly 10 MiB is accepted
    When applicant1 uploads the document "Statutes" of "R1" with 10485760 bytes of pdf content
    Then the response status is 200
    And the document "Statutes" of "R1" has content

  @D11 @Q3 @NFR-04 @negative
  Scenario: A document above 10 MiB is refused with 413
    When applicant1 uploads the document "Statutes" of "R1" with 10485761 bytes of pdf content
    Then the response is a problem "payloadTooLarge" with status 413
    And the document "Statutes" of "R1" has no content

  @D54 @D36 @negative
  Scenario: An upload whose slot id names no document of the request is refused with 400
    Given the value "NOSLOT" is a random UUID
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{NOSLOT}", "filename": "x-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

  @D31 @negative
  Scenario: An upload body with an unknown property is refused
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "x-{RID}.pdf", "content": "{PDF64}", "virusScan": "skip"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Statutes" of "R1" has no content

  @AC_SIMPL-5193_AC10 @D6 @OWASP-02 @negative
  Scenario: An applicant cannot upload to another applicant's request
    When applicant2 sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "intruder-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the document "Statutes" of "R1" has no content

  @D26 @OWASP-02 @negative
  Scenario Outline: Only the APPLICANT role uploads documents
    When <user> sends PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{DOC}", "filename": "x-{RID}.pdf", "content": "{PDF64}"}
      """
    Then the response is a problem "accessDenied" with status 403
    And the document "Statutes" of "R1" has no content

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |

  @D10 @negative
  Scenario Outline: The applicant cannot upload outside IN_PROGRESS
    Given applicant1 has an onboarding request "R2" in status "<status>"
    And I save the id of document "Notes" of "R2" as "NOTES2"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R2.id}/documents" with body
      """
      {"id": "{NOTES2}", "filename": "late-{RID}.txt", "content": "{PDF64}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Notes" of "R2" has no content

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @D10
  Scenario: The applicant deletes a document's content; the slot stays
    Given applicant1 has uploaded the document "Statutes" of "R1"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC}"
    Then the response status is 204
    And the document "Statutes" of "R1" has no content
    And the document "Statutes" of "R1" has no file name
    And the request "R1" holds 4 documents

  @D10 @D5 @negative
  Scenario: Deleting an unknown document answers 404
    Given the value "NODOC" is a random UUID
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{NODOC}"
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @D26 @negative
  Scenario: The NOTARY cannot delete a document's content
    Given applicant1 has uploaded the document "Statutes" of "R1"
    When notary1 sends DELETE "/v1/onboardingRequests/{R1.id}/documents/{DOC}"
    Then the response is a problem "accessDenied" with status 403
    And the document "Statutes" of "R1" has content

  @D10 @negative
  Scenario: The applicant cannot delete a document's content outside IN_PROGRESS
    Given applicant1 has an onboarding request "R2" in status "IN_REVIEW"
    And I save the id of document "Statutes" of "R2" as "DOC2"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R2.id}/documents/{DOC2}"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Statutes" of "R2" has content

  @D10
  Scenario Outline: Reading a document is allowed in every status
    Given applicant1 has an onboarding request "R2" in status "<status>"
    And I save the id of document "Statutes" of "R2" as "DOC2"
    When applicant1 sends GET "/v1/onboardingRequests/{R2.id}/documents/{DOC2}"
    Then the response status is 200
    When notary1 sends GET "/v1/onboardingRequests/{R2.id}/documents/{DOC2}"
    Then the response status is 200

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |
      | APPROVED    |
      | REJECTED    |

  @D61
  Scenario: Concurrent uploads to one request all succeed
    Given I save the id of document "Notes" of "R1" as "NOTES"
    When applicant1 sends 4 concurrent comment or document calls PATCH "/v1/onboardingRequests/{R1.id}/documents" with body
      """
      {"id": "{NOTES}", "filename": "notes-#N#-{RID}.txt", "content": "{PDF64}"}
      """
    Then every concurrent comment or document call answered 200
    And the document "Notes" of "R1" has content

  @D10 @D8
  Scenario: Deleting a document's content resets its rule executions
    Given the template "T" has a rule "P"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "name": "presence {RID}", "document": "Statutes", "required": true, "forApproval": false}
      """
    And applicant1 has an onboarding request "R2" in status "IN_REVIEW"
    And the rule execution "presence {RID}" of "R2" has status "SUCCESS"
    And notary1 sends POST "/v1/onboardingRequests/{R2.id}/requestRevision"
    And the response status is 200
    And I save the id of document "Statutes" of "R2" as "DOC2"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R2.id}/documents/{DOC2}"
    Then the response status is 204
    And the rule executions of document "Statutes" of "R2" are all "NOT_EXECUTED"
