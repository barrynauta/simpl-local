# Generated from DOME-17.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-17 @P3
Feature: DOME-17 [API] Governance Authority AI services withdraw a DOME offering
  As a Governance Authority AI services,
  I want to withdraw the DOME offering of an AI service,
  so that a decommissioned or no longer published AI service disappears from DOME.

  @AC_DOME-17_AC1 @main @DOME-R20 @A6 @withdrawOffering
  Scenario: DOME-17 AC1 (main)
    Given svc-1 has state PUBLISHED
    And DOME accepts the change
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And GET /domeBridge/v1/offerings/svc-1 later answers state WITHDRAWN
    And the DOME offering has lifecycleStatus retired

  @AC_DOME-17_AC2 @main @withdrawOffering
  Scenario: DOME-17 AC2 (main)
    Given no offering exists for svc-9
    When I send DELETE /domeBridge/v1/offerings/svc-9
    Then I receive 404 Not Found

  @AC_DOME-17_AC3 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC3 (corner)
    Given svc-1 has state WITHDRAWN
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-17_AC4 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC4 (corner)
    Given svc-1 has state PUBLISHING
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-17_AC5 @corner @DOME-R18 @withdrawOffering
  Scenario: DOME-17 AC5 (corner)
    Given svc-1 has state FAILED with no domeOfferingId
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted
    And GET /domeBridge/v1/offerings/svc-1 later answers state WITHDRAWN
    And no call reaches DOME

  @AC_DOME-17_AC6 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC6 (corner)
    Given svc-1 has state FAILED with a domeOfferingId
    And DOME accepts the change
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And the DOME offering has lifecycleStatus retired

  @AC_DOME-17_AC7 @corner @DOME-R18 @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC7 (corner)
    Given svc-1 has state PUBLISHED
    And DOME rejects the withdrawal with the reason not allowed
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted
    And GET /domeBridge/v1/offerings/svc-1 later answers state FAILED with a failureReason that contains not allowed

  @AC_DOME-17_AC8 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC8 (corner)
    Given svc-1 has state ALIGNING
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-17_AC9 @corner @DOME-R24 @AD-07 @withdrawOffering
  Scenario: DOME-17 AC9 (corner)
    Given svc-1 has state WITHDRAWING
    And the replica that worked on it stopped
    When its lease expires
    Then another replica finishes the withdrawal
