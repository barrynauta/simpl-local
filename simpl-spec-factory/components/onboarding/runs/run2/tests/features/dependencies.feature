Feature: Behaviour when a dependency is slow or down
  Dependencies are stubbed in WireMock (E6); failures are injected per scenario with
  stub mappings of higher priority (D23, D14, D17, D73). The caller sees 503 when a
  dependency is down and 504 after a timeout; nothing is left half done; operations
  that need no dependency keep working.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @D23 @D14 @OWA-API10 @negative
  Scenario: When Users and Roles is down, creating a request answers 503 and stores nothing (D23)
    Given the Users and Roles stub answers "GET /usersroles/roleRequests" with status 503
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

  @D23 @D14 @negative
  Scenario: When Users and Roles times out, creating a request answers 504 and stores nothing (D23)
    Given the Users and Roles stub answers "GET /usersroles/roleRequests" after 20 seconds
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyTimeout" with status 504
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

  @D23 @D14 @OWA-API10 @negative
  Scenario: A connection reset by Users and Roles answers 503 (D23)
    Given the Users and Roles stub drops the connection on "GET /usersroles/roleRequests"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503

  @D23 @D73 @D17 @negative
  Scenario: When the Security Attributes Provider is down, setting identity attributes answers 503 (D23, D73)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Security Attributes Provider stub answers "GET /sap/identityAttributes" with status 503
    When "notary1" sends PUT "/v1/onboardingRequests/{REQ}/identityAttributes" with body:
      """
      [{"code": "{CODE:0}"}]
      """
    Then the response is a problem "dependencyUnavailable" with status 503

  @D23 @OWA-API10
  Scenario: Operations that need no dependency keep working while one is down (D23)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And the Identity Provider stub answers "POST /idp/participants" with status 503
    And the Users and Roles stub answers "GET /usersroles/roleRequests" with status 503
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Still working {RID}"}
      """
    Then the response status is 200

  @D4 @D23 @BLG-err-sanit @negative
  Scenario: A dependency failure never leaks the upstream body (D4)
    Given "applicant1" has an onboarding request in status "IN_REVIEW"
    And the Identity Provider stub answers "POST /idp/participants" with status 500
    When "notary1" sends POST "/v1/onboardingRequests/{REQ}/approve"
    Then the response is a problem "dependencyUnavailable" with status 503
    And the response body is a JSON object without the member "error" at any level
    And the response body does not contain the text "test failure"

  @D23 @negative
  Scenario: An idempotent call to a failing dependency is retried twice (D23)
    Given the Users and Roles stub answers "GET /usersroles/roleRequests" with status 503
    And the stub journal of "GET /usersroles/roleRequests" is noted
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "dependencyUnavailable" with status 503
    And the stub received 3 new calls of "GET /usersroles/roleRequests"

  @D30 @NFR-08 @BLG-trace-w3c
  Scenario: The traceparent of the caller is passed to the outgoing calls (D30)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01" and body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the newest call of "GET /usersroles/roleRequests" carries the trace id
