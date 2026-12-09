Feature: OFFB-2 Only the role IATTR_M may off-board a participant

  Background:
    Given I am "operator1"

  @AC_OFFB-2_AC1 @OFFB-2 @E101
  Scenario: a caller with IATTR_M in realm_access.roles is not refused
    Given participant P is ACTIVE
    When I off-board P
    Then the answer is neither 401 nor 403
    And the answer is 201

  @OFFB-2 @D154 @E114
  Scenario: IATTR_M held as a client role of offboarding-be is accepted like the realm role
    Given I am "operator-clientrole"
    And participant P is ACTIVE
    When I off-board P
    Then the answer is neither 401 nor 403
    And the answer is 201

  @AC_OFFB-2_AC2 @OFFB-2 @negative @OWA-API3 @BLG-err-problem
  Scenario Outline: a caller without the role is refused with 403 before anything is checked or changed
    Given I am "<user>"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And no call was made to the Identity Provider for P
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And no Users and Roles call was made for P
    And the Identity Provider shows P with status "ACTIVE"

    Examples:
      | user     |
      | notary1  |
      | usermgr1 |
      | other1   |
      | noroles1 |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @OFFB-2 @negative @BLG-err-problem
  Scenario: a call without a token is refused with 401 by the service itself
    Given I am not authenticated
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And no call was made to the Identity Provider for P
    And no Contract Manager was called for P

  @AC_OFFB-2_AC4 @OFFB-2 @negative @D122 @E111
  Scenario: an expired token is refused with 401
    Given I use a token of "operator1" that expired 2 seconds ago
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And no call was made to the Identity Provider for P

  @AC_OFFB-2_AC4 @OFFB-2 @negative @E111
  Scenario: a token with a changed signature is refused with 401
    Given I use a token of "operator1" with a changed signature
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And no call was made to the Identity Provider for P

  @AC_OFFB-2_AC4 @OFFB-2 @negative @E111
  Scenario: a token of another issuer is refused with 401
    Given I use a token of "operator1" from the other issuer
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And no call was made to the Identity Provider for P

  @AC_OFFB-2_AC4 @OFFB-2 @negative @E111
  Scenario: a token with another audience is refused with 401
    Given I use a token of "operator1" from the client "offboarding-tests-other-aud"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And no call was made to the Identity Provider for P

  @AC_OFFB-2_AC7 @OFFB-2 @negative @D153
  Scenario Outline: the role check comes before the path check
    Given I am "notary1"
    When I send "POST" to "<path>" with JSON '{"reason": "Participant asked to leave, case GA-2026-114."}'
    Then the answer is 403 with problem type "accessDenied"

    Examples:
      | path                                                         |
      | /participants/not-a-uuid/offboardings                        |
      | /participants/3f2b6d3e-9a0c-4d8e-8f55-0f4b6f1c2a11/offboardings |

  @AC_OFFB-2_AC8 @OFFB-2 @negative @D113 @D144 @NFR-08
  Scenario: a refused call raises the counter of refused requests
    Given participant P is ACTIVE
    And I am "notary1"
    And I note the refused-call counter for the operation "offboardParticipant" and status "403"
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And the refused-call counter for the operation "offboardParticipant" and status "403" has risen
