# Generated from DOME-14.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-14 @P2
Feature: DOME-14 [API] Federation Manager deactivates the onboarding of the data space
  As a Federation Manager,
  I want to take my data space out of the DOME Marketplace,
  so that no DOME offering remains for a data space that has left DOME.

  @D22 @D20
  @AC_DOME-14_AC1 @main @DOME-R17 @deactivateOnboarding
  Scenario: DOME-14 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And no offering is live and none is in work
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And GET /domeBridge/v1/onboarding later answers state DEACTIVATED

  @D22 @D21
  @AC_DOME-14_AC2 @main @DOME-R17 @DOME-R20 @Q3 @deactivateOnboarding
  Scenario: DOME-14 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And the AI services svc-1 and svc-2 are published
    And DOME accepts every withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And GET /domeBridge/v1/onboarding later answers state DEACTIVATED
    And svc-1 and svc-2 have state WITHDRAWN

  @D22 @D21 @D18 @D34
  @AC_DOME-14_AC3 @main @DOME-R17 @Q3 @deactivateOnboarding
  Scenario: DOME-14 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And the AI services svc-1 and svc-2 are published
    And DOME refuses the withdrawal of svc-2
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted
    And GET /domeBridge/v1/onboarding later answers state CONNECTED with a deactivationFailure of type urn:problem-type:simpl:domeBridge:offeringsStillPublished whose remainingOfferings holds svc-2
    And svc-1 has state WITHDRAWN
    And svc-2 has state FAILED with its domeOfferingId
    And the DOME credential secret still exists in OpenBao

  @D20 @negative
  @AC_DOME-14_AC4 @corner @deactivateOnboarding
  Scenario: DOME-14 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATED
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative
  @AC_DOME-14_AC5 @corner @DOME-R23 @deactivateOnboarding
  Scenario: DOME-14 AC5 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state CONNECTED
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 403 Forbidden
    And the onboarding still has state CONNECTED

  @D22 @D20
  @AC_DOME-14_AC6 @corner @DOME-R14 @deactivateOnboarding
  Scenario: DOME-14 AC6 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And no offering is live and none is in work
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted
    And GET /domeBridge/v1/onboarding later answers state DEACTIVATED
    And the DOME credential secret no longer exists in OpenBao
    And a publication request from the GA AI services answers 409 with problem type urn:problem-type:simpl:domeBridge:notOnboarded

  @D20 @negative
  @AC_DOME-14_AC7 @corner @DOME-R17 @deactivateOnboarding
  Scenario: DOME-14 AC7 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state DEACTIVATING
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D21 @negative
  @AC_DOME-14_AC8 @corner @DOME-R17 @publishOffering
  Scenario: DOME-14 AC8 (corner)
    Given the onboarding has state DEACTIVATING
    And I call with the service account of the GA AI services
    When I send POST /domeBridge/v1/offerings for svc-3 with a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded
    And no call reaches DOME

  @D22 @D21
  @AC_DOME-14_AC9 @corner @DOME-R17 @DOME-R20 @deactivateOnboarding
  Scenario: DOME-14 AC9 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-1 has state FAILED with a domeOfferingId
    And DOME accepts every withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted
    And svc-1 later has state WITHDRAWN
    And its DOME offering has lifecycleStatus retired

  @D26 @E2
  @AC_DOME-14_AC10 @corner @DOME-R14 @AD-08 @deactivateOnboarding
  Scenario: DOME-14 AC10 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And no offering is live and none is in work
    And the Bridge is not allowed to delete the secret
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted
    And the onboarding later has state DEACTIVATED
    And the technical log says that the secret must be removed by hand
    And GET /domeBridge/v1/onboarding answers secretRemovalRequired true

  @no_onboarding @D20 @negative
  @AC_DOME-14_AC11 @corner @deactivateOnboarding
  Scenario: DOME-14 AC11 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send POST /domeBridge/v1/onboarding/deactivation with If-Match "1"
    Then I receive 404 Not Found

  @D22 @D21
  @AC_DOME-14_AC12 @corner @DOME-R17 @A14 @deactivateOnboarding
  Scenario: DOME-14 AC12 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-1 has state PUBLISHING
    And DOME accepts the offering and later its withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And the Bridge sends no withdrawal for svc-1 before the publication has ended
    And svc-1 later has state WITHDRAWN
    And its DOME offering has lifecycleStatus retired
    And the onboarding later has state DEACTIVATED

  @D22 @D21
  @AC_DOME-14_AC13 @corner @DOME-R17 @A14 @deactivateOnboarding
  Scenario: DOME-14 AC13 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-1 has state ALIGNING
    And DOME accepts the change and later the withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And the Bridge sends no withdrawal for svc-1 before the alignment has ended
    And svc-1 later has state WITHDRAWN
    And the onboarding later has state DEACTIVATED

  @D22 @D21
  @AC_DOME-14_AC14 @corner @DOME-R17 @A14 @deactivateOnboarding
  Scenario: DOME-14 AC14 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-1 has state WITHDRAWING
    And DOME accepts the withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And svc-1 later has state WITHDRAWN
    And DOME receives one withdrawal for svc-1
    And the onboarding later has state DEACTIVATED

  @D22 @D21
  @AC_DOME-14_AC15 @corner @DOME-R17 @A14 @deactivateOnboarding
  Scenario: DOME-14 AC15 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-1 has state PUBLISHING
    And DOME rejects the offering
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And svc-1 later has state WITHDRAWN with no domeOfferingId
    And no withdrawal for svc-1 reaches DOME
    And the onboarding later has state DEACTIVATED

  @D22 @D21
  @AC_DOME-14_AC16 @corner @DOME-R17 @deactivateOnboarding
  Scenario: DOME-14 AC16 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED with a deactivationFailure that names svc-2
    And svc-2 has state FAILED with a domeOfferingId
    And DOME now accepts the withdrawal
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And GET /domeBridge/v1/onboarding later answers state DEACTIVATED
    And svc-2 has state WITHDRAWN

  @negative
  @AC_DOME-14_AC17 @corner @deactivateOnboarding
  Scenario: DOME-14 AC17 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED and version 3
    When I send POST /domeBridge/v1/onboarding/deactivation with If-Match "2"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
    And the onboarding still has state CONNECTED

  @negative
  @AC_DOME-14_AC18 @corner @deactivateOnboarding
  Scenario: DOME-14 AC18 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    When I send POST /domeBridge/v1/onboarding/deactivation without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired
    And the onboarding still has state CONNECTED

  @D15 @D22 @negative
  @AC_DOME-14_AC19 @corner @DOME-R17 @A17 @deactivateOnboarding @getOffering
  Scenario: DOME-14 AC19 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And svc-2 has state FAILED with no domeOfferingId
    And DOME answers 503 to every attempt to look the offering up
    When I send POST /domeBridge/v1/onboarding/deactivation with the current If-Match
    Then I receive 202 Accepted with state DEACTIVATING
    And GET /domeBridge/v1/onboarding later, within 250 seconds, answers state CONNECTED with a deactivationFailure of type urn:problem-type:simpl:domeBridge:offeringsStillPublished whose remainingOfferings holds svc-2
    And svc-2 has state FAILED with a failureReason
    And the DOME credential secret still exists in OpenBao
