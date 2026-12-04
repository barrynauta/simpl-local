Feature: Updating an onboarding request (PATCH)
  The NOTARY sets the expiration timeframe in IN_PROGRESS, EVALUATING or IN_REVIEW (D12);
  the APPLICANT sets only the credential id, and only on APPROVED (D6, D18).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-22405_AC1 @D12
  Scenario Outline: The NOTARY changes the expiration timeframe in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" updates "R1" with the body
      """
      {"expirationTimeframe": 7, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is the number 7
    And the response field "expirationTimeframeTimeUnit" is "DAY"

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @D12 @D7 @negative
  Scenario Outline: The timeframe cannot change in a final status: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" updates "R1" with the body
      """
      {"expirationTimeframe": 7, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response is a problem "invalidState" with status 409

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-22405_AC3 @AC_SIMPL-22405_AC4 @D12 @D31 @negative @BLG-req-valid
  Scenario Outline: An invalid timeframe update answers 400 and changes nothing: <case>
    Given "applicant1" has created the onboarding request "R1"
    When "notary1" updates "R1" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" reads the onboarding request "R1"
    Then the response field "expirationTimeframe" is the number 1000
    And the response field "expirationTimeframeTimeUnit" is "YEAR"

    Examples:
      | case                     | body                                                                   |
      | negative value           | {"expirationTimeframe": -1, "expirationTimeframeTimeUnit": "DAY"}      |
      | zero                     | {"expirationTimeframe": 0, "expirationTimeframeTimeUnit": "DAY"}       |
      | above 1000               | {"expirationTimeframe": 1001, "expirationTimeframeTimeUnit": "DAY"}    |
      | string value             | {"expirationTimeframe": "seven", "expirationTimeframeTimeUnit": "DAY"} |
      | unknown unit             | {"expirationTimeframe": 7, "expirationTimeframeTimeUnit": "MONTH"}     |
      | no supported field       | {"organization": "renamed {RID}"}                                      |
      | empty object             | {}                                                                     |

  @AC_SIMPL-22405_AC5 @AC_SIMPL-22405_AC9 @D5 @negative
  Scenario Outline: A request id that is not a UUID answers 400 for <user>
    When "<user>" sends PATCH "/v1/onboardingRequests/not-a-uuid" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-22405_AC11 @AC_SIMPL-22405_AC12 @AC_SIMPL-22405_AC10 @D6 @D5 @negative
  Scenario Outline: An unknown request answers 404 for <user>
    When "<user>" sends PATCH "/v1/onboardingRequests/{UUID}" with the body
      """
      {"credentialId": "{CREDENTIAL_ID}"}
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-22405_AC2 @D18
  Scenario: The applicant sets a credential id on an approved request
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "applicant1" sets a valid credential id on "R1"
    Then the response status is 200
    And the response field "credentialId" is "{VAR:credential_id}"

  @D18 @negative
  Scenario Outline: A credential id is refused before approval: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" sets a valid credential id on "R1"
    Then the response is a problem "invalidState" with status 409
    When "notary1" reads the onboarding request "R1"
    Then the response field "credentialId" is absent or null

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |
      | REJECTED    |

  @AC_SIMPL-22405_AC6 @D18 @negative @BLG-req-valid
  Scenario Outline: An invalid credential id answers 400: <case>
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "applicant1" <action>
    Then the response is a problem "invalidInput" with status 400
    When "notary1" reads the onboarding request "R1"
    Then the response field "credentialId" is absent or null

    Examples:
      | case                 | action                                               |
      | 47 bytes             | sets a base58 credential id of 47 bytes on "R1"      |
      | 49 bytes             | sets a base58 credential id of 49 bytes on "R1"      |

  @AC_SIMPL-22405_AC6 @D18 @negative
  Scenario Outline: A credential id that is not base58 answers 400: <case>
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "applicant1" updates "R1" with the body
      """
      {"credentialId": "<value>"}
      """
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | case               | value                                                               |
      | not base58 letters | 0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0OIl0O |
      | empty              |                                                                     |

  @AC_SIMPL-22405_AC7 @AC_SIMPL-22405_AC8 @D6 @negative @OWA-API3
  Scenario Outline: The applicant may not set the timeframe: <case>
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" updates "R1" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" reads the onboarding request "R1"
    Then the response field "expirationTimeframe" is the number 1000

    Examples:
      | case               | body                                                              |
      | timeframe          | {"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"} |
      | no supported field | {"contactEmail": "other-{RID}@example.org"}                       |

  @D31 @BLG-oas-rdonly @negative
  Scenario: Server-owned properties cannot be written through PATCH
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" updates "R1" with the body
      """
      {"expirationTimeframe": 5, "expirationTimeframeTimeUnit": "DAY", "status": {"value": "APPROVED"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And "R1" has the status "IN_REVIEW"
