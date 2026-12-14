Feature: OFFB-11 Every attempt is recorded and can be read back

  Background:
    Given I am "operator1"

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13 @D156 @D159 @OFFB-11
  Scenario: a completed attempt read back holds every member
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with reason "Membership ended on 30 November 2026, case GA-2026-118."
    And I note the answer as "A1"
    And I read the attempt "A1" of P
    Then the answer is 200
    And the body holds every member of a completed attempt and no forcedRequest or recovered
    And the reason is "Membership ended on 30 November 2026, case GA-2026-118."
    And requestedBy is the subject of "operator1"
    And requestedAt is not after finishedAt
    And the timestamps have at most microsecond precision

  @AC_OFFB-11_AC2 @OFFB-11
  Scenario: a stopped attempt shows each outcome and the count
    Given P is an ACTIVE provider whose checks pass
    And the Catalogue reports 2 active resource descriptions for P
    When I off-board P
    And I note the answer as "A1"
    And I read the attempt "A1" of P
    Then result is "STOPPED"
    And check "ACTIVE_RESOURCE_DESCRIPTIONS" is "FAILED" with activeCount 2
    And check "ACTIVE_CONTRACTS" is "PASSED" without activeCount

  @AC_OFFB-11_AC3 @OFFB-11
  Scenario: an interrupted attempt reads back with the counts it answered
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to the revocation of credential "a" of P
    When I off-board P
    And I note the answer as "A1"
    And I read the attempt "A1" of P
    Then the answer is 200
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-11_AC4 @D127 @negative @OFFB-11
  Scenario Outline: a refused call creates no record and one log line
    Given P is an ACTIVE consumer whose checks pass
    When I make a call that is refused with <status> for P
    Then the answer is <status> in the problem form
    And no attempt record of P is logged
    And exactly one log line holds the correlation id, the participant id of P, status <status> and my user id

    Examples:
      | status |
      | 400    |
      | 403    |
      | 404    |
      | 405    |
      | 406    |
      | 409    |
      | 413    |
      | 415    |

  @AC_OFFB-11_AC4 @D127 @negative @OFFB-11
  Scenario: a call without a token creates no record and one log line without a user
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P without a token
    Then the answer is 401 in the problem form
    And no attempt record of P is logged
    And exactly one log line holds the correlation id, the participant id of P and status 401

  @AC_OFFB-11_AC5 @OWA-API5 @negative @OFFB-11
  Scenario: reading an attempt needs IATTR_M
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "A1"
    And "notary1" reads the attempt "A1" of P
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-11_AC6 @AC_OFFB-11_AC17 @OWA-API1 @negative @OFFB-11
  Scenario: an unknown attempt id, or the attempt of another participant, is 404
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "A1"
    And I send "GET" to "/participants/{P}/offboardings/{RAND}"
    Then the answer is 404 with problem type "resourceNotFound"
    When I send "GET" to "/participants/{Q}/offboardings/{A1}"
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC7 @AC_OFFB-11_AC17 @negative @OFFB-11
  Scenario: reading without a token is 401
    When I send "GET" to "/participants/{RAND}/offboardings/{RAND}" without a token
    Then the answer is 401 with problem type "authenticationRequired"

  @AC_OFFB-11_AC8 @AC_OFFB-11_AC17 @D153 @negative @OFFB-11
  Scenario Outline: a path id that is not a UUID is 400
    When I send "GET" to "<path>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | path                                         |
      | /participants/{RAND}/offboardings/not-a-uuid |
      | /participants/not-a-uuid/offboardings/{RAND} |

  @AC_OFFB-11_AC9 @AC_OFFB-11_AC17 @negative @OFFB-11
  Scenario: an Accept header without JSON is 406
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I note the answer as "A1"
    And I send "GET" to "/participants/{P}/offboardings/{A1}" with the header "Accept" set to "text/html"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-11_AC12 @OFFB-11
  Scenario: a record never changes, also after a later attempt
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    And I note the answer as "A1"
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    And I read the attempt "A1" of P
    Then the answer is 200
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-11_AC14 @OFFB-11
  Scenario: neither log lines nor the record hold the e-mail address or a token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the answer and the log lines of P hold no e-mail address of P and no bearer token

  @AC_OFFB-11_AC15 @E104 @D123 @docker @OFFB-11
  Scenario: the log line holds the record as nested fields and the database refuses changes
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And the log holds the record of the answer as a nested object under "offboarding"
    And the application database role cannot update or delete attempt entries

  @AC_OFFB-11_AC16 @D155 @slow @OFFB-11
  Scenario: an attempt that is still running is not returned
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers the revocation of credential "a" of P after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PATCH "REVOKED" for P
    And I read the running attempt of P
    Then the answer is 404 with problem type "resourceNotFound"
    When the background call has answered
    And I read the running attempt of P
    Then the answer is 200
    And result is "COMPLETED"

  @AC_OFFB-11_AC18 @Q104 @E115 @docker @slow @negative @OFFB-11
  Scenario: the store is lost after the changes: 503, and later the record and one e-mail
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the store is stopped
    And the background call has answered
    Then the answer is 503 with problem type "dependencyUnavailable"
    When the store is started again
    Then an attempt record of P with result "COMPLETED" and recovered true is logged within 160 seconds
    And exactly one EmailNotification for P is published
