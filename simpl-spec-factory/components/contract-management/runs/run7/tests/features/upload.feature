Feature: Upload of Contract Clause documents

  @AC_SIMPL-28846_AC1 @AC_SIMPL-28846_AC2 @D25
  Scenario Outline: A valid document is stored and its metadata returned
    When the writer uploads a "<kind>" document
    Then the document metadata matches the uploaded content

    Examples:
      | kind |
      | pdf  |
      | txt  |
      | docx |

  @AC_SIMPL-28846_AC1 @D25 @D31 @Q3
  Scenario: A document of exactly 10 MiB is accepted
    When the writer uploads a "exactly-10MiB" document
    Then the document metadata matches the uploaded content

  @AC_SIMPL-28846_AC3 @D25 @D31 @NFR-04 @negative
  Scenario Outline: An invalid document is rejected with a clear error
    When the writer uploads a "<kind>" document
    Then the response is a problem <status> "<type>"
    And the response field "documentId" is absent

    Examples:
      | kind        | status | type                 |
      | png         | 415    | unsupportedMediaType |
      | pdf-as-text | 415    | unsupportedMediaType |
      | text-as-pdf | 415    | unsupportedMediaType |
      | png-as-pdf  | 415    | unsupportedMediaType |
      | empty       | 400    | badRequest           |
      | over-10MiB  | 413    | payloadTooLarge      |

  @AC_SIMPL-28846_AC3 @D25 @negative
  Scenario: An upload without a file part gives 400
    When the writer uploads without a file part
    Then the response is a problem 400 "badRequest"

  @D25 @D29 @negative
  Scenario: An upload that is not multipart gives 415
    When the writer calls operation "upload" with a "text-plain" body
    Then the response is a problem 415 "unsupportedMediaType"

  @AC_SIMPL-28846_AC6 @D25
  Scenario: The same content uploaded again is a new document
    When the writer uploads a "txt" document
    Then the document metadata matches the uploaded content
    When the writer uploads a "txt" document
    Then the document metadata matches the uploaded content
    And the two uploads are different documents with the same hash

  @D25 @negative
  Scenario: There is no download operation
    When the writer uploads a "txt" document
    Then the document metadata matches the uploaded content
    When the writer tries to download the uploaded document
    Then the response status is one of "404, 405"

  @D25 @D26 @negative
  Scenario Outline: Only a user with CONTRACT_WRITE may upload
    When <actor> uploads a "txt" document
    Then the response is a problem <status> "<type>"

    Examples:
      | actor                        | status | type         |
      | the reader                   | 403    | forbidden    |
      | the user without a role      | 403    | forbidden    |
      | a caller without credentials | 401    | unauthorized |
      | the connector                | 401    | unauthorized |

  @AC_SIMPL-28846_AC5 @D25 @D33 @wip
  Scenario: A storage failure is reported and nothing is returned
    # The test environment has no way to make the object store fail.
    When the writer uploads a "txt" document
    Then the response is a problem 500 "internalServerError"
