# Generated from DOME-21.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-21 @P2
Feature: DOME-21 [UI] Federation Manager handles the DOME onboarding on screen
  As a Federation Manager,
  I want to request the onboarding, answer DOME and connect the data space on the Governance Authority screens,
  so that the data space can join DOME without calling the API.

  @wip @ui @manual
  @AC_DOME-21_AC1 @main @DOME-R12 @requestOnboarding
  Scenario: DOME-21 AC1 (main)
    Given I am signed in with the Federation Manager role
    And the data space has no onboarding
    When I fill in the environment, display name and contact email and request the onboarding
    Then the screen shows the state requested
    And the prepared request to send to DOME

  @wip @ui @manual
  @AC_DOME-21_AC2 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-21 AC2 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state REQUESTED
    When I record the decision clarification requested
    Then the screen shows that a clarification is pending

  @wip @ui @manual
  @AC_DOME-21_AC3 @main @DOME-R13 @prepareOnboardingCorrection
  Scenario: DOME-21 AC3 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I enter a message and prepare the correction
    Then the screen shows the prepared correction to send to DOME

  @wip @ui @manual
  @AC_DOME-21_AC4 @main @DOME-R12 @withdrawOnboardingRequest
  Scenario: DOME-21 AC4 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state REQUESTED
    When I withdraw the request
    Then the screen shows the state withdrawn
    And the prepared withdrawal to send to DOME

  @wip @ui @manual
  @AC_DOME-21_AC5 @main @DOME-R14 @putPublicationConnection
  Scenario: DOME-21 AC5 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state APPROVED
    When I enter the name of the credential secret and connect
    Then the screen shows the state connected

  @wip @ui @manual
  @AC_DOME-21_AC6 @corner @DOME-R14 @putPublicationConnection
  Scenario: DOME-21 AC6 (corner)
    Given I am signed in with the Federation Manager role
    And the onboarding has state APPROVED
    And DOME refuses the credential
    When I connect
    Then I see the credentials refused notice
    And the screen still shows the state approved

  @wip @ui @manual
  @AC_DOME-21_AC7 @corner @DOME-R12 @getOnboarding
  Scenario: DOME-21 AC7 (corner)
    Given I am signed in with the Federation Manager role
    And the onboarding has state APPROVED
    When I open the onboarding screen
    Then I cannot withdraw the request

  @wip @ui @manual
  @AC_DOME-21_AC8 @main @DOME-R14 @putPublicationConnection
  Scenario: DOME-21 AC8 (main)
    Given I am signed in with the Federation Manager role
    And the onboarding has state CONNECTED
    When I enter the name of the credential secret and replace the credentials
    Then the screen shows that the credentials are replaced
    And the screen still shows the state connected
