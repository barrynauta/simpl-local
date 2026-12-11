Feature: OFFB-11 Every off-boarding attempt is recorded and can be read back

  Background:
    Given I am "operator1"

  @AC_OFFB-11_AC1 @OFFB-11 @D156
  Scenario: a completed attempt reads back with every member and the reason and operator of the call
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the reason "Contract ended by mutual agreement"
    And I read the attempt of the last answer
    Then the answer is 200
    And participant.id is P
    And the attempt has the members id, participant, requestedBy, requestedAt, finishedAt, reason, result, checks, revokedCredentials, failedRevocations, disabledAccounts, disabledUserIds, failedAccounts and notification
    And the attempt has no member "forcedRequest"
    And the attempt has no member "recovered"
    And reason is "Contract ended by mutual agreement"
    And requestedBy is the subject of "operator1"
    And result is "COMPLETED"
    And checks hold one entry for each of ACTIVE_CONTRACTS and ACTIVE_RESOURCE_DESCRIPTIONS

  @AC_OFFB-11_AC2 @OFFB-11
  Scenario: a stopped attempt shows every check and the count of each failed one
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P reports 2 agreements and 1 negotiation
    And the Catalogue reports active 4 for P
    When I off-board P
    And I read the attempt of the last answer
    Then result is "STOPPED"
    And check "ACTIVE_CONTRACTS" is "FAILED" with activeCount 3
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 4

  @AC_OFFB-11_AC3 @OFFB-11
  Scenario: an interrupted attempt reads back with the counts as answered
    Given P is an ACTIVE consumer whose checks pass
    And P holds the credentials
      | credential | status | agent |
      | c1         | VALID  | a     |
      | c2         | VALID  | a     |
    And the Identity Provider answers 503 to the revocation of credential "c2" of P
    When I off-board P
    And I note the answer as "first"
    And I read the attempt of the last answer
    Then the answer is 200
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And revokedCredentials is 1
    And failedRevocations is 1
    And the attempt read equals "first" in every member except notification

  @AC_OFFB-11_AC4 @OFFB-11 @negative @D127
  Scenario Outline: a refused call leaves no attempt record but one log line
    Given P is an ACTIVE consumer whose checks pass
    And the correlation id "<cid>" is sent with my calls
    When <call>
    Then the answer is <code>
    And no attempt record of P is logged
    And the logs hold a line with my correlation id

    Examples:
      | cid                                  | call                                                                    | code |
      | 6f1f0c3a-0000-4000-8000-0000000000a1 | I send "POST" to "/v1/participants/{P}/offboardings" with JSON '[]'     | 400  |
      | 6f1f0c3a-0000-4000-8000-0000000000a2 | I send "PUT" to "/v1/participants/{P}/offboardings"                     | 405  |
      | 6f1f0c3a-0000-4000-8000-0000000000a3 | I off-board P with the Accept header "text/html"                        | 406  |

  @AC_OFFB-11_AC4 @OFFB-11 @negative
  Scenario: a 404 for an unknown participant leaves a log line with the user id and no record
    Given no participant P exists in the Identity Provider
    When I off-board P
    Then the answer is 404
    And the logs hold a line with my correlation id, the participant id of P, the status 404 and the user id of "operator1"
    And no attempt record of P is logged

  @AC_OFFB-11_AC4 @OFFB-11 @negative
  Scenario: a 409 for an offboarded participant leaves a log line and no record
    Given participant P has the status "OFFBOARDED"
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And the logs hold a line with my correlation id, the participant id of P, the status 409 and the user id of "operator1"
    And no attempt record of P is logged

  @AC_OFFB-11_AC4 @OFFB-11 @negative
  Scenario: a 503 before any change leaves no attempt record
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the read of P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no attempt record of P is logged

  @AC_OFFB-11_AC5 @OFFB-11 @negative
  Scenario: reading an attempt without the role IATTR_M gives 403
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I am "notary1"
    And I read the attempt of the last answer
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-11_AC6 @OFFB-11 @negative
  Scenario: reading an unknown attempt gives 404
    Given P is an ACTIVE consumer whose checks pass
    When I read the attempt "10ad0000-0000-4000-8000-000000000404" of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC6 @OFFB-11 @negative
  Scenario: reading an attempt through another participant gives 404
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "attempt of P"
    And I read the attempt "attempt of P" of Q
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC7 @OFFB-11 @negative
  Scenario: reading without a token gives 401
    Given I am not authenticated
    When I send "GET" to "/v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings/10ad0000-0000-4000-8000-000000000002"
    Then the answer is 401 with problem type "authenticationRequired"

  @AC_OFFB-11_AC8 @OFFB-11 @negative
  Scenario Outline: ids that are not UUIDs give 400
    When I send "GET" to "<path>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | path                                                                                              |
      | /v1/participants/not-a-uuid/offboardings/10ad0000-0000-4000-8000-000000000002                     |
      | /v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings/not-a-uuid                     |

  @AC_OFFB-11_AC9 @OFFB-11 @negative
  Scenario: an Accept header that allows no JSON gives 406
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I read the attempt "x" of P with the Accept header "text/html"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-11_AC10 @OFFB-11 @negative @store-down
  Scenario: with the store down the read gives 503
    Given the calls go to the backend whose store is down
    When I send "GET" to "/v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings/10ad0000-0000-4000-8000-000000000002"
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-11_AC12 @OFFB-11
  Scenario: a later attempt does not change an attempt that was read before
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    And I note the answer as "first"
    And I read the attempt of the last answer
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    And I read the attempt "first" of P
    Then the attempt read equals "first" in every member except notification

  @AC_OFFB-11_AC13 @OFFB-11 @D159
  Scenario: the instants are in order and have at most 6 fractional digits
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then requestedAt is not later than finishedAt
    And every instant of the attempt has at most 6 fractional digits

  @AC_OFFB-11_AC14 @OFFB-11 @OWASP-10
  Scenario: neither the logs nor the attempt hold the e-mail address of the participant or the bearer token
    Given P is an ACTIVE consumer whose checks pass
    And P has the applicantEmail "legal@acme.example"
    When I off-board P with the reason "Contract ended"
    Then the answer body holds none of "legal-, Bearer"
    And the logs hold no line with the bearer token or the participant's e-mail address of P

  @AC_OFFB-11_AC15 @OFFB-11 @A26 @D139
  Scenario: the log line holds the record as a nested object
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the log line of the attempt holds the record as a nested object with every member of the answer

  @AC_OFFB-11_AC15 @OFFB-11 @negative @D139
  Scenario: the database role of the service cannot update or delete attempt entries
    Then the database role of the service cannot update or delete the attempt tables

  @AC_OFFB-11_AC16 @OFFB-11 @D155 @slow
  Scenario: an attempt that is still running is not found, and is found once it ended
    Given P is an ACTIVE consumer whose checks pass
    And the Onboarding service answers for P after a delay
    When I start the off-boarding of P in the background
    And I take the id of the running attempt of P from the reason of its first PATCH
    And I read the running attempt of P
    Then the answer is 404 with problem type "resourceNotFound"
    When the background off-boarding has ended with result "COMPLETED"
    Then the attempt of the running call is read and answers 200

  @AC_OFFB-11_AC17 @OFFB-11 @AD-15
  Scenario Outline: refused reads answer in the problem form
    When I send "GET" to "<path>"
    Then the answer is <code> in the problem form

    Examples:
      | path                                                                                          | code |
      | /v1/participants/not-a-uuid/offboardings/10ad0000-0000-4000-8000-000000000002                 | 400  |
      | /v1/participants/10ad0000-0000-4000-8000-000000000001/offboardings/10ad0000-0000-4000-8000-000000000002 | 404 |

  @AC_OFFB-11_AC18 @OFFB-11 @negative @D125 @E122 @slow @docker
  Scenario: the store is lost after OFFBOARDED: the answer is 503 and the recovery job completes the record later
    # run 6 fix: on the lock-test backend (lock 20 s); on the main backend the 120 s lock outlived the 90 s wait
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the store is stopped when the Identity Provider has received PUT status OFFBOARDED for P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    When the store is started again and the backend answers
    Then the attempt of P has an end entry within 90 seconds
    And an attempt record of P with result "COMPLETED" and recovered true is logged
    And exactly one EmailNotification for P is published within 60 seconds
