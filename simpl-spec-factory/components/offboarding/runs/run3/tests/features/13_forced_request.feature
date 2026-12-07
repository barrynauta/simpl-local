Feature: A forced off-boarding is requested when a check was not possible (OFFB-25)

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @D103 @D112
  Scenario: A request is recorded as PENDING and nothing is changed or checked
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P" with the reason "The agent of this participant was left behind after the migration."
    Then the answer status is 201
    And the forced request answer has state "PENDING"
    And the Location header points to the forced request
    And the attempt was requested by "operator1"
    And the forced request is based on the attempt of "P"
    And the forced request has "reason" = "The agent of this participant was left behind after the migration."
    And the forced request expires after 3 working days
    And the participant "P" is still ACTIVE at the Identity Provider
    And no write call reached any neighbour for "P"
    And the Catalogue received no call from the last request for "P"
    And agent "A1" received no call from the last request

  @AC_OFFB-25_AC2 @negative @BLG-err-problem
  Scenario Outline: A reason that is missing, short, blank or too long is refused and nothing is recorded
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P" with the body <body>
    Then the answer is a problem 400 of type "invalidInput"
    And no forced request of "P" is recorded

    Examples:
      | body                          |
      | {}                            |
      | {"reason": "too short"}       |
      | {"reason": "                              "} |
      | {"reason": 12345678901234567890} |

  @AC_OFFB-25_AC2 @negative @Q103
  Scenario: A reason longer than 2000 characters is refused and nothing is recorded
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P" with a reason of 2001 characters
    Then the answer is a problem 400 of type "invalidInput"
    And no forced request of "P" is recorded

  @AC_OFFB-25_AC2 @Q103
  Scenario: A reason of exactly 20 and exactly 2000 characters is accepted
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P" with a reason of 20 characters
    Then the answer status is 201
    When I cancel the forced request of "P"
    Then the answer status is 200
    When I request a forced off-boarding of "P" with a reason of 2000 characters
    Then the answer status is 201

  @AC_OFFB-25_AC3 @negative
  Scenario: A check that found something active is never overridden
    Given participant "P" is ACTIVE and ready to be off-boarded
    And agent "A1" reports 1 agreements and 0 negotiations
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no forced request of "P" is recorded

  @AC_OFFB-25_AC3 @negative
  Scenario: A participant without an attempt cannot be forced
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no forced request of "P" is recorded

  @AC_OFFB-25_AC4 @negative
  Scenario Outline: A participant that is not ACTIVE cannot be forced
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the Identity Provider now shows "P" with status "<status>"
    When I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no forced request of "P" is recorded

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative
  Scenario: The governance authority cannot be forced
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And participant "P" is the governance authority
    When I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "invalidState"
    And no forced request of "P" is recorded

  @AC_OFFB-25_AC5 @negative
  Scenario: A second request while one is pending is refused
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    When I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "resourceInUse"
    When I list the forced requests of "P"
    Then the forced request list holds 1 items

  @AC_OFFB-25_AC5 @negative @slow
  Scenario: A request while an attempt is running is refused
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And agent "A1" answers 6000 milliseconds late with 0 agreements and 0 negotiations
    When I start the off-boarding of "P" in the background
    And I wait 2 seconds
    And I request a forced off-boarding of "P"
    Then the answer is a problem 409 of type "resourceInUse"
    When the background call has ended
    Then the answer status is 201

  @AC_OFFB-25_AC6 @slow @E107
  Scenario: A request is listed as PENDING, then as EXPIRED, and cannot be confirmed any more
    Given I call the backend with the short forced request expiry
    And participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P"
    Then the answer status is 201
    When I list the forced requests of "P" with states "PENDING"
    Then the forced request list holds the request in state "PENDING"
    When I wait 30 seconds
    And I list the forced requests of "P" with states "PENDING"
    Then the forced request list holds 0 items
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "EXPIRED"
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC6
  Scenario: The list holds the request with its state and is ordered newest first
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    When I cancel the forced request of "P"
    And I request a forced off-boarding of "P"
    And I list the forced requests of "P"
    Then the forced request list holds 2 items
    And the forced request list is ordered newest first
    When I list the forced requests of "P" with states "PENDING"
    Then the forced request list holds 1 items
    When I list the forced requests of "P" with states "CANCELLED"
    Then the forced request list holds 1 items

  @AC_OFFB-25_AC7
  Scenario Outline: The requester or another IATTR_M operator cancels a PENDING request
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And I am "<canceller>"
    When I cancel the forced request of "P"
    Then the answer status is 200
    And the forced request answer has state "CANCELLED"
    And the forced request was cancelled by "<canceller>"
    When I cancel the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"

    Examples:
      | canceller |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @negative
  Scenario: A CONFIRMED request cannot be cancelled
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And the contract check of "P" can now be performed with 0 agreements and 0 negotiations
    And I am "operator2"
    When I confirm the forced request of "P"
    Then the answer status is 201
    And the attempt has result "FORCED"
    When I cancel the forced request of "P"
    Then the answer is a problem 409 of type "invalidState"

  @AC_OFFB-25_AC8 @negative @OWASP-01
  Scenario Outline: A caller without IATTR_M or without a token gets 403 or 401 and nothing is recorded
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And I am "<user>"
    And the request JSON is {"reason": "A reason that is long enough to pass."}
    And I send the correlation id "t-{RID}-fr"
    When I send "<method>" "<path>"
    Then the answer is a problem <status> of type "<type>"
    And a structured log line with the correlation id I sent mentions "<status>"
    And I am "operator1"
    When I list the forced requests of "P"
    Then the forced request list holds 1 items
    And the forced request list holds the request in state "PENDING"

    Examples:
      | user    | method | path                                                           | status | type           |
      | notary1 | POST   | /participants/{P}/forcedOffboardingRequests                    | 403    | accessDenied   |
      | notary1 | GET    | /participants/{P}/forcedOffboardingRequests                    | 403    | accessDenied   |
      | notary1 | POST   | /participants/{P}/forcedOffboardingRequests/{REQUEST}/cancellation | 403    | accessDenied   |

  @AC_OFFB-25_AC8 @negative
  Scenario Outline: A call without a token gets 401 and nothing is recorded
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And I present no token
    And the request JSON is {"reason": "A reason that is long enough to pass."}
    When I send "<method>" "<path>"
    Then the answer is a problem 401 of type "authenticationRequired"
    And I am "operator1"
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "PENDING"

    Examples:
      | method | path                                                               |
      | POST   | /participants/{P}/forcedOffboardingRequests                        |
      | GET    | /participants/{P}/forcedOffboardingRequests                        |
      | POST   | /participants/{P}/forcedOffboardingRequests/{REQUEST}/cancellation |

  @AC_OFFB-25_AC9 @negative
  Scenario: A body that is not sent as application/json gives 415
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the content type is "text/plain"
    And the request body is the text "reason=a long enough reason for the request"
    When I send "POST" "/participants/{P}/forcedOffboardingRequests"
    Then the answer is a problem 415 of type "unsupportedMediaType"
    And no forced request of "P" is recorded

  @AC_OFFB-25_AC10 @negative @BLG-err-problem
  Scenario: A participant that does not exist gives 404 on the creation and records nothing
    Given the Identity Provider does not know participant "P"
    When I request a forced off-boarding of "P"
    Then the answer is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC11 @negative @API-37
  Scenario: An Accept header that allows no JSON gives 406 on the creation and records nothing
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the Accept header is "application/xml"
    When I request a forced off-boarding of "P"
    Then the answer is a problem 406 of type "notAcceptable"
    Given the Accept header is "application/json"
    Then no forced request of "P" is recorded

  @AC_OFFB-25_AC13 @negative @fault
  Scenario: An unreachable Identity Provider gives 503 on the creation and records nothing
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the Identity Provider cannot be reached when "P" is read
    When I request a forced off-boarding of "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    Given the Identity Provider answers the status calls of "P" normally again
    Then no forced request of "P" is recorded

  @AC_OFFB-25_AC14 @negative @BLG-err-problem
  Scenario: A participant that does not exist gives 404 on the list, never an empty list
    Given the Identity Provider does not know participant "P"
    When I list the forced requests of "P"
    Then the answer is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC15 @negative @API-37
  Scenario: An Accept header that allows no JSON gives 406 on the list
    Given participant "P" is ACTIVE
    And the Accept header is "application/xml"
    When I list the forced requests of "P"
    Then the answer is a problem 406 of type "notAcceptable"

  @AC_OFFB-25_AC17 @negative @fault
  Scenario: An unreachable Identity Provider gives 503 on the list
    Given participant "P" is ACTIVE
    And the Identity Provider cannot be reached when "P" is read
    When I list the forced requests of "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"

  @AC_OFFB-25_AC18 @negative @BLG-err-problem
  Scenario Outline: A cancellation of a request or participant that does not exist gives 404
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I cancel the forced request "<request>" of "P"
    Then the answer is a problem 404 of type "resourceNotFound"

    Examples:
      | request                              |
      | 00000000-0000-4000-8000-0000000000ff |

  @AC_OFFB-25_AC18 @negative @BLG-err-problem
  Scenario: A cancellation for a participant that does not exist gives 404
    Given the Identity Provider does not know participant "P"
    When I cancel the forced request "00000000-0000-4000-8000-0000000000ff" of "P"
    Then the answer is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC18 @negative
  Scenario: A request of another participant is not found under this participant
    Given participant "P" is ACTIVE and its contract check is not possible
    And participant "Q" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And an off-boarding attempt of "Q" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    When I cancel the forced request "{REQUEST}" of "Q"
    Then the answer is a problem 404 of type "resourceNotFound"

  @AC_OFFB-25_AC19 @negative @API-37
  Scenario: An Accept header that allows no JSON gives 406 on the cancellation and the request stays PENDING
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And the Accept header is "application/xml"
    When I cancel the forced request of "P"
    Then the answer is a problem 406 of type "notAcceptable"
    Given the Accept header is "application/json"
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "PENDING"

  @AC_OFFB-25_AC21 @negative @fault
  Scenario: An unreachable Identity Provider gives 503 on the cancellation and the request stays PENDING
    Given participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    And the forced off-boarding of "P" was requested by "operator1"
    And the Identity Provider cannot be reached when "P" is read
    When I cancel the forced request of "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    Given the Identity Provider answers the status calls of "P" normally again
    When I list the forced requests of "P"
    Then the forced request list holds the request in state "PENDING"

  @AC_OFFB-25_AC22 @E117 @A36 @D112
  Scenario: A request on a Saturday counts from Monday and expires on Thursday 00:00 local time
    Given the service clock is set to "2026-12-05T09:00:00Z"
    And participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P"
    Then the answer status is 201
    And the forced request expires at "2026-12-09T23:00:00Z"

  @AC_OFFB-25_AC23 @E117 @A36 @D112
  Scenario: The local time of day is kept across the end of summer time
    Given the service clock is set to "2026-10-23T12:00:00Z"
    And participant "P" is ACTIVE and its contract check is not possible
    And an off-boarding attempt of "P" by "operator1" has ended with result "STOPPED"
    When I request a forced off-boarding of "P"
    Then the answer status is 201
    And the forced request expires at "2026-10-28T13:00:00Z"
