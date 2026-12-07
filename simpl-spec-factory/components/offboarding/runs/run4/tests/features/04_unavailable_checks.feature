Feature: Checks that cannot be performed (OFFB-7)
  A check that cannot be performed is NOT_POSSIBLE and counts as failed. Calls have a 10 second timeout, two retries after 1 and 2 seconds on 502, 503, 504 and timeouts, checks end after 30 seconds, the whole call after 60 seconds (A22, M6, D126).

  @AC_OFFB-7_AC1 @slow @D108
  Scenario: A contract manager that never answers makes the check NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P does not answer within the time limit
    When I off-board P
    Then the response status is 201
    And the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-7_AC2 @slow
  Scenario: A Catalogue that answers 503 on every try makes the check NOT_POSSIBLE
    Given a participant P that passes every check
    And the Catalogue answers 503 for P
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the Catalogue was called 3 times for P
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-7_AC3 @A2 @C3
  Scenario: An agent that cannot be reached makes the count incomplete
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 1 agreements and 0 negotiations
    And P has an agent "b" reporting 0 agreements and 0 negotiations
    And agent "b" of P has a host name that does not resolve
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the contract manager of agent "a" of P was called

  @AC_OFFB-7_AC5 @D126 @ARCH-34
  Scenario: A host whose circuit breaker is open is not called and the check is NOT_POSSIBLE
    Given a participant Q1 with roles "CONSUMER"
    And Q1 has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of Q1 answers 500
    When I off-board Q1
    Then the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    When I fail the same agent host for 4 more participants
    And a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And P uses the agent host of Q1 and Q1's host now answers 0 agreements and 0 negotiations
    And the circuit breaker of the host is still within its open period of 60 seconds
    And I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the contract manager of agent "a" of P was not called

  @AC_OFFB-7_AC5 @D126
  Scenario: Client errors of an agent do not open its circuit breaker
    Given a participant Q1 with roles "CONSUMER"
    And Q1 has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of Q1 answers 404
    When I off-board Q1
    And I fail the same agent host with status 404 for 4 more participants
    And a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And P uses the agent host of Q1 and Q1's host now answers 0 agreements and 0 negotiations
    And I off-board P
    Then the contract manager of agent "a" of P was called

  @AC_OFFB-7_AC6 @C7
  Scenario Outline: A contract manager that answers 500 or 504 makes the check NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P answers <code>
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

    Examples:
      | code |
      | 500  |
      | 504  |

  @AC_OFFB-7_AC7 @C5 @OWASP-10
  Scenario Outline: A refused or malformed answer of the contract manager makes the check NOT_POSSIBLE
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And <fault>
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

    Examples:
      | fault                                                                                |
      | the contract manager of agent "a" of P answers 401                                   |
      | the contract manager of agent "a" of P answers 403                                   |
      | the contract manager of agent "a" of P answers 200 with a body that has a missing negotiations member |
      | the contract manager of agent "a" of P answers 200 with a body that has a negative count |
      | the contract manager of agent "a" of P resets the connection                         |

  @AC_OFFB-7_AC8 @slow @A22
  Scenario: A timeout on the first call and an answer on the first retry gives PASSED
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P times out once and then reports 0 agreements and 0 negotiations
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome PASSED
    And the attempt has result COMPLETED
    And the contract manager of agent "a" of P was called 2 times

  @AC_OFFB-7_AC9 @A22 @slow
  Scenario Outline: A transient error is tried three times with waits of 1 and 2 seconds
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P answers <code>
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the agents of P were called exactly 3 times each, with waits of at least 1 and 2 seconds between the tries

    Examples:
      | code |
      | 502  |
      | 503  |
      | 504  |

  @AC_OFFB-7_AC9 @A22
  Scenario Outline: An answer that is not transient is called once
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P answers <code>
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the contract manager of agent "a" of P was called 1 times

    Examples:
      | code |
      | 500  |
      | 401  |
      | 403  |
      | 400  |

  @AC_OFFB-7_AC10 @Q103 @slow @A22
  Scenario: Checks end after 30 seconds, run in parallel, and the whole call ends within 60 seconds
    Given a participant P that passes every check
    And P has an agent "b" reporting 0 agreements and 0 negotiations
    And the contract manager of agent "a" of P does not answer within the time limit
    And the contract manager of agent "b" of P does not answer within the time limit
    And the Catalogue does not answer within the time limit for P
    When I off-board P
    Then the answer arrived between 28 and 60 seconds after the call
    And each of the agents and the Catalogue of P received its first call within 2 seconds of the call
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt has result STOPPED
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-7_AC11 @C5 @D106
  Scenario: A Catalogue that cannot map the participant gives NOT_POSSIBLE, never PASSED
    Given a participant P that passes every check
    And the Catalogue answers 409 invalidState for P
    When I off-board P
    Then the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE
    And the attempt has result STOPPED
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-7_AC13 @AD-25 @D135 @D119 @E112
  Scenario: An agent whose certificate is not a credential of the participant is not trusted
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And agent "a" of P answers with a certificate that is not a credential of P
    When I off-board P
    Then the attempt has result STOPPED
    And the attempt check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE

  @AC_OFFB-7_AC13 @D135 @D119 @E112
  Scenario: An agent certificate that matches any VALID credential of the participant is accepted
    Given a participant P with roles "CONSUMER"
    And P has an agent "a" reporting 0 agreements and 0 negotiations
    And P holds the credentials "VALID,VALID"
    When I off-board P
    Then the attempt check ACTIVE_CONTRACTS has outcome PASSED

  @AC_OFFB-7_AC9 @D133 @slow
  Scenario: Identity Provider reads are retried on 503
    Given a participant P that passes every check
    And the Identity Provider answers 503 when P is read
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider received 3 reads of P
