Feature: Health and metrics on the management port
  Liveness, readiness and metrics on the management port (E5, D30, Q8).

  @D30 @E5 @BLG-hlth-res @MACH-08 @ARCH-35
  Scenario Outline: The management endpoint <path> answers 200
    Then the management endpoint "<path>" answers 200

    Examples:
      | path              |
      | /health/liveness  |
      | /health/readiness |
      | /metrics          |

  @Q8 @NFR-08 @ARCH-32 @MSV-07
  Scenario: Metrics carry request rate, errors and duration per operation
    Given "notary1" sends GET "/v1/participantTypes"
    And "notary1" sends GET "/v1/onboardingRequests/{UUID}"
    Then the metrics show request counts and durations for the API

  @D26 @negative @OWT-A05
  Scenario: The management endpoints are not served on the API port
    When "notary1" sends GET "/health/readiness"
    Then the response status is 404

  @wip @Q7 @NFR-07
  Scenario: Graceful shutdown finishes in-flight calls within 20 seconds
    # Needs control of the container lifecycle; checked in step 70.
    Then the management endpoint "/health/liveness" answers 200
