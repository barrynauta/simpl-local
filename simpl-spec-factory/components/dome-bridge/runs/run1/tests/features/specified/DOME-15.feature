# Generated from DOME-15.md by gherkin.py. Do not edit: change the story and run gherkin.py again.
@DOME-15 @P3
Feature: DOME-15 [API] Governance Authority AI services publish an AI service as a DOME offering
  As a Governance Authority AI services,
  I want to publish a data space AI service marked for publication as a DOME offering,
  so that buyers outside the data space can find it in DOME.

  @D14 @D15 @D22
  @AC_DOME-15_AC1 @main @DOME-R18 @AD-07 @publishOffering @getOffering
  Scenario: DOME-15 AC1 (main)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME accepts the offering
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema
    Then I receive 202 Accepted with state PUBLISHING
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with a domeOfferingId and an href to DOME

  @negative
  @AC_DOME-15_AC2 @main @DOME-R18 @publishOffering
  Scenario: DOME-15 AC2 (main)
    Given the onboarding has state APPROVED
    And I call with the service account of the GA AI services
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0 and a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded
    And no call reaches DOME

  @negative @D14 @stack
  @AC_DOME-15_AC3 @main @DOME-R15 @AD-06 @publishOffering
  Scenario: DOME-15 AC3 (main)
    Given the onboarding has state CONNECTED
    And the DOME publication schema requires the field provider
    When I send POST /domeBridge/v1/offerings for svc-1 with a description without provider
    Then I receive 422 Unprocessable Entity with problem type urn:problem-type:simpl:domeBridge:mappingFailed whose invalidParams names provider
    And no call reaches DOME

  @D22 @D10
  @AC_DOME-15_AC4 @main @DOME-R18 @Q11 @getOffering
  Scenario: DOME-15 AC4 (main)
    Given the onboarding has state CONNECTED
    And DOME answers 503 to every attempt to create the offering for svc-1
    When the Bridge has made its first attempt and 3 retries
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason and attempts 4

  @D23
  @AC_DOME-15_AC5 @corner @DOME-R18 @publishOffering
  Scenario: DOME-15 AC5 (corner)
    Given svc-1 version 1.0 was already requested
    And its record has state PUBLISHED
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0 and its description again
    Then I receive 200 OK with the existing record
    And DOME holds one offering for svc-1

  @negative @D2
  @AC_DOME-15_AC6 @corner @A4 @publishOffering
  Scenario: DOME-15 AC6 (corner)
    Given I am authenticated with the Federation Manager role only
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0
    Then I receive 403 Forbidden

  @negative
  @AC_DOME-15_AC7 @corner @publishOffering
  Scenario: DOME-15 AC7 (corner)
    Given I send no bearer token
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1 and aiServiceVersion 1.0
    Then I receive 401 Unauthorized

  @D22 @D10
  @AC_DOME-15_AC8 @main @DOME-R18 @Q11 @getOffering
  Scenario: DOME-15 AC8 (main)
    Given the onboarding has state CONNECTED
    And DOME answers 400 to the create for svc-1 with the reason category missing
    When the Bridge has made its first attempt
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that contains category missing and attempts 1

  @D25
  @AC_DOME-15_AC9 @corner @DOME-R23 @publishOffering
  Scenario: DOME-15 AC9 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME accepts the offering
    When I send POST /domeBridge/v1/offerings with aiServiceId svc-1, aiServiceVersion 1.0 and a description that satisfies the DOME publication schema
    Then I receive 202 Accepted
    And the structured log holds one audit entry for the request with the service account, the time, the action publishOffering and the result accepted
    And after the publication ends a second entry with the result success

  @AC_DOME-15_AC10 @corner @DOME-R18 @publishOffering
  Scenario: DOME-15 AC10 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state FAILED with no domeOfferingId
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then I receive 202 Accepted with state PUBLISHING

  @AC_DOME-15_AC11 @corner @DOME-R18 @A13 @publishOffering
  Scenario: DOME-15 AC11 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state WITHDRAWN
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then I receive 202 Accepted with state PUBLISHING
    And the Bridge creates a new DOME offering
    And the retired DOME offering stays retired

  @AC_DOME-15_AC12 @corner @DOME-R18 @DOME-R19 @publishOffering
  Scenario: DOME-15 AC12 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state FAILED with a domeOfferingId
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then I receive 202 Accepted
    And the Bridge patches that DOME offering and creates no new one

  @negative
  @AC_DOME-15_AC13 @corner @DOME-R19 @publishOffering
  Scenario: DOME-15 AC13 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 has a record with version 1.0 in state PUBLISHED
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @negative @E7 @stack
  @AC_DOME-15_AC14 @corner @DOME-R15 @publishOffering
  Scenario: DOME-15 AC14 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And the DOME publication schema is not in memory
    And the Schema Manager cannot provide it
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then I receive 502 Bad Gateway with problem type urn:problem-type:simpl:domeBridge:schemaNotLoaded
    And no record is stored

  @D19 @replica @stack
  @AC_DOME-15_AC15 @corner @DOME-R24 @AD-07 @publishOffering
  Scenario: DOME-15 AC15 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 has state PUBLISHING
    And the replica that worked on it stopped
    When its lease expires
    Then another replica finishes the work
    And DOME holds one offering for svc-1

  @D16 @D15
  @AC_DOME-15_AC16 @corner @DOME-R18 @AD-07 @publishOffering
  Scenario: DOME-15 AC16 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME created the offering for svc-1 but the answer timed out
    When the Bridge retries
    Then it first looks the offering up in DOME by the data space and aiServiceId in the external reference attribute
    And DOME holds one offering for svc-1

  @AC_DOME-15_AC17 @corner @DOME-R18 @A12 @publishOffering
  Scenario: DOME-15 AC17 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state FAILED with no domeOfferingId
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description
    Then I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1

  @AC_DOME-15_AC18 @corner @DOME-R19 @A12 @publishOffering
  Scenario: DOME-15 AC18 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state FAILED with a domeOfferingId
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description
    Then I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1
    And the Bridge patches that DOME offering and creates no new one

  @AC_DOME-15_AC19 @corner @DOME-R18 @A12 @A13 @publishOffering
  Scenario: DOME-15 AC19 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state WITHDRAWN
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description
    Then I receive 202 Accepted with state PUBLISHING and aiServiceVersion 1.1
    And the Bridge creates a new DOME offering
    And the retired DOME offering stays retired

  @D16 @D15
  @AC_DOME-15_AC20 @corner @A13 @A16 @AD-07 @publishOffering
  Scenario: DOME-15 AC20 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 was published and then withdrawn
    And it is published again, DOME creates the new offering and the answer times out
    When the Bridge retries
    Then the look up by the external reference takes the new offering, not the retired one
    And DOME holds one offering for svc-1 that is not retired

  @D23
  @AC_DOME-15_AC21 @corner @DOME-R18 @publishOffering
  Scenario: DOME-15 AC21 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state PUBLISHING
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with its description again
    Then I receive 200 OK with the existing record
    And there is one record and DOME holds one offering for svc-1

  @D23
  @AC_DOME-15_AC22 @corner @DOME-R18 @publishOffering
  Scenario: DOME-15 AC22 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And no record exists for svc-1
    When two identical POST /domeBridge/v1/offerings requests for svc-1 version 1.0 with a valid description arrive at the same moment
    Then one answer is 202 Accepted and the other is 200 OK with the same record
    And there is one record and DOME holds one offering for svc-1

  @negative
  @AC_DOME-15_AC23 @corner @DOME-R19 @publishOffering
  Scenario: DOME-15 AC23 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And svc-1 version 1.0 has state PUBLISHING
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.1 with a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:invalidState

  @D22 @D10
  @AC_DOME-15_AC24 @corner @DOME-R18 @publishOffering @getOffering
  Scenario: DOME-15 AC24 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME answers 429 to the first attempt to create the offering for svc-1 and accepts the first retry
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state PUBLISHED with attempts 2

  @D22 @D10
  @AC_DOME-15_AC25 @corner @DOME-R18 @publishOffering @getOffering
  Scenario: DOME-15 AC25 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME answers 422 to the create for svc-1 with a reason
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with that failureReason and attempts 1
    And the create is not retried

  @D16 @D15 @D22
  @AC_DOME-15_AC26 @corner @DOME-R17 @DOME-R18 @AD-07 @publishOffering @getOffering
  Scenario: DOME-15 AC26 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME creates the offering for svc-1 on the last attempt and the answer times out, after 3 failed attempts
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then the Bridge looks the offering up in DOME before it records the result
    And GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a domeOfferingId

  @D4 @D26 @negative
  @AC_DOME-15_AC27 @corner @DOME-R18 @publishOffering @getOffering
  Scenario: DOME-15 AC27 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And DOME refuses the credentials of the data space
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1
    And the create is not retried

  @D4 @D26 @negative
  @AC_DOME-15_AC28 @corner @DOME-R18 @publishOffering @getOffering
  Scenario: DOME-15 AC28 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And the DOME credential secret is missing or cannot be read
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 250 seconds, answers state FAILED with a failureReason that names the credentials and attempts 1
    And no call reaches DOME

  @negative
  @AC_DOME-15_AC29 @corner @DOME-R17 @publishOffering
  Scenario: DOME-15 AC29 (corner)
    Given the data space was deactivated
    And I call with the service account of the GA AI services
    And svc-1 has state WITHDRAWN
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then I receive 409 Conflict with problem type urn:problem-type:simpl:domeBridge:notOnboarded
    And no call reaches DOME

  @negative
  @AC_DOME-15_AC30 @corner @publishOffering
  Scenario: DOME-15 AC30 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    When I send POST /domeBridge/v1/offerings with aiServiceVersion 1.0 and a description and no aiServiceId
    Then I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId

  @negative @D28
  @AC_DOME-15_AC31 @corner @publishOffering
  Scenario: DOME-15 AC31 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    When I send POST /domeBridge/v1/offerings with an aiServiceId of 201 characters, aiServiceVersion 1.0 and a description
    Then I receive 400 Bad Request with a problem body whose invalidParams names aiServiceId

  @negative
  @AC_DOME-15_AC32 @corner @getOffering
  Scenario: DOME-15 AC32 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And no offering exists for svc-9
    When I send GET /domeBridge/v1/offerings/svc-9
    Then I receive 404 Not Found

  @D16 @D15 @D22
  @AC_DOME-15_AC33 @corner @DOME-R17 @DOME-R18 @A17 @publishOffering @getOffering
  Scenario: DOME-15 AC33 (corner)
    Given the onboarding has state CONNECTED
    And I call with the service account of the GA AI services
    And every attempt to create the offering for svc-1 times out
    And the lookup before each retried create answers that DOME holds no offering
    And DOME answers 503 to the lookup after the last create attempt and to every retry of that lookup
    When I send POST /domeBridge/v1/offerings for svc-1 version 1.0 with a valid description
    Then GET /domeBridge/v1/offerings/svc-1 later, within 380 seconds, answers state FAILED with a failureReason and no domeOfferingId
