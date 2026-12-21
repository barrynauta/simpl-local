Feature: Contract Clause document upload (SIMPL-28846)

  @AC_SIMPL-28846_AC1 @AC_SIMPL-28846_AC2 @D25 @E4
  Scenario Outline: A supported document is stored and described
    When writer uploads a <kind> document
    Then the response status is 201
    And the response is the metadata of the uploaded document
    And the response does not contain the document content

    Examples:
      | kind |
      | pdf  |
      | txt  |
      | docx |

  @AC_SIMPL-28846_AC6 @D25
  Scenario: The same content uploaded twice gives two documents
    When writer uploads the same txt document twice
    Then the two uploads have different document ids and the same hash

  @AC_SIMPL-28846_AC1 @AC_SIMPL-28846_AC3 @D25 @D31 @OWT-A05 @negative
  Scenario Outline: An invalid document is rejected
    When writer uploads <case>
    Then the response is the problem <status>

    Examples:
      | case                              | status |
      | a png image                       | 415    |
      | text declared as pdf              | 415    |
      | a pdf declared as text            | 415    |
      | an empty text file                | 400    |
      | no file part                      | 400    |

  @AC_SIMPL-28846_AC3 @D25 @D31 @Q3 @NFR-04 @negative
  Scenario: A document over 10 MiB is rejected
    When writer uploads a text document of 10485761 bytes
    Then the response is the problem 413

  @AC_SIMPL-28846_AC1 @D25 @D31 @Q3
  Scenario: A document of exactly 10 MiB is accepted
    When writer uploads a text document of 10485760 bytes
    Then the response status is 201

  @D25 @D26 @AC_SIMPL-28846_AC1 @negative
  Scenario Outline: Uploading needs CONTRACT_WRITE
    When <caller> calls "upload"
    Then the response is the problem <status>

    Examples:
      | caller         | status |
      | reader         | 403    |
      | norole         | 403    |
      | no token       | 401    |
      | tampered token | 401    |

  @D29 @negative @AC_SIMPL-28846_AC1
  Scenario: A JSON upload is not accepted
    When writer sends a JSON body to the upload
    Then the response is the problem 415

  @AC_SIMPL-28846_AC4 @AC_SIMPL-28846_AC5 @D25 @D33 @store-down @negative
  Scenario: Storing the metadata fails
    Given the Contract Manager without its store
    When writer calls "upload"
    Then the response is the problem 500
