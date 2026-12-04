Feature: Updating an onboarding request
  PATCH /v1/onboardingRequests/{id} (SIMPL-22405, D6, D12, D18, D31). The NOTARY sets
  the expiration timeframe; the APPLICANT sets only credentialId, and only on an
  APPROVED request.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-22405_AC1 @D12
  Scenario Outline: The NOTARY updates the expiration timeframe in an open status (D12)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 999, "expirationTimeframeTimeUnit": "YEAR"}
      """
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "expirationTimeframe" is the number 999
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |

  @AC_SIMPL-22405_AC1 @D12
  Scenario: The NOTARY may send only one of the two expiration fields (D12)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 12}
      """
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "expirationTimeframe" is the number 12
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @D12 @D7 @negative
  Scenario Outline: The expiration timeframe of a closed request cannot change (D12)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidState" with status 409

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-22405_AC3 @D12 @D5 @negative
  Scenario Outline: An invalid expiration value answers 400 and changes nothing (D12)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "expirationTimeframe" is the number 1000
    And the response field "expirationTimeframeTimeUnit" is "DAY"

    Examples:
      | body                                              |
      | {"expirationTimeframe": 0}                        |
      | {"expirationTimeframe": -3}                       |
      | {"expirationTimeframe": 1001}                     |
      | {"expirationTimeframe": "ten"}                    |
      | {"expirationTimeframeTimeUnit": "MONTH"}          |
      | {"expirationTimeframeTimeUnit": "HOURS"}          |

  @AC_SIMPL-22405_AC3 @D18
  Scenario: The NOTARY may set credentialId on an APPROVED request (D18)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "credentialId" equals the kept value "cred"

  @AC_SIMPL-22405_AC3 @D18 @D7 @negative
  Scenario: The NOTARY cannot set credentialId before the request is APPROVED (D18)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "invalidState" with status 409
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "credentialId" is absent

  @AC_SIMPL-22405_AC4 @D31 @negative
  Scenario: A body without any supported field answers 400 (NOTARY)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"organization": "Changed {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "organization" is "{ORG}"

  @AC_SIMPL-22405_AC4 @D31 @negative
  Scenario: An empty body answers 400 (NOTARY)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-22405_AC5 @AC_SIMPL-22405_AC9 @D5 @negative
  Scenario Outline: A request id that is not a UUID answers 400
    When "<user>" sends PATCH "/v1/onboardingRequests/12345" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | user       | body                          |
      | notary1    | {"expirationTimeframe": 5}    |
      | applicant1 | {"credentialId": "{CRED}"}    |

  @AC_SIMPL-22405_AC2 @D18
  Scenario: The APPLICANT sets the credentialId of its APPROVED request (D18)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response status is 200
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "credentialId" is "{VAR:cred}"

  @D18 @D7 @negative
  Scenario Outline: credentialId on a request that is not APPROVED answers 409 (D18)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "invalidState" with status 409

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-22405_AC6 @D18 @negative
  Scenario Outline: An invalid credentialId answers 400 and changes nothing (D18)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "<value>"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "credentialId" is absent

    Examples:
      | value                                                               |
      | not-base58-0OIl                                                      |
      | {CRED:47}                                                            |
      | {CRED:49}                                                            |
      | 0000000000000000000000000000000000000000000000000000000000000000     |

  @AC_SIMPL-22405_AC7 @D6 @negative
  Scenario: The APPLICANT cannot change the expiration timeframe (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "expirationTimeframe" is the number 1000

  @AC_SIMPL-22405_AC8 @D31 @negative
  Scenario: An APPLICANT body without credentialId answers 400
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"organization": "Changed {RID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-22405_AC10 @D6 @OWASP-02 @negative
  Scenario: Another applicant's request answers 404 and stays unchanged (D6 replaces 400)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "applicant2" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "credentialId" is absent

  @AC_SIMPL-22405_AC11 @D6 @negative
  Scenario: An unknown request id answers 404 for the APPLICANT (D6 replaces 400)
    When "applicant1" sends PATCH "/v1/onboardingRequests/{UNKNOWN}" with body:
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-22405_AC12 @D5 @negative
  Scenario: An unknown request id answers 404 for the NOTARY
    When "notary1" sends PATCH "/v1/onboardingRequests/{UNKNOWN}" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-22405_AC13 @D5 @negative
  Scenario: PATCH without a token answers 401
    When an anonymous client sends PATCH "/v1/onboardingRequests/{UUID}" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "authenticationRequired" with status 401

  @AC_SIMPL-22405_AC14 @D26 @negative
  Scenario Outline: PATCH without NOTARY or APPLICANT answers 403
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "<user>" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "accessDenied" with status 403

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @D31 @OWA-API3 @negative
  Scenario: The status cannot be set through PATCH (D31)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "notary1" sends PATCH "/v1/onboardingRequests/{REQ}" with body:
      """
      {"expirationTimeframe": 5, "status": {"value": "APPROVED"}}
      """
    Then the response status is 400
    When "notary1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "status.value" is "IN_PROGRESS"
