# Generated from DOME-16.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-16 @P3
Feature: DOME-16 [API] Governance Authority AI services align a DOME offering with a new version
  As a Governance Authority AI services,
  I want a change or a new version of a published AI service to reach its DOME offering,
  so that DOME never shows an outdated description.

  @D39 @D14
  @AC_DOME-16_AC1 @main @DOME-R19 @alignOffering
  Scenario: DOME-16 AC1 (main)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME accepts the change
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 202 Accepted with state ALIGNING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with aiServiceVersion 1.1
    And the DOME offering carries the description of version 1.1
    And DOME held an offering for svc-1 at every moment of the change
    And DOME receives a patch on the same offering id and no create or retire

  @negative
  @AC_DOME-16_AC2 @main @alignOffering
  Scenario: DOME-16 AC2 (main)
    Given no offering exists for svc-9
    When I send PUT /domeBridge/v1/offerings/svc-9 with aiServiceVersion 1.1 and a valid description
    Then I receive 404 Not Found

  @negative @D21
  @AC_DOME-16_AC3 @main @DOME-R19 @alignOffering
  Scenario: DOME-16 AC3 (main)
    Given svc-1 has state WITHDRAWN
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D22 @D10
  @AC_DOME-16_AC4 @corner @DOME-R19 @Q11 @alignOffering
  Scenario: DOME-16 AC4 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME fails the first attempt and accepts the first retry
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with aiServiceVersion 1.1 and attempts 2

  @negative @D21
  @AC_DOME-16_AC5 @corner @DOME-R19 @alignOffering
  Scenario: DOME-16 AC5 (corner)
    Given svc-1 has state ALIGNING
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @E7 @stack @negative
  @AC_DOME-16_AC6 @corner @DOME-R19 @alignOffering
  Scenario: DOME-16 AC6 (corner)
    Given svc-1 has state PUBLISHED
    And the DOME publication schema is not in memory
    And the Schema Manager cannot provide it
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And svc-1 still has state PUBLISHED

  @D21 @negative
  @AC_DOME-16_AC7 @corner @DOME-R17 @alignOffering
  Scenario: DOME-16 AC7 (corner)
    Given the onboarding has state DEACTIVATING
    And svc-1 has state PUBLISHED
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And no call reaches DOME

  @D19 @replica @stack
  @AC_DOME-16_AC8 @corner @DOME-R24 @AD-07 @alignOffering
  Scenario: DOME-16 AC8 (corner)
    Given svc-1 has state ALIGNING
    And the replica that worked on it stopped
    When its lease expires
    Then another replica finishes the alignment

  @D22 @D10
  @AC_DOME-16_AC9 @corner @DOME-R19 @alignOffering @getOffering
  Scenario: DOME-16 AC9 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME answers 400 to the change with a reason
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1
    And the record keeps its domeOfferingId

  @D22 @D10
  @AC_DOME-16_AC10 @corner @DOME-R19 @alignOffering @getOffering
  Scenario: DOME-16 AC10 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME answers 503 to every attempt to change the offering
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4
    And the record keeps its domeOfferingId

  @D4 @D26 @negative
  @AC_DOME-16_AC11 @corner @DOME-R19 @alignOffering @getOffering
  Scenario: DOME-16 AC11 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME refuses the credentials of the data space
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1

  @D4 @D26 @negative
  @AC_DOME-16_AC12 @corner @DOME-R19 @alignOffering @getOffering
  Scenario: DOME-16 AC12 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And the DOME credential secret is missing or cannot be read
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1
    And no call reaches DOME

  @negative @D2
  @AC_DOME-16_AC13 @corner @DOME-R23 @alignOffering
  Scenario: DOME-16 AC13 (corner)
    Given I am authenticated with the Federation Manager role only
    And svc-1 has state PUBLISHED with aiServiceVersion 1.0
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a valid description
    Then I receive 403 Forbidden
    And svc-1 still has state PUBLISHED with aiServiceVersion 1.0

  @negative @D14 @stack
  @AC_DOME-16_AC14 @corner @DOME-R15 @alignOffering
  Scenario: DOME-16 AC14 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And the DOME publication schema requires the field provider
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and a description without provider
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:mappingFailed whose invalidParams names provider
    And svc-1 still has state PUBLISHED

  @negative
  @AC_DOME-16_AC15 @corner @alignOffering
  Scenario: DOME-16 AC15 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and no description
    Then I receive 400 Bad Request with a problem body whose invalidParams names description
