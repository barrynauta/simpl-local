Feature: Health and readiness, and behaviour when the store is down
  Health follows upstream's Spring actuator on the backend port (D30, E5). The store-down mode runs against a second
  backend whose database is unreachable (STORE_DOWN_API_URL, direct, no gateway).

  @D30 @NFR-07 @MACH-08
  Scenario: The main backend reports ready
    Then the main backend reports ready

  @D30 @NFR-07 @MACH-08 @store_down
  Scenario: A backend without its store reports not ready
    Then the store-down backend reports not ready

  @D4 @API-44 @BLG-err-sanit @ARCH-35 @store_down @negative
  Scenario: A call that needs the store answers 5xx with a problem that shows no internals
    When notary1 sends GET "/v1/onboardingRequests" to the store-down backend
    Then the response status is one of 500, 503
    And the response is a Simpl problem
    And the response shows no internal details

  @D4 @API-44 @store_down @negative
  Scenario: Creating a request without a store answers 5xx with a problem
    When applicant1 sends POST "/tier1/v2/onboardingRequests" to the store-down backend with body:
      """
      {"organization": "Org SD {RID}", "contactEmail": "sd-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{UNKNOWN}"}}
      """
    Then the response status is one of 500, 503
    And the response shows no internal details

  @ARCH-35 @D36 @store_down
  Scenario: The version endpoint does not need the store
    When manager1 sends GET "/v1/info/version" to the store-down backend
    Then the response status is 200

  @AC_SIMPL-23296_AC3 @wip
  Scenario: The user session data answers 500 when a backend dependency fails
    # Not runnable: GET /tier1/v2/user is answered from the token; the stack offers no way to make a dependency of
    # this operation fail (E6). Question in COVERAGE.md.
    Given the component fails internally while reading the user session data
    When applicant1 sends GET "/tier1/v2/user"
    Then the response status is 500
