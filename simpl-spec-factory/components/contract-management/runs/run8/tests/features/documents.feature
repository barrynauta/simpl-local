Feature: Contract Clause document upload (SIMPL-28846)

  @AC_SIMPL-28846_AC1 @AC_SIMPL-28846_AC2 @D25 @E4
  Scenario Outline: A supported document is stored and its metadata returned
    When the Provider uploads a <kind> document
    Then the document metadata is returned for exactly the uploaded content

    Examples:
      | kind |
      | pdf  |
      | txt  |
      | docx |

  @AC_SIMPL-28846_AC1 @D25 @D31 @NFR-04 @Q3
  Scenario: A document of exactly 10 MiB is accepted
    When the Provider uploads a text file of exactly 10 MiB as a contract clause document
    Then the response status is 201

  @AC_SIMPL-28846_AC6 @D25
  Scenario: The same content again gives a new document
    When the Provider uploads a pdf document
    And the Provider uploads the same document again
    Then it is a new document with its own id
    And the document metadata is returned for exactly the uploaded content

  @AC_SIMPL-28846_AC6 @D25
  Scenario: Other content under the same file name does not overwrite
    When the Provider uploads a txt document
    And the Provider uploads another document with the same file name
    Then it is a new document with its own id
    And the document metadata is returned for exactly the uploaded content

  @AC_SIMPL-28846_AC3 @AC_SIMPL-28846_AC1 @D25 @D31 @negative @NFR-04 @Q3
  Scenario Outline: An invalid document is rejected
    When the Provider uploads <case> as a contract clause document
    Then the answer is a <status> problem

    Examples:
      | case                               | status |
      | a PNG image                        | 415    |
      | text declared as PDF               | 415    |
      | a PDF declared as text             | 415    |
      | a zip archive that is no document  | 415    |
      | an empty file                      | 400    |
      | a text file of 10 MiB and one byte | 413    |

  @AC_SIMPL-28846_AC3 @D25 @negative
  Scenario: A form without a file part is rejected
    When the Provider uploads a form without a file part
    Then the answer is a 400 problem

  @AC_SIMPL-28846_AC3 @D25 @D29 @negative
  Scenario: A JSON body is not accepted by the upload
    When the allowed caller calls the operation upload with Content-Type application/json
    Then the answer is a 415 problem

  @D25 @D26 @negative
  Scenario Outline: Uploading needs CONTRACT_WRITE
    When <user> uploads a contract clause document
    Then the answer is a 403 problem

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @AC_SIMPL-28846_AC5 @D25 @D27 @D33 @store-down @negative
  Scenario: A failing store gives an error and no metadata
    When the operation upload is called on the Contract Manager without its store
    Then the answer is a 500 problem
