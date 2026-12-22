@decisions
Feature: Order of checks, versions, profile and health (decisions)

  @D23 @negative
  Scenario: a missing token comes before a large body
    When anonymous sends a 1100000 byte application/json body to POST "/onboarding"
    Then the answer is 401

  @D23 @negative
  Scenario: a missing role comes before a large body
    When norole sends a 1100000 byte application/json body to POST "/onboarding"
    Then the answer is 403

  @D23 @negative
  Scenario: the size comes before the media type
    When fm sends a 1100000 byte text/plain body to POST "/onboarding"
    Then the answer is 413 with problem payloadTooLarge

  @D23 @negative
  Scenario: the media type comes before the syntax
    When fm sends the text "{broken" as text/plain to POST "/onboarding"
    Then the answer is 415 with problem unsupportedMediaType

  @D23 @negative
  Scenario: broken JSON is a bad request
    When fm sends the text "{broken" as application/json to POST "/onboarding"
    Then the answer is 400 with problem badRequest

  @D23 @negative
  Scenario: a missing If-Match comes before the state check
    Given the onboarding has state CONNECTED
    When fm sends POST "/onboarding/decision"
      """
      {"decision": "APPROVED"}
      """
    Then the answer is 428 with problem versionRequired

  @D23 @negative
  Scenario: a stale If-Match comes before the state check
    Given the onboarding has state CONNECTED
    When fm sends POST "/onboarding/decision" with If-Match stale
      """
      {"decision": "APPROVED"}
      """
    Then the answer is 412 with problem versionMismatch

  @D23 @negative
  Scenario: the body is checked before the state
    Given the onboarding has state APPROVED
    When publisher sends POST "/offerings"
      """
      {"aiServiceVersion": "1.0", "description": {"name": "n", "description": "d"}}
      """
    Then the answer is 400 with problem badRequest

  @D23 @negative
  Scenario: the state is checked before the publication schema
    Given the onboarding has state APPROVED
    When the GA AI services publish "svc-order" with the description
      """
      {"name": "only a name"}
      """
    Then the answer is 409 with problem notOnboarded
    And no record exists for "svc-order"

  @D23 @negative @AC_DOME-2_AC3
  Scenario: an update to an environment that is not declared is refused
    Given the discovery configuration has version 2
    When fm sends PUT "/discoveryConfiguration" with If-Match current
      """
      {"environment": "unknown-env"}
      """
    Then the answer is 422 with problem unknownEnvironment
    And the discovery configuration has version 2

  @D23 @negative
  Scenario: If-Match while nothing is stored is a version mismatch
    Given no discovery configuration exists
    When fm sends PUT "/discoveryConfiguration" with If-Match "1"
      """
      {"environment": "sandbox"}
      """
    Then the answer is 412 with problem versionMismatch
    And there is no discovery configuration

  @D42 @negative @AC_DOME-2_AC13
  Scenario: a refused Accept header changes nothing on a 204 operation
    Given the discovery configuration has version 2
    When fm sends DELETE "/discoveryConfiguration" with Accept image/png
    Then the answer is 406 with problem notAcceptable
    And the discovery configuration has version 2

  @D24 @AC_DOME-5_AC1
  Scenario: the discovery configuration starts again at version 1
    Given the discovery configuration has version 3
    When fm sends DELETE "/discoveryConfiguration" with If-Match current
    Then the answer is 204
    When fm sends PUT "/discoveryConfiguration"
      """
      {"environment": "sandbox"}
      """
    Then the answer is 201
    And the answer field "version" is 1

  @D24 @D39 @D33
  Scenario: a new request goes on with the version and clears the decision
    Given the onboarding has state REQUESTED
    When fm sends POST "/onboarding/decision" with If-Match current
      """
      {"decision": "REJECTED", "note": "no", "domeReference": "DOME-REF-1"}
      """
    Then the answer is 200
    And the answer field "domeReference" is "DOME-REF-1"
    When fm sends GET "/onboarding"
    Then the answer field "domeReference" is "DOME-REF-1"
    And the answer field "decisionNote" is "no"
    When fm sends POST "/onboarding"
      """
      {"environment": "sandbox", "displayName": "Energy Data Space", "contactEmail": "support@energy-space.example", "website": "https://energy-space.example"}
      """
    Then the answer is 201
    And the answer has no field "decisionNote"
    And the answer has no field "domeReference"
    And the answer field "profile.website" is "https://energy-space.example"
    And the version went up

  @D24 @negative
  Scenario: an old If-Match never matches again
    Given the onboarding has state REQUESTED
    And fm keeps the current version
    And the onboarding has state REJECTED
    When fm decides APPROVED with the kept version
    Then the answer is 412 with problem versionMismatch

  @D29 @D40 @negative
  Scenario Outline: the profile patch <patch> is refused
    Given the onboarding has state CONNECTED
    When fm sends PATCH "/onboarding/profile" with If-Match current
      """
      <patch>
      """
    Then the answer is 400 with problem badRequest
    And no onboarding change happened

    Examples:
      | patch                                 |
      | {}                                    |
      | {"displayName": "Energy Data Space"}  |
      | {"unknownProperty": "x"}              |

  @D30 @BLG-evo-object
  Scenario: the environments come as an object with items
    When fm sends GET "/domeEnvironments"
    Then the answer is 200
    And the answer is an object with items that name sandbox and notoken

  @D32 @NFR-07
  Scenario Outline: <path> needs no token
    When the management endpoint "<path>" is read without a token
    Then it answers 200

    Examples:
      | path                        |
      | /actuator/health/liveness   |
      | /actuator/health/readiness  |
      | /actuator/prometheus        |

  @D31 @negative @BLG-trace-w3c
  Scenario: the trace id is the correlationId of a problem
    Given no discovery configuration exists
    When fm sends GET "/discoveryConfiguration"
    Then the answer is 404 with problem notFound
    And the correlationId of the problem is the trace id that was sent

  @D25 @negative
  Scenario: a call without a token is audited as anonymous
    When anonymous sends PUT "/discoveryConfiguration"
      """
      {"environment": "sandbox"}
      """
    Then the answer is 401
    And there is one audit entry for the last request with user anonymous, action putDiscoveryConfiguration and result failure

  @D25 @negative
  Scenario: a denied call is audited
    When norole sends PUT "/discoveryConfiguration"
      """
      {"environment": "sandbox"}
      """
    Then the answer is 403
    And there is one audit entry for the last request with user norole1, action putDiscoveryConfiguration and result failure

  @D25
  Scenario: a read is not audited
    When fm sends GET "/domeEnvironments"
    Then there is no audit entry for the last request

  @D25
  Scenario: a repeated publish answered 200 is one success entry
    Given the onboarding has state CONNECTED
    And svc-1 has state PUBLISHED with aiServiceVersion 1.0
    When the GA AI services publish "svc-1"
    Then the answer is 200
    And there is one audit entry for the last request with user publisher1, action publishOffering and result success

  @D20 @negative
  Scenario Outline: deactivation from <state> is refused
    Given the onboarding has state <state>
    When fm sends POST "/onboarding/deactivation" with If-Match current
    Then the answer is 409 with problem invalidState
    And no onboarding change happened

    Examples:
      | state                   |
      | REQUESTED               |
      | CLARIFICATION_REQUESTED |
      | REJECTED                |
      | WITHDRAWN               |

  @D20
  Scenario: deactivation from APPROVED ends at once
    Given the onboarding has state APPROVED
    Then fm deactivates the onboarding and it ends DEACTIVATED

  @D42 @D25 @negative @AC_DOME-2_AC13
  Scenario: a refused Accept header publishes nothing
    Given the onboarding has state CONNECTED
    When the GA AI services publish "svc-png" with Accept image/png
    Then the answer is 406 with problem notAcceptable
    And there is one audit entry for the last request with user publisher1, action publishOffering and result failure
    And no record exists for "svc-png"
    And DOME got no call

  @D42 @D25 @negative @AC_DOME-2_AC13
  Scenario: a refused Accept header starts no deactivation
    Given the onboarding has state CONNECTED
    When fm deactivates with Accept image/png
    Then the answer is 406 with problem notAcceptable
    And there is one audit entry for the last request with user fm1, action deactivateOnboarding and result failure
    And no onboarding change happened
    And DOME got no call

  @D42 @D38
  Scenario Outline: a request with <accept> is served
    Given no discovery configuration exists
    When fm lists the environments with <accept>
    Then the answer is 200
    When fm creates the discovery configuration with <accept>
    Then the answer is 201

    Examples:
      | accept           |
      | no Accept header |
      | Accept */*       |

  @D23 @D21
  Scenario: a repeated publish is answered 200 while deactivating
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And a slow withdrawal keeps the onboarding DEACTIVATING
    When the GA AI services repeat the publication of "svc-1" while deactivating
    Then the answer is 200 with the record of "svc-1" and DOME got no write for it

  @D21 @D23
  Scenario Outline: DELETE while deactivating follows the record table (<record>)
    Given <record>
    And a slow withdrawal keeps the onboarding DEACTIVATING
    When the GA AI services withdraw "svc-1" while deactivating
    Then the withdrawal is taken, or the record is already WITHDRAWING
    And the record of "svc-1" reaches WITHDRAWN

    Examples:
      | record                                       |
      | svc-1 has state PUBLISHED                    |
      | svc-1 has state FAILED with a domeOfferingId |

  @D23 @negative
  Scenario: a missing resource comes before a missing If-Match
    Given no discovery configuration exists
    When fm sends DELETE "/discoveryConfiguration"
    Then the answer is 404 with problem notFound

  @D24 @D26
  Scenario: secretRemovalRequired stays until a new publication connection
    Given the Bridge is not allowed to delete the secret
    Then fm deactivates the onboarding and it ends DEACTIVATED
    When fm sends POST "/onboarding"
      """
      {"environment": "sandbox", "displayName": "Energy Data Space", "contactEmail": "support@energy-space.example"}
      """
    Then the answer is 201
    And the answer field "secretRemovalRequired" is true
    And the answer has no field "publicationSchemaVersion"
    And the answer has no field "deactivationFailure"
    When fm sends POST "/onboarding/decision" with If-Match current
      """
      {"decision": "APPROVED"}
      """
    Then the answer is 200
    Given the secret dome-credentials exists
    When fm connects with the secret dome-credentials
    Then the answer is 200
    And the answer has no field "secretRemovalRequired"

  @D24
  Scenario: a new request after a failed and then ended deactivation carries no failure
    Given the onboarding has state CONNECTED with a deactivationFailure that names svc-1
    Then fm deactivates the onboarding and it ends DEACTIVATED
    When fm sends POST "/onboarding"
      """
      {"environment": "sandbox", "displayName": "Energy Data Space", "contactEmail": "support@energy-space.example"}
      """
    Then the answer is 201
    And the answer has no field "deactivationFailure"
    And the answer has no field "publicationSchemaVersion"
