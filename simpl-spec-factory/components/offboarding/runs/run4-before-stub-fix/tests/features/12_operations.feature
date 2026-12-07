Feature: Health, metrics, tracing, restore and shutdown (Q104, Q107, Q108, NFR-07, NFR-08, MACH-08)
  The management port offers liveness, readiness and metrics. The slow scenarios at the end restart the backend.

  @MACH-08 @NFR-07 @Q107
  Scenario: The management port answers liveness
    When I read the management endpoint /health/liveness
    Then the management answer is 200

  @MACH-08 @NFR-07 @Q107
  Scenario: The management port answers readiness
    When I read the management endpoint /health/readiness
    Then the management answer is 200

  @NFR-08 @D139 @Q108
  Scenario: Metrics show requests per operation and attempts per result
    Given a consumer P that passes its check
    When I off-board P
    Then the attempt has result COMPLETED
    When I read the management endpoint /metrics
    Then the management answer is 200
    And the management answer contains "http_server_requests_seconds"
    And the management answer contains "offboarding_attempts_total"
    And the management answer has a sample "offboarding_attempts_total" with the label "result" equal to "COMPLETED" and a value above 0
    And the management answer has a sample "http_server_requests_seconds" with the label "operation" equal to "offboardParticipant" and a value above 0

  @NFR-08 @D139 @Q108 @Q107
  Scenario Outline: The jobs report runs, items and failures
    When I wait 6 seconds
    And I read the management endpoint /metrics
    Then the management answer contains "offboarding_job_runs_total"
    And the management answer has a job metric line for the job "<job>"

    Examples:
      | job      |
      | expiry   |
      | recovery |
      | relay    |
      | retention |

  @NFR-08 @D113 @D139
  Scenario: A refused call raises the refused-call counter
    Given I note the refused-call counter of the operation "offboardParticipant" with status 401
    And I send no token
    When I send POST /v1/participants/{NEWUUID}/offboardings with a valid reason
    Then the response status is 401
    And the refused-call counter of that operation and status has risen

  @NFR-08 @D127 @D139 @MSV-09
  Scenario: The correlation id and the trace id reach every neighbour call
    Given a consumer P that passes its check
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    And I listen for e-mail notices
    And I send the header "X-Correlation-Id" with value "corr-{RID}"
    And I send the header "traceparent" with value "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"
    When I off-board P
    Then the attempt has result COMPLETED
    And every Identity Provider call about P carries the header "X-Correlation-Id" with the value "corr-{RID}"
    And every Identity Provider call about P carries a traceparent with the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
    And the contract manager calls of P carry the trace id "4bf92f3577b34da6a3ce929d0e0e4736" in the header traceparent
    And the contract manager calls of P carry the header "X-Correlation-Id" with the value "corr-{RID}"
    And every Catalogue call about P carries the header "X-Correlation-Id" with the value "corr-{RID}"
    And every Onboarding call about P carries the header "X-Correlation-Id" with the value "corr-{RID}"
    And exactly one e-mail notice for the attempt is published within 30 seconds
    And the notice carries the Kafka header "correlationId" with the value "corr-{RID}"
    And the notice carries a Kafka header "traceparent" with the trace id "4bf92f3577b34da6a3ce929d0e0e4736"
    And the response header "X-Correlation-Id" equals "corr-{RID}"

  @NFR-08 @D127 @negative
  Scenario: A correlation id with forbidden characters is replaced by a generated UUID
    Given I send the header "X-Correlation-Id" with value "bad id with spaces!"
    When I send GET /v1/participants/{NEWUUID}/offboardings/{NEWUUID}
    Then the response header "X-Correlation-Id" is a generated UUID

  @D125 @Q104 @slow @restore
  Scenario: An attempt survives a dump, drop, restore and restart of the database
    Given a consumer P that passes its check
    And P holds the credentials "VALID"
    When I off-board P
    Then the attempt has result COMPLETED
    When I dump the database, drop and recreate it, and restore the dump
    And the backend has been restarted and is ready
    Then the attempt read again after the restore has the same body

  @D125 @Q107 @NFR-07 @slow @shutdown
  Scenario: SIGTERM ends the container within 20 seconds and the cut-off attempt gets an end entry
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P answers after 8000 milliseconds with 0 agreements and 0 negotiations
    When I start an off-boarding of P in the background as call A
    And I wait until the contract manager of P has received a call
    And the backend receives SIGTERM
    Then the backend container exits within 20 seconds
    When the backend has been restarted and is ready
    And the background call A has ended
    Then the attempt of background call A has an end entry after the restart
