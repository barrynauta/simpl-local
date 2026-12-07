Feature: Every off-boarding attempt is recorded and can be read (OFFB-11)

  @AC_OFFB-11_AC1 @AC_OFFB-11_AC13 @AC_OFFB-11_AC14 @OWA-API3
  Scenario: A completed attempt can be read with every member
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P with the reason "Participant asked to leave, case GA-2026-114."
    Then the answer is a recorded attempt with result COMPLETED
    And requestedAt is not later than finishedAt
    And neither the answer nor the record holds the e-mail address of P or a bearer token
    When operator2 reads the attempt
    Then the read answers 200 with the same values as the answer to the call, except notification
    And the read answer has no forcedRequest and no recovered
    And the attempt reason is "Participant asked to leave, case GA-2026-114."
    And the attempt was requested by operator1

  @AC_OFFB-11_AC2
  Scenario: A STOPPED attempt shows every check and its count
    Given a provider and consumer participant P that can be off-boarded
    And agent 1 reports 2 agreements and 0 negotiations
    And the Catalogue answers 503
    When operator1 off-boards P
    Then the answer is a recorded attempt with result STOPPED
    When operator1 reads the attempt
    Then the read answers 200 with the same values as the answer to the call, except notification
    And the check ACTIVE_CONTRACTS FAILED with activeCount 2
    And the check ACTIVE_RESOURCE_DESCRIPTIONS has outcome NOT_POSSIBLE

  @AC_OFFB-11_AC3 @AC_OFFB-11_AC12
  Scenario: An INTERRUPTED attempt reads as it was answered, also after later attempts
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the revocation of credential 1
    When operator1 off-boards P
    Then the answer is a recorded attempt with result INTERRUPTED
    When operator1 reads the attempt
    Then the read answers 200 with the same values as the answer to the call, except notification
    Given the faults of the Identity Provider are cleared
    And the neighbours are set again as they stand now
    When operator1 off-boards P again
    Then the answer is a recorded attempt with result COMPLETED
    And the attempt differs from the first attempt
    And the first attempt read again has its original values

  @AC_OFFB-11_AC4 @negative
  Scenario Outline: A refused call leaves no attempt: the latest attempt is still the earlier one
    Given a consumer participant P that can be off-boarded
    And P was stopped because the contract check could not be performed
    When operator1 calls POST "/participants/{P}/offboardings" <how>
    Then the answer is a problem in the D4 form with status <code>
    When operator2 requests a forced off-boarding of P
    Then the answer is a forced request in state PENDING
    And the forced request is based on the stopped attempt

    Examples:
      | how                                                  | code |
      | with body {"reason": "short"}                        | 400  |
      | with Accept "application/xml" with body {"reason": "Participant asked to leave, case GA-2026-114."} | 406 |
      | with raw body "x" and content type "text/plain"      | 415  |
      | with a body of 17000 bytes                           | 413  |

  @AC_OFFB-11_AC5 @negative @OWASP-02
  Scenario: Reading an attempt needs IATTR_M
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    And notary1 reads the attempt
    Then the answer is a problem of type accessDenied with status 403

  @AC_OFFB-11_AC6 @negative
  Scenario: An unknown attempt id gives 404 resourceNotFound
    Given a consumer participant P that can be off-boarded
    When operator1 calls GET "/participants/{P}/offboardings/{NEWID}"
    Then the answer is a problem of type resourceNotFound with status 404

  @AC_OFFB-11_AC6 @negative
  Scenario: The attempt of another participant gives 404 under this participant
    Given a consumer participant P that can be off-boarded
    And a second participant Q that can be off-boarded
    When operator1 off-boards Q
    And operator1 calls GET "/participants/{P}/offboardings/{ATTEMPT2}"
    Then the answer is a problem of type resourceNotFound with status 404

  @AC_OFFB-11_AC7 @negative @OWASP-08
  Scenario: Reading an attempt without a token gives 401
    When operator1 calls GET "/participants/{NEWID}/offboardings/{NEWID}" without a token
    Then the answer is a problem of type authenticationRequired with status 401

  @AC_OFFB-11_AC8 @negative
  Scenario Outline: A path id that is not a UUID gives 400 invalidInput
    When operator1 calls GET "<path>"
    Then the answer is a problem of type invalidInput with status 400

    Examples:
      | path                                                  |
      | /participants/nope/offboardings/{NEWID}               |
      | /participants/{NEWID}/offboardings/nope               |

  @AC_OFFB-11_AC9 @negative @API-37
  Scenario: An unacceptable Accept header on the read gives 406
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P
    And operator1 calls GET "/participants/{P}/offboardings/{ATTEMPT}" with Accept "application/xml"
    Then the answer is a problem of type notAcceptable with status 406

  @AC_OFFB-11_AC17 @negative @API-36 @API-46 @API-47
  Scenario Outline: Every refused read answers in the problem form with an offboarding type
    Given a consumer participant P that can be off-boarded
    When <user> calls GET "<path>"
    Then the answer is a problem in the D4 form with status <code>

    Examples:
      | user      | path                                | code |
      | notary1   | /participants/{P}/offboardings/{NEWID} | 403  |
      | operator1 | /participants/{P}/offboardings/{NEWID} | 404  |
      | operator1 | /participants/{P}/offboardings/nope    | 400  |

  @AC_OFFB-11_AC16 @slow
  Scenario: An attempt that is still running is not returned until it ended
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers the revocation of credential 1 after 8 seconds
    When operator1 starts the off-boarding of P in the background
    And 4 seconds pass
    Then the attempt id is taken from the reasons of the revocations
    When operator1 reads the attempt
    Then the answer is a problem of type resourceNotFound with status 404
    When the background off-boarding has ended
    And operator1 reads the attempt
    Then the answer status is 200

  @AC_OFFB-11_AC18 @wip @fault
  Scenario: The store is lost after OFFBOARDED: 503 now, the record written later by the recovery job
    # Needs the PostgreSQL container to be stopped during an attempt. Its container name is not in the build profile
    # (only BACKEND_CONTAINER and KAFKA_CONTAINER are); see the questions in COVERAGE.md.
    Given a consumer participant P that can be off-boarded
    Then the answer status is 503
