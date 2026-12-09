Feature: Reading, listing, filtering and updating onboarding requests
  Applicants reach only their own requests; a foreign or unknown request answers 404 with the same detail (D6).
  PATCH updates the expiration timeframe (NOTARY) and the credentialId (owner or NOTARY), only the fields sent
  (SIMPL-22405, D12, D18).

  @AC_SIMPL-5236_AC1 @AC_SIMPL-31472_AC1 @D6
  Scenario: The applicant and the NOTARY read the request with its contact e-mail
    Given applicant1 has an onboarding request "R1"
    When applicant1 reads request "R1"
    Then the response status is 200
    And the response is the onboarding request "R1"
    And the response field "contactEmail" is "contact-r1-{RID}@example.org"
    When notary1 reads request "R1"
    Then the response status is 200
    And the response field "contactEmail" is "contact-r1-{RID}@example.org"

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario: An applicant gets 404 for a foreign request, with the same detail as for an unknown one
    Given applicant1 has an onboarding request "R1"
    When applicant2 reads request "R1"
    Then the response status is 404
    And the response is a Simpl problem
    And I remember the problem of the response as "P_FOREIGN"
    When applicant2 sends GET "/v1/onboardingRequests/{UNKNOWN}"
    Then the response status is 404
    And the problem equals the remembered problem "P_FOREIGN" with ids masked
    When applicant2 sends POST "/v1/onboardingRequests/{R1}/comments" with body:
      """
      {"content": "foreign {RID}"}
      """
    Then the response status is 404
    And request "R1" does not have the comment "foreign {RID}"

  @AC_SIMPL-5236_AC5 @AC_SIMPL-31473_AC1 @D34
  Scenario: The NOTARY lists requests and sees the contact e-mail in the list
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    When notary1 sends GET "/v1/onboardingRequests" with query:
      | name         | value |
      | organization | {RID} |
    Then the response status is 200
    And the response is a page with 2 items
    And the list "content" of the response has an item whose "contactEmail" is "contact-r1-{RID}@example.org"
    And the list "content" of the response has an item whose "contactEmail" is "contact-r2-{RID}@example.org"

  @AC_SIMPL-5236_AC6 @AC_SIMPL-31473_AC1 @D6
  Scenario: An applicant lists only their own requests
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    When applicant1 sends GET "/v1/onboardingRequests" with query:
      | name         | value |
      | organization | {RID} |
    Then the response status is 200
    And the response is a page with 1 item
    And the list "content" of the response has an item whose "id" is "{R1}"
    And the list "content" of the response has an item whose "contactEmail" is "contact-r1-{RID}@example.org"
    And the request list of applicant2 does not include request "R1"

  @AC_SIMPL-24267_AC1 @D34
  Scenario: An applicant searches their requests by part of the organisation name, ignoring case
    Given applicant1 has an onboarding request "R1" for organisation "Alpha Widgets {RID}"
    And applicant1 has an onboarding request "R2" for organisation "Beta Tools {RID}"
    When applicant1 sends GET "/v1/onboardingRequests" with query:
      | name         | value             |
      | organization | WIDGETS {RID}     |
    Then the response status is 200
    And the response is a page with 1 item
    And the list "content" of the response has an item whose "id" is "{R1}"

  @AC_SIMPL-24267_AC2 @D34
  Scenario: The NOTARY searches requests by part of the organisation name, ignoring case
    Given applicant1 has an onboarding request "R1" for organisation "Gamma Labs {RID}"
    And applicant2 has an onboarding request "R2" for organisation "Delta Labs {RID}"
    And applicant2 has an onboarding request "R3" for organisation "Epsilon Farm {RID}"
    When notary1 sends GET "/v1/onboardingRequests" with query:
      | name         | value      |
      | organization | labs {RID} |
    Then the response status is 200
    And the response is a page with 2 items
    And the list "content" of the response has no item whose "id" is "{R3}"

  @D34
  Scenario: The NOTARY filters by applicant e-mail, exact and ignoring case
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    And the e-mail of applicant1 is known as "MAIL1"
    When notary1 sends GET "/v1/onboardingRequests" with query:
      | name         | value   |
      | organization | {RID}   |
      | email        | {MAIL1.UPPER} |
    Then the response status is 200
    And the response is a page with 1 item
    And the list "content" of the response has an item whose "id" is "{R1}"

  @D34 @D28
  Scenario: The NOTARY filters by status
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2" in status IN_REVIEW
    When notary1 sends GET "/v1/onboardingRequests" with query:
      | name         | value     |
      | organization | {RID}     |
      | status       | IN_REVIEW |
    Then the response status is 200
    And the response is a page with 1 item
    And every item of the list "content" of the response has "status.value" equal to "IN_REVIEW"

  @D36
  Scenario: The list can be sorted by creation date, newest first
    # The sort parameter is the published one of searchOnboardingRequests (D36: published contract); no decision
    # fixes sorting.
    Given applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2"
    When notary1 sends GET "/v1/onboardingRequests" with query:
      | name         | value                   |
      | organization | {RID}                   |
      | sort         | creationTimestamp,desc  |
    Then the response status is 200
    And the list "content" of the response is sorted by "creationTimestamp" descending
    And the response field "content[0].id" is "{R2}"

  @AC_SIMPL-19809_AC1 @D57
  Scenario: The applicant reads the application instructions of the template on their request
    Given the flow template is prepared with application instructions "Upload the statutes {RID}"
    And applicant1 has an onboarding request "R1"
    When applicant1 reads request "R1"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the statutes {RID}"

  @AC_SIMPL-19809_AC2 @D57
  Scenario: Without application instructions on the template the field is omitted
    Given the flow template is prepared without application instructions
    And applicant1 has an onboarding request "R1"
    When applicant1 reads request "R1"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent

  @AC_SIMPL-6273_AC2 @D7
  Scenario: Every status change updates the time of the latest status change
    Given applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And notary1 reads request "R1"
    And I remember the response field "lastStatusUpdateTimestamp" as "T0"
    When 2 seconds pass
    And applicant1 submits request "R1"
    Then the response status is 200
    And request "R1" reaches status IN_REVIEW
    When notary1 reads request "R1"
    Then the response field "lastStatusUpdateTimestamp" is not "{T0}"

  @D12 @D7
  Scenario: Uploads and comments do not move the time of the latest status change
    Given applicant1 has an onboarding request "R1"
    And notary1 reads request "R1"
    And I remember the response field "lastStatusUpdateTimestamp" as "T0"
    When applicant1 uploads "sample.pdf" to document A of request "R1"
    And applicant1 adds the comment "hello {RID}" to request "R1"
    And notary1 reads request "R1"
    Then the response field "lastStatusUpdateTimestamp" is "{T0}"

  @AC_SIMPL-22405_AC1 @D12 @D18
  Scenario: The NOTARY updates the expiration timeframe, its unit and the credential id; other fields stay
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And a credential id is known as "CID"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 12, "expirationTimeframeTimeUnit": "HOUR", "credentialId": "{CID}"}
      """
    Then the response status is 200
    And the response is the onboarding request "R1"
    And the response field "expirationTimeframe" is 12
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "credentialId" is "{CID}"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 1000}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is 1000
    And the response field "expirationTimeframeTimeUnit" is "HOUR"
    And the response field "credentialId" is "{CID}"
    And the response field "organization" is "Org R1 {RID}"

  @D12
  Scenario: The NOTARY may set the expiration timeframe to 0 and change it in every status
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When notary1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 0, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 200
    And the response field "expirationTimeframe" is 0

  @AC_SIMPL-22405_AC2 @D18
  Scenario: The owner applicant binds a credential id to their approved request
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And a credential id is known as "CID"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"credentialId": "{CID}"}
      """
    Then the response status is 200
    And the response is the onboarding request "R1"
    And the response field "credentialId" is "{CID}"
    And request "R1" field "credentialId" is "{CID}"

  @AC_SIMPL-22405_AC3 @D12 @D18 @negative
  Scenario Outline: The NOTARY sends an invalid value and nothing changes
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      <body>
      """
    Then the response status is 400
    And the response is a Simpl problem
    And request "R1" field "expirationTimeframe" is "30"
    And request "R1" field "expirationTimeframeTimeUnit" is "DAY"
    And request "R1" field "credentialId" is absent

    Examples:
      | body                                                           |
      | {"expirationTimeframe": -1}                                    |
      | {"expirationTimeframe": 1001}                                  |
      | {"expirationTimeframe": "ten"}                                 |
      | {"expirationTimeframeTimeUnit": "WEEK"}                        |
      | {"credentialId": "0OIl-not-base58"}                            |
      | {"expirationTimeframe": 5, "credentialId": "0OIl-not-base58"}  |

  @AC_SIMPL-22405_AC4 @negative
  Scenario: The NOTARY sends no supported field and nothing changes
    Given applicant1 has an onboarding request "R1"
    When notary1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"organization": "Renamed {RID}"}
      """
    Then the response status is 400
    And request "R1" field "organization" is "Org R1 {RID}"

  @AC_SIMPL-22405_AC5 @AC_SIMPL-22405_AC9 @D5 @negative
  Scenario: A request id that is not a UUID is refused for the NOTARY and the applicant
    When notary1 sends PATCH "/v1/onboardingRequests/not-a-uuid" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response status is 400
    When applicant1 sends PATCH "/v1/onboardingRequests/not-a-uuid" with body:
      """
      {"credentialId": "abc"}
      """
    Then the response status is 400

  @AC_SIMPL-22405_AC6 @D18 @negative
  Scenario: The owner applicant sends an invalid credential id and nothing changes
    Given applicant1 has an onboarding request "R1" in status APPROVED
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"credentialId": "0OIl-not-base58"}
      """
    Then the response status is 400
    And request "R1" field "credentialId" is absent

  @AC_SIMPL-22405_AC7 @D12 @negative
  Scenario: The applicant may not change the expiration timeframe
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"expirationTimeframe": 1, "expirationTimeframeTimeUnit": "HOUR"}
      """
    Then the response status is 400
    And request "R1" field "expirationTimeframe" is "30"
    And request "R1" field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-22405_AC8 @negative
  Scenario: The applicant sends no supported field and nothing changes
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"contactEmail": "changed-{RID}@example.org"}
      """
    Then the response status is 400
    And request "R1" field "contactEmail" is "contact-r1-{RID}@example.org"

  @AC_SIMPL-22405_AC10 @AC_SIMPL-22405_AC11 @D6 @negative
  Scenario: An applicant patching a foreign or unknown request gets 404 with the same detail
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And a credential id is known as "CID"
    When applicant2 sends PATCH "/v1/onboardingRequests/{R1}" with body:
      """
      {"credentialId": "{CID}"}
      """
    Then the response status is 404
    And I remember the problem of the response as "P_FOREIGN"
    When applicant2 sends PATCH "/v1/onboardingRequests/{UNKNOWN}" with body:
      """
      {"credentialId": "{CID}"}
      """
    Then the response status is 404
    And the problem equals the remembered problem "P_FOREIGN" with ids masked
    And request "R1" field "credentialId" is absent

  @AC_SIMPL-22405_AC12 @D5 @negative
  Scenario: The NOTARY patching an unknown request gets 404
    When notary1 sends PATCH "/v1/onboardingRequests/{UNKNOWN}" with body:
      """
      {"expirationTimeframe": 5}
      """
    Then the response status is 404
    And the response is a problem of type "notFound"

  @D6 @OWA-API3
  Scenario: The applicant view of a request does not expose internal reviewer data
    Given applicant1 has an onboarding request "R1"
    When applicant1 reads request "R1"
    Then the response field "applicant.password" is absent
    And the response field "applicant.username" is "applicant1"
