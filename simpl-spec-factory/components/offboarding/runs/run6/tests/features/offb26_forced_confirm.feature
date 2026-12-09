Feature: OFFB-26 A second operator confirms a forced off-boarding, which then runs with result FORCED

  Background:
    Given I am "operator1"

  @AC_OFFB-26_AC1 @OFFB-26 @D156
  Scenario: a second operator confirms and the off-boarding runs with result FORCED
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And participant.status is "OFFBOARDED"
    And requestedBy is the subject of "operator2"
    And check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_APPLICABLE"
    And forcedRequest holds the id of the request, requestedBy "operator1", confirmedBy "operator2" and the reason of the request
    And revokedCredentials is 1
    And disabledUserIds are "U1"
    And notification is "QUEUED" or "SENT"
    And the request "R" of P has the state "CONFIRMED"

  @AC_OFFB-26_AC2 @OFFB-26 @negative
  Scenario: the requester cannot confirm their own request
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I look only at the calls from now on
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "sameOperator"
    And no Contract Manager was called for P
    And the Identity Provider shows P with status "ACTIVE"
    And the request "R" of P has the state "PENDING"

  @AC_OFFB-26_AC3 @OFFB-26
  Scenario: a check that now finds something active stops the confirmation
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 1
    And the Identity Provider shows P with status "ACTIVE"
    And no PATCH was sent for P
    And the request "R" of P has the state "CONFIRMED"
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC4 @OFFB-26 @negative
  Scenario: a CANCELLED request cannot be confirmed
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And "operator1" cancels the forced request of P
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no PATCH was sent for P

  @AC_OFFB-26_AC4 @OFFB-26 @negative
  Scenario: a CONFIRMED request cannot be confirmed again
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    And "operator2" confirms the forced request of P
    When "operator3" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC5 @OFFB-26 @D130
  Scenario: the forced run goes through the same steps in the same order as a COMPLETED attempt
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then PUT status "OFFBOARDING" for P came before any PATCH for P
    And the first PATCH "REVOKED" for P came after every PATCH "SUSPENDED" for P
    And every PUT to Users and Roles for P came before PUT status "OFFBOARDED" for P
    And PUT status "OFFBOARDED" for P came after the last PATCH for P
    And exactly one EmailNotification for P is published within 30 seconds

  @AC_OFFB-26_AC6 @OFFB-26 @negative
  Scenario: one revocation fails: INTERRUPTED, and an ordinary repeat runs no check and completes
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to every revocation of P
    When "operator2" confirms the forced request of P
    And I note the answer as "forced attempt"
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the attempt has a forcedRequest
    Given the Identity Provider now accepts every revocation of P
    When I off-board P
    Then result is "COMPLETED"
    And checks is empty
    When I read the attempt "forced attempt" of P
    Then the attempt has a forcedRequest

  @AC_OFFB-26_AC7 @OFFB-26 @negative
  Scenario: P was set to OFFBOARDING or OFFBOARDED in the meantime
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And P is set to OFFBOARDED in the Identity Provider by someone else
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no PATCH was sent for P

  @AC_OFFB-26_AC8 @OFFB-26 @negative @slow
  Scenario: an attempt is running: 409 resourceInUse and the request stays PENDING
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "resourceInUse"
    And the request "R" of P has the state "PENDING"

  @AC_OFFB-26_AC9 @OFFB-26 @negative @OWA-API3
  Scenario: without the role IATTR_M the confirmation gives 403 and nothing runs
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am "notary1"
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/{R}/confirmation"
    Then the answer is 403 with problem type "accessDenied"
    And no PATCH was sent for P
    And the request "R" of P has the state "PENDING"

  @AC_OFFB-26_AC9 @OFFB-26 @negative @OWA-API3
  Scenario: without a token the confirmation gives 401
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am not authenticated
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/{R}/confirmation"
    Then the answer is 401 with problem type "authenticationRequired"

  @AC_OFFB-26_AC10 @OFFB-26 @negative
  Scenario: a requestId that is not a UUID gives 400
    Given P is an ACTIVE consumer whose checks pass
    And I am "operator2"
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/not-a-uuid/confirmation"
    Then the answer is 400 with problem type "invalidInput"
    And the answer is 400 in the problem form
    And no Contract Manager was called for P

  @AC_OFFB-26_AC11 @OFFB-26 @negative
  Scenario: a request that does not exist gives 404
    Given P is an ACTIVE consumer whose checks pass
    And I am "operator2"
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/10ad0000-0000-4000-8000-000000000404/confirmation"
    Then the answer is 404 with problem type "resourceNotFound"
    And the answer is 404 in the problem form
    And no Contract Manager was called for P

  @AC_OFFB-26_AC12 @OFFB-26 @negative
  Scenario: an Accept header that allows no JSON gives 406 and the request stays PENDING
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And I am "operator2"
    When I send "POST" to "/v1/participants/{P}/forcedOffboardingRequests/{R}/confirmation" with the header "Accept" set to "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And the request "R" of P has the state "PENDING"

  @AC_OFFB-26_AC14 @OFFB-26 @negative @A30
  Scenario: the state is checked before the operator: the requester gets invalidState on a closed request
    Given P is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And "operator1" cancels the forced request of P
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And the answer is not refused with "sameOperator"
    And no PATCH was sent for P
