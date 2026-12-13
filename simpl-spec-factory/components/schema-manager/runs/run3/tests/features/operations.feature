Feature: Operational checks the environment cannot run yet
  These need a setting the build profile does not give. They stay @wip until the
  questions in COVERAGE.md are answered.

  @wip @NFR-07 @MACH-08 @D38
  Scenario: The service reports liveness and readiness
    # Question Q-ENV-1: no decision names the health path and the build profile gives no HEALTH_URL.
    Given I send no token
    When I GET "{HEALTH_URL}"
    Then the response status is 200

  @wip @D26 @OWASP-08
  Scenario: An expired token is refused
    # Question Q-ENV-2: the build profile has no test client with a short access-token lifespan.
    Given I send an expired token
    When I GET "/schemas"
    Then the response status is 401
