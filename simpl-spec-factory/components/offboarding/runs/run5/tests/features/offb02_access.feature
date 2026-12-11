@OFFB-2
Feature: OFFB-2 Only the Governance Authority role IATTR_M may off-board a participant

  @AC_OFFB-2_AC1
  Scenario: a token with IATTR_M in the realm roles is not refused with 401 or 403
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is not 401
    And the answer is not 403
    And the answer is 201

  @AC_OFFB-2_AC2 @negative @OWASP-02
  Scenario Outline: a user without IATTR_M gets 403 and nothing is called
    Given I am "<user>"
    And participant P is ACTIVE
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And the Offboarding service made no call for P
    And no attempt record of P is logged
    And the Identity Provider shows P with status "ACTIVE"

    Examples:
      | user      |
      | notary1   |
      | usermgr1  |
      | other1    |
      | noroles1  |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @ARCH-32 @negative
  Scenario: a call without a token is answered 401 by the service itself and nothing is checked
    Given I am not authenticated
    And participant P is ACTIVE
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And the Offboarding service made no call for P
    And no attempt record of P is logged

  @AC_OFFB-2_AC4 @D122 @E111 @OWASP-08 @negative
  Scenario Outline: an invalid token is answered 401 and nothing is checked
    Given participant P is ACTIVE
    And I present a token that is <kind>
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And the Offboarding service made no call for P

    Examples:
      | kind                             |
      | expired                          |
      | signed with an invalid signature |
      | issued by another issuer         |
      | issued for another audience      |
      | not a JWT                        |

  @D154 @E114
  Scenario: IATTR_M as a client role of offboarding-be is accepted
    Given I am "operator-clientrole"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201

  @D154 @wip @negative
  Scenario: IATTR_M as a client role of another client is refused with 403
    # No test user with IATTR_M as a client role of another client exists in the build profile (question in COVERAGE.md).
    Given I am "operator-otherclientrole"
    And participant P is ACTIVE
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-2_AC7 @D153 @negative
  Scenario Outline: without IATTR_M the role check comes before the participant id checks
    Given I am "notary1"
    And participant Q does not exist
    When I off-board the participant id "<pid>"
    Then the answer is 403 with problem type "accessDenied"

    Examples:
      | pid                                  |
      | not-a-uuid                           |
      | {Q}                                  |

  @AC_OFFB-2_AC8 @D113 @D144 @negative
  Scenario: a refused call raises the refused-call counter for its operation and status
    Given I am "notary1"
    And participant P is ACTIVE
    When I note the refused-call counter for offboardParticipant and status 403
    And I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And the refused-call counter for offboardParticipant and status 403 has grown by at least 1

  @E120 @E117 @negative
  Scenario: the test clock does not drive token validation
    When the test clock is set to 2020-01-01T00:00:00Z
    Given participant P is ACTIVE
    And I present a token that is expired
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    Given I am "operator1"
    When I list the forced requests of P
    Then the answer is 200
