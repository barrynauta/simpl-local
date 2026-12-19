Feature: Contract Clause document upload (POST /contractClauseDocuments)
  SIMPL-28846 and decision D25: pdf, txt, docx up to 10 MiB, a new documentId every time, SHA-256 metadata.

  @AC_SIMPL-28846_AC6 @D25
  Scenario: A re-uploaded document does not overwrite an existing one
    When "writer" uploads the document "again-{run}.txt" with the content "txt" twice
    Then the two uploads have different document ids and the same hash

  @AC_SIMPL-28846_AC1 @AC_SIMPL-28846_AC2 @D25 @D26
  Scenario Outline: A valid document is stored and its metadata is returned
    When "writer" uploads the file "clause-{run}.<ext>" declared as "<ctype>" with the content "<kind>"
    Then the response status is 201
    And the response header "Content-Type" starts with "application/json"
    And the document metadata matches the uploaded file "<ctype>"

    Examples:
      | ext  | ctype                                                                     | kind |
      | pdf  | application/pdf                                                           | pdf  |
      | txt  | text/plain                                                                | txt  |
      | docx | application/vnd.openxmlformats-officedocument.wordprocessingml.document   | docx |

  @AC_SIMPL-28846_AC3 @D25 @negative
  Scenario Outline: A document of an unsupported type or with a mismatching content is refused with 415
    When "writer" uploads the file "bad-{run}.<ext>" declared as "<ctype>" with the content "<kind>"
    Then the response is a problem with status 415 and type "unsupportedMediaType"

    Examples:
      | ext | ctype                    | kind |
      | png | image/png                | png  |
      | png | application/pdf          | png  |
      | pdf | text/plain               | pdf  |
      | txt | application/pdf          | txt  |
      | bin | application/octet-stream | txt  |
      | txt | application/pdf          | docx |

  @AC_SIMPL-28846_AC3 @D25 @negative
  Scenario: An empty file is refused with 400
    When "writer" uploads the file "empty-{run}.txt" declared as "text/plain" with the content "empty"
    Then the response is a problem with status 400 and type "badRequest"

  @AC_SIMPL-28846_AC3 @D25 @negative
  Scenario: A request without the file part is refused with 400
    When "writer" uploads a multipart request without the part "file"
    Then the response is a problem with status 400 and type "badRequest"

  @AC_SIMPL-28846_AC3 @D25 @D31 @NFR-04 @negative
  Scenario: A file above 10 MiB is refused with 413
    When "writer" uploads the file "big-{run}.txt" declared as "text/plain" with the content "text:10485761"
    Then the response is a problem with status 413 and type "payloadTooLarge"

  @AC_SIMPL-28846_AC2 @D25 @D31 @NFR-04
  Scenario: A file of exactly 10 MiB is accepted
    When "writer" uploads the file "max-{run}.txt" declared as "text/plain" with the content "text:10485760"
    Then the response status is 201
    And the document metadata matches the uploaded file "text/plain"

  @AC_SIMPL-28846_AC1 @D25 @D26 @OWASP-02 @negative
  Scenario Outline: An upload without the write role is refused
    When "<caller>" uploads the file "x-{run}.txt" declared as "text/plain" with the content "txt"
    Then the response is a problem with status <code> and type "<ptype>"

    Examples:
      | caller        | code | ptype        |
      | noAuth        | 401  | unauthorized |
      | tamperedToken | 401  | unauthorized |
      | reader        | 403  | forbidden    |
      | norole        | 403  | forbidden    |

  @AC_SIMPL-28846_AC1 @D25 @D29 @negative
  Scenario: An upload as JSON is refused with 415
    Given the next request has the content type "application/json"
    When I send the raw text "{}" with "POST /contractClauseDocuments" to the service "cm" as "writer"
    Then the response is a problem with status 415 and type "unsupportedMediaType"

  @D25 @D29 @API-37 @negative
  Scenario: An upload that accepts only XML is refused with 406
    Given the next request accepts "application/xml"
    When "writer" uploads the file "x-{run}.txt" declared as "text/plain" with the content "txt"
    Then the response is a problem with status 406 and type "notAcceptable"

  @D25 @D28 @negative
  Scenario Outline: An upload with a wrong method is refused with 405
    When I send "<method> /contractClauseDocuments" to the service "cm" as "writer"
    Then the response is a problem with status 405 and type "methodNotAllowed"

    Examples:
      | method |
      | GET    |
      | PUT    |
      | DELETE |
