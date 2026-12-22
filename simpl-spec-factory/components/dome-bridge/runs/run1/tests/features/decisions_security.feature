@decisions
Feature: Authentication, authorisation and input forms (decisions)

  @D2 @OWA-API5 @negative
  Scenario: every operation refuses a call without a token
    When every operation is called with no token
    Then every call answers 401

  @D2 @OWA-API5 @negative
  Scenario Outline: <user> is refused on every operation of another role
    When every operation of another role is called by <user>
    Then every call answers 403

    Examples:
      | user      |
      | fm        |
      | qma       |
      | publisher |
      | norole    |

  @D3 @negative @BLG-err-problem
  Scenario Outline: <token> answers 401
    When listDomeEnvironments is called with <token>
    Then the answer is 401 with problem unauthorized

    Examples:
      | token                          |
      | a token that is no JWT         |
      | a token with a changed signature |
      | an unsigned token              |
      | an expired token               |

  @D5 @D40 @negative
  Scenario Outline: the secret name "<name>" is refused
    Given the onboarding has state APPROVED
    When fm sends PUT "/onboarding/publicationConnection" with If-Match current
      """
      {"credentialsSecretRef": "<name>"}
      """
    Then the answer is 400 with problem badRequest
    And invalidParams names credentialsSecretRef
    And no onboarding change happened
    And DOME got no call

    Examples:
      | name          |
      | ../other      |
      | a/b           |
      | a.b           |
      | Upper         |
      | -leading      |
      | {x:64}        |

  @D28 @negative @AC_DOME-15_AC30
  Scenario Outline: an aiServiceId with other characters is refused in the body
    Given the onboarding has state CONNECTED
    When publisher sends POST "/offerings"
      """
      {"aiServiceId": "<id>", "aiServiceVersion": "1.0", "description": {"name": "n", "description": "d"}}
      """
    Then the answer is 400 with problem badRequest
    And invalidParams names aiServiceId
    And DOME got no call

    Examples:
      | id        |
      | a b       |
      | a/b       |
      | ümlaut    |

  @D28 @negative
  Scenario: an aiServiceId with other characters is refused in the path
    When publisher sends GET "/offerings/a%20b"
    Then the answer is 400 with problem badRequest
    And invalidParams names aiServiceId

  @D28
  Scenario: an aiServiceId with a dot, an underscore and a tilde is accepted
    Given the onboarding has state CONNECTED
    When the GA AI services publish the id with the characters ". _ ~"
    Then the answer is 202
    And the record with the characters ". _ ~" reaches PUBLISHED and names its id

  @D5
  Scenario: a secret name of 63 characters is accepted
    Given the onboarding has state APPROVED
    When fm connects with a secret name of 63 characters
    Then the answer is 200
    And the answer field "state" is "CONNECTED"

  @D26 @negative @stack
  Scenario: OpenBao that does not answer is an internal error
    Given the onboarding has state APPROVED
    And the secret dome-credentials exists
    And OpenBao does not answer
    When fm connects with the secret dome-credentials
    Then the answer is 500 with problem internalError
    And no onboarding change happened

  @D38 @OWA-API3
  Scenario: unknown properties in a request body are ignored
    Given no discovery configuration exists
    When fm sends PUT "/discoveryConfiguration"
      """
      {"environment": "sandbox", "version": 42, "updatedBy": "somebody", "unknown": true}
      """
    Then the answer is 201
    And the answer field "version" is 1

  @D38 @negative @BLG-err-problem
  Scenario: a method the path does not have is a problem
    When fm sends DELETE "/domeEnvironments"
    Then the answer is 405

  @D38 @D40 @negative
  Scenario: PATCH of the profile takes merge patch only
    Given the onboarding has state CONNECTED
    When fm sends the text "{}" as application/json to PATCH "/onboarding/profile" with If-Match current
    Then the answer is 415 with problem unsupportedMediaType
    And no onboarding change happened
