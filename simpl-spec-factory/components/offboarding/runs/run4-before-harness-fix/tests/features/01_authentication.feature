Feature: Authentication and role checks of the Offboarding API (OFFB-2)
  The service validates every token itself (ARCH-31) and checks the role IATTR_M before anything else (D5 order).

  @AC_OFFB-2_AC1 @OWASP-02 @OWASP-08
  Scenario: A user with role IATTR_M passes the token and role checks
    Given a consumer P that passes its check
    When I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-2_AC2 @negative @OWASP-02 @API-45 @API-46 @BLG-err-problem
  Scenario Outline: A user without role IATTR_M is refused and nothing is called
    Given a participant P that passes every check
    And I am authenticated as "<user>"
    When I off-board P
    Then the response is a problem 403 of type "accessDenied"
    And the Identity Provider received no call about P
    And no contract manager of P was called
    And the Catalogue was not called for P
    And the participant P has status ACTIVE in the Identity Provider

    Examples:
      | user        |
      | notary1     |
      | usermgr1    |
      | other1      |
      | noroles1    |

  @AC_OFFB-2_AC3 @AC_OFFB-2_AC6 @negative @OWASP-08 @API-45
  Scenario: A call without a token is refused with 401 by the service itself
    Given a participant P that passes every check
    And I send no token
    When I off-board P
    Then the response is a problem 401 of type "authenticationRequired"
    And the Identity Provider received no call about P

  @AC_OFFB-2_AC4 @AC_OFFB-2_AC6 @D122 @E111 @negative @OWASP-08 @slow
  Scenario Outline: A token that is expired, forged or for another issuer or audience is refused
    Given a participant P that passes every check
    And I use a bad token of kind "<kind>"
    When I off-board P
    Then the response is a problem 401 of type "authenticationRequired"
    And the Identity Provider received no call about P

    Examples:
      | kind               |
      | expired            |
      | tampered signature |
      | other issuer       |
      | other audience     |
      | not a token        |

  @AC_OFFB-2_AC5 @E114
  Scenario: IATTR_M held only as a client role of offboarding-be is accepted
    Given a consumer P that passes its check
    And I am authenticated as "operator-clientrole"
    When I off-board P
    Then the response status is 201
    And the attempt has result COMPLETED

  @AC_OFFB-2_AC7 @negative @OWASP-02
  Scenario Outline: The role check comes before the path and participant checks
    Given I am authenticated as "other1"
    When I send POST <path> with a valid reason
    Then the response is a problem 403 of type "accessDenied"

    Examples:
      | path                                               |
      | /v1/participants/not-a-uuid/offboardings           |
      | /v1/participants/{NEWUUID}/offboardings            |

  @AC_OFFB-2_AC8 @D113 @negative
  Scenario: A refused call raises the refused-call counter
    Given I note the refused-call counter of the operation "offboardParticipant" with status 403
    And a participant P that passes every check
    And I am authenticated as "other1"
    When I off-board P
    Then the response status is 403
    And the refused-call counter of that operation and status has risen

  @AC_OFFB-11_AC5 @AC_OFFB-11_AC7 @negative @OWASP-02
  Scenario Outline: Reading an attempt needs a token and role IATTR_M
    Given I am authenticated as "<user>"
    When I send GET /v1/participants/{NEWUUID}/offboardings/{NEWUUID}
    Then the response is a problem <code> of type "<type>"

    Examples:
      | user    | code | type                   |
      | notary1 | 403  | accessDenied           |
      | noroles1| 403  | accessDenied           |

  @AC_OFFB-11_AC7 @negative @OWASP-08
  Scenario: Reading an attempt without a token is refused
    Given I send no token
    When I send GET /v1/participants/{NEWUUID}/offboardings/{NEWUUID}
    Then the response is a problem 401 of type "authenticationRequired"

  @AC_OFFB-25_AC8 @AC_OFFB-26_AC9 @negative @OWASP-02 @OWASP-08
  Scenario Outline: The forced-request operations refuse a caller without role or token
    Given I <caller>
    When I send <method> <path> with a valid reason
    Then the response is a problem <code> of type "<type>"

    Examples:
      | caller                             | method | path                                                                        | code | type                   |
      | am authenticated as "notary1"      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests                       | 403  | accessDenied           |
      | send no token                      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests                       | 401  | authenticationRequired |
      | am authenticated as "notary1"      | GET    | /v1/participants/{NEWUUID}/forcedOffboardingRequests                        | 403  | accessDenied           |
      | send no token                      | GET    | /v1/participants/{NEWUUID}/forcedOffboardingRequests                        | 401  | authenticationRequired |
      | am authenticated as "notary1"      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests/{NEWUUID}/cancellation | 403  | accessDenied           |
      | send no token                      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests/{NEWUUID}/cancellation | 401  | authenticationRequired |
      | am authenticated as "notary1"      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests/{NEWUUID}/confirmation | 403  | accessDenied           |
      | send no token                      | POST   | /v1/participants/{NEWUUID}/forcedOffboardingRequests/{NEWUUID}/confirmation | 401  | authenticationRequired |
