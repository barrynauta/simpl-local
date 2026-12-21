Feature: Consumer accepts or rejects the offer (SIMPL-35660, SIMPL-21928, SIMPL-32505)

  @AC_SIMPL-35660_AC1 @AC_SIMPL-21928_AC1 @AC_SIMPL-21928_AC2 @D14 @D8 @D10 @D39 @D13
  Scenario: The Contract Manager signs after the accept
    Given a Consumer-side usage contract "created"
    When the UI backend calls the Contract Manager to accept the offer
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "INITIATED"
    And the VC Issuer was called for this negotiation
    And the Signer Service was called for this negotiation
    And the wallet was called for this negotiation
    And the connector received the signed decision "true"
    And the connector received a "USAGE_CONTRACT_OFFER_SIGNED" notification
    And the notification payload has the fields "credential"
    And the VC in the notification carries the contract claims of the record
    And the usage contract has establishmentStatus "FINALIZING"
    And the usage contract has processStatus "ACCEPTED"
    And the usage contract has lifecycleStatus "PENDING"
    And the usage contract has offerStatus "ACCEPTED"
    And the usage contract has a UTC consumerSignatureDate

  @AC_SIMPL-35660_AC2 @AC_SIMPL-21928_AC3 @D26 @negative
  Scenario Outline: A wrong or missing API key cannot accept
    Given a Consumer-side usage contract "created"
    When <caller> calls "accept"
    Then the response is the problem 401
    And the usage contract has offerStatus "CREATED"
    And the connector received no signed decision

    Examples:
      | caller    |
      | wrong key |
      | no key    |

  @AC_SIMPL-35660_AC3 @D14 @D8 @D5
  Scenario: The Consumer rejects the offer
    Given a Consumer-side usage contract "created"
    When the UI backend calls the Contract Manager to reject the offer
    Then the response status is 200
    And the connector received the signed decision "false"
    And the VC Issuer was not asked to sign or store for this negotiation
    And the wallet was not asked to sign or store for this negotiation
    And the usage contract has offerStatus "REJECTED"
    And the usage contract has establishmentStatus "TERMINATED"
    And the usage contract has lifecycleStatus "TERMINATED"
    And the usage contract has processStatus "NONE"
    And the usage contract has no consumerSignatureDate

  @D14 @D54 @AC_SIMPL-32505_AC2
  Scenario: The user rejects through the UI backend
    Given a Consumer-side usage contract "created"
    When writer decides REJECTED on the offer in the UI backend
    Then the response status is 200
    And the response field "status" is "REJECTED"
    And the response field "contractNegotiationId" is "{cn}"
    And the offer in the UI backend has status "REJECTED"
    And the usage contract has lifecycleStatus "TERMINATED"

  @AC_SIMPL-32505_AC1 @D14 @D21
  Scenario: The details of a pending offer offer the decision
    Given a Consumer-side usage contract "created"
    Then writer sees exactly the available actions "ACCEPT_OFFER, REJECT_OFFER"
    And reader sees no available actions

  @AC_SIMPL-32505_AC2 @D14 @D54
  Scenario: The user accepts through the UI backend
    Given a Consumer-side usage contract "created"
    When writer decides ACCEPTED on the offer in the UI backend
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "ACCEPTED"
    And the offer in the UI backend has status "ACCEPTED"
    And the overview shows the usage contract with lifecycle "PENDING" and process "ACCEPTED"
    And the usage contract shows lifecycle "PENDING" and process "ACCEPTED"

  @AC_SIMPL-32505_AC3 @D14 @D21 @negative
  Scenario Outline: A decided or ended usage contract cannot be accepted
    Given a Consumer-side usage contract "<state>"
    Then writer sees the available actions do not include "ACCEPT_OFFER"
    And writer sees the available actions do not include "REJECT_OFFER"
    When writer decides ACCEPTED on the offer in the UI backend
    Then the response is the problem 409

    Examples:
      | state      |
      | accepted   |
      | rejected   |
      | active     |
      | suspended  |
      | revoked    |
      | terminated |

  @AC_SIMPL-32505_AC4 @AC_SIMPL-21928_AC4 @AC_SIMPL-21928_AC2 @D14 @D33 @D19 @D32 @D62 @serial @negative
  Scenario Outline: A technical error leaves the offer open and the user can try again
    Given a Consumer-side usage contract "created"
    And the <neighbour> stub answers in mode <mode>
    When writer decides ACCEPTED on the offer in the UI backend
    Then the response is the problem 500
    And the offer in the UI backend has status "CREATED"
    And the usage contract has offerStatus "CREATED"
    And the usage contract has processStatus "NONE"
    And the usage contract has no consumerSignatureDate
    When the <neighbour> stub works again
    And writer decides ACCEPTED on the offer in the UI backend
    Then the response status is 200

    Examples:
      | neighbour | mode     |
      | vc-issuer | FAIL_500 |
      | signer    | FAIL_500 |
      | connector | FAIL_500 |

  @D19 @AC_SIMPL-21928_AC4 @AC_SIMPL-32505_AC4 @D33 @serial @negative
  Scenario Outline: A wallet failure on accept names the storage problem
    Given a Consumer-side usage contract "created"
    And the wallet stub answers in mode <mode>
    When the UI backend calls the Contract Manager to accept the offer
    Then the response is the problem 500
    And the problem detail is "<message>"
    And the usage contract has offerStatus "CREATED"
    And the connector received no signed decision

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |
      | TIMEOUT     | Secure storage location unavailable  |

  @D33 @D14 @AC_SIMPL-35660_AC3 @serial @negative
  Scenario: A failed reject records nothing
    Given a Consumer-side usage contract "created"
    And the connector stub answers in mode FAIL_500
    When writer decides REJECTED on the offer in the UI backend
    Then the response is the problem 500
    And the offer in the UI backend has status "CREATED"
    And the usage contract has establishmentStatus "CREATED"

  @D42 @D14 @AC_SIMPL-21928_AC2 @serial @negative
  Scenario Outline: A second accept or a reject while the first accept runs
    Given a Consumer-side usage contract "created"
    When a second <decision> arrives while the first accept is still signing
    Then the response is the problem 409
    And the first accept answers 500
    And the usage contract has offerStatus "CREATED"
    And the connector received no signed decision

    Examples:
      | decision |
      | accept   |
      | reject   |

  @D64 @D32 @D59 @API-X05 @D19 @serial @negative
  Scenario: An open circuit breaker answers "unavailable" and changes nothing
    Given a Consumer-side usage contract "created"
    When the offer is accepted 12 times while the wallet is corrupted
    Then the response is the problem 500
    And the problem detail is "Secure storage location unavailable"
    And the usage contract has offerStatus "CREATED"

  @D64 @API-X05 @slow @serial
  Scenario: Failing notifications do not open the breaker of requests
    Given a connector notification has just gone through
    And the connector stub answers in mode FAIL_500
    When connector notifications fail 8 times
    Given a Consumer-side usage contract "created"
    When the connector stub is back and the offer is accepted at once
    Then the response status is 200

  @D3 @D14 @negative
  Scenario: The Contract Manager wins over the UI backend copy
    Given a Consumer-side usage contract "created"
    When the UI backend calls the Contract Manager to accept the offer
    And writer decides REJECTED on the offer in the UI backend
    Then the response is the problem 409
    And the offer in the UI backend has status "CREATED"

  @AC_SIMPL-21928_AC3 @D26 @D14 @negative
  Scenario Outline: A user without the right cannot decide
    Given a Consumer-side usage contract "created"
    When <user> decides <decision> on the offer in the UI backend
    Then the response is the problem <status>
    And the usage contract has offerStatus "CREATED"
    And the VC Issuer was not asked to sign or store for this negotiation

    Examples:
      | user   | decision | status |
      | reader | ACCEPTED | 403    |
      | norole | ACCEPTED | 403    |
      | reader | REJECTED | 403    |
      | norole | REJECTED | 403    |

  @AC_SIMPL-21928_AC3 @D26 @E2 @negative
  Scenario Outline: A user without a valid token cannot decide
    Given a Consumer-side usage contract "created"
    When <caller> calls "ui decision"
    Then the response is the problem 401
    And the usage contract has offerStatus "CREATED"

    Examples:
      | caller         |
      | no token       |
      | tampered token |

  @D14 @D36 @negative
  Scenario: An unknown offer
    Given a new negotiation on the Consumer side
    When writer decides ACCEPTED on the offer in the UI backend
    Then the response is the problem 404
    When the UI backend calls the Contract Manager to accept the offer
    Then the response is the problem 404

  @D14 @negative
  Scenario: A Provider-side record cannot be accepted
    Given a Provider-side usage contract "created"
    When the UI backend calls the Contract Manager to accept the offer
    Then the response is the problem 409

  @D8 @D27 @negative
  Scenario: An unknown decision
    Given a Consumer-side usage contract "created"
    When writer decides MAYBE on the offer in the UI backend
    Then the response is the problem 400
    And the offer in the UI backend has status "CREATED"

  @D37 @D63 @D57 @negative
  Scenario: The retired update operation answers 405
    Given a Consumer-side usage contract "created"
    When connector sends PUT to the Contract Manager path "/contractOffers/{cn}/update"
    Then the response is the problem 405
    And the response has an Allow header
