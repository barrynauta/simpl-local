Feature: Updating the expiration timeframe and the credential id of a request
  PATCH /v1/onboardingRequests/{id} (SIMPL-22405). The NOTARY may set expirationTimeframe (0 to 1000),
  expirationTimeframeTimeUnit (HOUR, DAY, YEAR) and credentialId; the APPLICANT only credentialId (D6, D12).
  credentialId is base58btc of exactly 48 bytes and may be set in any status (D18 as amended). The timeframe
  may be changed in any status (D12 as settled). A refused update changes nothing.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ the NOTARY

  @AC_SIMPL-22405_AC1 @D12
  Scenario: The NOTARY changes the timeframe and the other fields stay as they were
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "organization" is "{ORG:R1}"
    And the response field "expirationTimeframe" is "5"
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the request "R1" field "expirationTimeframe" is "5"
    And the request "R1" still matches its snapshot in "credentialId, organization, contactEmail, status.value"

  @AC_SIMPL-22405_AC1 @D12 @D18
  Scenario: The NOTARY sets only the credential id and the timeframe stays as it was
    Given "applicant1" has an onboarding request "R1"
    And a valid credential id is saved as "C"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{C.value}"}
      """
    Then the response status is 200
    And the response field "credentialId" is "{C.value}"
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-22405_AC1 @D12
  Scenario: The NOTARY sets all three fields at once
    Given "applicant1" has an onboarding request "R1"
    And a valid credential id is saved as "C"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 2, "expirationTimeframeTimeUnit": "YEAR", "credentialId": "{C.value}"}
      """
    Then the response status is 200
    And the request "R1" field "expirationTimeframe" is "2"
    And the request "R1" field "expirationTimeframeTimeUnit" is "YEAR"
    And the request "R1" field "credentialId" is "{C.value}"

  @AC_SIMPL-22405_AC1 @D12
  Scenario Outline: The NOTARY may set the timeframe to the bound <value>
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": <value>, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the request "R1" field "expirationTimeframe" is "<value>"

    Examples:
      | value |
      | 0     |
      | 1000  |

  @D12 @D18
  Scenario Outline: The timeframe and the credential id may be changed on a request in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And a valid credential id is saved as "C"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 3, "expirationTimeframeTimeUnit": "DAY", "credentialId": "{C.value}"}
      """
    Then the response status is 200
    And the request "R1" field "credentialId" is "{C.value}"
    And the request "R1" field "expirationTimeframe" is "3"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @AC_SIMPL-22405_AC3 @D12 @D18 @OWT-A05 @negative
  Scenario Outline: The NOTARY sends an invalid value (<what>) and gets 400 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" still matches its snapshot in "expirationTimeframe, expirationTimeframeTimeUnit, credentialId"

    Examples:
      | what                              | body                                                                    |
      | a negative timeframe              | {"expirationTimeframe": -1, "expirationTimeframeTimeUnit": "DAY"}       |
      | a timeframe above 1000            | {"expirationTimeframe": 1001, "expirationTimeframeTimeUnit": "DAY"}     |
      | a text timeframe                  | {"expirationTimeframe": "ten", "expirationTimeframeTimeUnit": "DAY"}    |
      | an unknown unit                   | {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "WEEK"}       |
      | a credential id not in base58     | {"credentialId": "0OIl+/not-base58"}                                    |
      | a base58 credential id of 32 bytes | {"credentialId": "{B58:32}"}                                           |
      | a base58 credential id of 49 bytes | {"credentialId": "{B58:49}"}                                           |

  @AC_SIMPL-22405_AC4 @negative
  Scenario Outline: The NOTARY sends a body without any supported field and gets 400 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" still matches its snapshot in "organization, expirationTimeframe, expirationTimeframeTimeUnit, credentialId"

    Examples:
      | body                                  |
      | {}                                    |
      | {"organization": "Changed {RID}"}     |

  @AC_SIMPL-22405_AC5 @D5 @negative
  Scenario: The NOTARY uses an id that is not a UUID and gets 400
    When "notary1" sends PATCH "/v1/onboardingRequests/not-a-uuid" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-22405_AC12 @D5 @negative
  Scenario: The NOTARY uses an unknown request id and gets 404
    When "notary1" sends PATCH "/v1/onboardingRequests/{UUID}" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ the APPLICANT

  @AC_SIMPL-22405_AC2 @D6 @D18
  Scenario: The applicant sets the credential id of its own request
    Given "applicant1" has an onboarding request "R1"
    And a valid credential id is saved as "C"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{C.value}"}
      """
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "credentialId" is "{C.value}"
    And the response field "expirationTimeframe" is "10"
    And the request "R1" field "credentialId" is "{C.value}"

  @AC_SIMPL-22405_AC6 @D18 @OWT-A05 @negative
  Scenario Outline: The applicant sends an invalid credential id (<what>) and gets 400 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "<value>"}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" still matches its snapshot in "credentialId"

    Examples:
      | what            | value              |
      | not base58      | 0OIl+/not-base58   |
      | too short       | {B58:16}           |

  @AC_SIMPL-22405_AC7 @D6 @D12 @OWA-API3 @negative
  Scenario Outline: The applicant sends a timeframe field (<body>) and gets 400 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" still matches its snapshot in "expirationTimeframe, expirationTimeframeTimeUnit, credentialId"

    Examples:
      | body                                                                  |
      | {"expirationTimeframe": 99}                                           |
      | {"expirationTimeframeTimeUnit": "HOUR"}                               |
      | {"expirationTimeframe": 99, "expirationTimeframeTimeUnit": "HOUR", "credentialId": "{CREDENTIAL_ID}"} |

  @AC_SIMPL-22405_AC8 @negative
  Scenario: The applicant sends a body without the credential id and gets 400 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" still matches its snapshot in "credentialId, expirationTimeframe"

  @AC_SIMPL-22405_AC9 @D5 @negative
  Scenario: The applicant uses an id that is not a UUID and gets 400
    When "applicant1" sends PATCH "/v1/onboardingRequests/not-a-uuid" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-22405_AC10 @D6 @OWASP-02 @negative
  Scenario: The applicant patches someone else's request and gets 404 with no change
    # SIMPL-22405/AC10 says 400; D6 replaces it with 404 so that existence is never revealed.
    Given "applicant2" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R1" still matches its snapshot in "credentialId"

  @AC_SIMPL-22405_AC11 @D6 @negative
  Scenario: The applicant patches an unknown request and gets 404
    # SIMPL-22405/AC11 says 400; D6 replaces it with 404 (same answer as for someone else's request).
    When "applicant1" sends PATCH "/v1/onboardingRequests/{UUID}" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ authentication and roles

  @AC_SIMPL-22405_AC13 @D26 @negative
  Scenario: A caller without a token gets 401 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When a caller without a token sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the gateway refuses the call with status 401
    And the request "R1" still matches its snapshot in "expirationTimeframe, expirationTimeframeTimeUnit"

  @AC_SIMPL-22405_AC14 @D26 @SEC-05 @negative
  Scenario Outline: <user>, without NOTARY or APPLICANT, gets 403 with no change
    Given "applicant1" has an onboarding request "R1"
    And I keep a snapshot of the request "R1"
    When "<user>" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the gateway refuses the call with status 403
    And the request "R1" still matches its snapshot in "expirationTimeframe, expirationTimeframeTimeUnit"

    Examples:
      | user     |
      | other1   |
      | manager1 |
