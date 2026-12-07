Feature: Off-boarding is refused for the cases the decisions name (OFFB-3)
  Order of checks (D5): token, role, body (415, 413, 400), participant read (404, 409 invalidState), lock (409 resourceInUse).

  @AC_OFFB-3_AC1 @AC_OFFB-3_AC8 @negative @BLG-err-problem
  Scenario: An unknown participant gives 404 and nothing is run
    Given the Identity Provider does not know participant "P"
    When I off-board "P"
    Then the answer is a problem 404 of type "resourceNotFound"
    And no write call reached any neighbour for "P"
    And the Catalogue was called 0 times for "P"

  @AC_OFFB-3_AC2 @AC_OFFB-3_AC8 @AC_OFFB-12_AC7 @negative @BLG-err-problem
  Scenario: An OFFBOARDED participant gives 409 invalidState and nothing is called
    Given participant "P" exists with status "OFFBOARDED"
    And participant "P" has an agent "A1" with latest credential "REVOKED"
    When I off-board "P"
    Then the answer is a problem 409 of type "invalidState"
    And no write call reached any neighbour for "P"
    And agent "A1" was called 0 times
    And the Catalogue was called 0 times for "P"
    And Onboarding was called 0 times for "P"
    And no e-mail notice for "P" is published
    And the Identity Provider shows "P" with status "OFFBOARDED"

  @AC_OFFB-3_AC3 @negative
  Scenario: The governance authority cannot be off-boarded
    Given participant "G" exists with status "ACTIVE"
    And participant "G" is the governance authority
    And participant "G" has an agent "A1" with latest credential "VALID"
    And participant "G" holds credentials "VALID"
    When I off-board "G"
    Then the answer is a problem 409 of type "invalidState"
    And no write call reached any neighbour for "G"
    And agent "A1" was called 0 times
    And the Identity Provider shows "G" with status "ACTIVE"

  @AC_OFFB-3_AC4 @AC_OFFB-11_AC8 @negative @BLG-err-problem
  Scenario Outline: A participant id that is not a UUID gives 400 and the Identity Provider is not called
    When I off-board the participant id "<id>"
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all

    Examples:
      | id                       |
      | not-a-uuid               |
      | 12345                    |
      | 0193a6f2-6c1e-7a51-9b0e |

  @AC_OFFB-3_AC5 @AC_OFFB-3_AC8 @negative @API-37 @BLG-err-problem
  Scenario: An Accept header that allows no JSON gives 406
    Given participant "P" is ACTIVE and its contract check is not possible
    And the Accept header is "application/xml"
    When I off-board "P"
    Then the answer is a problem 406 of type "notAcceptable"
    And no write call reached any neighbour for "P"
    And no attempt of "P" is recorded

  @AC_OFFB-3_AC6 @AC_OFFB-11_AC4 @negative @D127
  Scenario: An unreachable Identity Provider gives 503 and one log line with the correlation id
    Given participant "P" is ACTIVE and its contract check is not possible
    And the Identity Provider cannot be reached when "P" is read
    And I send the correlation id "t-{RID}-503"
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And the answer has the correlation id I sent
    And no write call reached any neighbour for "P"
    Given the Identity Provider answers the status calls of "P" normally again
    Then no attempt of "P" is recorded
    And a structured log line with the correlation id I sent mentions "{P}"

  @AC_OFFB-3_AC7 @negative @fault @store-down
  Scenario: With the store unavailable no start entry can be written: 503, nothing touched, and the repeat completes
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "Q" is ACTIVE and ready to be off-boarded
    And I call the backend whose store is unreachable
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And no write call reached any neighbour for "P"
    And the Identity Provider shows "P" with status "ACTIVE"
    Given the Identity Provider now shows "Q" with status "OFFBOARDING"
    When I off-board "Q"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And no write call reached any neighbour for "Q"
    Given I call the main backend
    When I off-board "Q"
    Then the attempt shows result "COMPLETED" and participant status "OFFBOARDED"

  @AC_OFFB-3_AC9 @negative
  Scenario: When the Offboarding mark cannot be set and P is still ACTIVE the answer is 503
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 when "P" is set to OFFBOARDING
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And the Identity Provider shows "P" with status "ACTIVE"
    And credential 1 of "P" was not changed

  @AC_OFFB-3_AC11 @slow
  Scenario: A mark that was applied but answered late is read back and the attempt goes on
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider applies the change to OFFBOARDING of "P" but answers after the time limit
    When I off-board "P"
    Then the answer status is 201
    And the attempt shows result "COMPLETED" and participant status "OFFBOARDED"

  @AC_OFFB-3_AC12 @AC_OFFB-3_AC8 @negative @D120 @OWA-API3 @BLG-err-problem
  Scenario Outline: A body without a valid reason gives 400 and nothing happens
    Given participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P" with the body <body>
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all
    And no attempt of "P" is recorded

    Examples:
      | body                                                       |
      | {}                                                         |
      | {"reason": "too short"}                                    |
      | {"reason": "                    "}                         |
      | {"reason": "A valid reason of enough length.", "extra": 1} |
      | {"reason": 12345678901234567890123}                        |
      | null                                                       |

  @AC_OFFB-3_AC12 @negative
  Scenario: A reason of 2001 characters gives 400
    Given participant "P" is ACTIVE and its contract check is not possible
    When I off-board "P" with a reason of 2001 characters
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all

  @AC_OFFB-3_AC12 @Q103
  Scenario Outline: A reason on the limits of 20 and 2000 characters is accepted
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P" with a reason of <k> characters
    Then the answer status is 201

    Examples:
      | k    |
      | 20   |
      | 2000 |

  @AC_OFFB-3_AC12 @D120 @negative
  Scenario: A request with no body at all gives 400, also without a content type
    Given participant "P" is ACTIVE and its contract check is not possible
    And the request has no body
    And there is no content type
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all

  @AC_OFFB-3_AC12 @D120 @negative
  Scenario: A body that is not valid JSON gives 400 and not 500
    Given participant "P" is ACTIVE and its contract check is not possible
    And the request body is the text "{"reason": "unterminated"
    And the content type is "application/json"
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all

  @AC_OFFB-3_AC12 @D120 @negative
  Scenario: The body is checked before the participant is read
    Given the Identity Provider does not know participant "P"
    When I off-board "P" with the body {}
    Then the answer is a problem 400 of type "invalidInput"
    And the neighbours received no call at all

  @AC_OFFB-3_AC13 @AC_OFFB-3_AC8 @negative @D120 @API-38 @BLG-err-problem
  Scenario Outline: A body that is not sent as application/json gives 415, whatever the content
    Given participant "P" is ACTIVE and its contract check is not possible
    And the request body is the text "<content>"
    And the content type is "<ctype>"
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 415 of type "unsupportedMediaType"
    And the neighbours received no call at all
    And no attempt of "P" is recorded

    Examples:
      | ctype                             | content                                          |
      | text/plain                        | {"reason": "A valid reason of enough length."}   |
      | application/xml                   | <reason>A valid reason of enough length</reason> |
      | multipart/form-data               | reason=A valid reason of enough length.          |
      | application/x-www-form-urlencoded | reason=A+valid+reason+of+enough+length           |

  @AC_OFFB-3_AC14 @AC_OFFB-3_AC8 @negative @Q103 @NFR-04 @D120 @BLG-err-problem
  Scenario: A body above 16 KiB gives 413
    Given participant "P" is ACTIVE and its contract check is not possible
    And the request body is 20000 bytes of JSON
    And the content type is "application/json"
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 413 of type "payloadTooLarge"
    And the neighbours received no call at all
    And no attempt of "P" is recorded

  @AC_OFFB-3_AC13 @D120 @negative
  Scenario: The media type is checked before the size
    Given participant "P" is ACTIVE and its contract check is not possible
    And the request body is 20000 bytes of JSON
    And the content type is "text/plain"
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 415 of type "unsupportedMediaType"

  @AC_OFFB-3_AC15 @negative @slow @fault
  Scenario: A mark that fails with a failed read-back gives 503 and no attempt is recorded after the recovery job
    Given participant "P" is ACTIVE and its contract check is not possible
    And the Identity Provider answers 503 when "P" is set to OFFBOARDING
    And reading "P" back fails too
    When I off-board "P"
    Then the answer is a problem 503 of type "dependencyUnavailable"
    And the lock of "P" has expired and the recovery job has run
    Given the Identity Provider answers the status calls of "P" normally again
    Then no attempt of "P" is recorded

  @AC_OFFB-3_AC16 @AC_OFFB-3_AC8 @negative @BLG-err-problem
  Scenario Outline: A method the path does not declare gives 405 methodNotAllowed
    Given participant "P" is ACTIVE and its contract check is not possible
    When I send "<method>" "<path>"
    Then the answer is a problem 405 of type "methodNotAllowed"
    And the neighbours received no call at all
    And no attempt of "P" is recorded
    And no forced request of "P" is recorded

    Examples:
      | method | path                                                                                          |
      | DELETE | /participants/{P}/offboardings                                                                |
      | PUT    | /participants/{P}/offboardings                                                                |
      | GET    | /participants/{P}/offboardings                                                                |
      | POST   | /participants/{P}/offboardings/00000000-0000-4000-8000-000000000001                           |
      | DELETE | /participants/{P}/offboardings/00000000-0000-4000-8000-000000000001                           |
      | PUT    | /participants/{P}/forcedOffboardingRequests                                                   |
      | DELETE | /participants/{P}/forcedOffboardingRequests                                                   |
      | GET    | /participants/{P}/forcedOffboardingRequests/00000000-0000-4000-8000-000000000001/confirmation |
      | GET    | /participants/{P}/forcedOffboardingRequests/00000000-0000-4000-8000-000000000001/cancellation |

  @D127
  Scenario: A correlation id the caller sends is returned, and one is generated otherwise
    Given participant "P" is ACTIVE and its contract check is not possible
    And I send the correlation id "abc-123-DEF"
    When I off-board "P"
    Then the answer has the correlation id I sent
    Given participant "Q" is ACTIVE and its contract check is not possible
    And I send the correlation id "bad id with spaces!"
    When I off-board "Q"
    Then the answer has a generated correlation id
