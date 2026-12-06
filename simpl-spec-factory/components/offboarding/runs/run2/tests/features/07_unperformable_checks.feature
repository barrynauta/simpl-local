Feature: A check that cannot be performed stops the off-boarding (OFFB-7)
  Any answer other than 200 with a valid body makes the check NOT_POSSIBLE. Only timeouts, connection failures and
  502, 503, 504 are retried: at most three calls, waiting 1 and 2 seconds.

  @AC_OFFB-7_AC1 @slow @D108
  Scenario: A Contract Manager that never answers makes the check NOT_POSSIBLE
    Given a consumer participant P that can be off-boarded
    And agent 1 does not answer within the timeout
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-7_AC2
  Scenario: A Catalogue that answers 503 on every try makes the check NOT_POSSIBLE
    Given participant P is ACTIVE with roles PROVIDER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And the Catalogue answers 503
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the Catalogue was called exactly 3 times
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-7_AC3
  Scenario: One agent with contracts and one that cannot be reached give NOT_POSSIBLE without a count
    Given participant P is ACTIVE with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P has an agent on a host that does not resolve
    And agent 1 reports 1 agreements and 0 negotiations
    And P holds 1 VALID credentials
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-7_AC5 @MSV-07 @slow @fault
  Scenario: With the circuit breaker open no call is made to the agent
    Given a consumer participant P that can be off-boarded
    And the circuit breaker of agent 1 is open
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And agent 1 was not called

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9
  Scenario: A 500 from the Contract Manager is not retried
    Given a consumer participant P that can be off-boarded
    And agent 1 answers with status 500
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And agent 1 was called exactly 1 times

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9
  Scenario Outline: A 502, 503 or 504 is retried twice, after 1 and 2 seconds
    Given a consumer participant P that can be off-boarded
    And agent 1 answers with status <code>
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And agent 1 was called exactly 3 times
    And the calls to agent 1 were spaced at least 1 and 2 seconds apart

    Examples:
      | code |
      | 502  |
      | 503  |
      | 504  |

  @AC_OFFB-7_AC7 @AC_OFFB-7_AC9
  Scenario Outline: A 4xx answer from the Contract Manager is not retried and the check is NOT_POSSIBLE
    Given a consumer participant P that can be off-boarded
    And agent 1 answers with status <code>
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And agent 1 was called exactly 1 times

    Examples:
      | code |
      | 401  |
      | 403  |

  @AC_OFFB-7_AC7 @OWA-API10
  Scenario: A 200 with a body that does not match the contract is a failed check
    Given a consumer participant P that can be off-boarded
    And agent 1 answers 200 with a body that is missing negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-7_AC7 @OWA-API10
  Scenario: A 200 with a negative count is a failed check
    Given a consumer participant P that can be off-boarded
    And agent 1 answers 200 with a negative count
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-7_AC8 @slow
  Scenario: A timeout on the first call and a good answer on the retry give PASSED
    Given a consumer participant P that can be off-boarded
    And agent 1 times out on the first call and then answers 0 agreements and 0 negotiations
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the check ACTIVE_CONTRACTS has outcome PASSED

  @AC_OFFB-7_AC10 @slow
  Scenario: Checks end after 30 seconds, run in parallel, and the answer comes within 60 seconds
    Given participant P is ACTIVE with roles PROVIDER and CONSUMER
    And P has an agent whose latest credential is VALID
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And agent 1 does not answer within the timeout
    And agent 2 does not answer within the timeout
    And the Catalogue does not answer within the timeout
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the first call to each agent and the Catalogue came within 2 seconds of the call
    And the call took at most 60 seconds
    And the call took at least 29 seconds
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-7_AC11 @D106
  Scenario: A Catalogue 409 for an id it cannot translate makes the check NOT_POSSIBLE
    Given participant P is ACTIVE with roles PROVIDER
    And P has an agent whose latest credential is VALID
    And P holds 1 VALID credentials
    And the Catalogue answers 409
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-7_AC13 @D119 @E112 @OWA-API10
  Scenario: An agent whose server certificate is not one of the participant's credentials is not believed
    Given a consumer participant P that can be off-boarded
    And agent 1 answers with the certificate of another participant
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the recorded attempt has participant status ACTIVE
