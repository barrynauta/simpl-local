Feature: A check that cannot be performed stops the off-boarding (OFFB-7)
  Retries, time limits, the per-agent circuit breaker (D126) and the binding of the agent certificate (AD-25, D119).

  @AC_OFFB-7_AC1 @slow @negative @D108
  Scenario: An agent that never answers makes the contract check NOT_POSSIBLE after at most three calls
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" does not answer within the call time limit
    And participant "P" holds credentials "SUSPENDED"
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"
    And agent "A1" was called at most 3 times

  @AC_OFFB-7_AC2 @negative
  Scenario: A Catalogue that answers 503 on every try makes the resource check NOT_POSSIBLE
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And the Catalogue answers 503 for "P"
    When I off-board "P"
    Then the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"
    And the Catalogue was called 3 times for "P"

  @AC_OFFB-7_AC3 @negative
  Scenario: One agent with agreements and one that cannot be reached give NOT_POSSIBLE without a count
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And participant "P" has an agent "A2" with latest credential "VALID"
    And agent "A1" reports 1 agreements and 0 negotiations
    And agent "A2" resets the connection
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount
    And the attempt has result "STOPPED"

  @AC_OFFB-7_AC3 @negative
  Scenario: An agent whose host name does not resolve gives NOT_POSSIBLE
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And participant "P" has an agent "A2" with latest credential "VALID"
    And agent "A1" reports 1 agreements and 0 negotiations
    And agent "A2" has a host name that does not resolve
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_CONTRACTS" has no activeCount

  @AC_OFFB-7_AC5 @D126 @MSV-07 @negative
  Scenario: After five failures an agent is no longer called and the check is NOT_POSSIBLE
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID" and a host that only fails
    And agent "A1" answers with status 500
    When I off-board "P" 5 times
    Then agent "A1" was called 5 times
    When I off-board "P"
    Then agent "A1" was called 5 times
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt has result "STOPPED"

  @D126 @MSV-07
  Scenario Outline: A 4xx answer is not a breaker failure, the agent is still called on the sixth attempt
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID" and a host that only fails
    And agent "A1" answers with status <code>
    When I off-board "P" 6 times
    Then agent "A1" was called 6 times

    Examples:
      | code |
      | 401  |
      | 403  |
      | 404  |

  @AC_OFFB-7_AC6 @negative
  Scenario: An answer 500 is not retried
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers with status 500
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And agent "A1" was called 1 times

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @negative
  Scenario: An answer 504 on every try is retried twice with waits of 1 and 2 seconds
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers with status 504
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And agent "A1" was called 3 times
    And the calls to agent "A1" were separated by at least 0.9 and 1.9 seconds

  @AC_OFFB-7_AC9 @negative
  Scenario Outline: Answers 502 and 503 are retried, other 4xx answers are not
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers with status <code>
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And agent "A1" was called <calls> times

    Examples:
      | code | calls |
      | 502  | 3     |
      | 503  | 3     |
      | 401  | 1     |
      | 403  | 1     |

  @AC_OFFB-7_AC7 @negative @OWA-API10
  Scenario Outline: An answer that does not match the contract makes the check NOT_POSSIBLE
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" answers 200 with the body <body>
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"

    Examples:
      | body                                                                         |
      | {"agreements": 1, "countedAt": "2026-12-01T10:00:00Z"}                       |
      | {"agreements": -1, "negotiations": 0, "countedAt": "2026-12-01T10:00:00Z"}  |
      | {"agreements": "0", "negotiations": 0, "countedAt": "2026-12-01T10:00:00Z"}  |
      | []                                                                           |

  @AC_OFFB-7_AC8 @slow
  Scenario: A timeout on the first call followed by a good answer on the retry passes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" times out once and then reports 0 agreements and 0 negotiations
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "PASSED"
    And the attempt has result "COMPLETED"

  @AC_OFFB-7_AC10 @slow @negative @Q103
  Scenario: Agents and Catalogue that never answer: checks end at 30 seconds, the answer comes within 60, calls are parallel
    Given participant "P" exists with status "ACTIVE"
    And participant "P" has roles "PROVIDER,CONSUMER"
    And participant "P" has an agent "A1" with latest credential "VALID"
    And participant "P" has an agent "A2" with latest credential "VALID"
    And agent "A1" does not answer within the call time limit
    And agent "A2" does not answer within the call time limit
    And the Catalogue does not answer within the call time limit for "P"
    When I off-board "P"
    Then the answer took at least 28 seconds and at most 50 seconds
    And the first agent call came within 2 seconds of the call for every agent and the Catalogue of "P"
    And the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"

  @AC_OFFB-7_AC11 @negative @D106
  Scenario: A Catalogue 409 for an id it cannot translate gives NOT_POSSIBLE, never PASSED
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And the Catalogue answers 409 for "P"
    When I off-board "P"
    Then the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"
    And the Catalogue was called 1 times for "P"

  @AC_OFFB-7_AC13 @negative @D119 @OWASP-11
  Scenario: An agent whose certificate is not bound to the participant is not used
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" presents the certificate of another host
    When I off-board "P"
    Then the attempt check "ACTIVE_CONTRACTS" is "NOT_POSSIBLE"
    And the attempt shows result "STOPPED" and participant status "ACTIVE"
