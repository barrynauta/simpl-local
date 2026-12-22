# Generated from DOME-4.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-4 @P1
Feature: DOME-4 [API] Federation Manager changes the DOME environment of the discovery configuration
  As a Federation Manager,
  I want to point DOME discovery to another declared DOME environment,
  so that the data space searches the DOME environment it needs.

  @E4
  @AC_DOME-4_AC1 @main @DOME-R02 @putDiscoveryConfiguration
  Scenario: DOME-4 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the discovery configuration for sandbox has version 2
    And the deployment declares the DOME environment production
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment production and If-Match "2"
    Then I receive 200 OK with environment production and version 3
    And the ETag header is "3"
    And a later search goes to the base URL declared for production

  @D23 @negative
  @AC_DOME-4_AC2 @main @DOME-R02 @putDiscoveryConfiguration
  Scenario: DOME-4 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the discovery configuration has version 2
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment production and If-Match "1"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
    And the configuration still has version 2 and its former environment

  @D23 @negative
  @AC_DOME-4_AC3 @corner @DOME-R02 @A2 @putDiscoveryConfiguration
  Scenario: DOME-4 AC3 (corner)
    Given I am authenticated with the Federation Manager role
    And a discovery configuration exists
    When I send PUT /domeBridge/v1/discoveryConfiguration without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @D23 @negative
  @AC_DOME-4_AC4 @corner @DOME-R02 @putDiscoveryConfiguration
  Scenario: DOME-4 AC4 (corner)
    Given two Federation Managers both read the configuration at version 2
    When both send PUT /domeBridge/v1/discoveryConfiguration with If-Match "2" at the same moment
    Then exactly one receives 200 OK and the other receives 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
