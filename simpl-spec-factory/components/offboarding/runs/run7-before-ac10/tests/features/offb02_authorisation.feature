Feature: OFFB-2 Only the role IATTR_M may off-board a participant

  Background:
    Given I am "operator1"

  @AC_OFFB-2_AC1 @E101
  Scenario: a GA operator with the realm role is not refused
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201

  @AC_OFFB-2_AC2 @negative @OWASP-02
  Scenario Outline: a caller without IATTR_M is refused before anything happens: <user>
    Given P is an ACTIVE consumer whose checks pass
    When offboardParticipant is called for P with the token of "<user>"
    Then the answer is 403 with problem type "accessDenied"
    And no neighbour was called for P
    And no attempt record of P is logged
    And the Identity Provider shows P with status ACTIVE

    Examples:
      | user     |
      | notary1  |
      | usermgr1 |
      | other1   |
      | noroles1 |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @negative @E101
  Scenario: without a token the service itself answers 401
    Given P is an ACTIVE consumer whose checks pass
    When offboardParticipant is called for P with no token
    Then the answer is 401 with problem type "authenticationRequired"
    And no neighbour was called for P
    And no attempt record of P is logged

  @AC_OFFB-2_AC4 @AC_OFFB-2_AC6 @negative @E111 @OWASP-08
  Scenario Outline: a bad token is refused: <kind>
    Given P is an ACTIVE consumer whose checks pass
    When offboardParticipant is called for P with <kind>
    Then the answer is 401 with problem type "authenticationRequired"
    And no neighbour was called for P

    Examples:
      | kind                              |
      | a token with an invalid signature |
      | a token that is not a JWT         |
      | a token of another issuer         |
      | a token for another audience      |

  @AC_OFFB-2_AC4 @D122 @E111 @negative @slow
  Scenario: a token two seconds past its expiry is refused
    Given P is an ACTIVE consumer whose checks pass
    When offboardParticipant is called for P with an expired token
    Then the answer is 401 with problem type "authenticationRequired"
    And no neighbour was called for P

  @D154 @E114
  Scenario: IATTR_M held as a client role of offboarding-be is accepted
    Given P is an ACTIVE consumer whose checks pass
    When "operator-clientrole" off-boards P
    Then the answer is 201

  # No test user holds IATTR_M as a client role of another client only; see COVERAGE.md, question 1.
  @D154 @negative @wip
  Scenario: IATTR_M held only as a client role of another client is refused
    Given P is an ACTIVE consumer whose checks pass
    When "operator-otherclientrole" off-boards P
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-2_AC7 @D153 @negative
  Scenario: the role is checked before the participant id format
    When "notary1" calls offboardParticipant for the participant id "not-a-uuid"
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-2_AC7 @D153 @negative
  Scenario: the role is checked before the participant is looked up
    When "notary1" calls offboardParticipant for a participant that does not exist
    Then the answer is 403 with problem type "accessDenied"
    And no neighbour was called for Q

  @AC_OFFB-2_AC8 @D113 @D144 @OWASP-10 @negative
  Scenario: a refused call raises the refused-call counter
    Given P is an ACTIVE consumer whose checks pass
    And I note the refused-call counter for operation "offboardParticipant", status "403" and reason "accessDenied"
    When offboardParticipant is called for P with the token of "notary1"
    Then the answer is 403 with problem type "accessDenied"
    And that counter has gone up by 1

  @D144 @NFR-08 @negative
  Scenario: a call without a token raises the refused-call counter too
    Given P is an ACTIVE consumer whose checks pass
    And I note the refused-call counter for operation "offboardParticipant", status "401" and reason "authenticationRequired"
    When offboardParticipant is called for P with no token
    Then the answer is 401 with problem type "authenticationRequired"
    And that counter has gone up by 1
