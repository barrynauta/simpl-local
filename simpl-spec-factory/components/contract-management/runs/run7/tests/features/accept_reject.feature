Feature: The Consumer accepts or rejects the usage contract offer and signs

  @AC_SIMPL-35660_AC1 @AC_SIMPL-21928_AC1 @AC_SIMPL-21928_AC2 @D14 @D13 @D39 @D10
  Scenario: Accept on the Contract Manager signs on the Consumer side
    Given a Consumer usage contract that is "offered"
    When the UI backend key calls operation "cm-accept"
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "INITIATED"
    And the usage contract shows
      | field                 | value      |
      | offerStatus           | ACCEPTED   |
      | processStatus         | ACCEPTED   |
      | establishmentStatus   | FINALIZING |
      | lifecycleStatus       | PENDING    |
      | consumerSignatureDate | <date>     |
    And the VC Issuer issues for this negotiation
    And the Signer Service signs for this negotiation
    And the wallet stores for this negotiation
    And the connector is told the offer is signed "true"
    And the connector receives a "USAGE_CONTRACT_OFFER_SIGNED" notification
    And the notification payload field "credential.credentialSubject.contractNegotiationId" is "{cn}"
    And the notification payload field "credential.credentialSubject.assetId" is "{asset}"
    And the notification payload field "credential.credentialSubject.providerId" is "{provider}"
    And the notification payload field "credential.credentialSubject.consumerId" is "{consumer}"
    And the notification payload field "credential.credentialSubject.offerHash" is "{hash}"

  @AC_SIMPL-32505_AC1 @AC_SIMPL-30960_AC1 @D21 @D14
  Scenario: A pending offer can be accepted or rejected from the details
    Given a Consumer usage contract that is "offered"
    Then the usage contract shows
      | lifecycleStatus | PENDING |
      | processStatus   | NONE    |
    And the available actions for the writer are "ACCEPT_OFFER, REJECT_OFFER"
    And the available actions for the reader are "none"

  @AC_SIMPL-32505_AC2 @AC_SIMPL-35660_AC1 @D14 @D54 @D8
  Scenario: Accept through the Contract UI backend shows Accepted while Pending
    Given a Consumer usage contract that is "offered"
    When the writer decides "ACCEPTED" on the offer
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "ACCEPTED"
    And the Contract UI backend shows the offer with status "ACCEPTED"
    And the connector is told the offer is signed "true"
    And the usage contract shows
      | lifecycleStatus | PENDING  |
      | processStatus   | ACCEPTED |
    When the writer lists usage contracts filtered on "contractNegotiationId" with value "{cn}"
    Then the only list item shows
      | lifecycleStatus | PENDING  |
      | processStatus   | ACCEPTED |

  @AC_SIMPL-35660_AC3 @D14 @D8 @D54
  Scenario Outline: Reject signs nothing and tells the connector
    Given a Consumer usage contract that is "offered"
    When <call>
    Then the response status is 200
    And the connector is told the offer is signed "false"
    And nothing shows that the VC Issuer issues for this negotiation
    And nothing shows that the Signer Service signs for this negotiation
    And nothing shows that the wallet stores for this negotiation
    And the usage contract shows
      | offerStatus         | REJECTED   |
      | establishmentStatus | TERMINATED |
      | lifecycleStatus     | TERMINATED |
      | processStatus       | NONE       |

    Examples:
      | call                                              |
      | the UI backend key calls operation "cm-reject" |
      | the writer decides "REJECTED" on the offer        |

  @AC_SIMPL-35660_AC3 @D14 @D54 @D3
  Scenario: Reject through the Contract UI backend shows Rejected
    Given a Consumer usage contract that is "offered"
    When the writer decides "REJECTED" on the offer
    Then the response status is 200
    And the response field "contractNegotiationId" is "{cn}"
    And the response field "status" is "REJECTED"
    And the Contract UI backend shows the offer with status "REJECTED"

  @AC_SIMPL-35660_AC2 @AC_SIMPL-21928_AC3 @D26 @negative
  Scenario Outline: The Contract Manager refuses the decision without a valid key
    Given a Consumer usage contract that is "offered"
    When <actor> calls operation "cm-accept"
    Then the response is a problem 401 "unauthorized"
    And the usage contract shows
      | offerStatus           | CREATED  |
      | consumerSignatureDate | <absent> |

    Examples:
      | actor                        |
      | a wrong key                  |
      | a caller without credentials |

  @AC_SIMPL-21928_AC3 @D26 @D14 @negative
  Scenario Outline: A user who may not sign is refused and nothing is signed
    Given a Consumer usage contract that is "offered"
    When <actor> decides "ACCEPTED" on the offer
    Then the response is a problem <status> "<type>"
    And the Contract UI backend shows the offer with status "CREATED"
    And nothing shows that the VC Issuer issues for this negotiation

    Examples:
      | actor                        | status | type         |
      | the reader                   | 403    | forbidden    |
      | the user without a role      | 403    | forbidden    |
      | a caller without credentials | 401    | unauthorized |

  @AC_SIMPL-21928_AC4 @AC_SIMPL-32505_AC4 @D33 @D32 @D42 @serial @negative
  Scenario Outline: A technical error leaves the offer pending and the user can try again
    Given a Consumer usage contract that is "offered"
    And the neighbour "<neighbour>" is in mode "UNAVAILABLE"
    When the writer decides "ACCEPTED" on the offer
    Then the response is a problem 500 "internalServerError"
    And the Contract UI backend shows the offer with status "CREATED"
    And the usage contract shows
      | offerStatus           | CREATED  |
      | processStatus         | NONE     |
      | establishmentStatus   | CREATED  |
      | consumerSignatureDate | <absent> |
    And no signed "true" was sent unless the failing neighbour "<neighbour>" is the connector
    And the connector receives no "USAGE_CONTRACT_OFFER_SIGNED" notification
    When the neighbour "<neighbour>" works again
    And the writer decides "ACCEPTED" on the offer
    Then the response status is 200

    Examples:
      | neighbour |
      | vc-issuer |
      | signer    |
      | wallet    |
      | connector |

  @AC_SIMPL-32505_AC3 @D21 @D14
  Scenario Outline: No accept is offered once the offer is decided or the usage contract is agreed
    Given a Consumer usage contract that is "<state>"
    Then the writer is not offered "ACCEPT_OFFER, REJECT_OFFER"

    Examples:
      | state      |
      | finalizing |
      | active     |
      | suspended  |
      | revoked    |
      | terminated |
      | rejected   |

  @D14 @negative
  Scenario Outline: A decided offer cannot be decided again
    Given a Consumer usage contract that is "<state>"
    When the writer decides "ACCEPTED" on the offer
    Then the response is a problem 409 "conflict"
    When the UI backend key calls operation "cm-reject"
    Then the response is a problem 409 "conflict"

    Examples:
      | state      |
      | finalizing |
      | rejected   |

  @D3 @D14 @negative
  Scenario: When the Contract Manager decided already, the UI backend answers 409 and keeps its copy
    Given a Consumer usage contract that is "offered"
    When the UI backend key calls operation "cm-accept"
    Then the response status is 200
    When the writer decides "REJECTED" on the offer
    Then the response is a problem 409 "conflict"
    And the Contract UI backend shows the offer with status "CREATED"

  @D14 @negative
  Scenario Outline: An unknown negotiation gives 404
    Given a new negotiation on the Consumer side
    When <actor> calls operation "<op>"
    Then the response is a problem 404 "notFound"

    Examples:
      | actor              | op        |
      | the UI backend key | cm-accept |
      | the UI backend key | cm-reject |
      | the writer         | ui-accept |
      | the writer         | ui-reject |
      | the writer         | ui-get    |

  @D14 @negative
  Scenario: A Provider-side usage contract cannot be accepted
    Given a Provider usage contract that is "created"
    When the UI backend key calls operation "cm-accept"
    Then the response is a problem 409 "conflict"

  @D42 @serial @negative
  Scenario: A second decision while an accept runs gives 409
    Given a Consumer usage contract that is "offered"
    When an accept is running while a slow VC Issuer holds it
    And the UI backend key calls operation "cm-reject"
    Then the response is a problem 409 "conflict"
    And the running accept ends with status 500
    And the usage contract shows
      | offerStatus | CREATED |
    And the connector gets no signed decision "false"

  @D19 @serial @negative
  Scenario Outline: A wallet failure during accept names the problem and records nothing
    Given a Consumer usage contract that is "offered"
    And the neighbour "wallet" is in mode "<mode>"
    When the UI backend key calls operation "cm-accept"
    Then the response is a problem 500 "internalServerError"
    And the problem detail is "<message>"
    And the usage contract shows
      | offerStatus         | CREATED |
      | establishmentStatus | CREATED |
    And the connector gets no signed decision "true"
    And the connector receives no "USAGE_CONTRACT_OFFER_SIGNED" notification

    Examples:
      | mode        | message                              |
      | UNAVAILABLE | Secure storage location unavailable  |
      | FULL        | Secure storage location is full      |
      | CORRUPTED   | Secure storage location is corrupted |
