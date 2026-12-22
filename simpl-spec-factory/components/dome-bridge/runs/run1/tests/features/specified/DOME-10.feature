# Generated from DOME-10.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-10 @P2
Feature: DOME-10 [API] Federation Manager requests the onboarding of the data space into DOME
  As a Federation Manager,
  I want to request the onboarding of my data space into the DOME Marketplace,
  so that the data space can later publish its AI services in DOME.

  @D24 @D33 @first_onboarding
  @AC_DOME-10_AC1 @main @DOME-R12 @requestOnboarding @getOnboarding
  Scenario: DOME-10 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED and version 1
    And GET /domeBridge/v1/onboarding answers 200 OK with state REQUESTED and displayName Energy Data Space

  @D23 @negative
  @AC_DOME-10_AC2 @main @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And the onboarding still has state CONNECTED

  @D24
  @AC_DOME-10_AC3 @main @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REJECTED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED

  @negative
  @AC_DOME-10_AC4 @corner @DOME-R23 @requestOnboarding
  Scenario: DOME-10 AC4 (corner)
    Given I am authenticated without the Federation Manager role
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 403 Forbidden

  @negative
  @AC_DOME-10_AC5 @corner @requestOnboarding
  Scenario: DOME-10 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail not-an-address
    Then I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

  @D23 @negative
  @AC_DOME-10_AC6 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC6 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D23 @negative
  @AC_DOME-10_AC7 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC7 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D24
  @AC_DOME-10_AC8 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state WITHDRAWN
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED

  @negative
  @AC_DOME-10_AC9 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC9 (corner)
    Given I am authenticated with the Federation Manager role
    When I send POST /domeBridge/v1/onboarding with environment sandbox and displayName Energy Data Space and no contactEmail
    Then I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

  @no_onboarding @negative
  @AC_DOME-10_AC10 @corner @AD-09 @requestOnboarding
  Scenario: DOME-10 AC10 (corner)
    Given I am authenticated with the Federation Manager role
    And no DOME environment named unknown-env is declared
    When I send POST /domeBridge/v1/onboarding with environment unknown-env, a display name and a contact email
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment
    And no onboarding is stored

  @D24
  @AC_DOME-10_AC11 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC11 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED

  @D23 @negative
  @AC_DOME-10_AC12 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC12 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D23 @negative
  @AC_DOME-10_AC13 @corner @DOME-R12 @requestOnboarding
  Scenario: DOME-10 AC13 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATING
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-10_AC14 @corner @requestOnboarding
  Scenario: DOME-10 AC14 (corner)
    Given I am authenticated with the Federation Manager role
    When I send POST /domeBridge/v1/onboarding with environment sandbox, a displayName of 201 characters and contactEmail support@energy-space.example
    Then I receive 400 Bad Request with a problem body whose invalidParams names displayName

  @no_onboarding @negative
  @AC_DOME-10_AC15 @corner @DOME-R12 @getOnboarding
  Scenario: DOME-10 AC15 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send GET /domeBridge/v1/onboarding
    Then I receive 404 Not Found
