Feature: OFFB-3 Off-boarding is refused for an unknown participant, an offboarded participant or the governance authority

  Background:
    Given I am "operator1"

  @AC_OFFB-3_AC1 @OFFB-3 @negative @BLG-err-problem
  Scenario: an unknown participant answers 404 and nothing is checked or recorded
    Given no participant P exists in the Identity Provider
    When I off-board P
    Then the answer is 404 with problem type "resourceNotFound"
    And no call was made to a neighbour or agent for P except reads of the participant
    And no attempt record of P is logged

  @AC_OFFB-3_AC2 @OFFB-3 @negative @D148
  Scenario: an offboarded participant answers 409 invalidState and nothing is called or written
    Given participant P has the status "OFFBOARDED"
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And no state-changing call was sent for P to any neighbour or agent
    And no PATCH was sent for P
    And no EmailNotification for P is published within 15 seconds
    And the Identity Provider shows P with status "OFFBOARDED"

  @AC_OFFB-3_AC3 @OFFB-3 @negative
  Scenario: the governance authority itself cannot be off-boarded
    Given participant G is the governance authority
    When I off-board G
    Then the answer is 409 with problem type "invalidState"
    And no Contract Manager was called for G
    And no PATCH was sent for G
    And the Identity Provider shows G with status "ACTIVE"

  @AC_OFFB-3_AC4 @OFFB-3 @negative @D153
  Scenario: a participant id that is not a UUID answers 400 and the Identity Provider is not called
    When I send "POST" to "/participants/not-a-uuid-{RID}/offboardings" with JSON '{"reason": "Participant asked to leave, case GA-2026-114."}'
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider stub holds no call for the path id "not-a-uuid-{RID}"

  @AC_OFFB-3_AC5 @OFFB-3 @negative @D121
  Scenario: an Accept header that allows neither JSON type answers 406 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And no state-changing call was sent for P to any neighbour or agent
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC6 @OFFB-3 @negative @D127 @D133 @slow
  Scenario: the Identity Provider cannot be reached when P is read: 503 and one log line with the correlation id
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider cannot be reached when the service reads P
    And the correlation id "corr-{RID}" is sent with my calls
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And the answer carries the correlation id I sent
    And no PATCH was sent for P
    And no attempt record of P is logged
    And the logs hold a line with my correlation id
    Given the Identity Provider can be reached again for P
    Then the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC7 @OFFB-3 @negative @store-down
  Scenario: the store is unavailable, so the start entry cannot be written: 503 and nothing is touched
    Given the calls go to the backend whose store is down
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no PATCH was sent for P
    And no PUT status was sent for P
    And no Users and Roles call was made for P
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC8 @OFFB-3 @negative @BLG-err-problem @BLG-err-sanit @OWA-API8
  Scenario: a refused call has the problem form and leaks nothing internal
    Given no participant P exists in the Identity Provider
    When I off-board P
    Then the answer is 404 with problem type "resourceNotFound"
    And the answer holds no internal host name

  @AC_OFFB-3_AC9 @OFFB-3 @negative @slow
  Scenario: the mark is refused with 503 and the participant is still ACTIVE: 503, nothing touched, no attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no PATCH was sent for P
    And no attempt record of P is logged
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC11 @OFFB-3 @slow
  Scenario: the mark times out but the Identity Provider made the change: the service goes on
    Given P is an ACTIVE consumer whose checks pass
    And the call that sets P to OFFBOARDING times out but the Identity Provider makes the change
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And participant.status is "OFFBOARDED"

  @AC_OFFB-3_AC12 @OFFB-3 @negative @D120 @OWA-API3
  Scenario Outline: a missing or invalid reason answers 400 and the Identity Provider is not called
    Given participant P is ACTIVE
    When I send "POST" to "/participants/{P}/offboardings" with JSON '<body>'
    Then the answer is 400 with problem type "invalidInput"
    And no call was made to the Identity Provider for P

    Examples:
      | body                                    |
      | {}                                      |
      | {"reason": "too short"}                 |
      | {"reason": "                         "} |
      | {"reason": "a long enough reason", "result": "COMPLETED"} |

  @AC_OFFB-3_AC12 @OFFB-3 @negative @NFR-04
  Scenario Outline: a reason of 19 or 2001 characters or only spaces is refused
    Given participant P is ACTIVE
    When I off-board P with a reason of <n> <kind>
    Then the answer is 400 with problem type "invalidInput"
    And no call was made to the Identity Provider for P

    Examples:
      | n    | kind       |
      | 19   | characters |
      | 2001 | characters |
      | 30   | spaces     |

  @AC_OFFB-3_AC12 @OFFB-3 @NFR-04
  Scenario Outline: the limits of the reason are accepted
    Given participant P is ACTIVE
    When I off-board P with a reason of <n> characters
    Then the answer is 201

    Examples:
      | n    |
      | 20   |
      | 2000 |

  @AC_OFFB-3_AC13 @OFFB-3 @negative @D120
  Scenario Outline: a body that is not sent as application/json answers 415 and nothing is called
    Given participant P is ACTIVE
    When I send "POST" to "/participants/{P}/offboardings" with content type "<ct>" and body '<body>'
    Then the answer is 415 with problem type "unsupportedMediaType"
    And no call was made to the Identity Provider for P

    Examples:
      | ct                     | body                                 |
      | text/plain             | {"reason": "a long enough reason ok"} |
      | application/xml        | <reason>a long enough reason ok</reason> |
      | multipart/form-data    | reason=a long enough reason ok       |

  @AC_OFFB-3_AC14 @OFFB-3 @negative @D120 @NFR-04 @Q103
  Scenario: a body above 16 KiB answers 413 and nothing is called
    Given participant P is ACTIVE
    When I send "POST" to "/participants/{P}/offboardings" with a body of 17000 bytes of JSON
    Then the answer is 413 with problem type "payloadTooLarge"
    And no call was made to the Identity Provider for P

  @AC_OFFB-3_AC16 @OFFB-3 @negative @D142 @D153 @BLG-err-problem
  Scenario Outline: a method the path does not declare answers 405 with an Allow header
    Given participant P is ACTIVE
    When I send "<method>" to "<path>"
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header lists "<allow>"
    And no state-changing call was sent for P to any neighbour or agent

    Examples:
      | method | path                                  | allow |
      | DELETE | /participants/{P}/offboardings        | POST  |
      | PUT    | /participants/{P}/offboardings        | POST  |
      | PATCH  | /participants/{P}/offboardings/3f2b6d3e-9a0c-4d8e-8f55-0f4b6f1c2a11  | GET   |
      | DELETE | /participants/{P}/forcedOffboardingRequests | GET,POST |
      | GET    | /participants/{P}/forcedOffboardingRequests/3f2b6d3e-9a0c-4d8e-8f55-0f4b6f1c2a11/confirmation | POST |
