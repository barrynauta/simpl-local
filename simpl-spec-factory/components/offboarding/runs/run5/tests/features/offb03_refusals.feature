@OFFB-3
Feature: OFFB-3 The Offboarding service refuses an off-boarding that is not allowed or cannot start

  Background:
    Given I am "operator1"

  @AC_OFFB-3_AC1 @negative
  Scenario: an unknown participant gives 404 and no check is run
    Given participant Q does not exist
    When I off-board Q
    Then the answer is 404 with problem type "resourceNotFound"
    And the Offboarding service made no call for Q other than reading Q
    And no attempt record of Q is logged

  @AC_OFFB-3_AC2 @AC_OFFB-12_AC7 @D148 @negative
  Scenario: an OFFBOARDED participant gives 409 invalidState and nothing else is called
    Given participant P is OFFBOARDED
    And P has the agent "a" whose latest credential is REVOKED
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And the Offboarding service made no call for P other than reading P
    And no EmailNotification for P is published within 5 seconds
    And no attempt record of P is logged
    And the Identity Provider shows P with status "OFFBOARDED"

  @AC_OFFB-3_AC3 @negative
  Scenario: the governance authority itself cannot be offboarded
    Given P is an ACTIVE consumer whose checks pass
    And P is the governance authority
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And the Offboarding service made no call for P other than reading P
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC4 @D153 @negative
  Scenario: a participant id that is not a UUID gives 400 and the Identity Provider is not called
    When I off-board the participant id "not-a-uuid-{RID}"
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called with the id "not-a-uuid-{RID}"

  @AC_OFFB-3_AC5 @D121 @negative
  Scenario: an Accept header without JSON gives 406 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"
    And no state-changing call was made for P
    And no Contract Manager was called for P

  @AC_OFFB-3_AC6 @AC_OFFB-11_AC4 @D133 @negative
  Scenario: the Identity Provider cannot be reached on the participant read: 503 and nothing changes
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider cannot be reached when P is read
    And I send the header "X-Correlation-Id" with the value "offb-{RID}-ac6"
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no state-changing call was made for P
    And no attempt record of P is logged
    And a structured log line carries my correlation id, the participant id of P and the status 503

  @AC_OFFB-3_AC7 @store_down @negative
  Scenario: the store is unavailable: an ACTIVE participant gets 503 and nothing is touched
    Given P is an ACTIVE consumer whose checks pass
    And the calls go to the store-down backend
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no state-changing call was made for P
    And the Identity Provider shows P with status "ACTIVE"

  @AC_OFFB-3_AC7 @store_down @negative
  Scenario: the store is unavailable: an OFFBOARDING participant gets 503, and a repeat once the store is back completes
    Given Q is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to every revocation of Q
    And Q has an earlier attempt that ended INTERRUPTED
    Given the Identity Provider now accepts every revocation of Q
    And the calls go to the store-down backend
    When I look only at the calls from now on
    And I off-board Q
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no state-changing call was made for Q
    And the Identity Provider shows Q with status "OFFBOARDING"
    Given the calls go to the main backend
    When I off-board Q
    Then the answer is 201
    And result is "COMPLETED"

  @AC_OFFB-3_AC8 @AC_OFFB-11_AC17 @API-37 @API-45 @API-46 @API-47 @negative
  Scenario Outline: every refusal is a D4 problem without internals
    Given participant P is ACTIVE
    And I am "<user>"
    When I off-board the participant id "<pid>"
    Then the answer is <status> in the D4 problem form

    Examples:
      | user     | pid        | status |
      | notary1  | {P}        | 403    |
      | operator1| not-a-uuid | 400    |

  @AC_OFFB-3_AC9 @D134 @negative
  Scenario: the mark fails and reading back shows ACTIVE: 503, nothing changed, no attempt recorded
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no credential of P was touched
    And the Identity Provider shows P with status "ACTIVE"
    And no attempt record of P is logged

  @AC_OFFB-3_AC11 @D133
  Scenario: the mark times out but the Identity Provider made the change: the attempt goes on
    Given P is an ACTIVE consumer whose checks pass
    And the call that sets P to OFFBOARDING times out but the Identity Provider makes the change
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And a PATCH "REVOKED" was sent for the credentials "a" of P

  @AC_OFFB-3_AC12 @API-38 @Q103 @negative
  Scenario Outline: a missing, too short, too long or blank reason gives 400 and nothing is called
    Given participant P is ACTIVE
    When I off-board P with a reason of <n> <unit>
    Then the answer is 400 with problem type "invalidInput"
    And the Offboarding service made no call for P
    And no attempt record of P is logged

    Examples:
      | n    | unit       |
      | 19   | characters |
      | 2001 | characters |
      | 25   | spaces     |

  @AC_OFFB-3_AC12 @D120 @negative
  Scenario: a JSON body without reason gives 400
    Given participant P is ACTIVE
    When I off-board P with the JSON body
      """
      {"comment": "Participant asked to leave, case GA-2026-114."}
      """
    Then the answer is 400 with problem type "invalidInput"
    And the Offboarding service made no call for P

  @AC_OFFB-3_AC12
  Scenario Outline: a reason of exactly 20 or 2000 characters is accepted
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with a reason of <n> characters
    Then the answer is 201

    Examples:
      | n    |
      | 20   |
      | 2000 |

  @AC_OFFB-3_AC13 @D120 @negative
  Scenario Outline: a body not sent as application/json gives 415 and nothing is called
    Given participant P is ACTIVE
    When I off-board P with the content type "<ctype>" and the body
      """
      {"reason": "Participant asked to leave, case GA-2026-114."}
      """
    Then the answer is 415 with problem type "unsupportedMediaType"
    And the Offboarding service made no call for P
    And no attempt record of P is logged

    Examples:
      | ctype               |
      | text/plain          |
      | application/xml     |
      | multipart/form-data |

  @AC_OFFB-3_AC14 @Q103 @NFR-04 @negative
  Scenario: a body above 16 KiB gives 413 and nothing is called
    Given participant P is ACTIVE
    When I off-board P with a JSON body of 16500 bytes
    Then the answer is 413 with problem type "payloadTooLarge"
    And the Offboarding service made no call for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC15 @D134 @E123 @slow @negative
  Scenario: the mark fails and reading back fails: 503, and the recovery job closes the start entry as void
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 500 when P is set to OFFBOARDING and reading P back fails on every try
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given reading P back works again and shows ACTIVE
    When I wait 30 seconds
    Then no attempt record of P is logged
    When I off-board P
    Then the answer is not refused with "resourceInUse"

  @AC_OFFB-3_AC15 @D134 @E123 @slow
  Scenario: the mark fails and reading back fails, but P is OFFBOARDING: the recovery job closes the entry as recovered
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 500 when P is set to OFFBOARDING and reading P back fails on every try
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given reading P back works again and shows ACTIVE
    And the Identity Provider now shows P with status OFFBOARDING
    When I wait 30 seconds
    Then an attempt record of P with result "INTERRUPTED" and recovered true is logged

  @AC_OFFB-3_AC16 @D142 @D153 @API-12 @negative
  Scenario: an undeclared method gives 405 with Allow and nothing is recorded
    Given participant P is ACTIVE
    When I call DELETE "/v1/participants/{P}/offboardings"
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header lists "POST"
    And the Offboarding service made no call for P
    When I list the forced requests of P
    Then the list holds no forced request
