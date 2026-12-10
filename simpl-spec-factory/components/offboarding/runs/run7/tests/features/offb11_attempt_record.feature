Feature: OFFB-11 Every attempt is recorded and can be read back

  Background:
    Given I am "operator1"

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13 @D159
  Scenario: a completed attempt reads back with every member
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    And every timestamp of the answer has at most microsecond precision
    When I read the attempt of the last off-boarding of P
    Then the answer is 200
    And the attempt has exactly the members of a plain attempt
    And reason is the reason I sent
    And requestedBy is the subject of "operator1"
    And requestedAt is not later than finishedAt
    And every timestamp of the answer has at most microsecond precision

  @AC_OFFB-11_AC3
  Scenario: an interrupted attempt reads back with the counts it answered
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1, U2" for P
    And Users and Roles answers 503 to the update of the Tier 1 account "U2" of P
    When I off-board P
    Then result is "INTERRUPTED"
    And I note the answer as "A1"
    When I read the attempt "A1" of P
    Then the answer is 200
    And result is "INTERRUPTED"
    And participant.status is "OFFBOARDING"
    And the attempt read equals "A1" in every member except notification

  @AC_OFFB-11_AC4 @negative
  Scenario Outline: a refused call leaves a log line and no record: <case>
    Given P is an ACTIVE consumer whose checks pass
    When <call>
    Then the answer is <code> in the problem form
    And no attempt record of P is logged
    And one log line holds the correlation id, the participant id of P, the status <code> and <who>

    Examples:
      | case          | code | call                                                                  | who                  |
      | invalid body  | 400  | I send an off-boarding of P with the body '{}'                        | the caller's user id |
      | no token      | 401  | offboardParticipant is called for P with no token                     | no caller user id    |
      | wrong role    | 403  | offboardParticipant is called for P with the token of "notary1"       | the caller's user id |
      | wrong method  | 405  | I send "DELETE" to "/participants/{P}/offboardings"                   | the caller's user id |
      | not accepted  | 406  | I off-board P with the Accept header "application/xml"                | the caller's user id |
      | body too big  | 413  | I send an off-boarding of P with a body of 17000 bytes                | the caller's user id |
      | wrong type    | 415  | I send an off-boarding of P with a valid reason as content type "text/plain" | the caller's user id |

  @AC_OFFB-11_AC4 @negative
  Scenario Outline: a call refused after the participant read leaves a log line and no record: <code>
    Given <given>
    When I off-board P
    Then the answer is <code> in the problem form
    And no attempt record of P is logged
    And one log line holds the correlation id, the participant id of P, the status <code> and the caller's user id

    Examples:
      | code | given                           |
      | 404  | no participant P exists         |
      | 409  | participant P has status OFFBOARDED |

  @AC_OFFB-11_AC5 @negative @OWASP-02
  Scenario: reading an attempt needs the role
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then the answer is 201
    When getOffboarding is called for P with the token of "notary1"
    Then the answer is 403 with problem type "accessDenied"

  @AC_OFFB-11_AC6 @negative
  Scenario: an attempt id that does not exist gives 404
    Given P is an ACTIVE consumer whose checks pass
    When I read an attempt of P that does not exist
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC6 @negative @OWASP-02
  Scenario: an attempt read under another participant gives 404
    Given P is an ACTIVE consumer whose checks pass
    And Q is an ACTIVE consumer whose checks pass
    When I off-board P
    Then I note the answer as "A1"
    When I read the attempt "A1" under the id of Q
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-11_AC7 @negative
  Scenario: reading without a token gives 401
    Given P is an ACTIVE consumer whose checks pass
    When getOffboarding is called for P with no token
    Then the answer is 401 with problem type "authenticationRequired"

  @AC_OFFB-11_AC8 @negative
  Scenario Outline: an id that is not a UUID gives 400: <path>
    When I send "GET" to "<path>"
    Then the answer is 400 with problem type "invalidInput"

    Examples:
      | path                                                                      |
      | /participants/not-a-uuid/offboardings/3f1e2d4c-5b6a-4789-8a0b-1c2d3e4f5a6b |
      | /participants/3f1e2d4c-5b6a-4789-8a0b-1c2d3e4f5a6b/offboardings/12345     |

  @AC_OFFB-11_AC9 @AC_OFFB-11_AC17 @negative
  Scenario: reading with an Accept header without JSON gives 406
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    And I call getOffboarding for P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-11_AC10 @AC_OFFB-11_AC17 @store-down @negative
  Scenario: the store is down: reading an attempt gives 503
    Given P is an ACTIVE consumer whose checks pass
    When I call getOffboarding for P
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-11_AC12
  Scenario: a second read after a later attempt gives the same values
    Given P is an ACTIVE consumer whose checks pass
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then I note the answer as "A1"
    When I read the attempt "A1" of P
    Then the attempt read equals "A1" in every member except notification
    Given the Contract Manager of agent "a" of P now reports 0 agreements and 0 negotiations
    When I off-board P again
    Then result is "COMPLETED"
    When I read the attempt "A1" of P
    Then the attempt read equals "A1" in every member except notification

  @AC_OFFB-11_AC14 @docker
  Scenario: neither the log nor the record holds the e-mail address or a token
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P
    Then result is "COMPLETED"
    When I read the attempt of the last off-boarding of P
    Then neither the log lines nor the answer hold the e-mail address of P or a bearer token
    And reading the attempt shows notification SENT within 30 seconds
    And a dump of the database does not hold the e-mail address of P

  @AC_OFFB-11_AC15 @D116 @NFR-08 @docker
  Scenario: the log line holds the record as a nested object
    Given P is an ACTIVE consumer whose checks pass
    And Onboarding has recorded the Tier 1 users "U1" for P
    When I off-board P
    Then result is "COMPLETED"
    And the log holds the attempt of the answer as a nested object with every member

  @AC_OFFB-11_AC15 @E104 @D123 @docker
  Scenario: the database role of the service cannot change or delete attempt entries
    Then the database refuses UPDATE and DELETE on the attempt entries to the application role

  @AC_OFFB-11_AC16 @D155 @slow
  Scenario: a running attempt is not returned until it has ended
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 7 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And I read the running attempt of P
    Then the answer is 404 with problem type "resourceNotFound"
    And the attempt of the background call is COMPLETED
    When I read the running attempt of P
    Then the answer is 200
    And result is "COMPLETED"

  @AC_OFFB-11_AC18 @AC_OFFB-9_AC11 @Q104 @E115 @docker @slow @negative
  Scenario: the store is lost after the changes: 503, and the recovery job writes the record later
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDED at once and answers after 8 seconds
    When I start the off-boarding of P in the background
    And I wait until the Identity Provider has received PUT status OFFBOARDED for P
    And the store is stopped
    And the background call has answered
    Then the answer is 503 with problem type "dependencyUnavailable"
    When the store is started again
    Then an attempt record of P with result "COMPLETED" and recovered true is logged within 160 seconds
    And exactly one EmailNotification for P is published within 30 seconds
