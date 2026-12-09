@requests @D12 @D18
Feature: Updating an onboarding request (PATCH /v1/onboardingRequests/{onboardingRequestId})
  The NOTARY may change the expiration timeframe while the request is IN_PROGRESS,
  EVALUATING or IN_REVIEW (D12). The owner APPLICANT or the NOTARY may store a credentialId,
  only on an APPROVED request; it is a base58btc string of exactly 48 bytes (D18). The
  APPLICANT may set only credentialId (D6).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the value "CRED" is "9FvjuDGGgAH4x1zuidbp8DqeU3VeE3BfMi1MhV6hczJqtskKmwDJFUB1Zn4ihAY8QN"
    And the value "CRED2" is "6oYKyQE7wwxChbCCu4tfbeX3RgbQgPHTMsAqLbHbgL57py6MhyeuxJ3C3Wr8yRv7zG"

  @AC_SIMPL-22405_AC1
  Scenario: A field not in the body stays unchanged
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 1000}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is "1000"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

  # D12 allows the NOTARY's change in EVALUATING too; EVALUATING is held by a slow content
  # check (review SR-43).
  @AC_SIMPL-22405_AC1 @D12
  Scenario: The NOTARY changes the expiration timeframe while the request is evaluating
    Given a fresh onboarding procedure template "TE" for "CONSUMER"
    And the template "TE" has a rule "SLOW"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "slow", "required": true}
      """
    And the validation service answers "SUCCESS" for "slow" after 8000 ms
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded the document "Statutes" of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" has status "EVALUATING"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 30, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is "30"
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-22405_AC1 @D6
  Scenario Outline: The NOTARY changes the expiration timeframe in a status that allows it
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 30, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "expirationTimeframe" is "30"
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the response field "organization" is "{R1.organization}"
    And the response field "status.value" is "<status>"
    And the request "R1" field "expirationTimeframe" is "30"

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-22405_AC1 @D12
  Scenario Outline: The expiration timeframe accepts 1 to 1000 of HOUR, DAY or YEAR
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "<unit>"}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is "<value>"
    And the response field "expirationTimeframeTimeUnit" is "<unit>"

    Examples:
      | value | unit |
      | 1     | HOUR |
      | 1000  | DAY  |
      | 500   | YEAR |

  @AC_SIMPL-22405_AC1 @AC_SIMPL-22405_AC2
  Scenario Outline: The credentialId is stored on an APPROVED request by the NOTARY or the owner
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When <user> sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "{CRED}"}
      """
    Then the response status is 200
    And the response field "credentialId" is "{CRED}"
    And the response field "status.value" is "APPROVED"
    And the request "R1" field "credentialId" is "{CRED}"

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-22405_AC1
  Scenario: The NOTARY replaces a stored credentialId
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    And notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "{CRED}"}
      """
    And the response status is 200
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "{CRED2}"}
      """
    Then the response status is 200
    And the request "R1" field "credentialId" is "{CRED2}"

  @D18 @negative
  Scenario Outline: A credentialId before APPROVED answers 409 and is not stored
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When <user> sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "invalidState" with status 409
    And the request "R1" has no value in the field "credentialId"

    Examples:
      | status      | user       |
      | IN_PROGRESS | applicant1 |
      | IN_REVIEW   | notary1    |
      | REJECTED    | notary1    |

  @D12 @negative
  Scenario Outline: The NOTARY cannot change the timeframe of a final request
    Given applicant1 has an onboarding request "R1" in status "<status>"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 3, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidState" with status 409
    And the request "R1" field "expirationTimeframe" is "10"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-22405_AC3 @D12 @D18 @NFR-04 @negative
  Scenario Outline: The NOTARY sends an invalid value: 400 and nothing changes
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "expirationTimeframeTimeUnit" is "YEAR"
    And the request "R1" has no value in the field "credentialId"

    Examples:
      | body                                                                                   |
      | {"expirationTimeframe": -1}                                                            |
      | {"expirationTimeframe": 0}                                                             |
      | {"expirationTimeframe": 1001}                                                          |
      | {"expirationTimeframe": "ten"}                                                         |
      | {"expirationTimeframe": 2.5}                                                           |
      | {"expirationTimeframeTimeUnit": "MONTH"}                                               |
      | {"expirationTimeframeTimeUnit": "HOURS"}                                               |
      | {"credentialId": "0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl"}               |
      | {"credentialId": "M1kQepcCpyddcPZhNDMzXar6BMjBgEM9qgZ59NdvgFGoNEtno"}                  |
      | {"credentialId": "z9FvjuDGGgAH4x1zuidbp8DqeU3VeE3BfMi1MhV6hczJqtskKmwDJFUB1Zn4ihAY8QN"} |
      | {"credentialId": ""}                                                                   |

  @AC_SIMPL-22405_AC4 @D31 @negative
  Scenario Outline: The NOTARY sends none of the supported fields: 400 and nothing changes
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "organization" is "{R1.organization}"

    Examples:
      | body                                        |
      | {}                                          |
      | {"organization": "Org {RID} Renamed"}       |
      | {"status": {"value": "APPROVED"}}           |

  @AC_SIMPL-22405_AC5 @AC_SIMPL-22405_AC9 @D5 @negative
  Scenario Outline: A request id that is not a UUID answers 400
    When <user> sends PATCH "/v1/onboardingRequests/not-a-uuid" with body
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-22405_AC6 @D18 @negative
  Scenario Outline: The owner sends an invalid credentialId: 400 and nothing changes
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "<credential>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has no value in the field "credentialId"

    Examples:
      | credential                                                             |
      | not base58 at all!                                                     |
      | M1kQepcCpyddcPZhNDMzXar6BMjBgEM9qgZ59NdvgFGoNEtno                      |
      | 0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl                   |

  @D5 @D18 @negative
  Scenario: Input is checked before state: an invalid credentialId on IN_PROGRESS answers 400
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"credentialId": "not-base58!"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-22405_AC7 @D6 @OWASP-API3 @negative
  Scenario Outline: The owner may not change the expiration timeframe
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "expirationTimeframeTimeUnit" is "YEAR"

    Examples:
      | body                                                               |
      | {"expirationTimeframe": 5}                                         |
      | {"expirationTimeframeTimeUnit": "DAY"}                             |
      | {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "HOUR"}  |

  @AC_SIMPL-22405_AC8 @D31 @negative
  Scenario: The owner sends no supported field: 400
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" field "expirationTimeframe" is "10"

  @AC_SIMPL-22405_AC10 @D6 @OWASP-02 @negative
  Scenario: An applicant updating another applicant's request gets 404 and nothing changes
    Given applicant2 has an onboarding request "R2" in status "APPROVED"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R2.id}" with body
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R2" has no value in the field "credentialId"

  @AC_SIMPL-22405_AC11 @D6 @negative
  Scenario: An applicant updating an unknown request gets 404
    When applicant1 sends PATCH "/v1/onboardingRequests/{uuid}" with body
      """
      {"credentialId": "{CRED}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-22405_AC12 @negative
  Scenario: The NOTARY updating an unknown request gets 404
    When notary1 sends PATCH "/v1/onboardingRequests/{uuid}" with body
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-22405_AC13 @D26 @OWASP-08 @negative
  Scenario: Updating without a token answers 401
    Given applicant1 has an onboarding request "R1"
    When an anonymous caller sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "authenticationRequired" with status 401
    And the request "R1" field "expirationTimeframe" is "10"

  @AC_SIMPL-22405_AC14 @D26 @OWASP-02 @negative
  Scenario Outline: Updating without the NOTARY or APPLICANT role answers 403
    Given applicant1 has an onboarding request "R1"
    When <user> sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" field "expirationTimeframe" is "10"

    Examples:
      | user     |
      | other1   |
      | manager1 |

  @D12
  Scenario: A request keeps the timeframe it copied when the template changes later
    Given applicant1 has an onboarding request "R1"
    And the expiration timeframe of template "T" is changed to 5 "DAY" after the requests exist
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"
    And applicant1 has an onboarding request "R2"
    And the request "R2" field "expirationTimeframe" is "5"
    And the request "R2" field "expirationTimeframeTimeUnit" is "DAY"
