Feature: OFFB-3 Off-boarding is refused without checking or changing anything

  Background:
    Given I am "operator1"

  @AC_OFFB-3_AC1 @AC_OFFB-3_AC8 @negative
  Scenario: an unknown participant gives 404
    Given no participant P exists
    When I off-board P
    Then the answer is 404 with problem type "resourceNotFound"
    And no neighbour besides the participant read was called for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC2 @AC_OFFB-3_AC8 @AC_OFFB-12_AC7 @D148 @negative
  Scenario: an OFFBOARDED participant gives 409 invalidState and nothing else is called
    Given participant P has status OFFBOARDED
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And no neighbour besides the participant read was called for P
    And no attempt record of P is logged
    And no EmailNotification for P is published within 5 seconds

  @AC_OFFB-3_AC3 @AC_OFFB-3_AC8 @negative
  Scenario: the governance authority cannot be off-boarded
    Given participant G is the governance authority
    When I off-board G
    Then the answer is 409 with problem type "invalidState"
    And no neighbour besides the participant read was called for G
    And the Identity Provider shows G with status ACTIVE

  @AC_OFFB-3_AC4 @AC_OFFB-3_AC8 @negative
  Scenario: a participant id that is not a UUID gives 400 and the Identity Provider is not called
    When "operator1" calls offboardParticipant for the participant id "abc-123"
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called with the participant id "abc-123"

  @AC_OFFB-3_AC5 @AC_OFFB-3_AC8 @D121 @negative
  Scenario: an Accept header without JSON gives 406 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And no call that changes anything was sent for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC6 @AC_OFFB-3_AC8 @D133 @negative
  Scenario: the participant cannot be read: 503 and one log line
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to every read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And the Identity Provider read of P was tried 3 times
    And no call that changes anything was sent for P
    And no attempt record of P is logged
    And one log line holds the correlation id, the participant id of P, the status 503 and the caller's user id

  @AC_OFFB-9_AC13 @negative
  Scenario Outline: the Identity Provider refuses the read of the participant with <code> before the mark: 503
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers <code> to every read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no call that changes anything was sent for P

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-3_AC7 @store-down @negative
  Scenario: the store is down: 503 for an ACTIVE participant and nothing is touched
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no call that changes anything was sent for P

  @AC_OFFB-3_AC7 @store-down @negative
  Scenario: the store is down: a participant in OFFBOARDING is not touched, and the repeat completes once it is back
    Given Q is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the revocation of credential "a" of Q
    And the calls go to the main backend
    When I off-board Q
    Then result is "INTERRUPTED"
    Given the Identity Provider now accepts every revocation of Q
    And the calls go to the store-down backend
    When I look only at the calls from now on
    And I off-board Q
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no call that changes anything was sent for Q
    Given the calls go to the main backend
    When I off-board Q
    Then the answer is 201
    And result is "COMPLETED"

  @AC_OFFB-3_AC9 @AC_OFFB-3_AC8 @D133 @negative @OWA-API10
  Scenario: the mark answers 503 and the participant is still ACTIVE: 503 and no attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And PUT status OFFBOARDING was tried 3 times for P
    And no credential of P was changed
    And the Identity Provider shows P with status ACTIVE
    And no attempt record of P is logged

  @AC_OFFB-3_AC11 @D133 @slow
  Scenario: the mark times out but was made: the off-boarding goes on
    Given P is an ACTIVE consumer whose checks pass
    And the call that sets P to OFFBOARDING times out although the Identity Provider makes the change
    When I off-board P
    Then the answer is 201
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @AC_OFFB-3_AC12 @AC_OFFB-3_AC8 @D120 @negative @OWA-API4
  Scenario Outline: an invalid body gives 400 and the Identity Provider is not called: <body>
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with the body '<body>'
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

    Examples:
      | body                                                                      |
      | {}                                                                        |
      | null                                                                      |
      | {"reason": null}                                                          |
      | {"reason": "too short"}                                                   |
      | {"reason": 12345678901234567890123}                                       |
      | not json at all                                                           |
      | []                                                                        |

  @AC_OFFB-3_AC12 @D120 @negative @OWA-API3
  Scenario: a member the schema does not declare is refused
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with the body '{"reason": "Participant asked to leave, case GA-2026-114.", "requestedBy": "someone"}'
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P

  @AC_OFFB-3_AC12 @negative @OWA-API4
  Scenario Outline: a reason of <length> characters is refused
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with a reason of <length> characters
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P

    Examples:
      | length |
      | 19     |
      | 2001   |

  @AC_OFFB-3_AC12 @negative
  Scenario: a reason of spaces only is refused
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with a reason of 40 spaces
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P

  @AC_OFFB-3_AC12 @AC_OFFB-11_AC1 @OWA-API4
  Scenario Outline: a reason of <length> characters is accepted and kept
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with a reason of <length> characters
    Then the answer is 201
    And reason is the reason I sent

    Examples:
      | length |
      | 20     |
      | 2000   |

  @D120 @AC_OFFB-3_AC12 @negative
  Scenario: no body at all gives 400, also without a content type
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with no body
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P

  @AC_OFFB-3_AC13 @AC_OFFB-3_AC8 @D120 @negative
  Scenario Outline: a body that is not application/json gives 415: <type>
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with a valid reason as content type "<type>"
    Then the answer is 415 with problem type "unsupportedMediaType"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

    Examples:
      | type                |
      | text/plain          |
      | application/xml     |
      | multipart/form-data |

  @AC_OFFB-3_AC14 @AC_OFFB-3_AC8 @D120 @OWA-API4 @NFR-04 @negative
  Scenario: a body above 16 KiB gives 413
    Given P is an ACTIVE consumer whose checks pass
    When I send an off-boarding of P with a body of 17000 bytes
    Then the answer is 413 with problem type "payloadTooLarge"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC16 @D142 @D153 @negative
  Scenario Outline: <method> on <path> is not allowed
    Given P is an ACTIVE consumer whose checks pass
    When I send "<method>" to "<path>"
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header names "<allow>"
    And no neighbour was called for P

    Examples:
      | method   | path                                                                                          | allow     |
      | DELETE   | /participants/{P}/offboardings                                                                | POST      |
      | GET      | /participants/{P}/offboardings                                                                | POST      |
      | PUT      | /participants/{P}/offboardings/3f1e2d4c-5b6a-4789-8a0b-1c2d3e4f5a6b                           | GET       |
      | DELETE   | /participants/{P}/forcedOffboardingRequests                                                   | GET, POST |
      | GET      | /participants/{P}/forcedOffboardingRequests/3f1e2d4c-5b6a-4789-8a0b-1c2d3e4f5a6b/confirmation | POST      |
      | PATCH    | /participants/{P}/forcedOffboardingRequests/3f1e2d4c-5b6a-4789-8a0b-1c2d3e4f5a6b/cancellation | POST      |
      | TRACE    | /participants/{P}/offboardings                                                                | POST      |
      | PROPFIND | /participants/{P}/offboardings                                                                | POST      |
