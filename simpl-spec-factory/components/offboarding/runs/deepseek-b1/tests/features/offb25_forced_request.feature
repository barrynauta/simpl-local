Feature: OFFB-25 A forced off-boarding is requested when a check could not be performed

  Background:
    Given I am "operator1"

  @AC_OFFB-25_AC1 @D112 @D137 @D116
  Scenario: a request is recorded as PENDING for a second operator and nothing changes
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is a pending request of P by "operator1" with a Location path
    And expiresAt is 3 working days after requestedAt
    And every timestamp of the answer has at most microsecond precision
    And no call that changes anything was sent for P
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And the Identity Provider shows P with status ACTIVE

  @AC_OFFB-25_AC2 @D120 @negative @OWA-API4
  Scenario Outline: a request without a valid reason is refused: <body>
    Given participant P is ACTIVE
    And P can be forced
    When I send a forced request of P with the body '<body>'
    Then the answer is 400 with problem type "invalidInput"
    And the forced requests of P are empty

    Examples:
      | body                                                                          |
      | {}                                                                            |
      | {"reason": "nineteen characters"}                                             |
      | {"reason": "                              "}                                  |
      | {"reason": "A reason that is long enough to pass.", "confirmedBy": "someone"} |

  @AC_OFFB-25_AC2 @negative @OWA-API4
  Scenario: a reason longer than 2000 characters is refused
    Given participant P is ACTIVE
    And P can be forced
    When I send a forced request of P with a reason of 2001 characters
    Then the answer is 400 with problem type "invalidInput"
    And the forced requests of P are empty

  @AC_OFFB-25_AC2 @D120 @negative
  Scenario: a request with no body is refused
    Given participant P is ACTIVE
    And P can be forced
    When I send a forced request of P with no body
    Then the answer is 400 with problem type "invalidInput"
    And the forced requests of P are empty

  @AC_OFFB-25_AC3 @negative
  Scenario: a FAILED check is never overridden
    Given participant P is ACTIVE
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations
    When I off-board P
    Then result is "STOPPED"
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And the forced requests of P are empty

  @AC_OFFB-25_AC3 @negative
  Scenario: one FAILED and one NOT_POSSIBLE check cannot be forced
    Given P is an ACTIVE provider whose checks pass
    And the Contract Manager of agent "a" of P answers 404
    And the Catalogue reports 2 active resource descriptions for P
    When I off-board P
    Then result is "STOPPED"
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And the forced requests of P are empty

  @AC_OFFB-25_AC3 @negative
  Scenario: without any attempt there is nothing to force
    Given participant P is ACTIVE
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And the forced requests of P are empty

  @AC_OFFB-25_AC4 @D132 @negative
  Scenario Outline: a participant in <status> cannot be forced
    Given participant P is ACTIVE
    And P can be forced
    And the Identity Provider now shows P with status <status>
    When I request a forced off-boarding of P
    Then the answer is 409 with problem type "invalidState"
    And the forced requests of P are empty

    Examples:
      | status      |
      | OFFBOARDING |
      | OFFBOARDED  |

  @AC_OFFB-25_AC4 @negative
  Scenario: the governance authority cannot be forced
    Given participant G is the governance authority
    When I request a forced off-boarding of G
    Then the answer is 409 with problem type "invalidState"
    And the forced requests of G are empty

  @AC_OFFB-25_AC5 @D132 @Q103 @negative
  Scenario: only one request can be pending
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And the forced requests of P hold 1 request

  @AC_OFFB-25_AC5 @D132 @negative @slow
  Scenario: no request while an attempt runs
    Given participant P is ACTIVE
    And P can be forced
    And the Contract Manager of agent "a" of P reports 1 agreement and 0 negotiations after 7 seconds
    When I look only at the calls from now on
    And I start the off-boarding of P in the background
    And I wait until a Contract Manager of P has been called
    And "operator2" requests a forced off-boarding of P
    Then the answer is 409 with problem type "resourceInUse"
    And the attempt of the background call is STOPPED
    And the forced requests of P are empty

  @AC_OFFB-25_AC6 @D112 @D146 @E107 @slow
  Scenario: a request expires, is listed as EXPIRED and cannot be confirmed or cancelled
    Given the calls go to the short-expiry backend
    And participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P
    Then the answer is 201
    And expiresAt is 20 seconds after requestedAt
    When I list the forced requests of P with the states "PENDING"
    Then the list holds the request of P with state PENDING
    When I wait 21 seconds
    And I list the forced requests of P
    Then the list holds the request of P with state EXPIRED
    When I list the forced requests of P with the states "PENDING"
    Then the list is empty
    When "operator2" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    When "operator1" confirms the forced request of P
    Then the answer is 409 with problem type "invalidState"
    When "operator2" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"
    And no call that changes anything was sent for P

  @AC_OFFB-25_AC6
  Scenario: the list filters on several states and shows the newest request first
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" cancels the forced request of P
    Then the answer is 200
    When "operator2" requests a forced off-boarding of P
    Then the answer is 201
    When I list the forced requests of P
    Then the list holds the 2 requests newest first
    When I list the forced requests of P with the states "PENDING, CANCELLED"
    Then the list holds the 2 requests newest first
    When I list the forced requests of P with the states "CONFIRMED"
    Then the list is empty

  @AC_OFFB-25_AC7
  Scenario Outline: <who> cancels a pending request, once
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "<who>" cancels the forced request of P
    Then the answer is the request with state CANCELLED, cancelled by "<who>"
    And the forced request of P is listed as CANCELLED
    And no call that changes anything was sent for P
    When "operator3" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

    Examples:
      | who       |
      | operator1 |
      | operator2 |

  @AC_OFFB-25_AC7 @negative
  Scenario: a confirmed request cannot be cancelled
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" confirms the forced request of P
    Then the answer is 201
    When "operator1" cancels the forced request of P
    Then the answer is 409 with problem type "invalidState"

  @AC_OFFB-25_AC8 @negative @OWASP-02
  Scenario Outline: <op> needs the role: <user>
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When <op> is called for P with the token of "<user>"
    Then the answer is 403 with problem type "accessDenied"
    And the refusal is logged with the correlation id, the participant id of P and the status 403
    And the forced request of P is listed as PENDING
    And the forced requests of P hold 1 request

    Examples:
      | op                              | user    |
      | createForcedOffboardingRequest  | notary1 |
      | listForcedOffboardingRequests   | other1  |
      | cancelForcedOffboardingRequest  | usermgr1 |

  @AC_OFFB-25_AC8 @negative
  Scenario Outline: <op> needs a token
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When <op> is called for P with no token
    Then the answer is 401 with problem type "authenticationRequired"
    And the refusal is logged with the correlation id, the participant id of P and the status 401
    And the forced request of P is listed as PENDING
    And the forced requests of P hold 1 request

    Examples:
      | op                             |
      | createForcedOffboardingRequest |
      | listForcedOffboardingRequests  |
      | cancelForcedOffboardingRequest |

  @AC_OFFB-25_AC9 @D120 @negative
  Scenario: a request body that is not application/json gives 415
    Given participant P is ACTIVE
    And P can be forced
    When I send a forced request of P with a valid reason as content type "text/plain"
    Then the answer is 415 with problem type "unsupportedMediaType"
    And the forced requests of P are empty

  @Q103 @NFR-04 @D120 @negative
  Scenario: a request body above 16 KiB gives 413
    Given participant P is ACTIVE
    And P can be forced
    When I send a forced request of P with a body of 17000 bytes
    Then the answer is 413 with problem type "payloadTooLarge"
    And the forced requests of P are empty

  @AC_OFFB-25_AC10 @negative
  Scenario: a request for an unknown participant gives 404
    Given no participant P exists
    When I request a forced off-boarding of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC11 @negative
  Scenario: creating with an Accept header without JSON gives 406 and records nothing
    Given participant P is ACTIVE
    And P can be forced
    When I request a forced off-boarding of P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And the forced requests of P are empty

  @AC_OFFB-25_AC13 @D131 @negative
  Scenario: creating while the Identity Provider is down gives 503 and records nothing
    Given participant P is ACTIVE
    And P can be forced
    And the Identity Provider answers 503 to every read of P
    When I request a forced off-boarding of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider answers the reads of P again
    Then the forced requests of P are empty

  @AC_OFFB-25_AC14 @negative
  Scenario: listing an unknown participant gives 404, never an empty list
    Given no participant P exists
    When I list the forced requests of P
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC15 @negative
  Scenario: listing with an Accept header without JSON gives 406
    Given participant P is ACTIVE
    When I list the forced requests of P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"

  @AC_OFFB-25_AC17 @D131 @negative
  Scenario: listing while the Identity Provider is down gives 503
    Given participant P is ACTIVE
    And the Identity Provider answers 503 to every read of P
    When I list the forced requests of P
    Then the answer is 503 with problem type "dependencyUnavailable"

  @AC_OFFB-25_AC18 @negative
  Scenario: cancelling for an unknown participant gives 404
    When "operator1" calls cancelForcedOffboardingRequest for a participant that does not exist
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC18 @negative
  Scenario: cancelling a request that does not exist gives 404
    Given participant P is ACTIVE
    When "operator1" cancels a forced request of P that does not exist
    Then the answer is 404 with problem type "resourceNotFound"

  @AC_OFFB-25_AC18 @negative @OWASP-02
  Scenario: cancelling a request under another participant gives 404
    Given participant P is ACTIVE
    And Q is an ACTIVE consumer whose checks pass
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator2" cancels the forced request of P under the id of Q
    Then the answer is 404 with problem type "resourceNotFound"
    And the forced request of P is listed as PENDING

  @AC_OFFB-25_AC19 @negative
  Scenario: cancelling with an Accept header without JSON gives 406 and the request stays PENDING
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    When "operator1" cancels the forced request of P with the Accept header "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And the forced request of P is listed as PENDING

  @AC_OFFB-25_AC21 @D131 @negative
  Scenario: cancelling while the Identity Provider is down gives 503 and the request stays PENDING
    Given participant P is ACTIVE
    And P can be forced
    And "operator1" has requested a forced off-boarding of P
    And the Identity Provider answers 503 to every read of P
    When "operator1" cancels the forced request of P
    Then the answer is 503 with problem type "dependencyUnavailable"
    Given the Identity Provider answers the reads of P again
    Then the forced request of P is listed as PENDING

  @AC_OFFB-25_AC22 @D112 @E117 @E120
  Scenario: a request made on a Saturday counts from Monday 00:00
    Given participant P is ACTIVE
    And P can be forced
    And the test clock is set to "2026-12-05T09:00:00Z"
    When I request a forced off-boarding of P
    Then the answer is 201
    And expiresAt is the instant "2026-12-09T23:00:00Z"

  @AC_OFFB-25_AC23 @D112 @E117 @E120
  Scenario: the local time of day is kept across the end of summer time
    Given participant P is ACTIVE
    And P can be forced
    And the test clock is set to "2026-10-23T12:00:00Z"
    When I request a forced off-boarding of P
    Then the answer is 201
    And expiresAt is the instant "2026-10-28T13:00:00Z"
