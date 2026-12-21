Feature: The Consumer accepts or rejects the offer and signs (SIMPL-21928, 35660, 32505)

  @AC_SIMPL-32505_AC1 @AC_SIMPL-30960_AC1 @D21 @D1
  Scenario: A pending offer offers accept and reject to a writer only
    Given a Consumer-side usage contract in establishment status CREATED
    Then the available actions for cm-writer are ACCEPT_OFFER, REJECT_OFFER
    And the available actions for cm-reader are none
    And the usage contract has lifecycle status PENDING and process status NONE

  @AC_SIMPL-32505_AC2 @AC_SIMPL-21928_AC1 @AC_SIMPL-21928_AC2 @AC_SIMPL-35660_AC1 @D14 @D39 @D54 @D8 @D10
  Scenario: Accepting through the UI backend signs the offer
    Given a Consumer-side usage contract in establishment status CREATED
    When the user accepts the offer
    Then the UI backend answers the decision ACCEPTED
    And the Consumer signing used the VC Issuer, the Signer Service and the wallet
    And the connector received /signed/true for this negotiation
    And the signed usage contract offer is sent to the connector
    And the usage contract reads establishmentStatus FINALIZING
    And the usage contract reads offerStatus ACCEPTED
    And the usage contract has lifecycle status PENDING and process status ACCEPTED
    And the usage contract has a consumerSignatureDate in UTC
    And the cm-writer reads the offer on the UI backend with status ACCEPTED
    And the available actions for cm-writer are none

  @AC_SIMPL-32505_AC2 @AC_SIMPL-30959_AC1 @D21
  Scenario: The overview shows Pending with process status Accepted
    Given a Consumer-side usage contract in establishment status FINALIZING
    Then the overview row shows lifecycle status PENDING and process status ACCEPTED

  @AC_SIMPL-35660_AC1 @D14 @D8
  Scenario: Accept on the Contract Manager answers 200
    Given a Consumer-side usage contract in establishment status CREATED
    When the UI backend sends accept to the Contract Manager
    Then the Contract Manager acknowledges the decision as initiated
    And the connector received /signed/true for this negotiation
    And the usage contract reads offerStatus ACCEPTED

  @AC_SIMPL-35660_AC3 @D14 @D13
  Scenario: Rejecting on the Contract Manager does not sign
    Given a Consumer-side usage contract in establishment status CREATED
    When the UI backend sends reject to the Contract Manager
    Then the Contract Manager acknowledges the rejection
    And the connector received /signed/false for this negotiation
    And nothing was issued or stored for this negotiation
    And the usage contract reads offerStatus REJECTED
    And the usage contract reads establishmentStatus TERMINATED
    And the usage contract reads lifecycleStatus TERMINATED

  @AC_SIMPL-35660_AC3 @D14 @D54 @D21
  Scenario: Rejecting through the UI backend ends the negotiation
    Given a Consumer-side usage contract in establishment status CREATED
    When the user rejects the offer
    Then the UI backend answers the decision REJECTED
    And the connector received /signed/false for this negotiation
    And nothing was issued or stored for this negotiation
    And the cm-writer reads the offer on the UI backend with status REJECTED
    And the usage contract has lifecycle status TERMINATED and process status NONE
    And the available actions for cm-writer are none

  @AC_SIMPL-35660_AC2 @AC_SIMPL-21928_AC3 @D26 @D50 @negative
  Scenario Outline: A missing or wrong API key cannot sign
    Given a Consumer-side usage contract in establishment status CREATED
    When accept is sent to the Contract Manager with the key <key>
    Then the answer is a <status> problem
    And the usage contract keeps offerStatus CREATED
    And nothing was issued or stored for this negotiation

    Examples:
      | key        | status |
      | none       | 401    |
      | wrong      | 401    |
      | connector  | 403    |
      | plain      | 403    |
      | monitoring | 403    |

  @AC_SIMPL-21928_AC3 @D26 @negative
  Scenario Outline: A user without CONTRACT_WRITE cannot decide
    Given a Consumer-side usage contract in establishment status CREATED
    When the <user> accepts the offer
    Then the answer is a 403 problem
    When the <user> rejects the offer
    Then the answer is a 403 problem
    And the usage contract keeps offerStatus CREATED
    And the connector received no /signed call for this negotiation

    Examples:
      | user      |
      | cm-reader |
      | cm-norole |

  @AC_SIMPL-32505_AC3 @D14 @D7 @negative
  Scenario Outline: A usage contract that is not a pending offer cannot be accepted
    Given a usage contract on the Consumer side in lifecycle state <state>
    When the user accepts the offer
    Then the answer is a 409 problem
    When the UI backend sends accept to the Contract Manager
    Then the answer is a 409 problem

    Examples:
      | state      |
      | ACTIVE     |
      | SUSPENDED  |
      | REVOKED    |
      | TERMINATED |

  @AC_SIMPL-32505_AC3 @D14 @negative
  Scenario Outline: An offer that was already decided cannot be decided again
    Given a Consumer-side usage contract in establishment status <status>
    When the user accepts the offer
    Then the answer is a 409 problem
    When the user rejects the offer
    Then the answer is a 409 problem
    When the UI backend sends reject to the Contract Manager
    Then the answer is a 409 problem

    Examples:
      | status     |
      | FINALIZING |
      | TERMINATED |

  @D14 @negative
  Scenario: The Contract Manager cannot accept a Provider-side usage contract
    Given a Provider-side usage contract in establishment status CREATED
    When the UI backend sends accept to the Contract Manager
    Then the answer is a 409 problem

  @D14 @D21 @negative
  Scenario: Unknown offers give 404
    When the user accepts an unknown offer
    Then the answer is a 404 problem
    When the user rejects an unknown offer
    Then the answer is a 404 problem
    When the user reads an unknown offer
    Then the answer is a 404 problem
    When the UI backend sends accept for an unknown negotiation
    Then the answer is a 404 problem

  @AC_SIMPL-32505_AC4 @AC_SIMPL-21928_AC4 @D14 @D32 @D33 @negative @serial @D3
  Scenario Outline: A failing neighbour leaves the offer pending and the user can try again
    Given a Consumer-side usage contract in establishment status CREATED
    And the <stub> stub is in mode <mode>
    When the user accepts the offer
    Then the answer is a 500 problem
    And the usage contract keeps offerStatus CREATED
    And the usage contract has no consumerSignatureDate
    And the usage contract has lifecycle status PENDING and process status NONE
    And the cm-writer reads the offer on the UI backend with status CREATED
    When the <stub> stub recovers
    And the user accepts the offer
    Then the UI backend answers the decision ACCEPTED

    Examples:
      | stub      | mode     |
      | vc-issuer | FAIL_500 |
      | signer    | FAIL_500 |
      | wallet    | FAIL_500 |
      | connector | FAIL_500 |
      | vc-issuer | TIMEOUT  |

  @AC_SIMPL-21928_AC4 @D19 @D33 @negative @serial
  Scenario Outline: A wallet failure at accept names the cause
    Given a Consumer-side usage contract in establishment status CREATED
    And the wallet stub is in mode <mode>
    When the UI backend sends accept to the Contract Manager
    Then the problem detail says <message>
    And the usage contract keeps offerStatus CREATED

    Examples:
      | mode        | message                             |
      | UNAVAILABLE | Secure storage location unavailable |
      | FULL        | Secure storage location is full     |
      | CORRUPTED   | Secure storage location is corrupted |

  @D42 @negative @serial
  Scenario Outline: A second decision while an accept is running gives 409
    Given a Consumer-side usage contract in establishment status CREATED
    When a second <op> arrives while the first accept is still running
    Then the answer is a 409 problem
    And the first accept failed with a 500 problem
    And the connector received no /signed call for this negotiation
    And the usage contract keeps offerStatus CREATED

    Examples:
      | op     |
      | accept |
      | reject |

  @D64 @D59 @D62 @API-X05 @serial @slow
  Scenario: An open circuit breaker refuses without calling and closes again
    Given a Consumer-side usage contract in establishment status CREATED
    When accept is tried 10 times while the wallet is unavailable
    And the wallet answers again and accept is tried at once
    Then the open breaker refuses without calling the wallet
    When 6 seconds pass
    And the UI backend sends accept to the Contract Manager
    Then the Contract Manager acknowledges the decision as initiated

  @D3 @D14 @negative
  Scenario: A refusal by the Contract Manager leaves the copy CREATED and is passed on
    Given a Consumer-side usage contract in establishment status CREATED
    And the offer was already accepted directly on the Contract Manager
    When the user accepts the offer
    Then the answer is a 409 problem
    And the cm-writer reads the offer on the UI backend with status CREATED

  @D3 @D14 @negative
  Scenario: A presentation unknown to the Contract Manager answers 404 and stays CREATED
    Given an offer presentation that only the UI backend knows
    When the user accepts the offer
    Then the answer is a 404 problem
    And the cm-writer reads the offer on the UI backend with status CREATED

  @D59 @D64 @API-X05 @serial
  Scenario: Refusals with 4xx never open a circuit breaker
    Given a Consumer-side usage contract in establishment status CREATED
    And the offer was already accepted directly on the Contract Manager
    When the user is refused with 409 10 times
    And a new offer is delivered and accepted at once
    Then the UI backend answers the decision ACCEPTED

  @D64 @D59 @API-X05 @serial @slow
  Scenario: An open background breaker does not block calls inside a request
    Given a Consumer-side usage contract in establishment status CREATED
    When failing connector notifications open the background breaker and the connector then recovers
    And the UI backend sends accept to the Contract Manager
    Then the Contract Manager acknowledges the decision as initiated
    And the connector received /signed/true for this negotiation
