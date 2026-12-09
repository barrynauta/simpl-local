@crosscutting
Feature: Health, metrics, tracing, store outage and dependency failures
  Decisions D30 (traceparent, health), D55 (database down), D56 (metrics), D23 and D17
  (a dependency that is slow or down), Q3, Q7 and Q8.

  # ---- health and metrics (D30, D56, NFR-07, MACH-08) ----------------------------------

  @D30 @NFR-07 @MACH-08 @BLG-hlth-res
  Scenario: Liveness answers on the management port
    When I read the health endpoint "/health/liveness"
    Then the response status is 200

  @D30 @NFR-07 @MACH-08 @BLG-hlth-res
  Scenario: Readiness answers on the management port while the database is up
    When I read the health endpoint "/health/readiness"
    Then the response status is 200

  @D30 @D55 @NFR-07 @MACH-08 @wip
  Scenario: Readiness fails when the database is unreachable
    # @wip: the build profile gives the store-down backend an API port (STORE_DOWN_API_URL)
    # but no management port, so its readiness cannot be read from outside.
    When I read the health endpoint "/health/readiness"
    Then the response status is 503

  @D56 @Q8 @NFR-08
  Scenario: Metrics are served in Prometheus text format
    Given notary1 sends GET "/v1/onboardingRequests"
    When I read the metrics endpoint
    Then the metrics are in Prometheus text format

  @Q8 @D56 @NFR-08
  Scenario: Metrics carry request duration per operation
    Given notary1 sends GET "/v1/onboardingRequests"
    When I read the metrics endpoint
    Then the metrics are in Prometheus text format
    # no decision fixes metric names: any duration metric with a per-operation label (SR-50)
    And the metrics text has a duration metric with a per-operation label

  # ---- tracing (D30) -------------------------------------------------------------------

  @D30 @BLG-trace-w3c @API-75
  Scenario: A traceparent header is accepted and not echoed
    Given the trace id "TRACE" is a new W3C trace id
    When notary1 sends GET "/v1/onboardingRequests" with header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01"
    Then the response status is 200
    And the response has no header "traceparent"

  @D30 @D29 @Q8
  Scenario: The trace id of the caller's traceparent is written in the business log line
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the trace id "TRACE" is a new W3C trace id
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01" and body
      """
      {"organization": "Org {RID} traced", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the business log has an event "onboarding_request_created" for "R1"
    And the log event field "traceId" is "{TRACE}"

  # ---- database down (D55), tagged @store-down: run with ./run.sh store-down -----------

  @D55 @D4 @ARCH-06 @store-down @negative
  Scenario Outline: With the store unreachable <user> gets 503 on <method> <path>
    When <user> calls the operation <method> "<path>"
    Then the response is a problem "dependencyUnavailable" with status 503

    Examples:
      | user       | method | path                                    |
      | notary1    | GET    | /v1/onboardingRequests                  |
      | notary1    | GET    | /v1/onboardingRequests/{uuid}           |
      | manager1   | GET    | /v1/onboardingProcedureTemplates        |
      | manager1   | GET    | /v1/mimeTypes                           |
      | manager1   | GET    | /v1/onboardingProcedureTemplates/{uuid} |
      | applicant1 | GET    | /v1/onboardingRequests                  |
      | notary1    | POST   | /v1/onboardingRequests/{uuid}/approve   |

  @D55 @D14 @store-down @negative
  Scenario: With the store unreachable creating a request answers 503, not 500
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} down", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503

  @D55 @D26 @ARCH-35 @store-down @negative
  Scenario: With the store unreachable a call without a token still answers 401
    When an anonymous caller sends GET "/v1/onboardingRequests"
    Then the response is a problem "authenticationRequired" with status 401

  # ---- a dependency slow or down (D23, D17) --------------------------------------------

  @D23 @D17 @MSV-07 @ARCH-06 @negative
  Scenario: The Identity Provider down: approve answers 503 and the request stays in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers status 503 to participant creation
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the request "R1" has status "IN_REVIEW"
    And the request "R1" field "participantId" is absent

  @D23 @D17 @Q3 @negative
  Scenario: The Identity Provider too slow: approve answers 504 and the request stays in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider does not answer participant creation within 7 seconds
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "dependencyTimeout" with status 504
    And the request "R1" has status "IN_REVIEW"

  @D23 @D17 @negative
  Scenario: The Identity Provider drops the connection: approve answers 503
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider drops the connection on participant creation
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the request "R1" has status "IN_REVIEW"

  @D23 @D17 @negative
  Scenario: The Security Attributes Provider down: the participant is deleted again and the request stays in review
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the stub journal is marked
    And the Security Attributes Provider answers status 503 to attribute assignment
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is one of 503, 504
    And the response is a problem
    And the request "R1" has status "IN_REVIEW"
    And the Identity Provider received a participant deletion

  @D23 @ARCH-35 @MSV-07
  Scenario: Operations that need no dependency keep working while the Identity Provider is down
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the Identity Provider answers status 503 to participant creation
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Rejected while the Identity Provider is down {RID}"}
      """
    Then the response status is 200
    And the request "R1" has status "REJECTED"

  @D23 @D14 @negative
  Scenario: Users and Roles down: creating a request answers 503 and nothing is stored
    Given a new user "fresh" without a Simpl role
    And a fresh onboarding procedure template "T" for "CONSUMER"
    And the Users and Roles service answers status 503
    When fresh sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} roles down", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503
    And no onboarding request with organisation "Org {RID} roles down" exists

  @D30 @D17 @BLG-trace-w3c @API-75
  Scenario: The trace id of a call is passed on to the Identity Provider
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And the trace id "TID" is a new W3C trace id
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve" with header "traceparent" set to "00-{TID}-0123456789abcdef-01"
    Then the response status is 200
    And the participant creation call for "R1" carried the trace id "TID"
