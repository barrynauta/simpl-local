Feature: OFFB-3 Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority
  Order of the checks (D5, m18): token, role, body (415, 413, 400), participant read (404, 409 invalidState), lock.
  "No attempt is recorded" is checked through the stub journals (no status change, no credential change): the API
  has no list of attempts (S7), and getOffboarding needs an id that a refused call never gives.

  Background:
    Given I am "operator1"
    And the circuit breaker for "agent-a.example" is closed

  @AC_OFFB-3_AC1 @D103 @negative @BLG-err-problem @API-12
  Scenario: An unknown participant gives 404 resourceNotFound
    Given participant P does not exist
    When I invoke offboardParticipant for P
    Then I receive a problem 404 "resourceNotFound"
    And no check was run for P
    And nothing was changed for P

  @AC_OFFB-3_AC2 @AC_OFFB-12_AC7 @D103 @E105 @negative @BLG-err-problem
  Scenario: An offboarded participant gives 409 invalidState and nothing is called
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has status OFFBOARDED
    When I invoke offboardParticipant for P
    Then I receive a problem 409 "invalidState"
    And nothing was checked or changed for P
    And no EmailNotification for P is published

  @AC_OFFB-3_AC3 @D103 @negative @BLG-err-problem
  Scenario: The governance authority gives 409 invalidState
    Given participant G is an ACTIVE provider and consumer whose checks pass
    And participant G has isAuthority true
    When I invoke offboardParticipant for G
    Then I receive a problem 409 "invalidState"
    And no check was run for G
    And nothing was changed for G

  @AC_OFFB-3_AC4 @negative @BLG-err-problem @API-44
  Scenario: A participantId that is not a UUID gives 400 invalidInput without a call to the Identity Provider
    When I invoke offboardParticipant with participantId "not-a-uuid-{RID}"
    Then I receive a problem 400 "invalidInput"
    And the Offboarding service made no call to the Identity Provider, the Catalogue, any Contract Manager or Users and Roles

  @AC_OFFB-3_AC5 @negative @BLG-err-problem @API-37
  Scenario: An Accept header without JSON gives 406 notAcceptable
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with Accept "text/html"
    Then I receive status 406
    And the problem type matches "urn:problem-type:simpl:offboarding:notAcceptable"
    And nothing was checked or changed for P

  @AC_OFFB-3_AC6 @D103 @negative @BLG-err-problem @Q108 @NFR-08
  Scenario: The Identity Provider cannot be reached on the participant read: 503 dependencyUnavailable
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "unreachable" to the read of P
    When I invoke offboardParticipant for P
    Then I receive a problem 503 "dependencyUnavailable"
    And nothing was checked or changed for P
    And a structured log line written during the call holds a correlation id

  @AC_OFFB-3_AC7 @E108 @negative @store-down @BLG-err-problem
  Scenario: The store is unavailable: 503 for an ACTIVE participant whose checks pass, nothing changes
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P on the backend without its store
    Then I receive a problem 503 "dependencyUnavailable"
    And nothing was changed for P

  @AC_OFFB-3_AC7 @E108 @negative @store-down @BLG-err-problem
  Scenario: The store is unavailable: 503 for a participant in OFFBOARDING; the repeat completes once the store is back
    Given participant Q is an ACTIVE consumer whose checks pass
    And participant Q has status OFFBOARDING
    When I invoke offboardParticipant for Q on the backend without its store
    Then I receive a problem 503 "dependencyUnavailable"
    And nothing was changed for Q
    When I invoke offboardParticipant for Q
    Then I receive status 201
    And the attempt result is COMPLETED

  @AC_OFFB-3_AC8 @negative @BLG-err-problem @BLG-err-sanit @API-46 @API-47 @OWA-API8
  Scenario Outline: Every refused call answers a problem with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has status <status>
    And I am "<user>"
    When I invoke offboardParticipant for P
    Then I receive a problem <code> "<type>"
    And the error answer has no stack trace or internal host name

    Examples:
      | user      | status     | code | type          |
      | notary1   | ACTIVE     | 403  | accessDenied  |
      | operator1 | OFFBOARDED | 409  | invalidState  |

  @AC_OFFB-3_AC9 @D103 @negative @BLG-err-problem
  Scenario: Setting OFFBOARDING fails and the status read back is ACTIVE: 503 and no attempt
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "503" when P is set to OFFBOARDING
    When I invoke offboardParticipant for P
    Then I receive a problem 503 "dependencyUnavailable"
    And no credential of P was changed
    And the Identity Provider received no status change OFFBOARDED for P

  @AC_OFFB-3_AC10 @negative @wip
  Scenario: An unexpected error before the Offboarding mark gives 500 internalError
    # Not testable from outside: no decided input makes the service fail unexpectedly, and E108 has no switch for it.
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive a problem 500 "internalError"

  @AC_OFFB-3_AC11 @D103 @E107 @slow
  Scenario: The call that sets OFFBOARDING times out but the change was made: the service reads back and goes on
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 1 VALID credentials
    And the Identity Provider answers "slow-applied" when P is set to OFFBOARDING
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the answer member "participant.status" is "OFFBOARDED"
    And 1 credentials of P were set to REVOKED
    And the Identity Provider received a read of P after the first status change OFFBOARDING and before the first change of a credential

  @AC_OFFB-3_AC12 @D103 @negative @BLG-err-problem @Q103 @NFR-04
  Scenario Outline: A missing or invalid reason gives 400 invalidInput before the Identity Provider is called
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P <variant>
    Then I receive a problem 400 "invalidInput"
    And the Identity Provider was not called for P
    And nothing was checked or changed for P

    Examples:
      | variant                        |
      | without reason                 |
      | with a reason of 19 characters |
      | with a reason of 2001 characters |
      | with a reason of spaces only   |
      | with a JSON null body          |

  @AC_OFFB-3_AC12 @D103
  Scenario Outline: A reason at the bounds is accepted
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with a reason of <n> characters
    Then I receive status 201

    Examples:
      | n    |
      | 20   |
      | 2000 |

  @AC_OFFB-3_AC13 @D103 @negative @BLG-err-problem @API-38
  Scenario Outline: A body not sent as application/json gives 415 unsupportedMediaType
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with content type "<ctype>"
    Then I receive a problem 415 "unsupportedMediaType"
    And the Identity Provider was not called for P

    Examples:
      | ctype                             |
      | text/plain                        |
      | application/x-www-form-urlencoded |

  @AC_OFFB-3_AC14 @Q103 @D103 @negative @BLG-err-problem @NFR-04
  Scenario: A body over 16 KiB gives 413 payloadTooLarge
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P with a body of 17000 bytes
    Then I receive a problem 413 "payloadTooLarge"
    And the Identity Provider was not called for P
