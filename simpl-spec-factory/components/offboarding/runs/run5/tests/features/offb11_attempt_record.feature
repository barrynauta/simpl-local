@OFFB-11
Feature: OFFB-11 Every off-boarding attempt is recorded and can be read

  Background:
    Given I am "operator1"

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13
  Scenario: a COMPLETED attempt reads back with every member, the reason and the operator
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P with reason "Participant asked to leave, case GA-2026-114."
    Then the answer is 201
    When I read the last attempt of P
    Then the answer is 200
    And the answer matches the Offboarding schema
    And the body has the members of a recorded attempt and no forcedRequest and no recovered
    And reason is "Participant asked to leave, case GA-2026-114."
    And requestedBy is the subject of "operator1"
    And result is "COMPLETED"
    And requestedAt is not later than finishedAt

  @AC_OFFB-11_AC2
  Scenario: a STOPPED attempt shows every check and the count of each FAILED check
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    And the Catalogue reports 2 active resource descriptions for P
    When I off-board P
    Then the answer is 201
    When I read the last attempt of P
    Then the answer is 200
    And the check "ACTIVE_CONTRACTS" has outcome "FAILED" with activeCount 1
    And the check "ACTIVE_RESOURCE_DESCRIPTIONS" has outcome "FAILED" with activeCount 2

  @AC_OFFB-11_AC3
  Scenario: an INTERRUPTED attempt reads back with the counts of its answer
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | a          | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    Then the answer is 201
    When I read the last attempt of P
    Then the answer is 200
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the attempt read equals the answer in every member except notification

  @AC_OFFB-11_AC4 @negative
  Scenario Outline: a refused call leaves no attempt record and one log line with the correlation id
    Given <setup>
    And <who>
    And I send the header "X-Correlation-Id" with the value "offb-{RID}"
    When I <call>
    Then the answer is <status> in the D4 problem form
    And no attempt record of P is logged
    And a structured log line carries my correlation id, the participant id of P and the status <status>

    Examples:
      | setup                     | who                    | call                                          | status |
      | participant P is ACTIVE   | I am not authenticated | off-board P                                   | 401    |
      | participant P is ACTIVE   | I am "notary1"         | off-board P                                   | 403    |
      | participant P is ACTIVE   | I am "operator1"       | off-board P with a reason of 5 characters     | 400    |
      | participant P does not exist | I am "operator1"    | off-board P                                   | 404    |
      | participant P is ACTIVE   | I am "operator1"       | call DELETE "/v1/participants/{P}/offboardings" | 405  |
      | participant P is ACTIVE   | I am "operator1"       | off-board P with the Accept header "text/csv" | 406    |
      | participant P is OFFBOARDED | I am "operator1"     | off-board P                                   | 409    |
      | participant P is ACTIVE   | I am "operator1"       | off-board P with a JSON body of 16500 bytes   | 413    |
      | participant P is ACTIVE   | I am "operator1"       | off-board P with a body of 200 bytes sent as "text/plain" | 415 |

  @AC_OFFB-11_AC4 @negative
  Scenario: the log line of a refusal with a valid token carries the caller's user id
    Given participant P is ACTIVE
    And I am "notary1"
    And I send the header "X-Correlation-Id" with the value "offb-{RID}-uid"
    When I off-board P
    Then the answer is 403 with problem type "accessDenied"
    And a structured log line carries my correlation id, the participant id of P and the status 403
    And the log line carries the user id of "notary1"

  @AC_OFFB-11_AC5 @negative
  Scenario: reading an attempt without IATTR_M gives 403
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    Given I am "notary1"
    When I read the last attempt of P
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-11_AC6 @negative
  Scenario: an unknown attempt id gives 404
    Given participant P is ACTIVE
    When I read the attempt id "{P}" of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC6 @negative
  Scenario: an attempt read under another participant gives 404
    Given P is an ACTIVE consumer whose checks pass
    And participant Q is ACTIVE
    When I off-board P
    Then the answer is 201
    When I read the last attempt of P under participant Q
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC7 @negative
  Scenario: reading an attempt without a token gives 401
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    Given I am not authenticated
    When I read the last attempt of P
    Then the answer is 401 with problem type "authenticationRequired"

  @AC_OFFB-11_AC8 @negative
  Scenario Outline: an id that is not a UUID gives 400
    Given participant P is ACTIVE
    When I call GET "<path>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | path                                                                  |
      | /v1/participants/{P}/offboardings/not-a-uuid                          |
      | /v1/participants/not-a-uuid/offboardings/3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11 |

  @AC_OFFB-11_AC9 @negative
  Scenario: an Accept header without JSON gives 406
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    When I read the last attempt of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-11_AC10 @store_down @negative
  Scenario: the store is unavailable: reading an attempt gives 503
    Given participant P is ACTIVE
    And the calls go to the store-down backend
    When I read the attempt id "3f1e0c52-8a6b-4d39-9f0e-0d2b8f5a7c11" of P
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-11_AC12
  Scenario: a read gives the same values later, also after a later attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then the answer is 201
    And I note the answer as "A1"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    Then the answer is 201
    When I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-11_AC14
  Scenario: neither the log line nor the record hold the e-mail address or a token
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal-{RID}@acme.example"
    When I off-board P
    Then the answer is 201
    And neither the log lines nor the record of P hold its e-mail address or a bearer token

  @AC_OFFB-11_AC15 @D139 @Q108
  Scenario: the log line holds the attempt record as a nested object
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the attempt record of the last attempt of P is logged as a nested object under "offboarding"

  @AC_OFFB-11_AC15 @D123 @E104
  Scenario: the database role of the service cannot update or delete attempt entries
    Given I am "operator1"
    And P is an ACTIVE consumer whose checks pass
    When I off-board P with reason "Participant asked to leave, case GA-{RID}-grants."
    Then the answer is 201
    And the database role of the service may not update or delete the entries that hold the last attempt of P

  @AC_OFFB-11_AC16 @D155
  Scenario: a running attempt is not found, and found once it has ended
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers PUT status OFFBOARDED for P after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And I read the running attempt of P
    Then the answer is 404 with problem type "resourceNotFound"
    And the background off-boarding of P answers 201 with result "COMPLETED"
    When I read the last attempt of P
    Then the answer is 200
    And result is "COMPLETED"

  @AC_OFFB-11_AC18 @Q104 @E123 @slow
  Scenario: the store is lost before the end entry: 503, then the recovery job records COMPLETED and releases one e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers PUT status OFFBOARDED for P after 8 seconds
    When I start the off-boarding of P in the background on the lock-test backend
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the store is stopped
    Then the background off-boarding of P answers 503
    When the store is started again
    Then exactly one EmailNotification for P is published within 90 seconds
    When I read the attempt named in the EmailNotification for P
    Then the answer is 200
    And result is "COMPLETED"
    And the member "recovered" is true
