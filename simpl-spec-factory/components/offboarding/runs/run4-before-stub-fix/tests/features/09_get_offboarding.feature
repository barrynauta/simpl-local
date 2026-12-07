Feature: Attempt records and reading an attempt back (OFFB-11)
  An attempt is recorded once, append only, and read back by id. Refused calls go to the log only.

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13 @AC_OFFB-11_AC12 @D4
  Scenario: A completed attempt is read back with every member of the record
    Given a consumer P that passes its check
    And P holds the credentials "VALID,SUSPENDED"
    And Onboarding has recorded 1 Tier 1 users for P, all enabled
    When I off-board P with reason "Termination of membership {RID}"
    Then the attempt has result COMPLETED
    When I read the attempt A1 of P
    Then the response status is 200
    And the attempt has result COMPLETED
    And the attempt reason is "Termination of membership {RID}"
    And the attempt was requested by "operator1"
    And the attempt member "revokedCredentials" is 2
    And the attempt member "failedRevocations" is 0
    And the attempt member "disabledAccounts" is 1
    And the attempt member "failedAccounts" is 0
    And the attempt member "forcedRequest" is absent
    And the attempt member "recovered" is absent
    And the attempt participant is P with status OFFBOARDED
    And the attempt read now has the same members as the first answer except the notification

  @AC_OFFB-11_AC2
  Scenario: A STOPPED attempt shows every check and activeCount for each FAILED check
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P reports 2 agreements and 1 negotiations
    And the Catalogue reports 0 active resource descriptions for P
    When I off-board P
    Then the attempt has result STOPPED
    When I read the attempt A1 of P
    Then the response status is 200
    And the attempt holds both checks
    And the attempt check ACTIVE_CONTRACTS has outcome FAILED with activeCount 3
    And the attempt check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED

  @AC_OFFB-11_AC3
  Scenario: An INTERRUPTED attempt is read back with the counts as answered when it ended
    Given a consumer P that passes its check
    And P holds the credentials "VALID,VALID"
    And the Identity Provider answers 503 to the revocation of credential 2 of P
    When I off-board P
    Then the attempt has result INTERRUPTED
    When I read the attempt A1 of P
    Then the response status is 200
    And the attempt has result INTERRUPTED
    And the attempt participant is P with status OFFBOARDING
    And the attempt member "revokedCredentials" is 1
    And the attempt member "failedRevocations" is 1
    And the attempt member "disabledAccounts" is 0
    And the attempt member "failedAccounts" is 0

  @AC_OFFB-11_AC4 @negative @D4
  Scenario: A refused call leaves one log line with the correlation id, the participant id, the status and the user id
    Given a consumer P that passes its check
    And I send the header "X-Correlation-Id" with value "corr-{RID}"
    When I send POST /v1/participants/{P}/offboardings with JSON '{}'
    Then the response is a problem 400 of type "invalidInput"
    And the backend log holds a line with the correlation id, the participant id P and the status 400
    And the log line also holds the user id of "operator1"
    And the Identity Provider received no change for P

  @AC_OFFB-11_AC4 @negative
  Scenario: A call refused for a missing role leaves one log line with the status and no record
    Given a consumer P that passes its check
    And I am authenticated as "other1"
    And I send the header "X-Correlation-Id" with value "corr-{RID}"
    When I off-board P
    Then the response is a problem 403 of type "accessDenied"
    And the backend log holds a line with the correlation id, the participant id P and the status 403
    And the log line also holds the user id of "other1"
    And the Identity Provider received no call about P

  @AC_OFFB-11_AC6 @negative
  Scenario: An attempt id that does not exist answers 404
    Given a consumer P that passes its check
    When I send GET /v1/participants/{P}/offboardings/{NEWUUID}
    Then the response is a problem 404 of type "resourceNotFound"

  @AC_OFFB-11_AC6 @negative
  Scenario: The id of an attempt of another participant answers 404
    Given a consumer P that passes its check
    And a consumer Q that passes its check
    When I off-board P
    Then the attempt has result COMPLETED
    When I send GET /v1/participants/{Q}/offboardings/{A}
    Then the response is a problem 404 of type "resourceNotFound"

  @AC_OFFB-11_AC8 @negative
  Scenario Outline: An id that is not a UUID answers 400
    When I send GET <path>
    Then the response is a problem 400 of type "invalidInput"

    Examples:
      | path                                                     |
      | /v1/participants/not-a-uuid/offboardings/{NEWUUID}       |
      | /v1/participants/{NEWUUID}/offboardings/not-a-uuid       |

  @AC_OFFB-11_AC9 @negative
  Scenario: An Accept header that allows neither JSON type answers 406
    Given I send the header "Accept" with value "text/html"
    When I send GET /v1/participants/{NEWUUID}/offboardings/{NEWUUID}
    Then the response is a problem 406 of type "notAcceptable"

  @AC_OFFB-11_AC10 @store-down @negative
  Scenario: The store is unavailable
    Given I use the backend whose store is unreachable
    When I send GET /v1/participants/{NEWUUID}/offboardings/{NEWUUID}
    Then the response is a problem 503 of type "dependencyUnavailable"

  @AC_OFFB-11_AC12
  Scenario: An attempt read again after a later attempt has the same members
    Given a consumer P that passes its check
    And the contract manager of agent "a" of P reports 1 agreements and 0 negotiations
    When I off-board P
    Then the attempt has result STOPPED
    When the contract manager of agent "a" of P now reports 0 agreements and 0 negotiations
    And I off-board P again
    Then the attempt has result COMPLETED
    When I read the attempt A1 of P again
    Then the attempt read now has the same members as the first answer except the notification

  @AC_OFFB-11_AC14 @OWASP-10 @NFR-04
  Scenario: The log holds no e-mail address, token or reason
    Given a consumer P that passes its check
    When I off-board P with reason "Secret reason {RID}"
    Then the attempt has result COMPLETED
    And the backend log holds no e-mail address, bearer token or reason of this call

  @AC_OFFB-11_AC15 @OWASP-10
  Scenario: The log line holds the record as a nested object
    Given a consumer P that passes its check
    When I off-board P
    Then the attempt has result COMPLETED
    And the backend log line of the attempt holds the record as a nested object under "offboarding"

  @AC_OFFB-11_AC15 @OWASP-10 @NFR-03
  Scenario: The application database role cannot update or delete attempt entries
    Then the application database role cannot update or delete attempt entries
    And the application database role can insert and select attempt entries

  @AC_OFFB-11_AC17 @negative @D4
  Scenario Outline: Every refused read answers in the problem form
    Given I am authenticated as "<user>"
    When I send GET <path>
    Then the response is a problem <code> in the problem form

    Examples:
      | user     | path                                              | code |
      | operator1| /v1/participants/{NEWUUID}/offboardings/{NEWUUID} | 404  |
      | operator1| /v1/participants/x/offboardings/y                 | 400  |
      | notary1  | /v1/participants/{NEWUUID}/offboardings/{NEWUUID} | 403  |

  @AC_OFFB-11_AC18 @AC_OFFB-3_AC15 @slow @fault
  Scenario: The store is lost before the end entry, the answer is 503 and the recovery job finishes the attempt
    Given a consumer P that passes its check
    And the Identity Provider answers 200 to the status OFFBOARDED of P only after 5000 milliseconds
    And I listen for e-mail notices
    When I start an off-boarding of P in the background as call A
    And I wait until the Identity Provider has received the status OFFBOARDED of P
    And the store container is paused
    And the background call A has ended
    Then the background call A answered 503
    When the store container is unpaused
    Then exactly one e-mail notice for P is published within 200 seconds
    And the participant P has status OFFBOARDED in the Identity Provider
