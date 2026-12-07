Feature: Only the role IATTR_M may off-board (OFFB-2)

  @AC_OFFB-2_AC1 @OWASP-02 @SEC-05 @E101
  Scenario Outline: A caller with IATTR_M is not refused
    Given a consumer participant P that can be off-boarded
    When <user> off-boards P
    Then the answer status is 201

    Examples:
      | user      |
      | operator1 |
      | operator2 |

  @AC_OFFB-2_AC2 @negative @OWASP-02 @SEC-05 @D113 @E101
  Scenario Outline: A caller without IATTR_M is refused and nothing is touched
    Given a consumer participant P that can be off-boarded
    When <user> off-boards P
    Then the answer is a problem of type accessDenied with status 403
    And no neighbour stub received any call
    And the Identity Provider stub shows P as ACTIVE

    Examples:
      | user      |
      | notary1   |
      | usermgr1  |
      | other1    |
      | noroles1  |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @negative @OWASP-08 @OWASP-02
  Scenario: No token gives 401 authenticationRequired and nothing is touched
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" without a token with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type authenticationRequired with status 401
    And no neighbour stub received any call
    And the Identity Provider stub shows P as ACTIVE

  @AC_OFFB-2_AC4 @negative @OWASP-08 @E111
  Scenario: A token with a broken signature is refused with 401
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a bad signature with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type authenticationRequired with status 401
    And no neighbour stub received any call

  @AC_OFFB-2_AC4 @negative @OWASP-08 @E111 @slow
  Scenario: An expired token is refused with 401
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a token of the client short with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type authenticationRequired with status 401
    And no neighbour stub received any call

  @AC_OFFB-2_AC4 @negative @OWASP-08 @E111
  Scenario: A token with another audience is refused with 401
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a token of the client other-audience with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type authenticationRequired with status 401
    And no neighbour stub received any call

  @AC_OFFB-2_AC4 @negative @OWASP-08 @E111
  Scenario: A token of another issuer is refused with 401
    Given a consumer participant P that can be off-boarded
    When operator1 calls POST "/participants/{P}/offboardings" with a token of the client other-issuer with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type authenticationRequired with status 401
    And no neighbour stub received any call

  @AC_OFFB-2_AC5 @negative @wip @OWASP-02
  Scenario: IATTR_M only as a client role is refused with 403
    # Needs a test user whose token carries IATTR_M outside realm_access.roles. E101 defines no such user.
    Given participant P is ACTIVE with roles CONSUMER
    When operator1 calls POST "/participants/{P}/offboardings" with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type accessDenied with status 403

  @AC_OFFB-2_AC7 @negative @OWASP-02 @D113
  Scenario Outline: The role check comes before the path and participant checks
    Given participant P is ACTIVE with roles CONSUMER
    When notary1 calls POST "<path>" with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer is a problem of type accessDenied with status 403

    Examples:
      | path                                   |
      | /participants/not-a-uuid/offboardings  |
      | /participants/{NEWID}/offboardings     |

  @AC_OFFB-2_AC8 @D113 @negative
  Scenario: A refused call raises the counter of refused calls for its operation and status
    Given a consumer participant P that can be off-boarded
    When the refused-call counter for operation offboardParticipant and status 403 is read
    And notary1 off-boards P
    Then the answer is a problem of type accessDenied with status 403
    And the refused-call counter has increased by 1

  @AC_OFFB-2_AC8 @D113 @negative
  Scenario: A call without token raises the counter for status 401
    Given participant P is ACTIVE with roles CONSUMER
    When the refused-call counter for operation offboardParticipant and status 401 is read
    And operator1 calls POST "/participants/{P}/offboardings" without a token with body {"reason": "Participant asked to leave, case GA-2026-114."}
    Then the answer status is 401
    And the refused-call counter has increased by 1
