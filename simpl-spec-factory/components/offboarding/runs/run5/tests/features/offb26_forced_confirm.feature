@OFFB-26
Feature: OFFB-26 A second operator confirms the forced off-boarding

  Background:
    Given I am "operator1"
    And participant P is ACTIVE
    And Onboarding has recorded the Tier 1 users "U1" for P
    And P can be forced

  @AC_OFFB-26_AC1 @D156 @D137
  Scenario: a second operator confirms and the participant is offboarded with result FORCED
    Given "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And the answer matches the Offboarding schema
    And the Location header is the path of the attempt
    And result is "FORCED"
    And participant.status is "OFFBOARDED"
    And requestedBy is the subject of "operator2"
    And the check "ACTIVE_CONTRACTS" has outcome "NOT_POSSIBLE" without activeCount
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "NOT_APPLICABLE" without activeCount
    And forcedRequest names the request of P, requestedBy "operator1" and confirmedBy "operator2" with the reason of the request
    And revokedCredentials is 1
    And disabledUserIds holds the Tier 1 users "U1" of P
    And notification is one of "QUEUED, SENT"
    And the forced request of P is listed as CONFIRMED by "operator2" with the id of this attempt

  @D156
  Scenario: the confirmation answer equals the attempt as read
    Given "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And I note the answer as "F"
    When I read the attempt "F" of P
    Then the answer is 200
    And the attempt read equals "F" in every member except notification

  @AC_OFFB-26_AC2 @D121 @negative
  Scenario: the requester cannot confirm their own request
    Given "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "sameOperator"
    And no state-changing call was made for P
    And no Contract Manager was called for P
    And the Identity Provider shows P with status "ACTIVE"
    And the forced request of P has state "PENDING"

  @AC_OFFB-26_AC3 @D152
  Scenario: a check that now finds something active stops the forced attempt and the request is used up
    Given "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P now reports 1 agreement and 0 negotiations
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "STOPPED"
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 1
    And participant.status is "ACTIVE"
    And no credential of P was touched
    And no Users and Roles call was made for P
    And the forced request of P has state "CONFIRMED"
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC4 @negative
  Scenario: a CANCELLED request cannot be confirmed
    Given "operator1" has requested a forced off-boarding of P
    When "operator1" cancels the forced request of P
    Then the answer is 200
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no state-changing call was made for P

  @AC_OFFB-26_AC4 @negative
  Scenario: a CONFIRMED request cannot be confirmed again
    Given "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    When "operator3" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-26_AC5 @D130
  Scenario: the forced off-boarding changes P in the same order as a COMPLETED attempt and sends one e-mail
    Given "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "FORCED"
    And PUT status OFFBOARDING for P came before any credential change
    And every PATCH SUSPENDED for P came before the first PATCH REVOKED
    And PUT status OFFBOARDED for P came after every revocation and every account update
    And updateUserById was called for the Tier 1 users "U1" of P
    And the credential calls for P carry a token exchanged from the token of "operator2"
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P carries the id of the attempt

  @AC_OFFB-26_AC6
  Scenario: a failed revocation interrupts the forced attempt; an ordinary repeat completes without checks
    Given "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to every revocation of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the counts are revokedCredentials 0, failedRevocations 1, disabledAccounts 0 and failedAccounts 0
    And forcedRequest names the request of P, requestedBy "operator1" and confirmedBy "operator2" with the reason of the request
    And I note the answer as "F"
    Given the Identity Provider now accepts every revocation of P
    When I look only at the calls from now on
    And I off-board P again
    Then the answer is 201
    And result is "COMPLETED"
    And checks is empty
    And no Contract Manager was called for P
    When I read the attempt "F" of P
    Then the answer is 200
    And forcedRequest names the request of P, requestedBy "operator1" and confirmedBy "operator2" with the reason of the request

  @AC_OFFB-26_AC7 @negative
  Scenario Outline: a participant set to OFFBOARDING or OFFBOARDED in the meantime gives 409 invalidState
    Given "operator1" has requested a forced off-boarding of P
    And the Identity Provider now shows P with status <status>
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no state-changing call was made for P

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-26_AC8 @negative
  Scenario: a running attempt gives 409 resourceInUse and the request stays PENDING
    Given "operator1" has requested a forced off-boarding of P
    And the Contract Manager of agent "a" of P answers after 8 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "resourceInUse"
    And the background off-boarding of P ends without an answer or with an answer
    And the forced request of P has state "PENDING"

  @AC_OFFB-26_AC9 @negative
  Scenario: without IATTR_M the confirmation gives 403 and nothing runs
    Given "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "notary1" confirms the forced request of P
    Then the answer is 403 with problem type "accessDenied"
    And the Offboarding service made no call for P
    And the forced request of P has state "PENDING"

  @AC_OFFB-26_AC9 @negative
  Scenario: without a token the confirmation gives 401 and nothing runs
    Given "operator1" has requested a forced off-boarding of P
    And I am not authenticated
    When I look only at the calls from now on
    And I confirm the forced request id "{R}" of P
    Then the answer is 401 with problem type "authenticationRequired"
    And the Offboarding service made no call for P
    And the forced request of P has state "PENDING"

  @AC_OFFB-26_AC10 @negative
  Scenario: a request id that is not a UUID gives 400 and nothing runs
    Given I am "operator2"
    When I look only at the calls from now on
    And I confirm the forced request id "not-a-uuid" of P
    Then the answer is 400 with problem type "invalidInput"
    And no state-changing call was made for P
    And no Contract Manager was called for P

  @AC_OFFB-26_AC11 @negative
  Scenario: an unknown request id gives 404 and nothing runs
    Given I am "operator2"
    When I look only at the calls from now on
    And I confirm the forced request id "3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11" of P
    Then the answer is 404 with problem type "resourceNotFound"
    And no state-changing call was made for P
    And no Contract Manager was called for P

  @AC_OFFB-26_AC12 @D121 @negative
  Scenario: an Accept header without JSON gives 406, nothing runs and the request stays PENDING
    Given "operator1" has requested a forced off-boarding of P
    When I look only at the calls from now on
    And "operator2" confirms the forced request of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And no state-changing call was made for P
    And the forced request of P has state "PENDING"

  @AC_OFFB-26_AC14 @negative
  Scenario: the requester confirming a CANCELLED request gets invalidState, not sameOperator
    Given "operator1" has requested a forced off-boarding of P
    When "operator2" cancels the forced request of P
    Then the answer is 200
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
