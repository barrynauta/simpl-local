Feature: Observability and operations (D125, D127, D139, D140, D144, Q104, Q107, Q108)

  Background:
    Given I am "operator1"

  @D127 @Q108 @NFR-08
  Scenario: a valid correlation id is returned, sent to the Identity Provider, put on the notice and in the logs
    Given P is an ACTIVE consumer whose checks pass
    And I send the header "X-Correlation-Id" with the value "offb-{RID}-corr"
    When I off-board P
    Then the answer is 201
    And the response header "X-Correlation-Id" is "offb-{RID}-corr"
    And every call of the Offboarding service to the Identity Provider for P carries the header "X-Correlation-Id" with the value "offb-{RID}-corr"
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P carries the Kafka header "correlationId" as a valid correlation id
    And a structured log line with a correlation id is written for the call

  @D127 @negative
  Scenario Outline: an invalid correlation id is replaced by a generated UUID
    Given participant P is ACTIVE
    And I send the header "X-Correlation-Id" with the value "<value>"
    When I list the forced requests of P
    Then the answer is 200
    And the response header "X-Correlation-Id" is a UUID

    Examples:
      | value                                                                  |
      | has_underscore                                                         |
      | x123456789x123456789x123456789x123456789x123456789x123456789x1234       |

  @D127
  Scenario: without a correlation id the service generates one
    Given participant P is ACTIVE
    When I list the forced requests of P
    Then the answer is 200
    And the response header "X-Correlation-Id" is a UUID

  @D139 @Q108 @API-75
  Scenario: a given traceparent is continued on the neighbour calls and the notice carries a traceparent
    Given P is an ACTIVE consumer whose checks pass
    And I send the header "traceparent" with the value "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    When I off-board P
    Then the answer is 201
    And every call of the Offboarding service to the Identity Provider for P carries a traceparent with the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
    And exactly one EmailNotification for P is published within 30 seconds
    And the EmailNotification for P carries a valid traceparent header

  @D139 @D144 @Q108
  Scenario Outline: the management port exposes the decided metrics
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the management port exposes the metric "<name>" with the label "<label>"

    Examples:
      | name                                | label     |
      | http_server_requests_seconds        | operation |
      | offboarding_attempts_total          | result    |
      | offboarding_job_runs_total          | job       |
      | offboarding_job_items_total         | job       |
      | offboarding_job_failures_total      | job       |

  @D144 @negative
  Scenario: a refusal raises the refused-call counter that carries the reason
    Given I am not authenticated
    And participant P is ACTIVE
    When I note the refused-call counter for offboardParticipant and status 401
    And I off-board P
    Then the answer is 401 with problem type "authenticationRequired"
    And the refused-call counter for offboardParticipant and status 401 has grown by at least 1
    And the management port exposes the metric "offboarding_refused_requests_total" with the label "reason"

  @E123 @E106 @Q104 @MACH-08 @NFR-07
  Scenario Outline: the health endpoints answer on the management port
    Then the management path "<path>" answers 200

    Examples:
      | path              |
      | /health/liveness  |
      | /health/readiness |

  @D125 @Q104 @E122 @E115 @slow
  Scenario: an attempt survives a dump, drop and restore of the database
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And I note the answer as "A1"
    When the database is dumped, dropped, recreated and restored as the schema owner
    And the backend is killed
    And the backend is started again and answers
    And I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  @D125 @Q107 @NFR-07 @slow
  Scenario: SIGTERM during an attempt: the container exits within 20 seconds and the attempt gets an end entry
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P answers after 8 seconds with 0 agreements and 0 negotiations
    When I start the off-boarding of P in the background
    And I wait until agent "a" of P has been called
    And the backend gets SIGTERM
    Then the backend container exits within 20 seconds
    And the background off-boarding of P ends without an answer or with an answer
    When the backend is started again and answers
    Then the attempt of P has an end entry within 150 seconds
