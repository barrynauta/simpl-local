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
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN
    And the DOME offering has lifecycleStatus retired

  @negative @D21
  @AC_DOME-17_AC2 @main @withdrawOffering
  Scenario: DOME-17 AC2 (main)
    Given no offering exists for svc-9
    When I send DELETE /domeBridge/v1/offerings/svc-9
    Then I receive 404 Not Found

  @negative @D21
  @AC_DOME-17_AC3 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC3 (corner)
    Given svc-1 has state WITHDRAWN
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative @D21
  @AC_DOME-17_AC4 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC4 (corner)
    Given svc-1 has state PUBLISHING
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D15 @D22
  @AC_DOME-17_AC5 @corner @DOME-R18 @withdrawOffering
  Scenario: DOME-17 AC5 (corner)
    Given svc-1 has state FAILED with no domeOfferingId
    And DOME holds no offering for svc-1
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN
    And the Bridge looks svc-1 up once in DOME and sends no withdrawal

  @AC_DOME-17_AC6 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC6 (corner)
    Given svc-1 has state FAILED with a domeOfferingId
    And DOME accepts the change
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And the DOME offering has lifecycleStatus retired

  @D22 @D10
  @AC_DOME-17_AC7 @corner @DOME-R18 @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC7 (corner)
    Given svc-1 has state PUBLISHED
    And DOME rejects the withdrawal with the reason not allowed
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that contains not allowed and attempts 1
    And the record keeps its domeOfferingId

  @negative @D21
  @AC_DOME-17_AC8 @corner @DOME-R20 @withdrawOffering
  Scenario: DOME-17 AC8 (corner)
    Given svc-1 has state ALIGNING
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D19 @replica @stack
  @AC_DOME-17_AC9 @corner @DOME-R24 @AD-07 @withdrawOffering
  Scenario: DOME-17 AC9 (corner)
    Given svc-1 has state WITHDRAWING
    And the replica that worked on it stopped
    When its lease expires
    Then another replica finishes the withdrawal

  @D22 @D10
  @AC_DOME-17_AC10 @corner @DOME-R20 @withdrawOffering @getOffering
  Scenario: DOME-17 AC10 (corner)
    Given svc-1 has state PUBLISHED
    And DOME answers 503 to every attempt to withdraw the offering
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4
    And the record keeps its domeOfferingId

  @D15 @D22
  @AC_DOME-17_AC11 @corner @DOME-R17 @DOME-R20 @withdrawOffering @getOffering
  Scenario: DOME-17 AC11 (corner)
    Given svc-1 has state FAILED with no domeOfferingId
    And DOME holds a live offering for svc-1, created by an attempt whose answer timed out
    And DOME accepts the withdrawal
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN
    And the DOME offering has lifecycleStatus retired

  @D4 @D26 @negative
  @AC_DOME-17_AC12 @corner @DOME-R20 @withdrawOffering @getOffering
  Scenario: DOME-17 AC12 (corner)
    Given svc-1 has state PUBLISHED
    And DOME refuses the credentials of the data space
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1

  @D4 @D26 @negative
  @AC_DOME-17_AC13 @corner @DOME-R20 @withdrawOffering @getOffering
  Scenario: DOME-17 AC13 (corner)
    Given svc-1 has state PUBLISHED
    And the DOME credential secret is missing or cannot be read
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1
    And no call reaches DOME

  @negative @D21 @D2
  @AC_DOME-17_AC14 @corner @DOME-R23 @withdrawOffering
  Scenario: DOME-17 AC14 (corner)
    Given I am authenticated with the Federation Manager role only
    And svc-1 has state PUBLISHED
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 403 Forbidden
    And svc-1 still has state PUBLISHED

  @D15 @D22
  @AC_DOME-17_AC15 @corner @DOME-R17 @DOME-R18 @A17 @withdrawOffering @getOffering
  Scenario: DOME-17 AC15 (corner)
    Given svc-1 has state FAILED with no domeOfferingId
    And DOME answers 503 to every attempt to look the offering up
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and no domeOfferingId
    And the record is never WITHDRAWN and no withdrawal reaches DOME

  @D41 @D17
  @AC_DOME-17_AC16 @corner @DOME-R20 @A20 @withdrawOffering @getOffering
  Scenario: DOME-17 AC16 (corner)
    Given svc-1 has state PUBLISHED
    And DOME answers 404 to the withdrawal
    When I send DELETE /domeBridge/v1/offerings/svc-1
    Then I receive 202 Accepted with state WITHDRAWING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state WITHDRAWN
    And DOME received 1 withdrawal
