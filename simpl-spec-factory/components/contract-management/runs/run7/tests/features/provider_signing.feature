Feature: The Provider signs, stores and confirms the usage contract

  @AC_SIMPL-19934_AC1 @D18 @D40 @D13
  Scenario: A successful validation makes the Provider sign automatically
    Given a Provider usage contract that is "created"
    When the Consumer-signed credential is submitted
    Then within 15 seconds the usage contract shows
      | providerSignatureDate | <date>     |
      | establishmentStatus   | FINALIZING |
      | lifecycleStatus       | PENDING    |
    And the VC Issuer issues for this negotiation
    And the Signer Service signs for this negotiation
    And the connector receives a "USAGE_CONTRACT_SIGNED" notification

  @AC_SIMPL-19938_AC1.2 @D19 @D10 @D54
  Scenario: The signed usage contract is stored in the wallet and retrievable
    Given a Provider usage contract that is "signed"
    Then the wallet holds the Provider-signed credential of this negotiation
    And the agreement file holds the Provider credential
    And the wallet record is the same credential as the agreement file
    And the agreement file is served as text when text is asked for

  @AC_SIMPL-19938_AC1.2 @D19 @D26 @negative
  Scenario: The stored usage contract needs an API key
    Given a Provider usage contract that is "signed"
    When a caller without credentials calls operation "file"
    Then the response is a problem 401 "unauthorized"
    When the writer calls operation "file"
    Then the response is a problem 401 "unauthorized"

  @AC_SIMPL-19938_AC1.2 @D19 @negative
  Scenario: There is no file before the usage contract is signed
    Given a Provider usage contract that is "created"
    When the connector calls operation "file"
    Then the response is a problem 404 "notFound"

  @AC_SIMPL-19934_AC1 @D40 @D6
  Scenario: The Consumer confirmation makes the Provider side active
    Given a Provider usage contract that is "signed"
    When the usage contract status "FINALIZED" is sent by the connector
    Then the response status is 200
    And the response field "status" is "FINALIZED"
    And the response field "contractAgreementId" is "{agr}"
    And the usage contract shows
      | establishmentStatus | FINALIZED |
      | lifecycleStatus     | ACTIVE    |
    When the usage contract status "FINALIZED" is sent by the connector
    Then the response status is 200

  @D40 @D6 @D36 @negative
  Scenario Outline: A status change that the state forbids gives 409
    Given a Provider usage contract that is "<state>"
    When the usage contract status "<status>" is sent by the connector
    Then the response is a problem 409 "conflict"

    Examples:
      | state            | status     |
      | created          | FINALIZED  |
      | terminated-offer | FINALIZED  |
      | validation-failed | FINALIZED |
      | active           | TERMINATED |

  @D6 @D40 @D41
  Scenario Outline: The connector terminates an establishment that has not finished
    Given a Provider usage contract that is "<state>"
    When the usage contract status "TERMINATED" is sent by the connector
    Then the response status is 200
    And the response field "status" is "TERMINATED"
    And the usage contract shows
      | establishmentStatus | TERMINATED |
      | lifecycleStatus     | TERMINATED |

    Examples:
      | state   |
      | created |
      | signed  |

  @D36 @negative
  Scenario: A status change for an unknown agreement gives 404
    Given a new negotiation
    When the usage contract status "TERMINATED" is sent by the connector
    Then the response is a problem 404 "notFound"

  @D36 @negative
  Scenario: An unknown status value gives 400
    Given a Provider usage contract that is "created"
    When the usage contract status "DONE" is sent by the connector
    Then the response is a problem 400 "badRequest"
    And the usage contract shows
      | establishmentStatus | CREATED |

  @AC_SIMPL-19934_AC1 @D18 @D40 @D57 @negative
  Scenario: The signing operation refuses a usage contract that is signed already
    Given a Provider usage contract that is "signed"
    When the Provider signing is requested
    Then the response is a problem 409 "conflict"

  @D18 @D53 @negative
  Scenario: The signing operation refuses a usage contract that is not validated
    Given a Provider usage contract that is "created"
    When the Provider signing is requested without a body
    Then the response is a problem 409 "conflict"

  @D53 @D12 @negative
  Scenario: An invalid body of the signing operation gives 400
    Given a Provider usage contract that is "created"
    When the connector calls operation "issue" with changes
      | field   | value    |
      | assetId | <remove> |
    Then the response is a problem 400 "badRequest"

  @D18 @negative
  Scenario: The signing operation gives 404 for an unknown agreement
    Given a new negotiation
    When the Provider signing is requested for an unknown agreement
    Then the response is a problem 404 "notFound"

  @AC_SIMPL-19934_AC2 @D18 @D33 @D41 @D53 @D32 @serial @slow
  Scenario Outline: A system error during signing gives 500 and signing can be repeated
    Given a Provider usage contract that is "created"
    And the neighbour "wallet" is in mode "UNAVAILABLE"
    When the Consumer-signed credential is submitted
    Then the validation result becomes "SUCCESS"
    When 8 seconds pass
    Then the wallet was tried at least 2 times for this negotiation
    And the usage contract shows
      | establishmentStatus   | FINALIZING |
      | providerSignatureDate | <absent>   |
    When the neighbour "wallet" works again
    And the neighbour "<neighbour>" is in mode "FAIL_500"
    And the Provider signing is requested
    Then the response is a problem 500 "internalServerError"
    And the usage contract shows
      | establishmentStatus   | FINALIZING |
      | providerSignatureDate | <absent>   |
    When the neighbour "<neighbour>" works again
    And the Provider signing is requested without a body
    Then the response status is 201
    And the response field "status" is "FINALIZING"
    And the usage contract shows
      | providerSignatureDate | <date> |

    Examples:
      | neighbour |
      | vc-issuer |
      | signer    |

  @AC_SIMPL-19938_AC2.2 @AC_SIMPL-19938_AC3.2 @AC_SIMPL-19938_AC4.2 @D19 @D18 @serial @slow @negative
  Scenario Outline: A wallet failure at the Provider gives the storage message
    Given a Provider usage contract that is "created"
    And the neighbour "wallet" is in mode "<mode>"
    When the Consumer-signed credential is submitted
    Then the validation result becomes "SUCCESS"
    When 14 seconds pass
    And the Provider signing is requested
    Then the response is a problem 500 "internalServerError"
    And the problem detail is "<message>"
    And the usage contract shows
      | establishmentStatus   | FINALIZING |
      | providerSignatureDate | <absent>   |

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |
