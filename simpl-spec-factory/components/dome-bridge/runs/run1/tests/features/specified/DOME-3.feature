# Generated from DOME-3.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-3 @P1
Feature: DOME-3 [API] Federation Manager views the DOME discovery configuration
  As a Federation Manager,
  I want to see the current DOME discovery configuration and its version,
  so that I know what is configured before I change it.

  @AC_DOME-3_AC1 @main @DOME-R02 @DOME-R09 @getDiscoveryConfiguration
  Scenario: DOME-3 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the discovery configuration for sandbox has version 3
    And the deployment sets no quick-search attributes
    When I send GET /domeBridge/v1/discoveryConfiguration
    Then I receive 200 OK with environment sandbox and version 3
    And the ETag header is "3"
    And quickSearchAttributes is name, description, category.name and productSpecification.name

  @negative @D2
  @AC_DOME-3_AC2 @main @DOME-R02 @getDiscoveryConfiguration
  Scenario: DOME-3 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And no discovery configuration exists
    When I send GET /domeBridge/v1/discoveryConfiguration
    Then I receive 404 Not Found

  @negative @D2
  @AC_DOME-3_AC3 @corner @DOME-R23 @getDiscoveryConfiguration
  Scenario: DOME-3 AC3 (corner)
    Given I send no bearer token
    When I send GET /domeBridge/v1/discoveryConfiguration
    Then I receive 401 Unauthorized

  @negative @D2
  @AC_DOME-3_AC4 @corner @DOME-R23 @getDiscoveryConfiguration
  Scenario: DOME-3 AC4 (corner)
    Given discovery is enabled with environment sandbox
    And I am authenticated without the Federation Manager role
    When I send GET /domeBridge/v1/discoveryConfiguration
    Then I receive 403 Forbidden with a problem body

  @E8 @needs_stack_hook @stack
  @AC_DOME-3_AC5 @corner @DOME-R09 @getDiscoveryConfiguration
  Scenario: DOME-3 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And discovery is enabled with environment sandbox
    And the deployment sets the quick-search attributes name and productSpecification.name
    When I send GET /domeBridge/v1/discoveryConfiguration
    Then I receive 200 OK
    And quickSearchAttributes is name and productSpecification.name and nothing else
