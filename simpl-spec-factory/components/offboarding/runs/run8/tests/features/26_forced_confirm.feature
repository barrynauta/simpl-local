Feature: OFFB-26 A second operator confirms a forced off-boarding

  Background:
    Given I am "operator1"

  @AC_OFFB-26_AC1 @AC_OFFB-26_AC5 @D156 @D152 @OFFB-26
  Scenario: the confirmation runs the flow and answers FORCED
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And participant.status is "OFFBOARDED"
    And requestedBy is the subject of "operator2"
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE" without activeCount
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE" without activeCount
    And forcedRequest holds the request of P asked by "operator1" and confirmed by "operator2"
    And revokedCredentials is 1
    And disabledUserIds is the users "U1" of P
    And notification is QUEUED or SENT
    And the Location header is the path of the attempt of P
    And the status of P is set OFFBOARDING before any credential change, every suspension before the first revocation, and OFFBOARDED after every revocation and account update
    And exactly one EmailNotification for P is published
    When I list the forced requests of P
    Then the list holds the request with state "CONFIRMED" confirmed by "operator2" with the id of the attempt

  @AC_OFFB-26_AC1 @OFFB-26
  Scenario: checks that pass at confirmation still give FORCED
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And check "ACTIVE_CONTRACTS" is "PASSED" without activeCount
    And forcedRequest holds the request of P asked by "operator1" and confirmed by "operator2"

  @AC_OFFB-26_AC2 @D121 @negative @OFFB-26
  Scenario: the requester cannot confirm
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "sameOperator"
    And no write call was made for P
    And no Contract Manager was called for P
    And no new attempt record of P is logged
    And P still has one PENDING forced request

  @AC_OFFB-26_AC3 @OFFB-26
  Scenario: a check that now finds something active stops the confirmation
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And participant.status is "ACTIVE"
    And no write call was made for P
    When I list the forced requests of P
    Then the list holds the request with state "CONFIRMED"
    When "operator3" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @negative @OFFB-26
  Scenario Outline: a request that is not PENDING is invalidState, also to its requester
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the forced request of P is "<state>"
    When I look only at the calls from now on
    And "<user>" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no write call was made for P

    Examples:
      | state     | user      |
      | CANCELLED | operator2 |
      | CANCELLED | operator1 |
      | EXPIRED   | operator2 |
      | EXPIRED   | operator1 |
      | CONFIRMED | operator3 |
      | CONFIRMED | operator1 |

  @AC_OFFB-26_AC6 @OFFB-26
  Scenario: an interrupted forced attempt is finished by an ordinary repeat
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And failedRevocations is 1
    And forcedRequest holds the request of P asked by "operator1" and confirmed by "operator2"
    And I note the answer as "F"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And I off-board P
    Then result is "COMPLETED"
    And no Contract Manager was called for P
    When I read the attempt "F" of P
    Then forcedRequest holds the request of P asked by "operator1" and confirmed by "operator2"

  @AC_OFFB-26_AC7 @negative @OFFB-26
  Scenario Outline: P changed by another attempt in the meantime
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And P has status "<status>" at the Identity Provider
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no write call was made for P

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @D132 @slow @negative @OFFB-26
  Scenario: a confirmation while an attempt runs
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations after 6 seconds
    When I start the off-boarding of P in the background
    And I wait until the agent "a" of P has been called
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "resourceInUse"
    When the background call has answered
    Then P still has one PENDING forced request

  @AC_OFFB-26_AC9 @OWA-API5 @negative @OFFB-26
  Scenario Outline: a confirmation needs IATTR_M and a token
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And <who> calls the confirmation of P
    Then the answer is <status> with problem type "<type>"
    And no write call was made for P
    And no Contract Manager was called for P
    And no new attempt record of P is logged
    And P still has one PENDING forced request

    Examples:
      | who        | status | type                   |
      | "notary1"  | 403    | accessDenied           |
      | "no token" | 401    | authenticationRequired |

  @AC_OFFB-26_AC10 @negative @OFFB-26
  Scenario: a request id that is not a UUID is 400
    Given P can be forced
    When I look only at the calls from now on
    And I send "POST" to "/participants/{P}/forcedOffboardingRequests/not-a-uuid/confirmation"
    Then the answer is 400 with problem type "invalidInput"
    And no Contract Manager was called for P

  @AC_OFFB-26_AC11 @OWA-API1 @negative @OFFB-26
  Scenario: an unknown request id is 404
    Given P can be forced
    When I look only at the calls from now on
    And I send "POST" to "/participants/{P}/forcedOffboardingRequests/{RAND}/confirmation"
    Then the answer is 404 with problem type "resourceNotFound"
    And no Contract Manager was called for P

  @AC_OFFB-26_AC12 @D121 @negative @OFFB-26
  Scenario: an Accept header without JSON is 406 and R stays PENDING
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P with the header "Accept" set to "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And no write call was made for P
    And no Contract Manager was called for P
    And no new attempt record of P is logged
    And P still has one PENDING forced request

  @AC_OFFB-26_AC11 @OWA-API1 @negative @OFFB-26
  Scenario: the request of another participant cannot be confirmed under P
    Given P can be forced
    And Q can be forced
    And "operator1" has requested a forced off-boarding of Q
    When I look only at the calls from now on
    And "operator2" confirms the forced request of Q under the path of P
    Then the answer is 404 with problem type "resourceNotFound"
    And no Contract Manager was called for P
    And no Contract Manager was called for Q
    And Q still has one PENDING forced request
