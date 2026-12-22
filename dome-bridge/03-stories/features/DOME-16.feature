# Generated from DOME-16.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-16 @P3
Feature: DOME-16 [API] Governance Authority AI services align a DOME offering with a new version
  As a Governance Authority AI services,
  I want a change or a new version of a published AI service to reach its DOME offering,
  so that DOME never shows an outdated description.

  @AC_DOME-16_AC1 @main @DOME-R19 @alignOffering
  Scenario: DOME-16 AC1 (main)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME accepts the change
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 202 Accepted with state ALIGNING
    And GET /domeBridge/v1/offerings/svc-1 later answers state PUBLISHED with aiServiceVersion 1.1
    And the DOME offering carries the description of version 1.1
    And DOME held an offering for svc-1 at every moment of the change

  @AC_DOME-16_AC2 @main @alignOffering
  Scenario: DOME-16 AC2 (main)
    Given no offering exists for svc-9
    When I send PUT /domeBridge/v1/offerings/svc-9 with aiServiceVersion 1.1
    Then I receive 404 Not Found

  @AC_DOME-16_AC3 @main @DOME-R19 @alignOffering
  Scenario: DOME-16 AC3 (main)
    Given svc-1 has state WITHDRAWN
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-16_AC4 @corner @DOME-R19 @Q11 @alignOffering
  Scenario: DOME-16 AC4 (corner)
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME fails the first attempt and accepts the first retry
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1
    Then GET /domeBridge/v1/offerings/svc-1 later answers state PUBLISHED with aiServiceVersion 1.1 and attempts 2

  @AC_DOME-16_AC5 @corner @DOME-R19 @alignOffering
  Scenario: DOME-16 AC5 (corner)
    Given svc-1 has state ALIGNING
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @AC_DOME-16_AC6 @corner @DOME-R19 @alignOffering
  Scenario: DOME-16 AC6 (corner)
    Given svc-1 has state PUBLISHED
    And the DOME publication schema is not in memory
    And the Schema Manager cannot provide it
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And svc-1 still has state PUBLISHED

  @AC_DOME-16_AC7 @corner @DOME-R17 @alignOffering
  Scenario: DOME-16 AC7 (corner)
    Given the onboarding has state DEACTIVATING
    And svc-1 has state PUBLISHED
    When I send PUT /domeBridge/v1/offerings/svc-1 with aiServiceVersion 1.1 and its description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState
    And no call reaches DOME

  @AC_DOME-16_AC8 @corner @DOME-R24 @AD-07 @alignOffering
  Scenario: DOME-16 AC8 (corner)
    Given svc-1 has state ALIGNING
    And the replica that worked on it stopped
    When its lease expires
    Then another replica finishes the alignment
