Feature: Health, metrics, limits and response form

  @MACH-08 @NFR-07 @E106 @D101
  Scenario Outline: The management port answers health and readiness
    Then the management endpoint <path> answers 200

    Examples:
      | path              |
      | /health/liveness  |
      | /health/readiness |

  @Q108 @D113 @E106
  Scenario: The metrics are Prometheus text with the refused-call counter
    Given a consumer participant P that can be off-boarded
    When notary1 off-boards P
    Then the answer is a problem of type accessDenied with status 403
    And the metrics list the counter offboarding_refused_requests_total with the labels operation and status

  @D113 @AC_OFFB-25_AC8 @negative
  Scenario: Refusals of the forced operations are counted too
    Given a consumer participant P that can be off-boarded
    When the refused-call counter for operation createForcedOffboardingRequest and status 403 is read
    And notary1 requests a forced off-boarding of P
    Then the answer is a problem of type accessDenied with status 403
    And the refused-call counter has increased by 1

  @API-36 @OWA-API8
  Scenario: A successful answer carries the content type application/json
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    Then the answer status is 201
    And the content type is application/json

  @NFR-04 @Q103
  Scenario: A body of exactly 16 KiB is not refused as too large
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a padded body of 16384 bytes
    Then the answer status is 201

  @D101 @API-46 @negative
  Scenario: A states value that is not allowed gives 400
    Given a consumer participant P that can be off-boarded
    When operator1 calls GET "/participants/{P}/forcedOffboardingRequests?states=BOGUS"
    Then the answer is a problem of type invalidInput with status 400

  @D101 @API-46 @negative
  Scenario: A refused call never carries a stack trace or internal host name
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with body {"reason": 5}
    Then the answer is a problem in the D4 form with status 400
