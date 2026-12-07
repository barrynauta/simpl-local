Feature: OFFB-4 Only one off-boarding attempt per participant runs at a time
  The lock is kept in the shared store, has an owner token and expires after 120 seconds (C19, M6). The second
  backend at SHORT_EXPIRY_API_URL shares the store (E107), so it serves as the second instance. A running attempt
  is held open by a Contract Manager that answers after 6 seconds (within the 10 second call limit).

  Background:
    Given I am "operator1"
    And the circuit breaker for "agent-a.example" is closed

  @AC_OFFB-4_AC1 @E103 @negative @BLG-err-problem
  Scenario: A second call while an attempt runs gets 409 resourceInUse; the running attempt ends with its own result
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "slow, 0/0"
    When I start offboardParticipant for P in the background as "first"
    And the Contract Manager on "agent-a.example" has received a call
    And I invoke offboardParticipant for P
    Then I receive a problem 409 "resourceInUse"
    When "first" has answered
    Then I receive status 201
    And the attempt result is COMPLETED
    And 1 credentials of P were set to REVOKED

  @AC_OFFB-4_AC2 @E107 @E103 @negative @Q105 @MACH-06
  Scenario: Two calls at the same moment on two instances: exactly one runs
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "slow, 0/0"
    When two calls to offboardParticipant for P arrive at the same moment on two instances
    Then the answers are one 201 and one problem 409 "resourceInUse"
    And the Contract Manager on "agent-a.example" was called 1 times
    And 1 credentials of P were set to REVOKED

  @AC_OFFB-4_AC3 @D103
  Scenario Outline: After a STOPPED or INTERRUPTED attempt a new attempt runs
    Given participant P is an ACTIVE consumer whose checks pass
    And <setup>
    And an attempt for P has ended with result <result> as "A1"
    And <change>
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt id differs from attempt "A1"

    Examples:
      | result      | setup                                                        | change                                                             |
      | STOPPED     | the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations | the Contract Manager on "agent-a.example" reports 0 agreements and 0 negotiations |
      | INTERRUPTED | the Identity Provider answers "503" to every revocation of P  | the credentials of P revoked by the last attempt are now REVOKED   |

  @AC_OFFB-4_AC4 @D103 @negative
  Scenario: After an error answer (503) the lock does not block the next call
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "503" when P is set to OFFBOARDING
    When I invoke offboardParticipant for P
    Then I receive a problem 503 "dependencyUnavailable"
    Given the Identity Provider answers "ok" when P is set to OFFBOARDING
    When I invoke offboardParticipant for P
    Then I receive status 201

  @AC_OFFB-4_AC4 @E108 @E107 @slow @fault
  Scenario: More than 120 seconds after a crashed instance took the lock, a new call is not refused with resourceInUse
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "hang"
    When I start offboardParticipant for P in the background as "doomed"
    And the Contract Manager on "agent-a.example" has received a call
    And the backend container is killed
    And the backend container is started again and ready
    And 125 seconds have passed since the backend was killed
    Given the Contract Manager on "agent-a.example" reports 0 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201

  @AC_OFFB-4_AC5 @E103
  Scenario: An attempt for one participant does not block another participant
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "slow"
    And participant Q exists with status ACTIVE
    And participant Q holds no credential in any status
    When I start offboardParticipant for P in the background as "p"
    And the Contract Manager on "agent-a.example" has received a call
    And I invoke offboardParticipant for Q
    Then I receive status 201
    And the attempt result is COMPLETED

  @AC_OFFB-4_AC6 @E108 @E107 @negative @fault
  Scenario: Less than 120 seconds after a crashed instance took the lock, the call gets 409 resourceInUse
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "hang"
    When I start offboardParticipant for P in the background as "doomed"
    And the Contract Manager on "agent-a.example" has received a call
    And the backend container is killed
    And the backend container is started again and ready
    And less than 110 seconds have passed since the backend was killed
    And I invoke offboardParticipant for P
    Then I receive a problem 409 "resourceInUse"

  @AC_OFFB-4_AC7 @E107 @D103 @slow
  Scenario: A revocation that is never answered ends the call within 60 seconds as INTERRUPTED and releases the lock
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "hang" to every revocation of P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And I receive the answer within 60 seconds of my call
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the Identity Provider received no status change OFFBOARDED for P
    Given the Identity Provider answers "ok" to every revocation of P
    When I invoke offboardParticipant for P
    Then I receive status 201

  @AC_OFFB-4_AC8 @wip
  Scenario: The end of an attempt that outlived its lock does not release the lock of a later attempt
    # Not testable from outside: with the 60 s call deadline and the 120 s lock an attempt cannot outlive its lock,
    # and E108 offers no pause control to freeze an instance past the lock expiry.
    Then this criterion is not checked yet: it cannot be reached black box

  @AC_OFFB-4_AC9 @wip
  Scenario: Two attempts reaching the end: at most one COMPLETED end entry and one e-mail
    # Not testable from outside, for the reason of AC8.
    Then this criterion is not checked yet: it cannot be reached black box

  @AC_OFFB-4_AC10 @E108 @negative @fault
  Scenario: An OFFBOARDED participant whose lock is still held gets invalidState, not resourceInUse
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" answers "hang"
    When I start offboardParticipant for P in the background as "doomed"
    And the Contract Manager on "agent-a.example" has received a call
    And the backend container is killed
    And the backend container is started again and ready
    Given the Identity Provider now shows P with status OFFBOARDED
    When I invoke offboardParticipant for P
    Then I receive a problem 409 "invalidState"
