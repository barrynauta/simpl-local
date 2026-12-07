Feature: Refusals before anything is checked or changed (OFFB-3)
  Order of checks (D5): token, role, body (415, 413, 400), participant read (404, then 409), lock, checks.

  @AC_OFFB-3_AC1 @negative @API-46 @BLG-err-problem
  Scenario: An unknown participant gives 404 resourceNotFound
    Given participant P is ACTIVE with roles PROVIDER and CONSUMER
    And the Identity Provider answers 404 to the read of P
    When operator1 off-boards P
    Then the answer is a problem of type resourceNotFound with status 404
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub received no status change for P

  @AC_OFFB-3_AC2 @negative
  Scenario: An OFFBOARDED participant gives 409 invalidState and nothing is called
    Given participant P is OFFBOARDED with roles CONSUMER
    And P has an agent whose latest credential is REVOKED
    And P holds 1 REVOKED credentials
    And Onboarding has recorded 1 Tier 1 user ids
    When operator1 off-boards P
    Then the answer is a problem of type invalidState with status 409
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub shows P as OFFBOARDED
    And no EmailNotification for P is published

  @AC_OFFB-3_AC3 @negative
  Scenario: The governance authority cannot be off-boarded
    Given participant P is ACTIVE with roles CONSUMER
    And P is the governance authority
    And P has an agent whose latest credential is VALID
    And P holds 2 VALID credentials
    When operator1 off-boards P
    Then the answer is a problem of type invalidState with status 409
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-3_AC4 @negative
  Scenario: A participant id that is not a UUID gives 400 invalidInput
    When operator1 calls POST "/participants/not-a-uuid/offboardings" with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type invalidInput with status 400
    And no neighbour stub received any call

  @AC_OFFB-3_AC5 @negative @API-37
  Scenario: An Accept header that allows neither JSON type gives 406
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with Accept "application/xml" with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type notAcceptable with status 406
    And no neighbour stub received any call except the read of P
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-3_AC6 @negative
  Scenario: The Identity Provider cannot be reached when P is read
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 to the read of P
    When operator1 off-boards P
    Then the answer is a problem of type dependencyUnavailable with status 503
    And the Identity Provider stub received no credential change
    And the Identity Provider stub received no status change for P
    And no call went to the Catalogue

  @AC_OFFB-3_AC9 @negative @D103
  Scenario: Setting OFFBOARDING fails and the read-back shows ACTIVE
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back shows ACTIVE
    When operator1 off-boards P
    Then the answer is a problem of type dependencyUnavailable with status 503
    And the Identity Provider stub shows P as ACTIVE
    And no suspension was sent
    And no revocation was sent

  @AC_OFFB-3_AC15 @negative @D103
  Scenario: Setting OFFBOARDING fails and the read-back fails too
    Given a consumer participant P that can be off-boarded
    And the Identity Provider answers 503 when P is set to OFFBOARDING and reading P back fails too
    When operator1 off-boards P
    Then the answer is a problem of type dependencyUnavailable with status 503
    And no suspension was sent
    And no revocation was sent

  @AC_OFFB-3_AC11 @D103 @slow
  Scenario: A timeout on the OFFBOARDING mark that the Identity Provider applied does not stop the attempt
    Given a consumer participant P that can be off-boarded
    And the call that sets P to OFFBOARDING times out but the Identity Provider makes the change
    When operator1 off-boards P
    Then the answer is a recorded attempt with result COMPLETED
    And the Identity Provider stub shows P as OFFBOARDED
    And the attempt has field revokedCredentials equal to 1

  @AC_OFFB-3_AC12 @negative @API-46
  Scenario Outline: An invalid reason gives 400 invalidInput and nothing is checked or changed
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with body <body>
    Then the answer is a problem of type invalidInput with status 400
    And no neighbour stub received any call
    And the Identity Provider stub shows P as ACTIVE

    Examples:
      | body                                              |
      | {}                                                |
      | {"reason": "too short, 19 char"}                  |
      | {"reason": "                    "}                |
      | {"reason": 12345678901234567890}                  |
      | {"reason": null}                                  |
      | {"reason": "Long enough to pass.", "extra": true} |
      | []                                                |

  @AC_OFFB-3_AC12 @negative
  Scenario: A reason of 2001 characters gives 400
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P with a reason of 2001 characters
    Then the answer is a problem of type invalidInput with status 400
    And no neighbour stub received any call

  @AC_OFFB-3_AC12 @negative
  Scenario: A JSON null body gives 400
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a null body
    Then the answer is a problem of type invalidInput with status 400
    And no neighbour stub received any call

  @AC_OFFB-3_AC12 @negative
  Scenario: No body at all gives 400
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings"
    Then the answer is a problem in the D4 form with status 400
    And no neighbour stub received any call

  @AC_OFFB-3_AC12 @AC_OFFB-3_AC1 @D101
  Scenario Outline: The reason limits are inclusive
    Given a consumer participant P that can be off-boarded
    When operator1 off-boards P with a reason of <n> characters
    Then the answer is a recorded attempt with result COMPLETED

    Examples:
      | n    |
      | 20   |
      | 2000 |

  @AC_OFFB-3_AC12 @negative @D101
  Scenario: The body is checked before the participant is read
    Given participant P is ACTIVE with roles CONSUMER
    And the Identity Provider answers 404 to the read of P
    When operator1 calls POST "/participants/{P}/offboardings" with body {"reason": "short"}
    Then the answer is a problem of type invalidInput with status 400

  @AC_OFFB-3_AC13 @negative @API-38
  Scenario Outline: A body that is not application/json gives 415
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with raw body "{\"reason\": \"Participant asked to leave, case GA-2026-114.\"}" and content type "<ct>"
    Then the answer is a problem of type unsupportedMediaType with status 415
    And no neighbour stub received any call

    Examples:
      | ct                |
      | text/plain        |
      | application/xml   |

  @AC_OFFB-3_AC14 @negative @NFR-04 @Q103
  Scenario: A body above 16 KiB gives 413 payloadTooLarge
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a body of 17000 bytes
    Then the answer is a problem of type payloadTooLarge with status 413
    And no neighbour stub received any call

  @AC_OFFB-3_AC8 @negative @API-36 @API-46 @API-47
  Scenario Outline: A refused call answers in the problem form
    Given a consumer participant P that can be off-boarded
    When <user> calls POST "<path>" with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem in the D4 form with status <code>
    And the answer is a problem of type <type> with status <code>

    Examples:
      | user      | path                                | code | type           |
      | notary1   | /participants/{P}/offboardings      | 403  | accessDenied   |
      | operator1 | /participants/nope/offboardings     | 400  | invalidInput   |
      | operator1 | /participants/{NEWID}/offboardings  | 404  | resourceNotFound |

  @AC_OFFB-3_AC16 @negative @API-44
  Scenario Outline: A method the path does not declare gives 405 methodNotAllowed
    Given a consumer participant P that can be off-boarded
    When operator1 calls <method> "<path>"
    Then the answer is a problem of type methodNotAllowed with status 405
    And no neighbour stub received any call
    And the Identity Provider stub shows P as ACTIVE
    And the forced request list of P is empty

    Examples:
      | method | path                                                |
      | DELETE | /participants/{P}/offboardings                      |
      | PUT    | /participants/{P}/offboardings                      |
      | GET    | /participants/{P}/offboardings                      |
      | POST   | /participants/{P}/offboardings/{NEWID}              |
      | DELETE | /participants/{P}/offboardings/{NEWID}              |
      | PUT    | /participants/{P}/forcedOffboardingRequests         |
      | DELETE | /participants/{P}/forcedOffboardingRequests         |
      | GET    | /participants/{P}/forcedOffboardingRequests/{NEWID}/confirmation |
      | GET    | /participants/{P}/forcedOffboardingRequests/{NEWID}/cancellation |
      | PUT    | /participants/{P}/forcedOffboardingRequests/{NEWID}/confirmation |
