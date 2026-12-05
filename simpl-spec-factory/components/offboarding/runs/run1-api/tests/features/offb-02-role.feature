Feature: OFFB-2 Only the Governance Authority role IATTR_M may off-board a participant
  The service validates every token itself (E101: no Tier 1 gateway runs in the build). The gateway's route rule
  and alert are outside the component; D113 makes OFFB-2/AC8 pass when a refused call raises the refused-call counter.

  Background:
    Given the circuit breaker for "agent-a.example" is closed

  @AC_OFFB-2_AC1 @E101 @OWASP-02 @SEC-05
  Scenario: A user with IATTR_M in realm_access.roles is not refused
    Given I am "operator1"
    And participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201

  @AC_OFFB-2_AC2 @E101 @negative @OWASP-02 @SEC-05 @BLG-err-problem
  Scenario Outline: A user without IATTR_M gets 403 accessDenied and nothing is called
    Given I am "<user>"
    And participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive a problem 403 "accessDenied"
    And the Offboarding service made no call to the Identity Provider, the Catalogue, any Contract Manager or Users and Roles

    Examples:
      | user     |
      | notary1  |
      | usermgr1 |
      | other1   |
      | noroles1 |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @E101 @negative @OWASP-08 @BLG-err-problem
  Scenario: A call without a token gets 401 authenticationRequired from the service itself
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P without a token
    Then I receive a problem 401 "authenticationRequired"
    And the Offboarding service made no call to the Identity Provider, the Catalogue, any Contract Manager or Users and Roles

  @AC_OFFB-2_AC4 @E101 @negative @OWASP-08 @BLG-err-problem
  Scenario Outline: A token that fails signature, issuer, expiry or audience checks gets 401
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with a "<kind>" token
    Then I receive a problem 401 "authenticationRequired"
    And nothing was checked or changed for P

    Examples:
      | kind     |
      | tampered |
      | none     |
      | foreign  |
      | expired  |
      | audience |

  @AC_OFFB-2_AC4 @E101 @negative @OWASP-08 @BLG-err-problem @slow
  Scenario: A token signed by the realm but used after its expiry gets 401
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with a realm-signed token after its expiry
    Then I receive a problem 401 "authenticationRequired"
    And nothing was checked or changed for P

  @AC_OFFB-2_AC5 @E101 @negative @wip
  Scenario: IATTR_M only as a client role is refused with 403
    # No test user of E101 holds IATTR_M as a client role only, and such a token cannot be made from outside.
    Then this criterion is not checked yet: it cannot be reached black box

  @AC_OFFB-2_AC7 @E101 @negative @OWASP-02
  Scenario Outline: The role check comes before the path and participant checks (D5 order)
    Given I am "notary1"
    And participant P does not exist
    When I invoke offboardParticipant with participantId "<id>"
    Then I receive a problem 403 "accessDenied"

    Examples:
      | id         |
      | not-a-uuid |
      | {P}        |

  @AC_OFFB-2_AC8 @D113 @E101 @negative @Q108 @NFR-08
  Scenario: A refused call raises the refused-call counter for its operation and status
    Given I read the refused-call counter for operation "offboardParticipant" and status "403"
    And I read the refused-call counter for operation "offboardParticipant" and status "401"
    And I am "other1"
    And participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive a problem 403 "accessDenied"
    And the refused-call counter for operation "offboardParticipant" and status "403" has grown
    When I invoke offboardParticipant for P without a token
    Then I receive a problem 401 "authenticationRequired"
    And the refused-call counter for operation "offboardParticipant" and status "401" has grown
