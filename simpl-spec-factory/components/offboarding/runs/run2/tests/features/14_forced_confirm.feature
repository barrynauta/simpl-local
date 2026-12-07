Feature: A second operator confirms a forced off-boarding (OFFB-26)

  @AC_OFFB-26_AC1 @AC_OFFB-26_AC5 @D103 @E105
  Scenario: The confirmation runs the off-boarding and ends FORCED
    Given a consumer participant P that can be off-boarded
    And Onboarding has recorded 1 Tier 1 user ids
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 confirms the forced request
    Then the answer is a recorded attempt with result FORCED
    And the recorded attempt has participant status OFFBOARDED
    And the attempt was requested by operator2
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE
    And the attempt carries a forcedRequest with the requester operator1, the confirmer operator2 and the reason of the request
    And the attempt has field revokedCredentials equal to 1
    And the attempt has field disabledUserIds equal to ["{U1}"]
    And the attempt has notification QUEUED or SENT
    And the forced request read again is CONFIRMED with the offboardingId of the attempt
    And the forced request read again has state CONFIRMED with confirmedBy operator2
    And the status changes of P were, in order: OFFBOARDING, OFFBOARDED
    And every VALID credential was suspended before the first revocation
    And every account was disabled before P was set to OFFBOARDED
    And exactly one EmailNotification for P is published within 30 seconds

  @AC_OFFB-26_AC2 @negative @D116
  Scenario: The requester cannot confirm their own request
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator1 confirms the forced request
    Then the answer is a problem of type sameOperator with status 409
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub shows P as ACTIVE
    And the forced request read again has state PENDING

  @AC_OFFB-26_AC3 @D116
  Scenario: The checks run again and a FAILED check stops the confirmation
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And the agent of P now reports 1 agreements and 0 negotiations
    When operator2 confirms the forced request
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS FAILED with activeCount 1
    And the recorded attempt has participant status ACTIVE
    And the Identity Provider stub received no credential change
    And the Identity Provider stub received no status change for P
    And the forced request read again has state CONFIRMED
    When operator2 confirms the forced request
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @negative @D116
  Scenario Outline: A request that is not PENDING gives invalidState to any confirmer, the requester first
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And <end>
    When <user> confirms the forced request
    Then the answer is a problem of type invalidState with status 409
    And no neighbour stub received any call except the read of P

    Examples:
      | end                                    | user      |
      | operator3 cancels the forced request   | operator2 |
      | operator3 cancels the forced request   | operator1 |

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @negative @D116
  Scenario Outline: A request that was already confirmed gives invalidState, also to the requester
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And operator2 confirms the forced request
    When <user> confirms the forced request
    Then the answer is a problem of type invalidState with status 409

    Examples:
      | user      |
      | operator3 |
      | operator1 |

  @AC_OFFB-26_AC6 @D103
  Scenario: A failed revocation after the confirmation gives INTERRUPTED and the ordinary repeat finishes it
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And the Identity Provider answers 503 to the revocation of credential 1
    And the stubs of P are set again
    When operator2 confirms the forced request
    Then the answer is a recorded attempt with result INTERRUPTED
    And the recorded attempt has participant status OFFBOARDING
    And the attempt carries a forcedRequest with the requester operator1, the confirmer operator2 and the reason of the request
    And the attempt is remembered as the first attempt
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt has an empty checks list
    And no agent of P was called
    And the first attempt read again has its original values
    When operator1 calls GET "/participants/{P}/offboardings/{ATTEMPT}"
    Then the answer status is 200

  @AC_OFFB-26_AC7 @negative
  Scenario Outline: A participant changed by another attempt in the meantime gives 409 invalidState
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And the Identity Provider now shows P as <status>
    When operator2 confirms the forced request
    Then the answer is a problem of type invalidState with status 409
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub received no credential change

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @negative @slow
  Scenario: A confirmation while an attempt is running gives 409 resourceInUse and the request stays PENDING
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And agent 1 answers after 6 seconds with 0 agreements and 0 negotiations
    And the stubs of P are set again
    When operator3 starts the off-boarding of P in the background
    And 1 seconds pass
    And operator2 confirms the forced request
    Then the answer is a problem of type resourceInUse with status 409
    And the forced request read again has state PENDING
    When the background off-boarding has ended

  @AC_OFFB-26_AC9 @negative @OWASP-02 @SEC-05
  Scenario Outline: Without the role or a token the confirmation is refused and nothing runs
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When <user> calls POST "/participants/{P}/forcedOffboardingRequests/{REQ}/confirmation" <opts>
    Then the answer is a problem of type <type> with status <code>
    And no neighbour stub received any call
    And the forced request read again has state PENDING

    Examples:
      | user      | opts            | type                   | code |
      | notary1   |                 | accessDenied           | 403  |
      | usermgr1  |                 | accessDenied           | 403  |
      | operator2 | without a token | authenticationRequired | 401  |

  @AC_OFFB-26_AC10 @negative
  Scenario: A requestId that is not a UUID gives 400 and nothing runs
    Given a consumer participant P that can be off-boarded
    When operator2 calls POST "/participants/{P}/forcedOffboardingRequests/not-a-uuid/confirmation"
    Then the answer is a problem of type invalidInput with status 400
    And no neighbour stub received any call except the read of P

  @AC_OFFB-26_AC11 @negative
  Scenario: A request that does not exist gives 404 and nothing runs
    Given a consumer participant P that can be off-boarded
    When operator2 calls POST "/participants/{P}/forcedOffboardingRequests/{NEWID}/confirmation"
    Then the answer is a problem of type resourceNotFound with status 404
    And no neighbour stub received any call except the read of P

  @AC_OFFB-26_AC12 @negative @API-37
  Scenario: An unacceptable Accept header on the confirmation gives 406 and the request stays PENDING
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 calls POST "/participants/{P}/forcedOffboardingRequests/{REQ}/confirmation" with Accept "application/xml"
    Then the answer is a problem of type notAcceptable with status 406
    And the forced request read again has state PENDING
    And no neighbour stub received any call except the read of P
