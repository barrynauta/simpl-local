# Generated from DOME-1.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-1 @P1
Feature: DOME-1 [API] Federation Manager lists the declared DOME environments
  As a Federation Manager,
  I want to see which DOME environments this deployment can connect to,
  so that I can choose one when I enable DOME discovery.

  @D30
  @AC_DOME-1_AC1 @main @DOME-R01 @AD-09 @listDomeEnvironments
  Scenario: DOME-1 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the deployment declares the DOME environment sandbox
    When I send GET /domeBridge/v1/domeEnvironments
    Then I receive 200 OK
    And items contains sandbox with its base URL

  @D2 @negative @OWA-API5 @BLG-err-problem
  @AC_DOME-1_AC2 @main @DOME-R23 @listDomeEnvironments
  Scenario: DOME-1 AC2 (main)
    Given I am authenticated without the Federation Manager role
    When I send GET /domeBridge/v1/domeEnvironments
    Then I receive 403 Forbidden with a problem body

  @D2 @negative @OWA-API5 @BLG-err-problem
  @AC_DOME-1_AC3 @corner @DOME-R23 @listDomeEnvironments
  Scenario: DOME-1 AC3 (corner)
    Given I send no bearer token
    When I send GET /domeBridge/v1/domeEnvironments
    Then I receive 401 Unauthorized

  @D30 @wip
  @AC_DOME-1_AC4 @corner @AD-09 @listDomeEnvironments
  Scenario: DOME-1 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the deployment declares no DOME environment
    When I send GET /domeBridge/v1/domeEnvironments
    Then I receive 200 OK with an empty items list
