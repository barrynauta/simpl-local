Feature: OFFB-3 Refusals for unknown, offboarded and authority participants, and the order of checks

  Background:
    Given I am "operator1"

  @AC_OFFB-3_AC1 @AC_OFFB-3_AC8 @negative @OFFB-3
  Scenario: an unknown participant answers 404
    Given P is unknown to the Identity Provider
    When I off-board P
    Then the answer is 404 with problem type "resourceNotFound"
    And no write call was made for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC2 @AC_OFFB-3_AC8 @D148 @negative @OFFB-3
  Scenario: an OFFBOARDED participant answers 409 and nothing else is called
    Given P is an ACTIVE provider whose checks pass
    And P has status "OFFBOARDED" at the Identity Provider
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And no write call was made for P
    And no Contract Manager was called for P
    And the Catalogue was not called for P
    And no Users and Roles call was made for P
    And no EmailNotification for P is published within 5 seconds
    And no attempt record of P is logged

  @AC_OFFB-3_AC3 @negative @OFFB-3
  Scenario: the governance authority cannot be off-boarded
    Given P is an ACTIVE provider whose checks pass
    And P is the governance authority
    When I off-board P
    Then the answer is 409 with problem type "invalidState"
    And no write call was made for P
    And no Contract Manager was called for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC4 @D153 @negative @OFFB-3
  Scenario: a participant id that is not a UUID answers 400 and the Identity Provider is not called
    When I send "POST" to "/participants/not-a-uuid/offboardings" with a valid reason
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for "not-a-uuid"

  @AC_OFFB-3_AC5 @D121 @negative @OFFB-3
  Scenario: an Accept header without JSON answers 406 and changes nothing
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the header "Accept" set to "application/xml"
    Then the answer is 406 with problem type "notAcceptable"
    And no write call was made for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC6 @AC_OFFB-3_AC8 @D133 @negative @OFFB-3
  Scenario: the Identity Provider cannot be reached: 503 and one log line
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider cannot be reached for P
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no write call was made for P
    And no attempt record of P is logged
    And a log line holds the correlation id, the participant id of P, status 503 and my user id

  @AC_OFFB-3_AC9 @D133 @negative @OFFB-3
  Scenario: setting OFFBOARDING answers 503 and P still reads ACTIVE: 503, nothing recorded
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 503 to setting P to OFFBOARDING
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no PATCH was sent for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC11 @D133 @slow @OFFB-3
  Scenario: the mark times out but was made: the service reads it back and goes on
    Given P is an ACTIVE consumer whose checks pass
    And the Identity Provider makes the change of P to OFFBOARDING at once and answers after 30 seconds
    When I off-board P
    Then the answer is 201
    And result is "COMPLETED"
    And PATCH "REVOKED" was sent only for the credentials "a" of P

  @AC_OFFB-3_AC12 @AC_OFFB-3_AC8 @NFR-04 @D103 @negative @OFFB-3
  Scenario Outline: a missing or invalid reason answers 400 and nothing is read or changed
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the body <body>
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

    Examples:
      | body                                   |
      | {}                                     |
      | {"reason": null}                       |
      | {"reason": "too short 19 chars."}      |
      | {"reason": "                        "} |
      | REASON_2001                            |
      | {"reason": 12345}                      |
      | not json at all                        |

  @AC_OFFB-3_AC12 @NFR-04 @OFFB-3
  Scenario Outline: a reason at the bounds is accepted
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with a reason of <length> characters
    Then the answer is 201

    Examples:
      | length |
      | 20     |
      | 2000   |

  @OWA-API3 @D103 @negative @OFFB-3
  Scenario: a property the contract does not declare is refused
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the body {"reason": "Participant asked to leave the data space.", "status": "OFFBOARDED"}
    Then the answer is 400 with problem type "invalidInput"
    And no write call was made for P

  @AC_OFFB-3_AC13 @D120 @negative @OFFB-3
  Scenario Outline: a body that is not application/json answers 415
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with the content type "<type>"
    Then the answer is 415 with problem type "unsupportedMediaType"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

    Examples:
      | type                |
      | text/plain          |
      | application/xml     |
      | multipart/form-data |

  @D120 @negative @OFFB-3
  Scenario: a request with no body at all answers 400
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with no body
    Then the answer is 400 with problem type "invalidInput"
    And the Identity Provider was not called for P

  @AC_OFFB-3_AC14 @D120 @NFR-04 @negative @OFFB-3
  Scenario: a body above 16 KiB answers 413
    Given P is an ACTIVE consumer whose checks pass
    When I off-board P with a body of 20000 bytes
    Then the answer is 413 with problem type "payloadTooLarge"
    And the Identity Provider was not called for P
    And no attempt record of P is logged

  @AC_OFFB-3_AC15 @D134 @D133 @E123 @negative @slow @OFFB-3
  Scenario: the mark fails and reading back fails: 503
    Given the calls go to the lock-test backend
    And P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers 500 when P is set to OFFBOARDING and reading P back fails on every try
    When I off-board P
    Then the answer is 503 with problem type "dependencyUnavailable"
    And no PATCH was sent for P
    Given reading P back works again and shows ACTIVE
    When I wait 30 seconds
    Then no attempt record of P is logged

  @AC_OFFB-3_AC16 @D142 @D153 @negative @OFFB-3
  Scenario Outline: a method a path does not declare answers 405 with Allow
    Given P is an ACTIVE consumer whose checks pass
    When I send "<method>" to "<path>"
    Then the answer is 405 with problem type "methodNotAllowed"
    And the Allow header lists "<allow>"
    And no write call was made for P

    Examples:
      | method   | path                                                            | allow     |
      | DELETE   | /participants/{P}/offboardings                                  | POST      |
      | GET      | /participants/{P}/offboardings                                  | POST      |
      | PUT      | /participants/{P}/offboardings/{RAND}                           | GET       |
      | DELETE   | /participants/{P}/forcedOffboardingRequests                     | GET, POST |
      | GET      | /participants/{P}/forcedOffboardingRequests/{RAND}/confirmation | POST      |
      | PATCH    | /participants/{P}/forcedOffboardingRequests/{RAND}/cancellation | POST      |
      | PROPFIND | /participants/{P}/offboardings                                  | POST      |
      | TRACE    | /participants/{P}/offboardings                                  | POST      |

  @D153 @negative @OFFB-3
  Scenario Outline: the order of 401, 403, 404, 405 and 415
    Given I am "<user>"
    And P is an ACTIVE consumer whose checks pass
    When I send "<method>" to "<path>" as text/plain with <auth>
    Then the answer is <status> with problem type "<type>"

    Examples:
      | user      | method | path                                  | auth     | status | type                   |
      | operator1 | DELETE | /participants/{P}/offboardings        | no token | 401    | authenticationRequired |
      | other1    | DELETE | /participants/{P}/offboardings        | my token | 403    | accessDenied           |
      | operator1 | DELETE | /participants/{P}/nothing-here        | my token | 404    | resourceNotFound       |
      | operator1 | DELETE | /participants/{P}/offboardings        | my token | 405    | methodNotAllowed       |
      | operator1 | POST   | /participants/not-a-uuid/offboardings | my token | 415    | unsupportedMediaType   |
