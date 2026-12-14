Feature: OFFB-7 A check that cannot be performed stops the off-boarding

  Background:
    Given I am "operator1"

  @AC_OFFB-7_AC1 @E107 @slow @negative
  Scenario: an agent that never answers: NOT_POSSIBLE after the time limits
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P does not answer
    When I off-board P
    Then the answer is 201
    And the answer arrives within 45 seconds
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC2 @negative
  Scenario: the Catalogue answers 503 on every try
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 503 for P
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"
    And the Catalogue was called 3 times for P

  @AC_OFFB-7_AC3 @negative
  Scenario: one agent reports contracts and the other cannot be resolved: no count
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And agent "b" of P has a host name that does not resolve
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"

  @AC_OFFB-7_AC5 @D126 @D147 @slow @negative
  Scenario: after five failed calls in a row the breaker is open and the agent is not called
    Given P is an ACTIVE consumer whose checks pass
    And the circuit breaker of agent "a" of P is opened by 5 failed calls in a row
    When I off-board P
    Then the answer is 201
    And the Contract Manager of agent "a" of P was not called
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount

  @D147 @D126 @AC_OFFB-7_AC5
  Scenario: one successful call resets the failure count of the breaker
    Given P is an ACTIVE consumer whose checks pass
    And the host of agent "a" of P is not used again in this run
    # a successful call first: the host may carry failures of an earlier scenario
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When off-boarding P fails 1 times in a row
    Given the Contract Manager of agent "a" of P answers 500
    When off-boarding P fails 4 times in a row
    Given the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When off-boarding P fails 1 times in a row
    Given the Contract Manager of agent "a" of P answers 500
    When off-boarding P fails 4 times in a row
    And I look only at the calls from now on
    And I off-board P
    Then the Contract Manager of agent "a" of P was called 1 time

  @D126 @D108 @AC_OFFB-7_AC5
  Scenario: 404 answers do not open the breaker
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 404
    When off-boarding P fails 6 times in a row
    And I look only at the calls from now on
    And I off-board P
    Then the Contract Manager of agent "a" of P was called 1 time
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount

  @AC_OFFB-7_AC6 @AC_OFFB-7_AC9 @negative
  Scenario Outline: the Contract Manager answers <code>: NOT_POSSIBLE after <calls> calls
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers <code>
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And the Contract Manager of agent "a" of P was called <calls> times

    Examples:
      | code | calls |
      | 500  | 1     |
      | 400  | 1     |
      | 401  | 1     |
      | 403  | 1     |
      | 404  | 1     |
      | 502  | 3     |
      | 503  | 3     |
      | 504  | 3     |

  @AC_OFFB-7_AC9 @E107
  Scenario: the retries wait 1 and then 2 seconds
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 503
    When I off-board P
    Then the retries of agent "a" of P waited about 1 and 2 seconds

  @AC_OFFB-7_AC7 @OWA-API10 @negative
  Scenario Outline: an answer that does not match the schema: <case>
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 with the body '<body>'
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"

    Examples:
      | case                | body                                                                   |
      | negotiations absent | {"agreements": 0, "countedAt": "2026-12-04T10:15:31Z"}                 |
      | negative count      | {"agreements": 0, "negotiations": -1, "countedAt": "2026-12-04T10:15:31Z"} |
      | not JSON            | <html>ok</html>                                                        |
      | empty object        | {}                                                                     |

  @AC_OFFB-7_AC8 @slow
  Scenario: one timeout, then an answer on the retry: PASSED
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P times out once and then reports 0 agreements and 0 negotiations
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount

  @AC_OFFB-7_AC10 @Q103 @D152 @slow @negative
  Scenario: nobody answers: parallel calls, checks end after 30 seconds
    Given P is an ACTIVE provider whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
    And the Contract Manager of agent "a" of P does not answer
    And the Contract Manager of agent "b" of P does not answer
    And the Catalogue does not answer for P
    When I look only at the calls from now on
    And I off-board P
    Then the answer is 201
    And the answer arrives within 40 seconds
    And the answer arrived after at least 29 seconds
    And the agents of P and the Catalogue got their first call within 2 seconds of my request
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC11 @D106 @negative
  Scenario: the Catalogue cannot translate the id (409): NOT_POSSIBLE, never PASSED
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue answers 409 for P
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"
    And participant.status is "ACTIVE"

  @AC_OFFB-7_AC13 @D119 @D135 @OWASP-11 @negative
  Scenario: an agent whose certificate is not a credential of P is not believed
    Given P is an ACTIVE consumer whose checks pass
    And agent "a" of P presents a certificate that is not one of the credentials of P
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome NOT_POSSIBLE and no activeCount
    And result is "STOPPED"

  @D135 @D119
  Scenario: the certificate may match any VALID agent credential of the participant
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider lists the agents of P
      | agent | latest credential |
      | a     | VALID             |
      | b     | VALID             |
    And the recorded credential ids of the agents "a" and "b" of P are swapped
    When I off-board P
    Then the answer is 201
    And the check ACTIVE_CONTRACTS has outcome PASSED and no activeCount
