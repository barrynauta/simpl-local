# Generated from DOME-5.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-5 @P1
Feature: DOME-5 [API] Federation Manager removes the DOME discovery configuration
  As a Federation Manager,
  I want to stop DOME discovery for my data space,
  so that Consumers no longer search the DOME Marketplace.

  @AC_DOME-5_AC1 @main @DOME-R02 @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the discovery configuration has version 5
    When I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "5"
    Then I receive 204 No Content
    And GET /domeBridge/v1/discoveryConfiguration answers 404 Not Found

  @negative
  @AC_DOME-5_AC2 @main @DOME-R05 @searchDome
  Scenario: DOME-5 AC2 (main)
    Given the discovery configuration was removed
    And the Query Mapper Adapter calls with its service account
    When it sends POST /domeBridge/v1/searches with text translation
    Then it receives 409 Conflict with problem type urn:problem-type:simpl:domeBridge:discoveryNotEnabled
    And no call reaches DOME

  @D23 @negative
  @AC_DOME-5_AC3 @main @DOME-R02 @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the discovery configuration has version 5
    When I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "4"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
    And the configuration still exists

  @D23 @negative
  @AC_DOME-5_AC4 @corner @DOME-R02 @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And a discovery configuration exists
    When I send DELETE /domeBridge/v1/discoveryConfiguration without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @D23 @negative
  @AC_DOME-5_AC5 @corner @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And no discovery configuration exists
    When I send DELETE /domeBridge/v1/discoveryConfiguration with If-Match "1"
    Then I receive 404 Not Found

  @D23 @negative
  @AC_DOME-5_AC6 @corner @DOME-R23 @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC6 (corner)
    Given I am authenticated without the Federation Manager role
    And a discovery configuration exists
    When I send DELETE /domeBridge/v1/discoveryConfiguration with its current If-Match
    Then I receive 403 Forbidden
    And the configuration still exists

  @D23 @negative
  @AC_DOME-5_AC7 @corner @DOME-R23 @deleteDiscoveryConfiguration
  Scenario: DOME-5 AC7 (corner)
    Given discovery is enabled with environment sandbox
    And I send no bearer token
    When I send DELETE /domeBridge/v1/discoveryConfiguration
    Then I receive 401 Unauthorized
    And the configuration still exists
