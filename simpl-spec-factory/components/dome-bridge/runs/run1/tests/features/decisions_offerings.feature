@decisions
Feature: Offering records (decisions)

  @D14 @negative @AC_DOME-15_AC3
  Scenario: every listed field is required, absent, null or empty
    Given the onboarding has state CONNECTED
    When the GA AI services publish "svc-map" with the description
      """
      {"name": ""}
      """
    Then the answer is 422 with problem mappingFailed
    And invalidParams names name
    And invalidParams names description
    When the GA AI services publish "svc-map" with the description
      """
      {"description": null}
      """
    Then the answer is 422 with problem mappingFailed
    And invalidParams names name
    And invalidParams names description
    And no record exists for "svc-map"
    And DOME got no call

  @D14 @negative
  Scenario: a value of another JSON type is refused
    Given the onboarding has state CONNECTED
    When the GA AI services publish "svc-type" with the description
      """
      {"name": 5, "description": "d"}
      """
    Then the answer is 422 with problem mappingFailed
    And invalidParams names name
    And no record exists for "svc-type"

  @D14 @D15 @D4
  Scenario: the mapping, the version and the external reference
    Given the onboarding has state CONNECTED
    When the GA AI services publish "svc-1" with the description
      """
      {"name": "AI Service {sid:svc-1}", "description": "Factory test service version 1.0", "secretNote": "not in the schema"}
      """
    Then the answer is 202
    And the record of "svc-1" reaches PUBLISHED
    And the DOME offering of "svc-1" has the mapped properties of version 1.0
    And the writes for "svc-1" carried a bearer token of the token endpoint

  @D39 @D14
  Scenario: a PUT with the same version is aligned
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    When publisher sends PUT "/offerings/{sid:svc-1}"
      """
      {"aiServiceVersion": "1.0", "description": {"name": "Changed", "description": "Changed text"}}
      """
    Then the answer is 202
    And the answer field "state" is "ALIGNING"
    And the record of "svc-1" reaches PUBLISHED
    And DOME receives a patch on the same offering id and no create or retire
    And the DOME offering of "svc-1" has name "Changed" and description "Changed text"
    And every change of "svc-1" kept the external reference

  @D21 @negative
  Scenario Outline: PUT on a record in state <state> is refused
    Given <setup>
    When publisher sends PUT "/offerings/{sid:svc-1}"
      """
      {"aiServiceVersion": "1.1", "description": {"name": "n", "description": "d"}}
      """
    Then the answer is 409 with problem invalidState

    Examples:
      | state       | setup                                     |
      | FAILED      | svc-1 has state FAILED with no domeOfferingId |
      | PUBLISHING  | svc-1 has state PUBLISHING                |
      | WITHDRAWING | svc-1 has state WITHDRAWING               |

  @D4
  Scenario: without a token endpoint the accessToken of the secret is sent
    Given the data space is connected to the environment without token endpoint
    When the GA AI services publish "svc-nt"
    Then the answer is 202
    And the record of "svc-nt" reaches PUBLISHED
    And the writes for "svc-nt" carried a bearer token of the secret key accessToken

  @D4 @D26 @negative
  Scenario: a secret without the needed key fails at the first attempt
    Given the data space is connected to the environment without token endpoint with a secret without accessToken
    When the GA AI services publish "svc-nk"
    Then the answer is 202
    And the record of "svc-nk" reaches FAILED
    And the answer field "attempts" is 1
    And DOME got no call

  @D10 @negative
  Scenario: a long DOME reason is cut
    Given the onboarding has state CONNECTED
    And DOME rejects the create for "svc-long" with a reason of 800 characters
    When the GA AI services publish "svc-long"
    Then the record of "svc-long" reaches FAILED
    And the failureReason is cut at 500 characters of DOME's reason

  @D17 @D41 @negative
  Scenario: a 404 on a patch records FAILED
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME answers 404 to the change of "svc-1"
    When publisher sends PUT "/offerings/{sid:svc-1}"
      """
      {"aiServiceVersion": "1.1", "description": {"name": "n", "description": "d"}}
      """
    Then the record of "svc-1" reaches FAILED
    And the failureReason is "offering unknown in DOME (404)"
    And DOME got one change and no create for "svc-1", and attempts is 1

  @D41
  Scenario: a 404 on a retire does not stop a deactivation
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME answers 404 to the retire of "svc-1"
    Then fm deactivates the onboarding and it ends DEACTIVATED
    And the record of "svc-1" reaches WITHDRAWN
    And the answer has no field "failureReason"

  @D41 @D25
  Scenario: a 404 on the retire of a withdrawal is a success
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    And DOME answers 404 to the retire of "svc-1"
    When publisher sends DELETE "/offerings/{sid:svc-1}"
    Then the answer is 202
    And the record of "svc-1" reaches WITHDRAWN
    And the answer has no field "failureReason"
    And the withdrawal of "svc-1" ends with a success audit entry

  @D41 @D16
  Scenario: a 404 on the retire of a looked up offering ends WITHDRAWN
    Given DOME holds a live offering for svc-1, created by an attempt whose answer timed out
    And DOME answers 404 to the withdrawal
    When publisher sends DELETE "/offerings/{sid:svc-1}"
    Then the answer is 202
    And the record of "svc-1" reaches WITHDRAWN
    And the answer has no field "failureReason"

  @D21 @negative
  Scenario: DELETE on a record that is being withdrawn is refused
    Given svc-1 has state WITHDRAWING
    When publisher sends DELETE "/offerings/{sid:svc-1}"
    Then the answer is 409 with problem invalidState

  @D27 @D40 @negative
  Scenario: an over-limit PUT on an offering is a bad request
    Given svc-1 has state PUBLISHED with aiServiceVersion 1.0
    When publisher sends PUT "/offerings/{sid:svc-1}"
      """
      {"aiServiceVersion": "{x:51}", "description": {"name": "n", "description": "d"}}
      """
    Then the answer is 400 with problem badRequest
    And invalidParams names aiServiceVersion
    And DOME got no call

  @D14 @stack
  Scenario: a field with no TMF620 property is sent as a top-level property
    Given the DOME publication schema requires the field provider
    When the GA AI services publish "svc-prov"
    Then the answer is 202
    And the record of "svc-prov" reaches PUBLISHED
    And the DOME offering of "svc-prov" has provider "Acme"

  @D15 @D16
  Scenario: of two found offerings the one updated last is taken
    Given the onboarding has state CONNECTED
    When DOME holds two offerings for "svc-1" when the first create fails
    Then the record of "svc-1" is PUBLISHED with the offering updated last

  @D10 @negative
  Scenario: control characters are removed from the DOME reason
    Given the onboarding has state CONNECTED
    And DOME rejects the create for "svc-ctl" with a reason that holds control characters
    When the GA AI services publish "svc-ctl"
    Then the record of "svc-ctl" reaches FAILED
    And the failureReason has no control character
