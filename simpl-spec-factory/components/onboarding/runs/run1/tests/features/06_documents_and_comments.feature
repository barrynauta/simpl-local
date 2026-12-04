Feature: Documents and comments
  The applicant uploads and clears documents in IN_PROGRESS; the NOTARY requests
  additional documents in IN_REVIEW (D10, D11). Both comment in their own status (D25).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  # ------------------------------------------------------------------ upload

  @AC_SIMPL-5193_AC1 @AC_SIMPL-5193_AC2 @AC_SIMPL-5193_AC4 @AC_SIMPL-5193_AC9 @D11 @D10 @D1
  Scenario: The applicant uploads a PDF into a document slot
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads "minimal.pdf" to the document "Main document" of "R1" with the file name "statutes-{RID}.pdf"
    Then the response status is 200
    And the document "Main document" of "R1" has content
    And the document "Main document" of "R1" has the file name "statutes-{RID}.pdf"

  @AC_SIMPL-5193_AC10 @D11
  Scenario: The applicant replaces an uploaded document
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded "minimal.pdf" to the document "Main document" of "R1"
    When "applicant1" uploads "minimal.pdf" to the document "Main document" of "R1" with the file name "second-{RID}.pdf"
    Then the response status is 200
    And the document "Main document" of "R1" has the file name "second-{RID}.pdf"

  @D11 @D10
  Scenario Outline: "<user>" reads the document content back unchanged
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded "minimal.pdf" to the document "Main document" of "R1"
    When "<user>" reads the document "Main document" of "R1"
    Then the response status is 200
    And the response content of the document equals "minimal.pdf"

    Examples:
      | user       |
      | applicant1 |
      | notary1    |

  @AC_SIMPL-5193_AC8 @D11 @negative @OWT-A08 @BLG-req-valid
  Scenario Outline: Content that does not match the slot's type answers 400 and stores nothing: <fixture>
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads "<fixture>" to the document "Main document" of "R1"
    Then the response is a problem "invalidInput" with status 400
    And the document "Main document" of "R1" has no content but still exists

    Examples:
      | fixture   |
      | pixel.png |
      | plain.txt |

  @AC_SIMPL-5193_AC5 @AC_SIMPL-5193_AC6 @D11 @D31 @D1 @negative @BLG-req-valid
  Scenario Outline: An invalid upload body answers 400 and stores nothing: <case>
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads to the document "Main document" of "R1" the fields
      | field    | value     |
      | id       | DOC       |
      | <field>  | <value>   |
    Then the response is a problem "invalidInput" with status 400
    And the document "Main document" of "R1" has no content but still exists

    Examples:
      | case                         | field    | value            |
      | content missing              | filename | a.pdf            |
      | content not base64           | content  | %%% not base64   |
      | content empty                | content  |                  |
      | filename missing             | content  | PDF              |

  @AC_SIMPL-5193_AC7 @D11 @D1 @negative @BLG-req-valid
  Scenario: An upload that sends an invalid mime type answers 400 and stores nothing
    # D11: the mime type comes from the slot and is not sent by free text; a string where the
    # schema (Document.mimeType) wants an object fails the schema, so D5 step 6 answers 400.
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1}/documents" with the body
      """
      {"id": "{DOC:R1:Main document}", "filename": "a.pdf", "content": "JVBERi0xLjQK", "mimeType": "no/such type"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the document "Main document" of "R1" has no content but still exists

  @D11 @D16 @negative
  Scenario Outline: A file name of <length> characters answers 400
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads "minimal.pdf" to the document "Main document" of "R1" with the file name "<name>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | length | name       |
      | 0      |            |
      | 256    | {LONG:256} |

  @AC_SIMPL-5193_AC3 @D5 @negative
  Scenario: An upload body that is not JSON answers 400
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1}/documents" with the body
      """
      {"id": "{DOC:R1:Main document}", "filename": "a.pdf",
      """
    Then the response is a problem "invalidInput" with status 400

  @D11 @Q3 @negative @NFR-04
  Scenario: A document above 10 MiB answers 413 payloadTooLarge
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads a PDF of 10 MiB plus 1 bytes to the document "Main document" of "R1"
    Then the response is a problem "payloadTooLarge" with status 413
    And the document "Main document" of "R1" has no content but still exists

  @D11 @Q3 @NFR-04
  Scenario: A document of exactly 10 MiB is accepted
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" uploads a PDF of 10 MiB plus 0 bytes to the document "Main document" of "R1"
    Then the response status is 200

  @D10 @D5 @negative
  Scenario: An unknown document slot answers 400 or 404
    # D5 step 6 (unknown id inside the body: 400) and the OpenAPI (404 on uploadDocument) disagree;
    # the decisions do not settle it, so both are accepted.
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1}/documents" with the body
      """
      {"id": "{UUID}", "filename": "a.pdf", "content": "JVBERi0xLjQK"}
      """
    Then the response is one of the problems "invalidInput 400, resourceNotFound 404"
    And the document "Main document" of "R1" has no content but still exists

  @D10 @D7 @negative
  Scenario Outline: The applicant cannot upload in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" uploads "minimal.pdf" to the document "Extra document" of "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Extra document" of "R1" has no content but still exists

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  # ------------------------------------------------------------------ delete content

  @D10
  Scenario: Deleting a document clears its content and keeps the slot
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has uploaded "minimal.pdf" to the document "Main document" of "R1"
    When "applicant1" deletes the content of the document "Main document" of "R1"
    Then the response status is 204
    And the document "Main document" of "R1" has no content but still exists

  @D10 @negative
  Scenario: Deleting an unknown document answers 404
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1}/documents/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

  @D10 @negative
  Scenario: The applicant cannot delete a document in IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "applicant1" deletes the content of the document "Main document" of "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the document "Main document" of "R1" has content

  # ------------------------------------------------------------------ additional documents

  @AC_SIMPL-5190_AC3 @AC_SIMPL-5190_AC7 @D10 @D11 @D1
  Scenario: The NOTARY requests an additional document in IN_REVIEW; the status does not change
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" requests the additional document "Bank statement {RID}" on "R1"
    Then the response status is 200
    And "R1" has a document "Bank statement {RID}" that is mandatory and has no content
    And "R1" has the status "IN_REVIEW"

  @D10 @D11
  Scenario: After a revision request the applicant fills the requested slot
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" requests the additional document "Bank statement {RID}" on "R1"
    And "notary1" requests a revision of "R1"
    When "applicant1" uploads "minimal.pdf" to the document "Bank statement {RID}" of "R1"
    Then the response status is 200
    And the document "Bank statement {RID}" of "R1" has content

  @AC_SIMPL-5190_AC1 @AC_SIMPL-5190_AC2 @AC_SIMPL-5190_AC4 @AC_SIMPL-5190_AC5 @AC_SIMPL-5190_AC6 @AC_SIMPL-5190_AC8 @D11 @D5 @negative @BLG-req-valid
  Scenario Outline: An invalid additional document request answers 400 and adds nothing: <case>
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1}/documents" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And "R1" has no document "Extra {RID}"

    Examples:
      | case                     | body                                                                   |
      | empty body               |                                                                        |
      | null body                | null                                                                   |
      | not JSON                 | {"description": "Extra {RID}",                                        |
      | mime type missing        | {"description": "Extra {RID}"}                                         |
      | description missing      | {"mimeType": {"id": "{MIME:application/pdf}"}}                         |
      | unknown mime type id     | {"description": "Extra {RID}", "mimeType": {"id": "{UUID}"}}           |
      | mime type by free text   | {"description": "Extra {RID}", "mimeType": {"value": "no/such type"}}  |
      | description too long     | {"description": "{LONG:256}", "mimeType": {"id": "{MIME:application/pdf}"}} |

  @D10 @negative
  Scenario: The NOTARY cannot request a document while the request is IN_PROGRESS
    Given "applicant1" has created the onboarding request "R1"
    When "notary1" requests the additional document "Too early {RID}" on "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And "R1" has no document "Too early {RID}"

  # ------------------------------------------------------------------ comments

  @AC_SIMPL-5152_AC1 @AC_SIMPL-5152_AC2 @AC_SIMPL-5152_AC6 @D10 @D25 @D1
  Scenario: The applicant comments in IN_PROGRESS; author, time, content, newest first
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" adds the comment "First {RID}" to "R1"
    When "applicant1" adds the comment "Second {RID}" to "R1"
    Then the response status is 200
    And the comments of "R1" start with "Second {RID}" followed by "First {RID}"
    And the newest comment of "R1" was written by "applicant1" just now

  @AC_SIMPL-5152_AC1 @D10
  Scenario: The NOTARY comments in IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" adds the comment "Please check {RID}" to "R1"
    Then the response status is 200
    And the newest comment of "R1" was written by "notary1" just now

  @D10 @negative
  Scenario Outline: A comment outside the caller's status answers 409: <user> in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "<user>" adds the comment "Not now {RID}" to "R1"
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And "R1" has no comments

    Examples:
      | user       | status      |
      | notary1    | IN_PROGRESS |
      | applicant1 | IN_REVIEW   |
      | applicant1 | APPROVED    |
      | notary1    | REJECTED    |

  @AC_SIMPL-5152_AC5 @D16 @D25 @negative @BLG-req-valid
  Scenario Outline: An invalid comment answers 400 and is not stored: <case>
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" sends POST "/v1/onboardingRequests/{R1}/comments" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And "R1" has no comments

    Examples:
      | case                  | body                                   |
      | empty content         | {"content": ""}                        |
      | null content          | {"content": null}                      |
      | missing content       | {}                                     |
      | too long              | {"content": "{LONG:5001}"}             |
      | control character     | {"content": "bell \u0007 {RID}"}       |
      | unknown property      | {"content": "x", "pinned": true}       |

  @D16 @D25
  Scenario: A comment of 5000 characters is accepted
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" adds a comment of 5000 characters to "R1"
    Then the response status is 200

  @D25 @OWT-A03
  Scenario Outline: Plain text is stored exactly as sent: <case>
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" adds the comment "<text>" to "R1"
    Then the response status is 200
    And the newest comment of "R1" is exactly the text sent

    Examples:
      | case          | text                                            |
      | newline, tab  | line one {RID}\nline two\tindented              |
      | markup        | <b>bold</b> <script>alert(1)</script> {RID}     |

  @AC_SIMPL-5152_AC4 @D5 @negative
  Scenario: A comment on an unknown request answers 404
    When "applicant1" sends POST "/v1/onboardingRequests/{UUID}/comments" with the body
      """
      {"content": "nowhere"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5152_AC7 @D6 @negative @OWA-API3
  Scenario: A comment on another applicant's request answers 404
    Given "applicant1" has created the onboarding request "R1"
    When "applicant2" adds the comment "Not mine {RID}" to "R1"
    Then the response is a problem "resourceNotFound" with status 404
    And "R1" has no comments
