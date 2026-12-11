@store-down
Feature: A backend whose store cannot be reached (STORE_DOWN_API_URL)
  D37 places the internal-failure criteria in component tests with an injected store fault.
  The build profile also runs a second backend with an unreachable store; these scenarios check
  what is observable there: a 5xx Problem Details answer, never a success or a crash of the
  connection (API-44, ARCH-06). Run with ./run.sh store-down.

  @AC_SIMPL-20528_AC2 @D37 @API-44 @ARCH-06 @negative
  Scenario: Creating a schema when the store is unreachable gives 500
    Given I use the backend whose store is unreachable
    And I am "ga-admin"
    When I create the resource description schema "A" of resource type "Data"
    Then the response is a problem with status 500 and type "urn:problem-type:simpl:internalServerError"

  @AC_SIMPL-20534_AC2 @AC_SIMPL-13357_AC6 @AC_SIMPL-32807_AC9 @D37 @API-44 @negative
  Scenario: Creating a new version when the store is unreachable gives 500
    Given I use the backend whose store is unreachable
    And a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I create a new version of "A"
    Then the response is a problem with status 500 and type "urn:problem-type:simpl:internalServerError"

  @AC_SIMPL-20529_AC9 @D37 @API-44 @negative
  Scenario: Revoking when the store is unreachable gives 500
    Given I use the backend whose store is unreachable
    And a fresh name "A" for a resource description schema of resource type "Data"
    And I am "ga-admin"
    When I revoke "A"
    Then the response is a problem with status 500 and type "urn:problem-type:simpl:internalServerError"

  @D37 @API-44 @ARCH-06 @negative
  Scenario: Reading the list when the store is unreachable gives 500
    Given I use the backend whose store is unreachable
    And I am "ga-viewer"
    When I request the list of schemas
    Then the response is a problem with status 500 and type "urn:problem-type:simpl:internalServerError"

  @D26 @ARCH-35 @negative
  Scenario: Authentication is still enforced when the store is unreachable
    Given I use the backend whose store is unreachable
    And I send no token
    When I request the list of schemas
    Then the response status is 401
