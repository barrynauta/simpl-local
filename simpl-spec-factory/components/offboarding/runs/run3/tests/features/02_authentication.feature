Feature: Only role IATTR_M may off-board (OFFB-2)

  @AC_OFFB-2_AC1 @E101
  Scenario: An operator with IATTR_M in the realm roles is let through
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the answer status is 201

  @AC_OFFB-2_AC2 @negative @OWASP-02 @BLG-err-problem
  Scenario Outline: A caller without IATTR_M is refused and nothing is called
    Given I am "<user>"
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 403 of type "accessDenied"
    And the neighbours received no call at all
    And no attempt of "P" is recorded
    And the Identity Provider shows "P" with status "ACTIVE"

    Examples:
      | user     |
      | notary1  |
      | usermgr1 |
      | other1   |
      | noroles1 |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @negative @BLG-err-problem
  Scenario: Without a token the service answers 401 itself and nothing is called
    Given I present no token
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And the neighbours received no call at all
    And no attempt of "P" is recorded

  @AC_OFFB-2_AC4 @D122 @E111 @negative
  Scenario: A token that has expired is refused, also with no clock skew
    Given I present an expired token of "operator1"
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And the neighbours received no call at all

  @AC_OFFB-2_AC4 @negative
  Scenario: A token with an invalid signature is refused
    Given I present a token of "operator1" with an invalid signature
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And the neighbours received no call at all

  @AC_OFFB-2_AC4 @E111 @negative
  Scenario: A token of another issuer is refused
    Given I present a token of "operator1" from another issuer
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And the neighbours received no call at all

  @AC_OFFB-2_AC4 @E111 @negative
  Scenario: A token with another audience is refused
    Given I present a token of "operator1" with another audience
    And participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And the neighbours received no call at all

  @AC_OFFB-2_AC5 @E114
  Scenario: IATTR_M held as a client role of the backend is accepted (E114 over the text of AC5)
    Given I present a token that carries only a client role IATTR_M of the backend
    And participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the answer status is 201

  @AC_OFFB-2_AC7 @negative
  Scenario Outline: The role check comes before the participant id is looked at
    Given I am "notary1"
    When I off-board the participant id "<id>"
    Then the answer is a problem 403 of type "accessDenied"

    Examples:
      | id                                   |
      | not-a-uuid                           |
      | 00000000-0000-4000-8000-0000000000aa |

  @AC_OFFB-2_AC8 @D113 @negative
  Scenario: A refused call raises the refused-call counter for its operation and status
    Given I am "notary1"
    And participant "P" is ACTIVE and its contract check is not possible
    Then I note the refused call counter for "offboardParticipant" and status 403
    When I off-board "P"
    Then the answer status is 403
    And the refused call counter for "offboardParticipant" and status 403 grew by 1

  @NFR-07 @MACH-08 @Q108
  Scenario: Health and readiness are reported on the management port
    Then the management port reports "liveness" as up
    And the management port reports "readiness" as up
    And the management port serves metrics in text form
