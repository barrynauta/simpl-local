# Generated from DOME-12.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-12 @P2
Feature: DOME-12 [API] Federation Manager configures the publication connection with DOME
  As a Federation Manager,
  I want to connect the data space to DOME with the credentials DOME gave us,
  so that the data space AI services can be published in DOME.

  @D12 @D4
  @AC_DOME-12_AC1 @main @DOME-R14 @DOME-R15 @putPublicationConnection
  Scenario: DOME-12 AC1 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the secret dome-credentials holds a credential that DOME accepts
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 200 OK with state CONNECTED and a publicationSchemaVersion
    And the Schema Manager holds a schema of type DOME_PUBLICATION of that version

  @D4 @D26 @negative
  @AC_DOME-12_AC2 @main @DOME-R14 @putPublicationConnection
  Scenario: DOME-12 AC2 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the environment of the onboarding declares a token endpoint
    And the secret dome-credentials holds a credential that DOME refuses
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused
    And the onboarding still has state APPROVED

  @negative
  @AC_DOME-12_AC3 @main @DOME-R15 @putPublicationConnection
  Scenario: DOME-12 AC3 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the Schema Manager cannot provide the DOME publication schema
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And the onboarding still has state APPROVED

  @negative
  @AC_DOME-12_AC4 @corner @putPublicationConnection
  Scenario: DOME-12 AC4 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state REQUESTED
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D4 @BLG-err-sanit
  @AC_DOME-12_AC5 @corner @DOME-R14 @Q4 @AD-08 @putPublicationConnection
  Scenario: DOME-12 AC5 (corner)
    Given the secret dome-credentials holds the value s3cr3t-value
    When the publication connection is configured with credentialsSecretRef dome-credentials
    Then neither the answer, nor GET /domeBridge/v1/onboarding, nor the technical log contains s3cr3t-value

  @negative
  @AC_DOME-12_AC6 @corner @DOME-R23 @putPublicationConnection
  Scenario: DOME-12 AC6 (corner)
    Given I am authenticated without the Federation Manager role
    And the onboarding has state APPROVED
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 403 Forbidden

  @AC_DOME-12_AC7 @main @DOME-R14 @putPublicationConnection
  Scenario: DOME-12 AC7 (main)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED
    And the secret dome-credentials-2 holds a credential that DOME accepts
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials-2 and the current If-Match
    Then I receive 200 OK with state CONNECTED
    And a later publication request uses the credential of dome-credentials-2 and not the earlier one

  @D25
  @AC_DOME-12_AC8 @corner @DOME-R23 @putPublicationConnection
  Scenario: DOME-12 AC8 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the secret dome-credentials holds a credential that DOME accepts
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 200 OK
    And the structured log holds one audit entry with my user, the time, the action putPublicationConnection and the result success

  @D4 @D26 @negative @D5
  @AC_DOME-12_AC9 @corner @DOME-R14 @putPublicationConnection
  Scenario: DOME-12 AC9 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And no secret named missing-secret exists
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef missing-secret and the current If-Match
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:unknownSecretReference
    And the onboarding still has state APPROVED

  @D4 @D26 @negative
  @AC_DOME-12_AC10 @corner @I10 @putPublicationConnection
  Scenario: DOME-12 AC10 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the environment of the onboarding declares a token endpoint
    And the DOME token endpoint does not answer
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 503 Service Unavailable with problem type urn:problem-type:simpl:domeBridge:domeUnavailable
    And the onboarding still has state APPROVED

  @D4 @D26 @negative
  @AC_DOME-12_AC11 @corner @I10 @DOME-R11 @putPublicationConnection
  Scenario: DOME-12 AC11 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the environment of the onboarding declares a token endpoint
    And the DOME token endpoint answers 500
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:domeError
    And the onboarding still has state APPROVED

  @D4
  @AC_DOME-12_AC12 @corner @I10 @putPublicationConnection
  Scenario: DOME-12 AC12 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    And the environment of the onboarding declares no token endpoint
    And the secret dome-credentials exists
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and the current If-Match
    Then I receive 200 OK with state CONNECTED
    And no token request reaches DOME

  @no_onboarding @negative
  @AC_DOME-12_AC13 @corner @putPublicationConnection
  Scenario: DOME-12 AC13 (corner)
    Given I am authenticated with the Federation Manager role
    And the data space has no onboarding
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and If-Match "1"
    Then I receive 404 Not Found

  @AC_DOME-12_AC14 @corner @DOME-R14 @putPublicationConnection
  Scenario: DOME-12 AC14 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state CONNECTED with the secret dome-credentials
    And the environment of the onboarding declares a token endpoint
    And the secret dome-credentials-2 holds a credential that DOME refuses
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials-2 and the current If-Match
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:credentialsRefused
    And a later publication request uses the credential of dome-credentials

  @negative
  @AC_DOME-12_AC15 @corner @putPublicationConnection
  Scenario: DOME-12 AC15 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with an empty body and the current If-Match
    Then I receive 400 Bad Request with a problem body whose invalidParams names credentialsSecretRef

  @negative
  @AC_DOME-12_AC16 @corner @putPublicationConnection
  Scenario: DOME-12 AC16 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED and version 2
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials and If-Match "1"
    Then I receive 412 Precondition Failed with problem type urn:problem-type:simpl:domeBridge:versionMismatch
    And the onboarding still has state APPROVED

  @negative
  @AC_DOME-12_AC17 @corner @putPublicationConnection
  Scenario: DOME-12 AC17 (corner)
    Given I am authenticated with the Federation Manager role
    And the onboarding has state APPROVED
    When I send PUT /domeBridge/v1/onboarding/publicationConnection with credentialsSecretRef dome-credentials without If-Match
    Then I receive 428 Precondition Required with problem type urn:problem-type:simpl:domeBridge:versionRequired
    And the onboarding still has state APPROVED
