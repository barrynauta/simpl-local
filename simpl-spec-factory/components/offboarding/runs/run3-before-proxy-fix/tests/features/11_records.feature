Feature: Every off-boarding attempt is recorded and can be read back (OFFB-11)

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13 @D103
  Scenario: A completed attempt is read back with every member and no forcedRequest or recovered
    Given I am "operator1"
    And participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P" with the reason "Participant asked to leave, case GA-2026-114."
    Then the attempt has result "COMPLETED"
    When I read the attempt of "P"
    Then the answer status is 200
    And the stored attempt has result "COMPLETED"
    And the attempt has no member "forcedRequest"
    And the attempt has no member "recovered"
    And the attempt reason is "Participant asked to leave, case GA-2026-114."
    And the attempt was requested by "operator1"
    And the answer is the same attempt as the one answered before

  @AC_OFFB-11_AC2
  Scenario: A STOPPED attempt shows each check and activeCount for FAILED ones
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "PROVIDER,CONSUMER"
    And agent "A1" reports 1 agreements and 1 negotiations
    And the Catalogue reports 0 active resource descriptions for "P"
    When I off-board "P"
    And I read the attempt of "P"
    Then the stored attempt has result "STOPPED"
    And the attempt check "ACTIVE_CONTRACTS" is "FAILED"
    And the attempt check "ACTIVE_CONTRACTS" has activeCount 2
    And the attempt check "ACTIVE_RESOURCE_DESCRIPTIONS" is "PASSED"

  @AC_OFFB-11_AC3
  Scenario: An INTERRUPTED attempt is read back with the counts as answered
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "P" has roles "CONSUMER"
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    And I read the attempt of "P"
    Then the stored attempt has result "INTERRUPTED"
    And the attempt has "participant.status" = "OFFBOARDING"
    And the attempt counts are 0 revoked, 1 failed revocations, 0 disabled accounts and 0 failed accounts
    And the answer is the same attempt as the one answered before

  @AC_OFFB-11_AC4 @AC_OFFB-3_AC8 @negative @D127
  Scenario Outline: A refused call leaves no record and one log line with the correlation id
    Given I am "<user>"
    And participant "P" is ACTIVE and its contract check is not possible
    And I send the correlation id "t-{RID}-ref"
    When I off-board "P"
    Then the answer status is <status>
    And a structured log line with the correlation id I sent mentions "{P}"
    And a structured log line with the correlation id I sent mentions "<status>"
    And no attempt of "P" is recorded

    Examples:
      | user    | status |
      | notary1 | 403    |

  @AC_OFFB-11_AC4 @negative @D127
  Scenario: A call without a token leaves no record and one log line with the correlation id
    Given I present no token
    And participant "P" is ACTIVE and its contract check is not possible
    And I send the correlation id "t-{RID}-401"
    When I off-board "P"
    Then the answer is a problem 401 of type "authenticationRequired"
    And a structured log line with the correlation id I sent mentions "401"
    And no attempt of "P" is recorded

  @AC_OFFB-11_AC4 @negative @D127
  Scenario: A body of the wrong media type leaves no record and one log line with the correlation id
    Given I am "operator1"
    And participant "P" is ACTIVE and its contract check is not possible
    And the content type is "text/plain"
    And the request body is the text "reason=a long enough reason for the attempt"
    And I send the correlation id "t-{RID}-415"
    When I send "POST" "/participants/{P}/offboardings"
    Then the answer is a problem 415 of type "unsupportedMediaType"
    And a structured log line with the correlation id I sent mentions "415"
    And no attempt of "P" is recorded

  @AC_OFFB-11_AC4 @negative @D127
  Scenario: An unknown participant leaves no record and one log line with the correlation id
    Given I am "operator1"
    And the Identity Provider does not know participant "P"
    And I send the correlation id "t-{RID}-404"
    When I off-board "P"
    Then the answer is a problem 404 of type "resourceNotFound"
    And a structured log line with the correlation id I sent mentions "404"

  @AC_OFFB-11_AC4 @negative @D127
  Scenario: A participant that is already OFFBOARDED gives 409 and one log line with the correlation id
    Given I am "operator1"
    And participant "P" exists with status "OFFBOARDED"
    And I send the correlation id "t-{RID}-409"
    When I off-board "P"
    Then the answer is a problem 409 of type "invalidState"
    And a structured log line with the correlation id I sent mentions "409"

  @AC_OFFB-11_AC5 @negative
  Scenario: Reading an attempt needs IATTR_M
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    And I am "notary1"
    And I read the attempt of "P"
    Then the answer is a problem 403 of type "accessDenied"

  @AC_OFFB-11_AC6 @AC_OFFB-11_AC17 @negative @BLG-err-problem
  Scenario: An attempt that does not exist, or belongs to another participant, gives 404
    Given participant "P" is ACTIVE and ready to be off-boarded
    And participant "Q" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    And I read the attempt "00000000-0000-4000-8000-0000000000ff" of "P"
    Then the answer is a problem 404 of type "resourceNotFound"
    When I read the attempt "{ATTEMPT}" of "Q"
    Then the answer is a problem 404 of type "resourceNotFound"

  @AC_OFFB-11_AC7 @AC_OFFB-11_AC17 @negative
  Scenario: Reading an attempt without a token gives 401
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    And I present no token
    And I read the attempt of "P"
    Then the answer is a problem 401 of type "authenticationRequired"

  @AC_OFFB-11_AC8 @AC_OFFB-11_AC17 @negative
  Scenario Outline: Reading an attempt with an id that is not a UUID gives 400
    Given participant "P" exists with status "ACTIVE"
    When I send "GET" "<path>"
    Then the answer is a problem 400 of type "invalidInput"

    Examples:
      | path                                                       |
      | /participants/{P}/offboardings/not-a-uuid                  |
      | /participants/not-a-uuid/offboardings/00000000-0000-4000-8000-0000000000ff |

  @AC_OFFB-11_AC9 @AC_OFFB-11_AC17 @negative @API-37
  Scenario: Reading an attempt with an Accept header that allows no JSON gives 406
    Given participant "P" exists with status "ACTIVE"
    And the Accept header is "application/xml"
    When I send "GET" "/participants/{P}/offboardings/00000000-0000-4000-8000-0000000000ff"
    Then the answer is a problem 406 of type "notAcceptable"

  @AC_OFFB-11_AC10 @AC_OFFB-11_AC17 @negative @fault @store-down
  Scenario: With the store unavailable reading an attempt gives 503
    Given participant "P" exists with status "ACTIVE"
    And I call the backend whose store is unreachable
    When I send "GET" "/participants/{P}/offboardings/00000000-0000-4000-8000-0000000000ff"
    Then the answer is a problem 503 of type "dependencyUnavailable"

  @AC_OFFB-11_AC12 @AC_OFFB-11_AC13
  Scenario: A recorded attempt does not change, also after later attempts
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers 503 to every revocation of "P"
    When I off-board "P"
    Then the attempt has result "INTERRUPTED"
    And I note the first attempt
    When I read the attempt of "P"
    Then the stored attempt is as it was answered
    Given the Identity Provider no longer fails the credential calls of "P"
    When I off-board "P" again
    Then the attempt has result "COMPLETED"
    When I read the first attempt of "P"
    Then the stored attempt is as it was answered

  @AC_OFFB-11_AC14 @D127 @OWASP-10
  Scenario: Log lines and records hold no e-mail address and no bearer token
    Given participant "P" is ACTIVE and ready to be off-boarded
    And I send the correlation id "t-{RID}-pii"
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the log lines of the call hold no e-mail address and no bearer token
    And the attempt has no member "applicantEmail"

  @AC_OFFB-11_AC15 @A26 @Q108
  Scenario: The log line of an attempt holds the record as a nested object
    Given participant "P" is ACTIVE and ready to be off-boarded
    When I off-board "P"
    Then the attempt has result "COMPLETED"
    And the log line of the attempt holds the record as a nested object under "offboarding"

  @AC_OFFB-11_AC15 @E104 @E115 @D123 @fault
  Scenario: The application database role cannot update or delete attempt entries and the retention role cannot delete
    Then the database role "offboarding" holds no UPDATE and no DELETE on any table
    And the database role "offboarding_retention" holds no DELETE on any table and may execute "purge_attempts"

  @AC_OFFB-11_AC16 @slow @D103
  Scenario: An attempt that is still running is not returned, and is returned once it has ended
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider answers every revocation of "P" after 8000 milliseconds
    When I start the off-boarding of "P" in the background
    And I wait 5 seconds
    And I read the running attempt of "P" from its credential reason
    Then the answer is a problem 404 of type "resourceNotFound"
    When the background call has ended
    And I read the attempt "{RUNNING}" of "P"
    Then the answer status is 200

  @AC_OFFB-11_AC18 @slow @fault @negative @D125
  Scenario: A store lost after changes gives 503 and the recovery job writes the record as recovered
    Given participant "P" is ACTIVE and ready to be off-boarded
    And the Identity Provider applies OFFBOARDED of "P" but answers only after 8000 milliseconds
    When I start the off-boarding of "P" in the background
    And the database is stopped 4 seconds after the call started
    And the background call has ended
    Then the answer is a problem 503 of type "dependencyUnavailable"
    When the database is started again
    And the lock of "P" has expired and the recovery job has run
    Then exactly one e-mail notice for "P" is published within 90 seconds
    And the attempt of "P" is found from its e-mail notice
    When I read the attempt of "P"
    Then the stored attempt has result "COMPLETED"
    And the attempt has "recovered" = true
