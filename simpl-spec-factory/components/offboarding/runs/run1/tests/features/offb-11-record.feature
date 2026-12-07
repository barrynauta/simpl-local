Feature: OFFB-11 Every off-boarding attempt is recorded and can be read back
  Tests never read the database (D114, E104). The structured log lines are read from the backend container's
  output with the docker CLI (E108); "no attempt record exists" is checked through the stub journals, as the API has
  no list of attempts (S7).

  Background:
    Given I am "operator1"

  @AC_OFFB-11_AC1 @E101 @OWA-API3
  Scenario: A COMPLETED attempt reads back with every decided member and no forcedRequest or recovered
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And the answer members are exactly "id, participant, requestedBy, requestedAt, finishedAt, reason, result, checks, revokedCredentials, failedRevocations, disabledAccounts, disabledUserIds, failedAccounts, notification"
    And the answer has no member "forcedRequest"
    And the answer has no member "recovered"
    And reason is the reason I gave
    And requestedBy is the subject of "operator1"
    And the attempt result is COMPLETED
    And participant.id is P
    And participant.status is OFFBOARDED

  @AC_OFFB-11_AC2
  Scenario: A STOPPED attempt reads back every check with its outcome and activeCount for FAILED
    Given participant P is an ACTIVE provider whose checks pass
    And the Contract Manager on "agent-a.example" reports 1 agreements and 1 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And checks holds exactly one entry for each check
    And the check ACTIVE_CONTRACTS has outcome FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome PASSED and no activeCount

  @AC_OFFB-11_AC3 @D103
  Scenario: An INTERRUPTED attempt reads back with its counts
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I remember the last attempt as "A"
    And I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And the attempt result is INTERRUPTED
    And participant.status is OFFBOARDING
    And the answer equals attempt "A" in every member except notification

  @AC_OFFB-11_AC4 @D103 @Q108 @NFR-08 @OWASP-10 @negative
  Scenario Outline: A refused call creates no attempt and writes one structured log line with a correlation id
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has status <status>
    And I am "<user>"
    When I invoke offboardParticipant for P
    Then I receive a problem <code> "<type>"
    And nothing was changed for P
    And one structured log line for the call holds a correlation id, the participantId of P and the status <code> as a member

    Examples:
      | user      | status     | code | type         |
      | notary1   | ACTIVE     | 403  | accessDenied |
      | operator1 | OFFBOARDED | 409  | invalidState |

  @AC_OFFB-11_AC4 @Q108 @NFR-08 @negative
  Scenario: The log line of a refused call with a valid token holds the caller's user id
    Given participant P is an ACTIVE consumer whose checks pass
    And I am "notary1"
    When I invoke offboardParticipant for P
    Then I receive a problem 403 "accessDenied"
    And the log line for the call holds the user id of "notary1"

  @AC_OFFB-11_AC5 @E101 @negative @OWASP-02
  Scenario: Reading an attempt without IATTR_M gives 403
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When "notary1" invokes getOffboarding for the last attempt of P
    Then I receive a problem 403 "accessDenied"

  @AC_OFFB-11_AC6 @negative
  Scenario: An unknown offboardingId gives 404
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke getOffboarding for P with an offboardingId that does not exist
    Then I receive a problem 404 "resourceNotFound"

  @AC_OFFB-11_AC6 @negative
  Scenario: The id of an attempt of another participant gives 404
    Given participant P is an ACTIVE consumer whose checks pass
    And participant Q exists with status ACTIVE
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of Q
    Then I receive a problem 404 "resourceNotFound"

  @AC_OFFB-11_AC7 @negative @OWASP-08
  Scenario: Reading an attempt without a token gives 401
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P without a token
    Then I receive a problem 401 "authenticationRequired"

  @AC_OFFB-11_AC8 @negative
  Scenario Outline: A path id that is not a UUID gives 400
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke getOffboarding with participantId "<pid>" and offboardingId "<oid>"
    Then I receive a problem 400 "invalidInput"

    Examples:
      | pid        | oid                                  |
      | {P}        | not-a-uuid                           |
      | not-a-uuid | 0193a6f2-6c1e-7a51-9b0e-3f2d4c8a1b77 |

  @AC_OFFB-11_AC9 @negative @API-37
  Scenario: An Accept header without JSON gives 406
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P with Accept "text/html"
    Then I receive a problem 406 "notAcceptable"

  @AC_OFFB-11_AC10 @E108 @negative @store-down
  Scenario: The store is unavailable: 503 dependencyUnavailable
    When I invoke getOffboarding for an offboardingId on the backend without its store
    Then I receive a problem 503 "dependencyUnavailable"

  @AC_OFFB-11_AC11 @wip @negative
  Scenario: An unexpected error while reading gives 500 without a stack trace
    # Not testable from outside: no decided input makes the read fail unexpectedly.
    When I invoke getOffboarding for an offboardingId on the backend without its store
    Then I receive a problem 500 "internalError"

  @AC_OFFB-11_AC12 @D103 @E105
  Scenario: A recorded attempt reads the same later, also after later attempts for the participant
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P holds 2 VALID credentials
    And the Identity Provider answers "503" when credential 2 of P is set to REVOKED
    And an attempt for P has ended with result INTERRUPTED as "A1"
    When I invoke getOffboarding for attempt "A1" of P
    And I remember the last attempt as "A1read"
    Given the credentials of P revoked by the last attempt are now REVOKED
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the attempt result is COMPLETED
    When I invoke getOffboarding for attempt "A1" of P
    Then the answer equals attempt "A1read" in every member except notification

  @AC_OFFB-11_AC13
  Scenario Outline: requestedAt is not later than finishedAt
    Given participant P is an ACTIVE consumer whose checks pass
    And the Contract Manager on "agent-a.example" reports <a> agreements and 0 negotiations
    When I invoke offboardParticipant for P
    Then I receive status 201
    And requestedAt is not later than finishedAt

    Examples:
      | a |
      | 0 |
      | 1 |

  @AC_OFFB-11_AC14 @E105 @OWA-API3 @NFR-08
  Scenario: Neither the answer nor the log holds the participant's e-mail address or a bearer token
    Given participant P is an ACTIVE consumer whose checks pass
    And participant P has applicantEmail "secret-{RID}@acme.example"
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the answer holds no e-mail address and no bearer token
    And no log line holds the e-mail address of P or a bearer token
    Given I am "notary1"
    When I invoke offboardParticipant for P
    Then I receive a problem 403 "accessDenied"
    And no log line holds the e-mail address of P or a bearer token

  @AC_OFFB-11_AC15 @Q108 @NFR-08
  Scenario: The structured log line of an attempt holds every member of the record
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    And the log line of the attempt holds every member of the record

  @AC_OFFB-11_AC16 @D103 @slow
  Scenario: An attempt still running is not returned (404); once ended it reads 200
    Given participant P is an ACTIVE consumer whose checks pass
    And the Identity Provider answers "hang" to every revocation of P
    When I start offboardParticipant for P in the background as "running"
    And the Identity Provider has received the status change OFFBOARDING for P
    And I wait 2 seconds
    And I find the attempt of P from the reason of its credential changes
    And I invoke getOffboarding for the last attempt of P
    Then I receive a problem 404 "resourceNotFound"
    When "running" has answered
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P
    Then I receive status 200
    And the attempt result is INTERRUPTED

  @AC_OFFB-11_AC17 @negative @BLG-err-problem @API-46 @API-47
  Scenario Outline: Every refused read answers a problem with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When "<user>" invokes getOffboarding for the last attempt of P
    Then I receive a problem <code> "<type>"

    Examples:
      | user     | code | type         |
      | notary1  | 403  | accessDenied |
      | noroles1 | 403  | accessDenied |

  @AC_OFFB-11_AC17 @negative @BLG-err-problem @API-46 @API-47
  Scenario: A refused read without a token answers 401 with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P without a token
    Then I receive a problem 401 "authenticationRequired"

  @AC_OFFB-11_AC17 @negative @BLG-err-problem @API-46 @API-47
  Scenario: A read with an offboardingId that is not a UUID answers 400 with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke getOffboarding with participantId "{P}" and offboardingId "not-a-uuid"
    Then I receive a problem 400 "invalidInput"

  @AC_OFFB-11_AC17 @negative @BLG-err-problem @API-46 @API-47
  Scenario: A read of an unknown attempt answers 404 with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke getOffboarding for P with an offboardingId that does not exist
    Then I receive a problem 404 "resourceNotFound"

  @AC_OFFB-11_AC17 @negative @BLG-err-problem @API-46 @API-47
  Scenario: A read with an Accept header without JSON answers 406 with exactly the decided members
    Given participant P is an ACTIVE consumer whose checks pass
    When I invoke offboardParticipant for P
    Then I receive status 201
    When I invoke getOffboarding for the last attempt of P with Accept "text/html"
    Then I receive a problem 406 "notAcceptable"
