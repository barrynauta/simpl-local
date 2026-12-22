# Generated from DOME-23.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-23 @P2
Feature: DOME-23 [UI] Federation Manager deactivates the DOME onboarding on screen
  As a Federation Manager,
  I want to deactivate the onboarding on the Governance Authority screens and see the result,
  so that I know whether every offering is withdrawn and what is left to do.

  @wip @ui @manual
  @AC_DOME-23_AC1 @main @DOME-R17 @deactivateOnboarding
  Scenario: DOME-23 AC1 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state CONNECTED
    When I deactivate the onboarding and confirm
    Then the screen shows the state deactivating

  @wip @ui @manual
  @AC_DOME-23_AC2 @main @DOME-R17 @getOnboarding
  Scenario: DOME-23 AC2 (main)
    Given I am signed in with the Federation Manager role
    And a deactivation has ended with every offering withdrawn
    When I open the onboarding screen
    Then the screen shows the state deactivated

  @wip @ui @manual
  @AC_DOME-23_AC3 @main @DOME-R17 @getOnboarding
  Scenario: DOME-23 AC3 (main)
    Given I am signed in with the Federation Manager role
    And a deactivation failed because the offering of svc-2 is still published
    When I open the onboarding screen
    Then the screen shows the state connected
    And a notice that names svc-2 as still published

  @wip @ui @manual
  @AC_DOME-23_AC4 @corner @DOME-R14 @getOnboarding
  Scenario: DOME-23 AC4 (corner)
    Given I am signed in with the Federation Manager role
    And the onboarding has state DEACTIVATED with secretRemovalRequired true
    When I open the onboarding screen
    Then I see the notice that the credential secret must be removed by hand

  @wip @ui @manual
  @AC_DOME-23_AC5 @corner @DOME-R17 @deactivateOnboarding
  Scenario: DOME-23 AC5 (corner)
    Given I am signed in with the Federation Manager role
    And the onboarding has state CONNECTED
    When I start a deactivation and cancel at the confirmation
    Then the screen still shows the state connected

  @wip @ui @manual
  @AC_DOME-23_AC6 @main @DOME-R17 @deactivateOnboarding
  Scenario: DOME-23 AC6 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state APPROVED
    When I deactivate the onboarding and confirm
    Then the screen shows the state deactivating
