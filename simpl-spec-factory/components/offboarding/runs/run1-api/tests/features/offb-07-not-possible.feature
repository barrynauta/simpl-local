Feature: OFFB-7 A check that cannot be performed stops the off-boarding
  Time limits of the test stack (E107): 10 s per call, retries after 1 and 2 s for timeouts, connection failures and
  502, 503, 504; checks end after 30 s; the call ends after 60 s; breaker opens after 5 failures for 60 s.
  Failure answers use the shared agent hosts agent-q and agent-r; each such scenario first makes sure the agent's
  circuit breaker is closed, so earlier scenarios cannot change its outcome (harness step, ARCH-34, C28).

  Background:
    Given I am "operator1"

  @AC_OFFB-7_AC1 @E103 @E107 @slow @negative @MSV-07
  Scenario: An agent that never answers within 10 seconds, also on the two retries: NOT_POSSIBLE, STOPPED
    Given the circuit breaker for "agent-q.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-q.example" whose latest credential is VALID
    And the Contract Manager on "agent-q.example" answers "timeout"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And participant.status is ACTIVE
    And nothing was changed for P

  @AC_OFFB-7_AC2 @E102 @E107 @negative @OWA-API10
  Scenario: The Catalogue answers 503 on every try: NOT_POSSIBLE, STOPPED
    Given participant P is an ACTIVE provider whose checks pass
    And the Catalogue answers "503" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And participant.status is ACTIVE

  @AC_OFFB-7_AC3 @E103 @negative
  Scenario: One agent reports contracts and another cannot be reached: NOT_POSSIBLE without a count
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 0 negotiations
    And participant P has agent "agent-gone-{RID}.example" whose latest credential is VALID
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And the attempt result is STOPPED

  @AC_OFFB-7_AC4 @E103 @negative @SEC-10
  Scenario: The TLS handshake fails (server certificate not trusted): NOT_POSSIBLE
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-untrusted.example" whose latest credential is VALID
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED

  @AC_OFFB-7_AC5 @E103 @E107 @negative @MSV-07 @ARCH-34 @slow
  Scenario: With the circuit breaker of an agent open, that agent is not called and the check is NOT_POSSIBLE
    Given the circuit breaker for "agent-r.example" is closed
    And the circuit breaker for "agent-r.example" has been opened by 5 failed calls
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-r.example" whose latest credential is VALID
    And the Contract Manager on "agent-r.example" reports 0 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-r.example" was not called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-7_AC6 @E103 @negative @OWA-API10 @slow
  Scenario Outline: 500 (not retried) or 504 on every try: NOT_POSSIBLE
    Given the circuit breaker for "agent-q.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-q.example" whose latest credential is VALID
    And the Contract Manager on "agent-q.example" answers "<answer>"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the Contract Manager on "agent-q.example" was called <calls> times

    Examples:
      | answer | calls |
      | 500    | 1     |
      | 504    | 3     |

  @AC_OFFB-7_AC7 @E103 @negative @OWA-API10 @slow
  Scenario Outline: 401, 403 or a body that does not match ActiveContractSummary: NOT_POSSIBLE
    Given the circuit breaker for "agent-r.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-r.example" whose latest credential is VALID
    And the Contract Manager on "agent-r.example" answers "<answer>"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED

    Examples:
      | answer               |
      | 401                  |
      | 403                  |
      | missing-negotiations |
      | negative             |
      | malformed            |

  @AC_OFFB-7_AC8 @E103 @E107 @slow @ARCH-33
  Scenario: A timeout on the first call and 0 and 0 on the first retry: PASSED
    Given the circuit breaker for "agent-q.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-q.example" whose latest credential is VALID
    And the Contract Manager on "agent-q.example" answers "timeout, 0/0"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome PASSED
    And the Contract Manager on "agent-q.example" was called 2 times

  @AC_OFFB-7_AC9 @E103 @E107 @slow @negative @ARCH-33
  Scenario Outline: Retries: at most three calls, after waits of 1 and 2 seconds
    Given the circuit breaker for "agent-q.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-q.example" whose latest credential is VALID
    And the Contract Manager on "agent-q.example" answers "<answer>"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the Contract Manager on "agent-q.example" was called 3 times
    And the retries to "agent-q.example" came after waits of 1 and 2 seconds, each failed call taking <t> seconds

    Examples:
      | answer  | t  |
      | timeout | 10 |
      | 502     | 0  |
      | 503     | 0  |
      | 504     | 0  |

  @AC_OFFB-7_AC9 @E103 @negative @slow
  Scenario Outline: 500, 401, 403 or another 4xx is not retried
    Given the circuit breaker for "agent-r.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-r.example" whose latest credential is VALID
    And the Contract Manager on "agent-r.example" answers "<answer>"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the Contract Manager on "agent-r.example" was called 1 times

    Examples:
      | answer |
      | 500    |
      | 401    |
      | 403    |

  @AC_OFFB-7_AC9 @D108 @E103 @negative @slow
  Scenario: An agent with no answer set gives 404 (the D108 default): not retried, NOT_POSSIBLE
    Given the circuit breaker for "agent-r.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-r.example" whose latest credential is VALID
    And no answer is set for the Contract Manager on "agent-r.example"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And the Contract Manager on "agent-r.example" was called 1 times

  @AC_OFFB-7_AC10 @E103 @E107 @slow @negative @Q103
  Scenario: Nothing answers: the checks end after 30 s, targets are called in parallel, the answer comes within 60 s
    Given the circuit breaker for "agent-q.example" is closed
    And the circuit breaker for "agent-r.example" is closed
    And participant P is an ACTIVE provider whose checks pass
    And participant P has only agent "agent-q.example" whose latest credential is VALID
    And participant P has agent "agent-r.example" whose latest credential is VALID
    And the Contract Manager on "agent-q.example" answers "hang"
    And the Contract Manager on "agent-r.example" answers "hang"
    And the Catalogue answers "hang" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And I receive the answer within 60 seconds of my call
    And the answer came between 29 and 32 seconds after my call
    And each of "agent-q.example", "agent-r.example" and the Catalogue for P received its first call within 2 seconds of my call
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And participant.status is ACTIVE

  @AC_OFFB-7_AC11 @E102 @D106 @negative
  Scenario: The Catalogue answers 409 (no issuer id): NOT_POSSIBLE, never PASSED
    Given participant P is an ACTIVE provider whose checks pass
    And the Catalogue answers "409" for P
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED
    And participant.status is ACTIVE

  @AC_OFFB-7_AC12 @E103 @negative @OWASP-11 @OWA-API7
  Scenario: An agent host that resolves to a private address is not called: NOT_POSSIBLE
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-private.example" whose latest credential is VALID
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED

  @AC_OFFB-7_AC13 @E103 @D104 @negative @OWA-API7 @slow
  Scenario: The answering agent's certificate is not one of the participant's credentials: answer not used
    Given the circuit breaker for "agent-r.example" is closed
    And participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-r.example" whose server certificate is not one of its credentials
    And the Contract Manager on "agent-r.example" reports 0 agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt result is STOPPED

  @AC_OFFB-7_AC14 @E103 @negative @OWASP-11 @OWA-API7
  Scenario: An agent whose tier2Fqdn is not under an allowed suffix is not called: NOT_POSSIBLE
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has only agent "agent-{RID}.example.org" whose latest credential is VALID
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And no Contract Manager was called
