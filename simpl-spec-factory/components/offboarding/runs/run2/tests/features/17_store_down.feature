Feature: The store of the service is unreachable (backend at STORE_DOWN_API_URL)

  @store-down @AC_OFFB-3_AC7 @negative @E108
  Scenario: Without the store the start entry cannot be written: 503, nothing is touched, the repeat later completes
    Given participant P is OFFBOARDING with roles CONSUMER
    And P has an agent whose latest credential is VALID
    And P holds 2 SUSPENDED credentials
    And Onboarding has recorded 1 Tier 1 user ids
    When operator1 off-boards P on the backend whose store is down
    Then the answer is a problem of type dependencyUnavailable with status 503
    And the Identity Provider stub received no credential change
    And the Identity Provider stub received no status change for P
    And no call went to Users and Roles at all
    And the Identity Provider stub shows P as OFFBOARDING
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED

  @store-down @AC_OFFB-3_AC7 @negative @E108
  Scenario: Without the store an ACTIVE participant stays ACTIVE and untouched
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P on the backend whose store is down
    Then the answer is a problem of type dependencyUnavailable with status 503
    And the Identity Provider stub received no credential change
    And the Identity Provider stub received no status change for P
    And the Identity Provider stub shows P as ACTIVE

  @store-down @AC_OFFB-11_AC10 @negative @E108
  Scenario: Reading an attempt without the store gives 503 dependencyUnavailable
    When operator1 reads an attempt on the backend whose store is down
    Then the answer is a problem of type dependencyUnavailable with status 503
