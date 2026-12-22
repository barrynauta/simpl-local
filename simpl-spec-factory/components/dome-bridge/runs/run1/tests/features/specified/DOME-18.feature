# Generated from DOME-18.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-18 @P2
Feature: DOME-18 [API] Federation Manager withdraws a pending onboarding request
  As a Federation Manager,
  I want to withdraw an onboarding request that DOME has not yet decided,
  so that a wrong or outdated request does not stay open in DOME.

  @D24
  @AC_DOME-18_AC1 @main @DOME-R12 @withdrawOnboardingRequest
  Scenario: DOME-18 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    When I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "1"
    Then I receive 200 OK with state WITHDRAWN and onboardingVersion 2
    And the prepared withdrawal holds the profile of the request
    And no call reaches DOME

  @AC_DOME-18_AC2 @main @DOME-R12 @withdrawOnboardingRequest
  Scenario: DOME-18 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "2"
    Then I receive 200 OK with state WITHDRAWN and onboardingVersion 3

  @negative
  @AC_DOME-18_AC3 @main @DOME-R12 @withdrawOnboardingRequest
  Scenario: DOME-18 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send POST /domeBridge/v1/onboarding/withdrawal with the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And the onboarding still has state APPROVED

  @negative
  @AC_DOME-18_AC4 @corner @DOME-R23 @withdrawOnboardingRequest
  Scenario: DOME-18 AC4 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding/withdrawal with the current If-Match
    Then I receive 403 Forbidden
    And the onboarding still has state REQUESTED

  @negative
  @AC_DOME-18_AC5 @corner @withdrawOnboardingRequest
  Scenario: DOME-18 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "1"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

  @negative
  @AC_DOME-18_AC6 @corner @withdrawOnboardingRequest
  Scenario: DOME-18 AC6 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding/withdrawal without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @AC_DOME-18_AC7 @corner @DOME-R12 @withdrawOnboardingRequest
  Scenario: DOME-18 AC7 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    And I withdrew the request
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED

  @no_onboarding @negative
  @AC_DOME-18_AC8 @corner @withdrawOnboardingRequest
  Scenario: DOME-18 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding/withdrawal with If-Match "1"
    Then I receive 404 Not Found
