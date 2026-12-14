Feature: Behaviour that holds for every operation

  Background:
    Given I am "operator1"

  @D153 @D142 @negative
  Scenario: without a token the wrong method answers 401, not 405
    Given participant P is ACTIVE
    When I send "DELETE" to "/participants/{P}/offboardings" without a token
    Then the answer is 401 with problem type "authenticationRequired"

  @D153 @negative
  Scenario: without the role the wrong method answers 403, not 405
    Given participant P is ACTIVE
    And I am "notary1"
    When I send "DELETE" to "/participants/{P}/offboardings"
    Then the answer is 403 with problem type "accessDenied"

  @D153 @D142 @negative
  Scenario: a path that does not exist answers 404
    Given participant P is ACTIVE
    When I send "GET" to "/participants/{P}/somethingElse"
    Then the answer is 404 in the problem form

  @D153 @negative
  Scenario: the wrong method comes before the content type
    Given participant P is ACTIVE
    When "operator1" sends "PUT" to "/participants/{P}/offboardings" with the content type "text/plain" and the body 'x'
    Then the answer is 405 with problem type "methodNotAllowed"

  @D153 @negative
  Scenario: the content type comes before the path parameter
    When "operator1" sends "POST" to "/participants/not-a-uuid/offboardings" with the content type "text/plain" and the body 'x'
    Then the answer is 415 with problem type "unsupportedMediaType"

  @D143 @negative
  Scenario Outline: a states value that is not allowed gives 400: <query>
    Given participant P is ACTIVE
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?<query>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | query                       |
      | states=LAPSED               |
      | states=PENDING&states=BOGUS |
      | =PENDING                    |

  @D143 @negative
  Scenario Outline: a query string that cannot be parsed gives 400: <query>
    Given participant P is ACTIVE
    When I send the raw query "<query>" to the forced requests of P
    Then the raw answer is 400 invalidInput

    Examples:
      | query        |
      | states=%ZZ   |
      | states=%C3%28 |

  @D143
  Scenario: a query parameter the operation does not declare is ignored
    Given participant P is ACTIVE
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests?somethingElse=1"
    Then the answer is 200

  @D127 @NFR-08
  Scenario: a valid correlation id is returned
    Given participant P is ACTIVE
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests" with the header "X-Correlation-Id" set to "abc-{RID}"
    Then the answer carries the header X-Correlation-Id "abc-{RID}"

  @D127 @negative @OWASP-04
  Scenario Outline: a correlation id that is not allowed is replaced: <value>
    Given participant P is ACTIVE
    When I send "GET" to "/participants/{P}/forcedOffboardingRequests" with the header "X-Correlation-Id" set to "<value>"
    Then the answer carries a new UUID in the header X-Correlation-Id

    Examples:
      | value                                                                     |
      | has spaces and {RID}                                                      |
      | aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa |
      | under_score                                                               |

  @D127 @D139 @NFR-08 @docker
  Scenario: correlation id and trace context reach every neighbour and the log
    Given P is an ACTIVE provider whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P with the trace context of a new trace and the correlation id "trace-{RID}"
    Then result is "COMPLETED"
    And every call to a neighbour and an agent for P carries that correlation id and trace id
    And the attempt record log line of P holds correlationId, traceId and spanId

  @NFR-07 @E106
  Scenario Outline: health is reported on the management port: <path>
    Then the management endpoint "<path>" answers 200

    Examples:
      | path              |
      | /health/liveness  |
      | /health/readiness |

  @D139 @Q108 @NFR-08
  Scenario Outline: the metric <metric> is exposed with <label> <value>
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the metrics hold "<metric>" with the label "<label>" set to "<value>"

    Examples:
      | metric                        | label     | value               |
      | offboarding_attempts_total    | result    | COMPLETED           |
      | offboarding_job_runs_total    | job       | recovery            |
      | offboarding_job_runs_total    | job       | relay               |
      | offboarding_job_runs_total    | job       | expiry              |
      | http_server_requests_seconds  | operation | offboardParticipant |

  # The lock-test backend is stopped so that the relay of the main backend must send the notice.
  @D139 @Q108 @NFR-08 @docker @slow
  Scenario: the relay job counts the items it handled
    Given the lock-test backend is stopped for this scenario
    And P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then result is "COMPLETED"
    And reading the attempt shows notification SENT within 30 seconds
    And the metrics hold "offboarding_job_items_total" with the label "job" set to "relay"

  @D125 @D157 @Q104 @NFR-06 @E122 @docker @slow
  Scenario: an attempt survives dump, drop and restore of the database
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then result is "COMPLETED"
    And I note the answer as "A1"
    When the database is dumped, dropped, created again and restored from the dump
    And I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  @D125 @Q107 @NFR-07 @docker @slow
  Scenario: SIGTERM during an off-boarding: the service stops in time and the attempt gets its end entry
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 0 agreements and 0 negotiations after 6 seconds
    When I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And the backend is asked to stop with SIGTERM and exits within 20 seconds
    And the backend is started again and answers
    Then the attempt of P has an end entry within 160 seconds
