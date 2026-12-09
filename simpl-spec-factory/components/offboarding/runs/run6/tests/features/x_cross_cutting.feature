Feature: Cross-cutting behaviour of the API: request order, methods, query, correlation id, Location, health, metrics, shutdown

  Background:
    Given I am "operator1"

  @D153 @NFR-API @negative
  Scenario Outline: a request is judged in the order token, role, path, method, media type, size, then input
    Given I am "<user>"
    When I send "<method>" to "<path>" with content type "<ctype>" and body '<body>'
    Then the answer is <code> in the problem form

    Examples:
      | user    | method | path                                                      | ctype      | body | code |
      | notary1 | POST   | /v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings | text/plain | x    | 403  |
      | operator1 | POST | /v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings | text/plain | x    | 415  |
      | operator1 | PUT  | /v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings | text/plain | x    | 405  |
      | operator1 | POST | /v1/unknown-path                                          | text/plain | x    | 404  |

  @D153 @negative
  Scenario: an undeclared method that the server does not know answers 405 with Allow
    When I send "PROPFIND" to "/v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings"
    Then the answer is 405 in the problem form
    And the Allow header lists "POST"

  @D153 @D142 @negative
  Scenario Outline: TRACE and other undeclared methods answer 405 like any other
    When I send "<method>" to "/v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings/10ad0000-0000-4000-8000-000000000002"
    Then the answer is 405 in the problem form
    And the Allow header lists "GET"

    Examples:
      | method  |
      | TRACE   |
      | DELETE  |
      | PATCH   |

  @D142 @negative
  Scenario: a path that does not exist answers 404, not 405
    When I send "GET" to "/v1/nothing-here"
    Then the answer is 404 in the problem form

  @D143 @negative
  Scenario Outline: a query string that cannot be parsed or has a wrong value answers 400, never 500
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/v1/participants/{P}/forcedOffboardingRequests<query>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | query              |
      | ?states=%ZZ        |
      | ?states=NOT_A_STATE |
      | ?=x                |

  @D143
  Scenario: a query parameter the operation does not declare is ignored
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/v1/participants/{P}/forcedOffboardingRequests?unknown=1"
    Then the answer is 200

  @D120 @D153 @negative
  Scenario: a body of 16 KiB plus one answers 413 after the media type is accepted
    Given P is an ACTIVE consumer whose checks pass
    When I send "POST" to "/v1/participants/{P}/offboardings" with a body of 16385 bytes of JSON
    Then the answer is 413 with problem type "payloadTooLarge"

  @D120 @negative
  Scenario: no body at all answers 400 naming the missing reason
    Given P is an ACTIVE consumer whose checks pass
    When I send "POST" to "/v1/participants/{P}/offboardings"
    Then the answer is 400 with problem type "invalidInput"

  @D127
  Scenario: a valid correlation id is returned unchanged
    Given P is an ACTIVE consumer whose checks pass
    And the correlation id "abc-123-DEF" is sent with my calls
    When I off-board P
    Then the answer carries the correlation id I sent
    And the logs hold a line with my correlation id

  @D127 @negative
  Scenario Outline: an invalid correlation id is replaced by a generated one
    Given P is an ACTIVE consumer whose checks pass
    And the correlation id "<cid>" is sent with my calls
    When I off-board P
    Then the answer carries a generated correlation id that is not "<cid>"

    Examples:
      | cid                                                                    |
      | has spaces and !                                                       |
      | 0123456789012345678901234567890123456789012345678901234567890123456789 |

  @D137
  Scenario: the Location header of an attempt is a path without scheme and host
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the Location header is a path to the attempt in the body

  @D144 @AC_OFFB-2_AC8
  Scenario: a refused call raises the refused-call counter for its operation and status
    Given I note the refused-call counter for the operation "offboardParticipant" and status "403"
    And I am "notary1"
    When I send "POST" to "/v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings" with JSON '{"reason": "A reason of more than twenty characters"}'
    Then the answer is 403
    And the refused-call counter for the operation "offboardParticipant" and status "403" has risen

  @NFR-OPS @Q107
  Scenario: the management port answers the health probes and serves metrics
    Then the management port answers 200 on "/health/liveness"
    And the management port answers 200 on "/health/readiness"
    And the management port serves the metrics in Prometheus text

  @Q107 @D125 @slow @docker
  Scenario: SIGTERM stops the service within 20 seconds while an attempt runs, and the attempt gets an end entry
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers 200 after a delay
    When I start the off-boarding of P in the background
    And I wait until the Contract Manager of agent "a" of P has received a call
    Then the container of the lock-test backend gets SIGTERM and stops within 20 seconds
    When the lock-test backend is started again
    Then the attempt of P has an end entry within 90 seconds
