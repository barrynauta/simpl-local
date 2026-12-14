@requests @update
Feature: Updating the expiry and the credential id of a request

  PATCH /v1/onboardingRequests/{id}: the NOTARY may set expirationTimeframe (0 to 1000), the time unit and
  credentialId; the owner APPLICANT only credentialId (D6, D12, D18). credentialId is base58btc of 48 bytes,
  in any status (D18 amended). At least one supported field (SIMPL-22405/AC4).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1"

  @AC_SIMPL-22405_AC1 @AC_SIMPL-5236_AC4 @D12
  Scenario: The NOTARY updates the expiry; other fields stay
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": 48, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "expirationTimeframe" is "48"
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "organization" is "{R1.organization}"
    And the response field "status.value" is "IN_PROGRESS"

  @AC_SIMPL-22405_AC1 @D18
  Scenario: The NOTARY sets the credential id; the expiry stays
    Given a valid credential id is saved as "C"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{C}"}
      """
    Then the response status is 200
    And the response field "credentialId" is "{C}"
    And the response field "expirationTimeframe" is "10"

  @AC_SIMPL-22405_AC2 @AC_SIMPL-5236_AC4 @D18
  Scenario: The owner sets the credential id
    Given a valid credential id is saved as "C"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "{C}"}
      """
    Then the response status is 200
    And the response field "credentialId" is "{C}"
    And the request "R1" field "credentialId" is "{C}"

  @D18
  Scenario Outline: The credential id may be set in status <status>
    Given "applicant1" has an onboarding request "R2" in status "<status>"
    And a valid credential id is saved as "C"
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R2.id}" with the body
      """
      {"credentialId": "{C}"}
      """
    Then the response status is 200

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |

  @D12
  Scenario Outline: The NOTARY may change the expiry in status <status>
    Given "applicant1" has an onboarding request "R2" in status "<status>"
    When "notary1" sends PATCH "/v1/onboardingRequests/{R2.id}" with the body
      """
      {"expirationTimeframe": 7}
      """
    Then the response status is 200
    And the request "R2" field "expirationTimeframe" is "7"

    Examples:
      | status    |
      | IN_REVIEW |
      | APPROVED  |
      | REJECTED  |

  @AC_SIMPL-22405_AC3 @D12 @D18 @negative
  Scenario Outline: The NOTARY sends an invalid <case>: 400 and nothing changes
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "expirationTimeframeTimeUnit" is "DAY"
    And the request "R1" field "credentialId" is absent

    Examples:
      | case                          | body                                              |
      | negative timeframe            | {"expirationTimeframe": -1}                       |
      | timeframe above 1000          | {"expirationTimeframe": 1001}                     |
      | timeframe as text             | {"expirationTimeframe": "ten"}                    |
      | unknown time unit             | {"expirationTimeframeTimeUnit": "WEEK"}           |
      | credential id with 0 and O    | {"credentialId": "0OIl{RID}"}                     |
      | credential id of 32 bytes     | {"credentialId": "{SHORTCRED}"}                   |
      | valid timeframe, bad unit     | {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "WEEK"} |

  @D12
  Scenario Outline: The edge values <value> of the timeframe are accepted
    When "notary1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"expirationTimeframe": <value>}
      """
    Then the response status is 200
    And the request "R1" field "expirationTimeframe" is "<value>"

    Examples:
      | value |
      | 1000  |
      | 1     |

  @AC_SIMPL-22405_AC6 @D18 @negative
  Scenario: The owner sends an invalid credential id: 400 and nothing changes
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"credentialId": "not+base58/{RID}"}
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" field "credentialId" is absent

  @AC_SIMPL-22405_AC7 @D6 @negative
  Scenario Outline: The owner may not change the expiry: <body>
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" field "expirationTimeframe" is "10"
    And the request "R1" field "expirationTimeframeTimeUnit" is "DAY"

    Examples:
      | body                                          |
      | {"expirationTimeframe": 3}                    |
      | {"expirationTimeframeTimeUnit": "HOUR"}       |

  @AC_SIMPL-22405_AC8 @D6 @negative
  Scenario: The owner sends no supported field: 400
    When "applicant1" sends PATCH "/v1/onboardingRequests/{R1.id}" with the body
      """
      {"organization": "Renamed {RID}"}
      """
    Then the response is a problem "badRequest" with status 400
    And the request "R1" field "organization" is "{R1.organization}"
