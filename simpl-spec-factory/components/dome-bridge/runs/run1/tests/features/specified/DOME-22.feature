# Generated from DOME-22.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-22 @P2
Feature: DOME-22 [UI] Federation Manager changes the DOME profile of the data space on screen
  As a Federation Manager,
  I want to change the DOME profile and record the answer of DOME on the Governance Authority screens,
  so that the profile in DOME stays correct and I see what is pending.

  @wip @ui @manual
  @AC_DOME-22_AC1 @main @DOME-R16 @patchOnboardingProfile
  Scenario: DOME-22 AC1 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state CONNECTED
    When I change the display name and save
    Then the screen shows the change as pending
    And the earlier display name as current

  @wip @ui @manual
  @AC_DOME-22_AC2 @main @DOME-R16 @recordProfileDecision
  Scenario: DOME-22 AC2 (main)
    Given I am signed in with the Federation Manager role
    And a profile change is pending
    When I record that DOME confirmed the change
    Then the screen shows the new display name as current

  @wip @ui @manual
  @AC_DOME-22_AC3 @main @DOME-R16 @recordProfileDecision
  Scenario: DOME-22 AC3 (main)
    Given I am signed in with the Federation Manager role
    And a profile change is pending
    When I record that DOME refused the change
    Then the screen shows the earlier display name as current
    And the refusal

  @wip @ui @manual
  @AC_DOME-22_AC4 @corner @DOME-R16 @getOnboarding
  Scenario: DOME-22 AC4 (corner)
    Given I am signed in with the Federation Manager role
    And a profile change is pending
    When I open the profile screen
    Then I cannot make a second change

  @wip @ui @manual
  @AC_DOME-22_AC5 @corner @DOME-R16 @getOnboarding
  Scenario: DOME-22 AC5 (corner)
    Given I am signed in with the Federation Manager role
    And the onboarding has state APPROVED
    When I open the profile screen
    Then I cannot change the profile
