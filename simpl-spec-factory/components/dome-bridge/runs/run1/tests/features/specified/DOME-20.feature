# Generated from DOME-20.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-20 @P2
Feature: DOME-20 [UI] Federation Manager manages the DOME discovery configuration on screen
  As a Federation Manager,
  I want to enable, view, change and remove DOME discovery on the Governance Authority screens,
  so that I can configure the DOME search scope without calling the API.

  @wip @ui @manual
  @AC_DOME-20_AC1 @main @DOME-R01 @listDomeEnvironments @putDiscoveryConfiguration
  Scenario: DOME-20 AC1 (main)
    Given I am signed in with the Federation Manager role
    And no discovery configuration exists
    And the deployment declares the DOME environment sandbox
    When I choose sandbox and enable DOME discovery
    Then the screen shows the configuration with environment sandbox

  @wip @ui @manual
  @AC_DOME-20_AC2 @main @DOME-R02 @getDiscoveryConfiguration
  Scenario: DOME-20 AC2 (main)
    Given I am signed in with the Federation Manager role
    And discovery is enabled with environment sandbox
    When I open the discovery configuration screen
    Then I see environment sandbox and the quick-search attributes

  @wip @ui @manual
  @AC_DOME-20_AC3 @main @DOME-R02 @putDiscoveryConfiguration
  Scenario: DOME-20 AC3 (main)
    Given I am signed in with the Federation Manager role
    And discovery is enabled with environment sandbox
    And the deployment declares the DOME environment production
    When I change the environment to production
    Then the screen shows environment production

  @wip @ui @manual
  @AC_DOME-20_AC4 @main @DOME-R02 @deleteDiscoveryConfiguration
  Scenario: DOME-20 AC4 (main)
    Given I am signed in with the Federation Manager role
    And discovery is enabled
    When I remove the configuration
    Then the screen shows that DOME discovery is not enabled

  @wip @ui @manual
  @AC_DOME-20_AC5 @corner @DOME-R02 @putDiscoveryConfiguration
  Scenario: DOME-20 AC5 (corner)
    Given I am signed in with the Federation Manager role
    And the configuration was changed by someone else since I opened the screen
    When I save my change
    Then I see the version conflict notice
    And the screen shows the current configuration

  @wip @ui @manual
  @AC_DOME-20_AC6 @corner @DOME-R01 @putDiscoveryConfiguration
  Scenario: DOME-20 AC6 (corner)
    Given I am signed in with the Federation Manager role
    And the DOME search schema cannot be loaded
    When I enable DOME discovery
    Then I see the schema error notice
    And the screen shows that DOME discovery is not enabled
