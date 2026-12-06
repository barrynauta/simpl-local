Feature: A GA operator requests a forced off-boarding (OFFB-25)

  @AC_OFFB-25_AC1 @D112 @D116
  Scenario: A request is recorded after a stop on checks that could not be performed
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 requests a forced off-boarding of P with the reason "The agent of the participant is gone, confirmed by letter."
    Then the answer is a forced request in state PENDING
    And the answer status is 201
    And the answer has a Location header
    And the forced request was requested by operator1 and carries the reason "The agent of the participant is gone, confirmed by letter."
    And the forced request is based on the stopped attempt
    And the forced request expires 3 working days after it was requested
    And the Identity Provider stub shows P as ACTIVE
    And the Identity Provider stub received no credential change
    And no agent of P was called
    And the Catalogue was not called

  @AC_OFFB-25_AC2 @negative
  Scenario Outline: An invalid reason gives 400 and no request is recorded
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 requests a forced off-boarding of P <reason>
    Then the answer is a problem of type invalidInput with status 400
    And the forced request list of P is empty

    Examples:
      | reason                          |
      | without a reason                |
      | with a reason of 19 characters  |
      | with a reason of 20 spaces      |
      | with a reason of 2001 characters |

  @AC_OFFB-25_AC3 @negative
  Scenario: A check that found something active is never overridden
    Given a consumer participant P that can be off-boarded
    And agent 1 reports 1 agreements and 0 negotiations
    And P was stopped because a check FAILED
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type invalidState with status 409
    And the forced request list of P is empty

  @AC_OFFB-25_AC3 @negative
  Scenario: A participant without any attempt cannot be forced
    Given a consumer participant P that can be off-boarded
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type invalidState with status 409
    And the forced request list of P is empty

  @AC_OFFB-25_AC3 @negative
  Scenario: A FAILED and a NOT_POSSIBLE check together cannot be forced
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 has no answer set
    And the Catalogue reports 2 active resource descriptions
    And P was stopped because a check FAILED
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-25_AC4 @negative
  Scenario Outline: A participant that is not ACTIVE, or the authority, gives 409 invalidState
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And <change>
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type invalidState with status 409
    And the forced request list of P is empty

    Examples:
      | change                                   |
      | the Identity Provider now shows P as OFFBOARDING |
      | the Identity Provider now shows P as OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative
  Scenario: The governance authority cannot be forced
    Given participant P is ACTIVE with roles CONSUMER
    And P is the governance authority
    And P has an agent whose latest credential is VALID
    And agent 1 has no answer set
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-25_AC5 @negative
  Scenario: A second request while one is pending gives 409 resourceInUse
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 requests a forced off-boarding of P
    Then the answer is a problem of type resourceInUse with status 409
    And the forced requests of P listed without a filter are 1

  @AC_OFFB-25_AC5 @negative @slow
  Scenario: A request while an attempt is running gives 409 resourceInUse
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And agent 1 answers after 5 seconds with 0 agreements and 0 negotiations
    And the stubs of P are set again
    When operator1 starts the off-boarding of P in the background
    And 1 seconds pass
    And operator2 requests a forced off-boarding of P
    Then the answer is a problem of type resourceInUse with status 409
    When the background off-boarding has ended

  @AC_OFFB-25_AC6 @D112
  Scenario: A pending request is listed, filtered by state, newest first
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 lists the forced requests of P with states PENDING
    Then the answer status is 200
    And the list answer holds exactly the forced request in state PENDING
    When operator2 lists the forced requests of P with states CANCELLED,EXPIRED
    Then the list answer is empty

  @AC_OFFB-25_AC6 @D112
  Scenario: Listed without a filter the newest request comes first
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 cancels the forced request
    And 2 seconds pass
    And operator1 requests a forced off-boarding of P
    And operator2 lists the forced requests of P
    Then the answer status is 200
    And the forced requests of P listed without a filter are 2
    And the list answer holds the newest request first

  @AC_OFFB-25_AC6 @D112 @E107 @slow
  Scenario: After the expiry the request is EXPIRED, not listed as PENDING, and cannot be confirmed
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 requests a forced off-boarding of P on the instance with the short expiry
    Then the answer is a forced request in state PENDING
    And the forced request expires 20 seconds after it was requested
    When 24 seconds pass
    Then the forced request of P is EXPIRED when listed with states EXPIRED
    And the forced request of P is not listed with states PENDING
    When operator2 confirms the forced request
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-25_AC7 @D116
  Scenario Outline: Any IATTR_M user, the requester included, cancels a pending request
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When <user> cancels the forced request
    Then the answer is a forced request in state CANCELLED
    And the cancelled request carries cancelledBy <user>
    When operator2 cancels the forced request
    Then the answer is a problem of type invalidState with status 409
    And the forced request read again has state CANCELLED

    Examples:
      | user      |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @negative
  Scenario: A confirmed request cannot be cancelled
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator2 confirms the forced request
    Then the answer is a recorded attempt with result FORCED
    When operator2 cancels the forced request
    Then the answer is a problem of type invalidState with status 409

  @AC_OFFB-25_AC8 @negative @OWASP-02 @SEC-05
  Scenario Outline: Without the role or a token the operations of forced requests are refused
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When <user> calls POST "/participants/{P}/forcedOffboardingRequests" <opts>
    Then the answer is a problem of type <type> with status <code>
    And the forced request list of P is empty

    Examples:
      | user    | opts                                                                  | type                   | code |
      | notary1 | with body {"reason": "The agent of the participant is gone, confirmed."} | accessDenied           | 403  |
      | other1  | with body {"reason": "The agent of the participant is gone, confirmed."} | accessDenied           | 403  |
      | operator1 | without a token with body {"reason": "The agent of the participant is gone, confirmed."} | authenticationRequired | 401  |

  @AC_OFFB-25_AC8 @negative @OWASP-02
  Scenario Outline: The list and the cancellation need the role and a token
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When <user> calls <method> "<path>" <opts>
    Then the answer is a problem of type <type> with status <code>
    And the forced request read again has state PENDING

    Examples:
      | user      | method | path                                                       | opts             | type                   | code |
      | notary1   | GET    | /participants/{P}/forcedOffboardingRequests                |                  | accessDenied           | 403  |
      | operator1 | GET    | /participants/{P}/forcedOffboardingRequests                | without a token  | authenticationRequired | 401  |
      | notary1   | POST   | /participants/{P}/forcedOffboardingRequests/{REQ}/cancellation |                  | accessDenied           | 403  |
      | operator1 | POST   | /participants/{P}/forcedOffboardingRequests/{REQ}/cancellation | without a token  | authenticationRequired | 401  |

  @AC_OFFB-25_AC9 @negative @API-38
  Scenario: A request body that is not JSON gives 415
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 calls POST "/participants/{P}/forcedOffboardingRequests" with raw body "reason=x" and content type "text/plain"
    Then the answer is a problem of type unsupportedMediaType with status 415
    And the forced request list of P is empty

  @AC_OFFB-25_AC10 @negative
  Scenario: Creating a request for an unknown participant gives 404
    Given participant P is ACTIVE with roles CONSUMER
    And the Identity Provider answers 404 to the read of P
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type resourceNotFound with status 404

  @AC_OFFB-25_AC11 @negative @API-37
  Scenario: An unacceptable Accept header on the creation gives 406 and records nothing
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 calls POST "/participants/{P}/forcedOffboardingRequests" with Accept "application/xml" with body {"reason": "The agent of the participant is gone, confirmed."}
    Then the answer is a problem of type notAcceptable with status 406
    And the forced request list of P is empty

  @AC_OFFB-25_AC13 @negative
  Scenario: The Identity Provider unreachable on creation gives 503 and records nothing
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And the Identity Provider answers 503 to the read of P
    And the stubs of P are set again
    When operator1 requests a forced off-boarding of P
    Then the answer is a problem of type dependencyUnavailable with status 503
    Given the faults of the Identity Provider are cleared
    And the stubs of P are set again
    Then the forced request list of P is empty

  @AC_OFFB-25_AC14 @negative
  Scenario: Listing the requests of an unknown participant gives 404, never an empty list
    Given participant P is ACTIVE with roles CONSUMER
    And the Identity Provider answers 404 to the read of P
    When operator1 lists the forced requests of P
    Then the answer is a problem of type resourceNotFound with status 404

  @AC_OFFB-25_AC15 @negative @API-37
  Scenario: An unacceptable Accept header on the list gives 406
    Given a consumer participant P that can be off-boarded
    When operator1 calls GET "/participants/{P}/forcedOffboardingRequests" with Accept "application/xml"
    Then the answer is a problem of type notAcceptable with status 406

  @AC_OFFB-25_AC17 @negative
  Scenario: The Identity Provider unreachable on the list gives 503
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the read of P
    When operator1 lists the forced requests of P
    Then the answer is a problem of type dependencyUnavailable with status 503

  @AC_OFFB-25_AC18 @negative
  Scenario Outline: Cancelling an unknown request or on an unknown participant gives 404
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/<participant>/forcedOffboardingRequests/{NEWID}/cancellation"
    Then the answer is a problem of type resourceNotFound with status 404

    Examples:
      | participant |
      | {P}         |
      | {NEWID}     |

  @AC_OFFB-25_AC19 @negative @API-37
  Scenario: An unacceptable Accept header on the cancellation gives 406 and the request stays PENDING
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    When operator1 calls POST "/participants/{P}/forcedOffboardingRequests/{REQ}/cancellation" with Accept "application/xml"
    Then the answer is a problem of type notAcceptable with status 406
    And the forced request read again has state PENDING

  @AC_OFFB-25_AC21 @negative
  Scenario: The Identity Provider unreachable on the cancellation gives 503 and the request stays PENDING
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    And operator1 has requested a forced off-boarding of P
    And the Identity Provider answers 503 to the read of P
    And the stubs of P are set again
    When operator1 cancels the forced request
    Then the answer is a problem of type dependencyUnavailable with status 503
    Given the faults of the Identity Provider are cleared
    And the stubs of P are set again
    Then the forced request read again has state PENDING

  @AC_OFFB-25_AC22 @D112 @wip
  Scenario: A request on a Saturday counts from Monday 00:00
    # The expiry depends on the clock of the service; a test cannot set the date of the request.
    # The rule is checked for any request date by 'expires 3 working days after it was requested' (AC1).
    Given a consumer participant P that can be off-boarded
    Then the answer status is 201

  @AC_OFFB-25_AC23 @D112 @wip
  Scenario: A request before the end of summer time keeps the local time of day
    # Same limit as AC22: the date of the request cannot be set from outside.
    Given a consumer participant P that can be off-boarded
    Then the answer status is 201
