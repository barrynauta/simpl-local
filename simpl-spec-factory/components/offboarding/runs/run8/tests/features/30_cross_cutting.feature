Feature: Behaviour that rules and decisions set for every operation

  Background:
    Given I am "operator1"

  @D127 @NFR-08
  Scenario Outline: the correlation id is returned, or generated when the given one is not usable
    When I send "GET" to "/participants/{RAND}/forcedOffboardingRequests" with the header "X-Correlation-Id" set to "<sent>"
    Then the X-Correlation-Id of the answer <rule>

    Examples:
      | sent                                                                              | rule                 |
      | run-abc-123                                                                       | equals "run-abc-123" |
      | bad value!                                                                        | is a new UUID        |
      | aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa | is a new UUID        |

  @D127 @D139 @NFR-08
  Scenario: the correlation id and traceparent reach every neighbour and agent
    Given P is an ACTIVE provider whose checks pass
    When I off-board P
    Then every neighbour and agent call for P carries the correlation id of my call and a traceparent

  @D139 @Q108 @NFR-08
  Scenario: an incoming traceparent is continued on outgoing calls and in the log
    Given P is an ACTIVE provider whose checks pass
    When I off-board P with the header "traceparent" set to "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    Then the answer is 201
    And every neighbour and agent call for P carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
    And the attempt record log line of P has the fields traceId, spanId and correlationId, with trace id "4bf92f3577b34da6a3ce929d0e0e4736"

  @NFR-07 @E106
  Scenario: liveness and readiness
    Then the management endpoint "/health/liveness" answers 200
    And the management endpoint "/health/readiness" answers 200

  @NFR-08 @D139 @D144
  Scenario: metrics per operation, attempts and jobs
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the metrics hold "http_server_requests_seconds, offboarding_attempts_total, offboarding_job_runs_total"
    And a metric "http_server_requests_seconds" has the tags operation "offboardParticipant" and status "201"
    And a metric "offboarding_attempts_total" has the tag result "COMPLETED"
    And a metric "offboarding_job_runs_total" has the tag job with a job name

  @BLG-err-problem @BLG-err-sanit @D143 @negative
  Scenario Outline: malformed query strings and wrong values are 400, never 500
    Given P is an ACTIVE consumer whose checks pass
    When I send the raw GET "/participants/{P}/forcedOffboardingRequests?<query>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | query       |
      | states=NOPE |
      | states=%zz  |
      | states=%ff  |
      | =x          |

  @D143
  Scenario: an unknown query parameter is ignored
    Given P is an ACTIVE consumer whose checks pass
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?colour=blue"
    Then the answer is 200

  @D153 @BLG-err-problem @negative
  Scenario: a path that does not exist is 404 in the problem form
    When I send "GET" to "/no-such-path"
    Then the answer is 404 in the problem form

  @D125 @Q107 @NFR-07 @docker @slow
  Scenario: the service shuts down within 20 seconds and leaves nothing half written
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 5 seconds
    When I start the off-boarding of P in the background
    And I wait until the agent "a" of P has been called
    Then the main backend stops within 20 seconds of SIGTERM
    When the main backend is started again
    Then an attempt record of P with any result is logged within 90 seconds
