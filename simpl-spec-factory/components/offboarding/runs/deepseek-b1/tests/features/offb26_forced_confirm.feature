Feature: OFFB-26 A second operator confirms a forced off-boarding

  Background:
    Given I am "operator1"
    And participant P is ACTIVE

  @AC_OFFB-26_AC1 @D156
  Scenario: the confirmation runs the off-boarding with result FORCED
    Given Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And participant.status is "OFFBOARDED"
    And requestedBy is the subject of "operator2"
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_APPLICABLE and no activeCount
    And the attempt names the forced request of P, requested by "operator1" and confirmed by "operator2"
    And revokedCredentials is 1
    And disabledUserIds is "U1" of P
    And notification is QUEUED or SENT
    And the Location header is the path of the attempt of P
    And the answer is an Offboarding of the decided schema, the same body getOffboarding returns for it
    And the forced request of P is CONFIRMED by "operator2" with the id of the attempt

  @AC_OFFB-26_AC2 @D121 @negative @OWASP-02
  Scenario: the requester cannot confirm
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "sameOperator"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And the forced request of P is listed as PENDING
    And no attempt record of P is logged besides the ones of the setup
    And the Identity Provider shows P with status ACTIVE

  @AC_OFFB-26_AC3
  Scenario: a check that now finds something active stops the forced off-boarding
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "STOPPED"
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 1
    And no call that changes anything was sent for P
    And the forced request of P is listed as CONFIRMED
    When "operator3" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @negative
  Scenario Outline: a cancelled request cannot be confirmed by <who>
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" cancels the forced request of P
    And I look only at the calls from now on
    And "<who>" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P

    Examples:
      | who       |
      | operator2 |
      | operator1 |

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @negative
  Scenario: a confirmed request cannot be confirmed again, not even by its requester
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    When I look only at the calls from now on
    And "operator3" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no call that changes anything was sent for P

  @AC_OFFB-26_AC4 @AC_OFFB-26_AC14 @D146 @slow @negative
  Scenario: an expired request cannot be confirmed by its requester
    Given the calls go to the short-expiry backend
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When I wait 21 seconds
    And "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no call that changes anything was sent for P

  @AC_OFFB-26_AC5 @D130
  Scenario: the forced off-boarding makes the same changes in the same order, with one e-mail
    Given P holds the credentials
      | credential | status    | agent |
      | a          | VALID     | a     |
      | c2         | SUSPENDED | a     |
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And PATCH "SUSPENDED" was sent only for the credentials "a" of P
    And PATCH "REVOKED" was sent only for the credentials "a, c2" of P
    And the calls for P came in the order mark, suspensions, revocations, accounts, offboarded
    And exactly one EmailNotification for P is published
    And the message carries the id of the attempt

  @AC_OFFB-26_AC6
  Scenario: a failed revocation gives INTERRUPTED, and the ordinary repeat finishes without checks
    Given P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 1
    And failedRevocations is 1
    And the attempt names the forced request of P, requested by "operator1" and confirmed by "operator2"
    And I note the answer as "F"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And checks is empty
    And no Contract Manager was called for P
    When I read the attempt "F" of P
    Then the answer is 200
    And the attempt names the forced request of P, requested by "operator1" and confirmed by "operator2"

  @AC_OFFB-26_AC7 @D132 @negative
  Scenario Outline: the participant moved to <status> in the meantime
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider now shows P with status <status>
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @D132 @slow @negative
  Scenario: no confirmation while an attempt runs
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations after 7 seconds
    When I look only at the calls from now on
    And I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "resourceInUse"
    And the forced request of P is listed as PENDING
    And the attempt of the background call is STOPPED

  @AC_OFFB-26_AC9 @negative @OWASP-02
  Scenario Outline: confirming with <caller> runs nothing
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When confirmForcedOffboardingRequest is called for P with <caller>
    Then the answer is <code> with problem type "<type>"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And the forced request of P is listed as PENDING
    And no attempt record of P is logged besides the ones of the setup
    And the refusal is logged with the correlation id, the participant id of P and the status <code>

    Examples:
      | caller                  | code | type                   |
      | the token of "notary1"  | 403  | accessDenied           |
      | the token of "usermgr1" | 403  | accessDenied           |
      | no token                | 401  | authenticationRequired |

  @AC_OFFB-26_AC10 @negative
  Scenario: a request id that is not a UUID gives 400
    When "operator2" confirms the forced request with the id "not-a-uuid" of P
    Then the answer is 400 with problem type "invalidInput"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And no attempt record of P is logged

  @AC_OFFB-26_AC11 @negative
  Scenario: a request that does not exist gives 404
    When "operator2" confirms a forced request of P that does not exist
    Then the answer is 404 with problem type "resourceNotFound"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And no attempt record of P is logged

  @AC_OFFB-26_AC11 @negative @OWASP-02
  Scenario: confirming a request under another participant gives 404
    Given Q is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P under the id of Q
    Then the answer is 404 with problem type "resourceNotFound"
    And no call that changes anything was sent for Q
    And the forced request of P is listed as PENDING

  @AC_OFFB-26_AC12 @D121 @negative
  Scenario: confirming with an Accept header without JSON gives 406 and the request stays PENDING
    Given P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And no attempt record of P is logged besides the ones of the setup
    And the forced request of P is listed as PENDING
