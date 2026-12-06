Feature: Refusals and failures of the off-board operation (OFFB-3, OFFB-4/AC10)
  Order of checks: token (401), role (403), body (415, 413, 400), participant read (404, 409 invalidState), lock (409 resourceInUse) (D5, D120, D132).

  @AC_OFFB-3_AC1 @negative @API-45 @API-46 @API-47 @BLG-err-problem
  Scenario: An unknown participant answers 404 and nothing is checked
    When I send POST /v1/participants/{NEWUUID}/offboardings with a valid reason
    Then the response is a problem 404 of type "resourceNotFound"

  @AC_OFFB-3_AC2 @AC_OFFB-4_AC10 @D132 @negative
  Scenario: A participant that is already OFFBOARDED answers 409 invalidState and nothing is called
    Given a participant P that passes every check
    And P has status OFFBOARDED
    When I off-board P
    Then the response is a problem 409 of type "invalidState"
    And no contract manager of P was called
    And the Catalogue was not called for P
    And the Identity Provider received no change for P
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-3_AC3 @negative
  Scenario: The governance authority itself cannot be off-boarded
    Given a participant P that passes every check
    And P is the governance authority
    When I off-board P
    Then the response is a problem 409 of type "invalidState"
    And no contract manager of P was called
    And the Identity Provider received no change for P
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-3_AC4 @negative
  Scenario: A participant id that is not a UUID answers 400
    When I send POST /v1/participants/not-a-uuid/offboardings with a valid reason
    Then the response is a problem 400 of type "invalidInput"

  @AC_OFFB-3_AC5 @API-37 @negative
  Scenario: An Accept header that allows neither JSON nor problem JSON answers 406
    Given a participant P that passes every check
    And I send the header "Accept" with value "text/xml"
    When I off-board P
    Then the response is a problem 406 of type "notAcceptable"
    And the Identity Provider received no change for P

  @AC_OFFB-3_AC6 @negative
  Scenario: The Identity Provider cannot be reached when the participant is read
    Given a participant P that passes every check
    And the Identity Provider answers 503 when P is read
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider received no change for P
    And no contract manager of P was called

  @AC_OFFB-3_AC7 @store-down @negative @Q104
  Scenario: The store is unavailable and the start entry cannot be written
    Given a participant P that passes every check
    And I use the backend whose store is unreachable
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider received no change for P
    And the participant P has status ACTIVE in the Identity Provider

  @AC_OFFB-3_AC7 @store-down @negative
  Scenario: A participant in OFFBOARDING stays untouched while the store is down and a repeat finishes it later
    Given a participant P that passes every check
    And P holds the credentials "VALID,SUSPENDED"
    And P has status OFFBOARDING
    And I use the backend whose store is unreachable
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider received no change for P
    When I use the main backend
    And I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-3_AC9 @negative
  Scenario: Setting OFFBOARDING fails and the status read back shows ACTIVE
    Given a participant P that passes every check
    And the Identity Provider answers 503 when P is set to OFFBOARDING
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the participant P has status ACTIVE in the Identity Provider
    And the Identity Provider received no revocation of credential 1 of P

  @AC_OFFB-3_AC9 @AC_OFFB-4_AC4 @negative
  Scenario: After a 503 the lock does not refuse a repeat and the repeat completes
    Given a participant P that passes every check
    And the Identity Provider answers 503 when P is set to OFFBOARDING
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    When the Identity Provider has recovered for P
    And I off-board P again
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-3_AC11 @slow
  Scenario: A timed-out status change that the Identity Provider applied is read back and the attempt goes on
    Given a participant P that passes every check
    And setting P to OFFBOARDING times out although the Identity Provider applies it
    When I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED
    And the participant P has status OFFBOARDED in the Identity Provider

  @AC_OFFB-3_AC12 @negative @API-44
  Scenario Outline: A body without a valid reason answers 400 and nothing is called
    Given a participant P that passes every check
    When I send POST /v1/participants/{P}/offboardings with <body>
    Then the response is a problem 400 of type "invalidInput"
    And the Identity Provider received no call about P
    And no contract manager of P was called
    And the participant P has status ACTIVE in the Identity Provider

    Examples:
      | body                                                    |
      | JSON '{}'                                               |
      | JSON '{"reason": "too short"}'                          |
      | JSON '{"reason": "                              "}'     |
      | JSON '{"reason": 12345678901234567890123}'              |
      | JSON '{"reason": "valid reason text here", "extra": 1}' |
      | JSON 'not json at all'                                  |
      | a reason of 2001 characters                             |
      | a JSON null body                                        |

  @AC_OFFB-3_AC12 @D120 @negative
  Scenario: A request with no body at all answers 400 naming the missing reason
    Given a participant P that passes every check
    When I send POST /v1/participants/{P}/offboardings
    Then the response is a problem 400 of type "invalidInput"
    And the Identity Provider received no call about P

  @AC_OFFB-3_AC12
  Scenario: A reason of exactly 20 characters is accepted
    Given a consumer P that passes its check
    When I off-board P with reason "12345678901234567890"
    Then the response status is 201
    And the attempt reason is "12345678901234567890"

  @AC_OFFB-3_AC12 @NFR-04
  Scenario: A reason of exactly 2000 characters is accepted
    Given a consumer P that passes its check
    When I send POST /v1/participants/{P}/offboardings with a reason of 2000 characters
    Then the response status is 201
    And the attempt member "reason" is present

  @AC_OFFB-3_AC13 @D120 @API-38 @negative
  Scenario Outline: A body that is not application/json answers 415 before any content check
    Given a participant P that passes every check
    When I send POST /v1/participants/{P}/offboardings with body '<content>' and content type "<type>"
    Then the response is a problem 415 of type "unsupportedMediaType"
    And the Identity Provider received no call about P

    Examples:
      | content                                      | type            |
      | {"reason": "valid reason text of 20+ chars"} | text/plain      |
      | <reason>x</reason>                           | application/xml |
      | not even a document                          | text/plain      |

  @AC_OFFB-3_AC13 @D120 @negative
  Scenario: A multipart content type without a boundary answers 415, never 500
    Given a participant P that passes every check
    When I send POST /v1/participants/{P}/offboardings with a multipart content type without boundary
    Then the response is a problem 415 of type "unsupportedMediaType"

  @AC_OFFB-3_AC14 @NFR-04 @Q103 @D120 @negative
  Scenario: A body larger than 16 KiB answers 413 payloadTooLarge
    Given a participant P that passes every check
    When I send POST /v1/participants/{P}/offboardings with a padding body of 17000 bytes
    Then the response is a problem 413 of type "payloadTooLarge"
    And the Identity Provider received no call about P

  @AC_OFFB-3_AC15 @D134 @negative
  Scenario: Setting OFFBOARDING fails with 500 and the read-back fails too
    Given a participant P that passes every check
    And the Identity Provider answers 500 when P is set to OFFBOARDING and 503 whenever its status is read back
    When I off-board P
    Then the response is a problem 503 of type "dependencyUnavailable"
    And the participant P has status ACTIVE in the Identity Provider
    And the Identity Provider received no revocation of credential 1 of P

  @AC_OFFB-3_AC16 @D142 @API-44 @BLG-err-problem @negative
  Scenario Outline: A method the path does not declare answers 405 with an Allow header
    Given a participant P that passes every check
    When I send <method> <path>
    Then the response is a problem 405 of type "methodNotAllowed"
    And the response header "Allow" lists the methods "<allowed>"
    And the Identity Provider received no call about P

    Examples:
      | method   | path                                                                  | allowed  |
      | DELETE   | /v1/participants/{P}/offboardings                                     | POST     |
      | GET      | /v1/participants/{P}/offboardings                                     | POST     |
      | PUT      | /v1/participants/{P}/offboardings                                     | POST     |
      | PATCH    | /v1/participants/{P}/offboardings/{NEWUUID}                           | GET      |
      | POST     | /v1/participants/{P}/offboardings/{NEWUUID}                           | GET      |
      | DELETE   | /v1/participants/{P}/forcedOffboardingRequests                        | GET,POST |
      | PUT      | /v1/participants/{P}/forcedOffboardingRequests/{NEWUUID}/confirmation | POST     |
      | GET      | /v1/participants/{P}/forcedOffboardingRequests/{NEWUUID}/cancellation | POST     |
      | QUERY    | /v1/participants/{P}/offboardings                                     | POST     |
      | PROPFIND | /v1/participants/{P}/offboardings                                     | POST     |

  @AC_OFFB-3_AC16 @D142 @negative
  Scenario: A path that does not exist answers 404, not 405
    When I send GET /v1/participants/{NEWUUID}/nothing-here
    Then the response status is 404

  @AC_OFFB-3_AC8 @AC_OFFB-11_AC17 @API-44 @API-45 @API-46 @API-47 @BLG-err-problem @BLG-err-sanit @OWASP-06 @negative
  Scenario Outline: Every refusal has the problem form with exactly five members
    Given a participant P that passes every check
    When I send <method> <path> with a valid reason and header "<header>" set to "<value>"
    Then the response is a problem <code> in the problem form

    Examples:
      | method | path                                         | header | value    | code |
      | POST   | /v1/participants/not-a-uuid/offboardings     | X-Test | 1        | 400  |
      | POST   | /v1/participants/{P}/offboardings            | Accept | text/xml | 406  |
      | GET    | /v1/participants/{P}/offboardings/{NEWUUID}  | X-Test | 1        | 404  |
      | GET    | /v1/participants/{P}/offboardings/not-a-uuid | X-Test | 1        | 400  |
      | GET    | /v1/participants/{P}/offboardings/{NEWUUID}  | Accept | text/xml | 406  |

  @D143 @negative
  Scenario Outline: A query string that cannot be parsed or has a wrong value answers 400, never 500
    Given a participant P that passes every check
    When I send the raw URL /v1/participants/{P}/forcedOffboardingRequests<query>
    Then the response is a problem 400 of type "invalidInput"

    Examples:
      | query          |
      | ?states=%ZZ    |
      | ?states=BOGUS  |
      | ?=x            |
      | ?states=%FF%FE |

  @D143
  Scenario: Query parameters the operation does not declare are ignored
    Given a participant P that passes every check
    When I send the raw URL /v1/participants/{P}/forcedOffboardingRequests?unknown=1
    Then the response status is 200
    And the list is empty

  @D127
  Scenario: A correlation id from the caller is returned
    Given a participant P that passes every check
    And I send the header "X-Correlation-Id" with value "corr-{RID}"
    When I send GET /v1/participants/{P}/forcedOffboardingRequests
    Then the response header "X-Correlation-Id" equals "corr-{RID}"

  @D127
  Scenario Outline: A correlation id that is not 1 to 64 letters, digits and hyphens is replaced by a generated UUID
    Given a participant P that passes every check
    And I send the header "X-Correlation-Id" with value "<value>"
    When I send GET /v1/participants/{P}/forcedOffboardingRequests
    Then the response header "X-Correlation-Id" is a generated UUID

    Examples:
      | value                                                                   |
      | has spaces and_underscore                                               |
      | 01234567890123456789012345678901234567890123456789012345678901234567890 |

  @D127
  Scenario: Without a correlation id the service generates one for the answer
    Given a participant P that passes every check
    When I send GET /v1/participants/{P}/forcedOffboardingRequests
    Then the response header "X-Correlation-Id" is a generated UUID

  @D137 @AC_OFFB-1_AC8
  Scenario: The Location header is a path without scheme and host
    Given a consumer P that passes its check
    When I off-board P
    Then the response status is 201
    And the response header "Location" is a path without scheme and host ending with the attempt id
    And reading the attempt again at its Location answers 200 with the same body
