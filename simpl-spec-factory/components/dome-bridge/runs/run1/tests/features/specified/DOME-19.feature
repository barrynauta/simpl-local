# Generated from DOME-19.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-19 @P2
Feature: DOME-19 [API] Federation Manager prepares the answer to a clarification request of DOME
  As a Federation Manager,
  I want to prepare a correction or additional information for an onboarding request that DOME asked to clarify,
  so that I can send DOME a complete answer from Simpl-Open.

  @AC_DOME-19_AC1 @main @DOME-R13 @prepareOnboardingCorrection
  Scenario: DOME-19 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example
    Then I receive 200 OK with the message and onboardingVersion 2
    And no call reaches DOME

  @negative
  @AC_DOME-19_AC2 @main @DOME-R13 @prepareOnboardingCorrection
  Scenario: DOME-19 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-19_AC3 @corner @DOME-R23 @prepareOnboardingCorrection
  Scenario: DOME-19 AC3 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example
    Then I receive 403 Forbidden

  @negative @D27
  @AC_DOME-19_AC4 @corner @prepareOnboardingCorrection
  Scenario: DOME-19 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I send POST /domeBridge/v1/onboarding/correction with an empty body
    Then I receive 400 Bad Request with a problem body whose invalidParams names message

  @no_onboarding @negative
  @AC_DOME-19_AC5 @corner @prepareOnboardingCorrection
  Scenario: DOME-19 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding/correction with message Our contact point is support@energy-space.example
    Then I receive 404 Not Found

  @AC_DOME-19_AC6 @corner @DOME-R13 @prepareOnboardingCorrection
  Scenario: DOME-19 AC6 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I send POST /domeBridge/v1/onboarding/correction with a message and the document reference doc-1
    Then I receive 200 OK
    And the prepared correction holds the document reference doc-1

  @negative @D27
  @AC_DOME-19_AC7 @corner @prepareOnboardingCorrection
  Scenario: DOME-19 AC7 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED
    When I send POST /domeBridge/v1/onboarding/correction with a message of 4001 characters
    Then I receive 400 Bad Request with a problem body whose invalidParams names message
