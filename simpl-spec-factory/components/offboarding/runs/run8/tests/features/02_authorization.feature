Feature: OFFB-2 Only role IATTR_M may off-board

  @AC_OFFB-2_AC1 @E101 @OFFB-2
  Scenario: a caller with IATTR_M is not refused
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201

  @AC_OFFB-2_AC2 @OWA-API5 @negative @OFFB-2
  Scenario Outline: a caller without IATTR_M gets 403 and nothing is called
    Given I am "<user>"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And no call at all was made for P
    And no attempt record of P is logged

    Examples:
      | user     |
      | notary1  |
      | usermgr1 |
      | other1   |
      | noroles1 |

  @AC_OFFB-2_AC7 @D153 @negative @OFFB-2
  Scenario Outline: the role check comes before the path id and the participant read
    Given I am "other1"
    When I send "POST" to "/participants/<id>/offboardings" with a valid reason
    Then the answer is 403 with problem type "accessDenied"

    Examples:
      | id                                   |
      | not-a-uuid                           |
      | 11111111-2222-4333-8444-555555555555 |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @OWA-API2 @negative @OFFB-2
  Scenario: without a token the service answers 401 itself
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P without a token
    Then the answer is 401 with problem type "authenticationRequired"
    And no call at all was made for P
    And no attempt record of P is logged

  @AC_OFFB-2_AC4 @E111 @OWA-API2 @negative @OFFB-2
  Scenario Outline: a bad token gets 401 and nothing is called
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P with a token that <fault>
    Then the answer is 401 with problem type "authenticationRequired"
    And no call at all was made for P

    Examples:
      | fault                |
      | has a bad signature  |
      | has another issuer   |
      | has another audience |

  @AC_OFFB-2_AC4 @D122 @E111 @OWA-API2 @slow @negative @OFFB-2
  Scenario: an expired token is refused two seconds after its expiry
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P with a token that expired 2 seconds ago
    Then the answer is 401 with problem type "authenticationRequired"
    And no call at all was made for P

  @D154 @E114 @OWA-API5 @OFFB-2
  Scenario: IATTR_M held only as a client role of offboarding-be is accepted
    Given I am "operator-clientrole"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201

  # no test user holds IATTR_M as a client role of another client: see COVERAGE.md
  @D154 @negative @wip @OFFB-2
  Scenario: IATTR_M held only as a client role of another client gets 403
    Given I am "operator-otherclientrole"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-2_AC8 @D113 @D144 @negative @OFFB-2
  Scenario: a refused call raises the refused-call counter of its operation and status
    Given I am "notary1"
    And P is an ACTIVE consumer whose checks pass
    And I note the refused-call counter for operation "offboardParticipant" status 403 reason "accessDenied"
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And the noted refused-call counter has risen
