# Generated from DOME-11.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-11 @P2
Feature: DOME-11 [API] Federation Manager records the onboarding decision of DOME
  As a Federation Manager,
  I want to record the decision DOME took on our onboarding request,
  so that Simpl-Open knows whether the data space may publish in DOME.

  @AC_DOME-11_AC1 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"
    Then I receive 200 OK with state APPROVED and version 2

  @AC_DOME-11_AC2 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    When I send POST /domeBridge/v1/onboarding/decision with decision REJECTED and If-Match "1"
    Then I receive 200 OK with state REJECTED

  @negative
  @AC_DOME-11_AC3 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and its current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-11_AC4 @corner @recordOnboardingDecision
  Scenario: DOME-11 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

  @negative
  @AC_DOME-11_AC5 @corner @recordOnboardingDecision
  Scenario: DOME-11 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding/decision with decision MAYBE and its current If-Match
    Then I receive 400 Bad Request with a problem body whose invalidParams names decision

  @AC_DOME-11_AC6 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC6 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    When I send POST /domeBridge/v1/onboarding/decision with decision CLARIFICATION_REQUESTED and If-Match "1"
    Then I receive 200 OK with state CLARIFICATION_REQUESTED and version 2

  @AC_DOME-11_AC7 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC7 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "2"
    Then I receive 200 OK with state APPROVED and version 3

  @AC_DOME-11_AC8 @corner @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CLARIFICATION_REQUESTED and version 2
    When I send POST /domeBridge/v1/onboarding/decision with decision CLARIFICATION_REQUESTED and If-Match "2"
    Then I receive 200 OK with state CLARIFICATION_REQUESTED and version 3

  @AC_DOME-11_AC9 @main @DOME-R13 @recordOnboardingDecision
  Scenario: DOME-11 AC9 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED and version 1
    When I send POST /domeBridge/v1/onboarding/decision with decision REJECTED, note Missing legal entity and If-Match "1"
    Then I receive 200 OK with decisionNote Missing legal entity

  @no_onboarding @negative
  @AC_DOME-11_AC10 @corner @recordOnboardingDecision
  Scenario: DOME-11 AC10 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and If-Match "1"
    Then I receive 404 Not Found

  @negative
  @AC_DOME-11_AC11 @corner @DOME-R23 @recordOnboardingDecision
  Scenario: DOME-11 AC11 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED and the current If-Match
    Then I receive 403 Forbidden
    And the onboarding still has state REQUESTED

  @negative
  @AC_DOME-11_AC12 @corner @recordOnboardingDecision
  Scenario: DOME-11 AC12 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED
    When I send POST /domeBridge/v1/onboarding/decision with decision APPROVED without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @negative @D2
  @AC_DOME-11_AC13 @corner @DOME-R23 @getOnboarding
  Scenario: DOME-11 AC13 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state REQUESTED
    When I send GET /domeBridge/v1/onboarding
    Then I receive 403 Forbidden
    And the onboarding still has state REQUESTED
