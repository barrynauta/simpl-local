# Generated from DOME-2.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-2 @P1
Feature: DOME-2 [API] Federation Manager enables DOME discovery for the data space
  As a Federation Manager,
  I want to enable the DOME Marketplace as a search scope of my data space,
  so that Consumers can find DOME offerings with the normal Simpl-Open search.

  @D12 @D13 @D24
  @AC_DOME-2_AC1 @main @DOME-R01 @DOME-R04 @putDiscoveryConfiguration
  Scenario: DOME-2 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And no discovery configuration exists
    And the deployment declares the DOME environment sandbox
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 201 Created with environment sandbox and version 1
    And the ETag header is "1"
    And the Schema Manager holds a schema of type DOME_SEARCH whose version equals searchSchemaVersion

  @no_onboarding
  @AC_DOME-2_AC2 @main @DOME-R03 @putDiscoveryConfiguration
  Scenario: DOME-2 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding into DOME and no DOME credentials
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 201 Created with environment sandbox

  @D23 @negative
  @AC_DOME-2_AC3 @main @DOME-R01 @AD-09 @putDiscoveryConfiguration
  Scenario: DOME-2 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And no DOME environment named unknown-env is declared
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment unknown-env
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownEnvironment
    And no configuration is stored

  @D13 @D26 @negative
  @AC_DOME-2_AC4 @main @DOME-R04 @Q8 @putDiscoveryConfiguration
  Scenario: DOME-2 AC4 (main)
    Given I am authenticated with the Federation Manager role
    And the Schema Manager cannot provide the DOME search schema
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And no configuration is stored

  @D2 @negative @OWA-API5
  @AC_DOME-2_AC5 @corner @DOME-R23 @putDiscoveryConfiguration
  Scenario: DOME-2 AC5 (corner)
    Given I am authenticated without the Federation Manager role
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 403 Forbidden
    And no configuration is stored

  @D23 @negative
  @AC_DOME-2_AC6 @corner @putDiscoveryConfiguration
  Scenario: DOME-2 AC6 (corner)
    Given I am authenticated with the Federation Manager role
    When I send PUT /domeBridge/v1/discoveryConfiguration with an empty body
    Then I receive 400 Bad Request with a problem body whose invalidParams names environment

  @D2 @negative @OWA-API5
  @AC_DOME-2_AC7 @corner @DOME-R23 @putDiscoveryConfiguration
  Scenario: DOME-2 AC7 (corner)
    Given I send no bearer token
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 401 Unauthorized
    And no configuration is stored

  @D25
  @AC_DOME-2_AC8 @corner @DOME-R23 @putDiscoveryConfiguration
  Scenario: DOME-2 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And no discovery configuration exists
    And the deployment declares the DOME environment sandbox
    When I send PUT /domeBridge/v1/discoveryConfiguration with environment sandbox
    Then I receive 201 Created
    And the structured log holds one audit entry with my user, the time, the action putDiscoveryConfiguration and the result success

  @D25
  @AC_DOME-2_AC9 @corner @DOME-R23 @putDiscoveryConfiguration @deleteDiscoveryConfiguration @requestOnboarding @prepareOnboardingCorrection @withdrawOnboardingRequest @recordOnboardingDecision @putPublicationConnection @patchOnboardingProfile @recordProfileDecision @deactivateOnboarding @publishOffering @alignOffering @withdrawOffering
  Scenario: DOME-2 AC9 (corner)
    Given the changing operations are putDiscoveryConfiguration, deleteDiscoveryConfiguration, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, alignOffering and withdrawOffering
    And each caller has the role the operation needs
    When each operation is called with a request that succeeds
    Then the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result success
    And for each asynchronous call (deactivateOnboarding, publishOffering, alignOffering, withdrawOffering) one entry with the result accepted at the request and a second entry with the result success when the work ends

  @D25 @negative
  @AC_DOME-2_AC10 @corner @DOME-R23 @putDiscoveryConfiguration @deleteDiscoveryConfiguration @requestOnboarding @prepareOnboardingCorrection @withdrawOnboardingRequest @recordOnboardingDecision @putPublicationConnection @patchOnboardingProfile @recordProfileDecision @deactivateOnboarding @publishOffering @alignOffering @withdrawOffering
  Scenario: DOME-2 AC10 (corner)
    Given the changing operations are those of the previous criterion
    And each caller has the role the operation needs
    When each operation is called with a request that fails
    Then the structured log holds for each synchronous call one audit entry with the user or service account, the time, the operation as action and the result failure
    And for each asynchronous call whose work fails one entry with the result accepted at the request and a second entry with the result failure when the work ends

  @D27 @D40 @Q2 @NFR-04 @negative
  @AC_DOME-2_AC11 @corner @A22 @putDiscoveryConfiguration @searchDome @requestOnboarding @prepareOnboardingCorrection @recordOnboardingDecision @putPublicationConnection @patchOnboardingProfile @recordProfileDecision @publishOffering @alignOffering
  Scenario: DOME-2 AC11 (corner)
    Given the operations with a request body are putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering and alignOffering
    And each caller has the role the operation needs
    When each operation is called with a request body larger than 1 MB
    Then each answers 413 with problem type urn:problem-type:simpl:domeBridge:payloadTooLarge

  @D38 @negative @BLG-err-problem
  @AC_DOME-2_AC12 @corner @A22 @putDiscoveryConfiguration @searchDome @requestOnboarding @prepareOnboardingCorrection @recordOnboardingDecision @putPublicationConnection @patchOnboardingProfile @recordProfileDecision @publishOffering @alignOffering
  Scenario: DOME-2 AC12 (corner)
    Given the operations with a request body are putDiscoveryConfiguration, searchDome, requestOnboarding, prepareOnboardingCorrection, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, publishOffering and alignOffering
    And each caller has the role the operation needs
    When each operation is called with a request body of media type text/plain
    Then each answers 415 with problem type urn:problem-type:simpl:domeBridge:unsupportedMediaType

  @D38 @D42 @negative @BLG-cnt-negot
  @AC_DOME-2_AC13 @corner @A22 @listDomeEnvironments @getDiscoveryConfiguration @putDiscoveryConfiguration @deleteDiscoveryConfiguration @searchDome @getSearchScopeStatus @getOnboarding @requestOnboarding @prepareOnboardingCorrection @withdrawOnboardingRequest @recordOnboardingDecision @putPublicationConnection @patchOnboardingProfile @recordProfileDecision @deactivateOnboarding @publishOffering @getOffering @alignOffering @withdrawOffering
  Scenario: DOME-2 AC13 (corner)
    Given the operations of the Bridge are listDomeEnvironments, getDiscoveryConfiguration, putDiscoveryConfiguration, deleteDiscoveryConfiguration, searchDome, getSearchScopeStatus, getOnboarding, requestOnboarding, prepareOnboardingCorrection, withdrawOnboardingRequest, recordOnboardingDecision, putPublicationConnection, patchOnboardingProfile, recordProfileDecision, deactivateOnboarding, publishOffering, getOffering, alignOffering and withdrawOffering
    And each caller has the role the operation needs
    When each operation is called with an Accept header of image/png
    Then each answers 406 with problem type urn:problem-type:simpl:domeBridge:notAcceptable
