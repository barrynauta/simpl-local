# Generated from DOME-13.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-13 @P2
Feature: DOME-13 [API] Federation Manager updates the onboarding profile
  As a Federation Manager,
  I want to update how my data space is presented in DOME,
  so that the DOME profile of the data space stays correct.

  @AC_DOME-13_AC1 @main @DOME-R16 @patchOnboardingProfile
  Scenario: DOME-13 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 4
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "4"
    Then I receive 200 OK with version 5 and a profileChange in state PENDING
    And the displayName of the profile is still the earlier one
    And no call reaches DOME

  @negative
  @AC_DOME-13_AC2 @main @DOME-R16 @patchOnboardingProfile
  Scenario: DOME-13 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATED
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-13_AC3 @corner @patchOnboardingProfile
  Scenario: DOME-13 AC3 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 4
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "3"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

  @negative
  @AC_DOME-13_AC4 @corner @patchOnboardingProfile
  Scenario: DOME-13 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @negative
  @AC_DOME-13_AC5 @corner @DOME-R16 @patchOnboardingProfile
  Scenario: DOME-13 AC5 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-13_AC6 @main @DOME-R16 @recordProfileDecision
  Scenario: DOME-13 AC6 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision REFUSED and If-Match "5"
    Then I receive 200 OK with the earlier displayName, version 6 and a profileChange in state REFUSED

  @AC_DOME-13_AC7 @main @DOME-R16 @recordProfileDecision
  Scenario: DOME-13 AC7 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "5"
    Then I receive 200 OK with displayName Energy Data Space EU, version 6 and a profileChange in state CONFIRMED

  @negative
  @AC_DOME-13_AC8 @corner @recordProfileDecision
  Scenario: DOME-13 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And no profile change is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-13_AC9 @corner @recordProfileDecision
  Scenario: DOME-13 AC9 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "4"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch

  @negative
  @AC_DOME-13_AC10 @corner @recordProfileDecision
  Scenario: DOME-13 AC10 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired

  @negative
  @AC_DOME-13_AC11 @corner @recordProfileDecision
  Scenario: DOME-13 AC11 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision MAYBE and the current If-Match
    Then I receive 400 Bad Request with a problem body whose invalidParams names decision

  @no_onboarding @negative
  @AC_DOME-13_AC12 @corner @recordProfileDecision
  Scenario: DOME-13 AC12 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and If-Match "1"
    Then I receive 404 Not Found

  @no_onboarding @negative
  @AC_DOME-13_AC13 @corner @patchOnboardingProfile
  Scenario: DOME-13 AC13 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and If-Match "1"
    Then I receive 404 Not Found

  @negative
  @AC_DOME-13_AC14 @corner @DOME-R16 @A15 @patchOnboardingProfile
  Scenario: DOME-13 AC14 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 5
    And a change of displayName to Energy Data Space EU is pending
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space Europe and If-Match "5"
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And the pending change still holds displayName Energy Data Space EU

  @negative
  @AC_DOME-13_AC15 @corner @DOME-R23 @patchOnboardingProfile
  Scenario: DOME-13 AC15 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state CONNECTED
    When I send PATCH /domeBridge/v1/onboarding/profile with displayName Energy Data Space EU and its current If-Match
    Then I receive 403 Forbidden
    And the profile is unchanged and no change is pending

  @negative
  @AC_DOME-13_AC16 @corner @DOME-R23 @recordProfileDecision
  Scenario: DOME-13 AC16 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state CONNECTED
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match
    Then I receive 403 Forbidden
    And the profile is unchanged and the change is still pending

  @negative
  @AC_DOME-13_AC17 @corner @patchOnboardingProfile
  Scenario: DOME-13 AC17 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    When I send PATCH /domeBridge/v1/onboarding/profile with contactEmail not-an-address and its current If-Match
    Then I receive 400 Bad Request with a problem body whose invalidParams names contactEmail

  @negative @D24
  @AC_DOME-13_AC18 @corner @DOME-R16 @A19 @recordProfileDecision
  Scenario: DOME-13 AC18 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATED
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding/profileDecision with decision CONFIRMED and the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And the profile is unchanged and the change is still pending

  @D24
  @AC_DOME-13_AC19 @corner @A19 @requestOnboarding
  Scenario: DOME-13 AC19 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATED
    And a change of displayName to Energy Data Space EU is pending
    When I send POST /domeBridge/v1/onboarding with environment sandbox, displayName Energy Data Space and contactEmail support@energy-space.example
    Then I receive 201 Created with state REQUESTED and no profileChange
