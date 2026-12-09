Feature: Creating an onboarding request
  POST /tier1/v2/onboardingRequests (D14). The body carries organization, contactEmail and the template id (preferred)
  or the participant type id. The applicant data comes from the token. An applicant may hold several requests, but not
  two with the same organisation name, ignoring case and surrounding spaces (D15).

  @AC_SIMPL-23307_AC1 @AC_SIMPL-31459_AC1 @AC_SIMPL-22686_AC1 @AC_SIMPL-5236_AC4 @D14 @D7 @D9
  Scenario: An applicant creates a request by referencing the template and gets the full request in IN_PROGRESS
    Given the flow template id is known as "T"
    And the participant type INFRASTRUCTURE_PROVIDER is known as "OTHER"
    When newuser1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C1 {RID}", "contactEmail": "contact-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{T}"}, "participantType": {"id": "{OTHER}"}}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "organization" is "Org C1 {RID}"
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "participantType.value" is "CONSUMER"
    And the response field "applicant.username" is "newuser1"
    And the response field "applicant.password" is absent
    And the response field "documents" has at least 3 items
    And I remember the response field "id" as "R1"
    When newuser1 sends GET "/v1/onboardingRequests/{R1}"
    Then the response status is 200
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "applicant.username" is "newuser1"
    And the response field "applicant.email" is present

  @D14 @D33
  Scenario: An applicant creates a request by naming the participant type only
    Given the flow template is prepared
    And the participant type CONSUMER is known as "PT"
    When newuser2 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C2 {RID}", "contactEmail": "c2-{RID}@example.org", "participantType": {"id": "{PT}"}}
      """
    Then the response status is 201
    And the response field "participantType.value" is "CONSUMER"
    And the list "documents" of the response has an item whose "documentTemplate.name" is "OB-test-A"

  @AC_SIMPL-23307_AC2 @D14 @negative
  Scenario: An unknown template id is refused and nothing is stored
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C3 {RID}", "contactEmail": "c3-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{UNKNOWN}"}}
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    And no onboarding request for organisation "Org C3 {RID}" exists

  @AC_SIMPL-22686_AC2 @AC_SIMPL-22924_AC2 @D14 @negative
  Scenario: A request without an organisation name is refused and the problem names the field
    Given the flow template id is known as "T"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"contactEmail": "c4-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 400
    And the response is a problem of type "badRequest"
    And the problem mentions "organization"
    When eidas1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"contactEmail": "c4-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 400
    And the problem mentions "organization"

  @AC_SIMPL-22686_AC2 @AC_SIMPL-22924_AC2 @D14 @negative
  Scenario: A request with neither template nor participant type is refused and nothing is stored
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C5 {RID}", "contactEmail": "c5-{RID}@example.org"}
      """
    Then the response status is 400
    And the response is a Simpl problem
    When eidas1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C5 {RID}", "contactEmail": "c5-{RID}@example.org"}
      """
    Then the response status is 400
    And no onboarding request for organisation "Org C5 {RID}" exists

  @AC_SIMPL-31459_AC2 @D14 @negative
  Scenario: A request without a contact e-mail is refused
    Given the flow template id is known as "T"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C6 {RID}", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 400
    And the problem mentions "contactEmail"
    And no onboarding request for organisation "Org C6 {RID}" exists

  @AC_SIMPL-31459_AC3 @D14 @negative
  Scenario Outline: A request with an invalid contact e-mail is refused
    Given the flow template id is known as "T"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org C7 <n> {RID}", "contactEmail": "<email>", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 400
    And no onboarding request for organisation "Org C7 <n> {RID}" exists

    Examples:
      | n | email           |
      | 1 | not-an-email    |
      | 2 | a@              |
      | 3 | two@@example.org |

  @AC_SIMPL-22677_AC1 @D15
  Scenario: An applicant creates a second request for another organisation
    Given applicant1 has an onboarding request "R1"
    When applicant1 creates an onboarding request "R2"
    Then the response status is 201
    And the request list of applicant1 includes request "R1"
    And the request list of applicant1 includes request "R2"

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: A second request with the same organisation name, in another case and with spaces, is refused
    Given applicant1 has an onboarding request "R1" for organisation "Org Same {RID}"
    When applicant1 creates an onboarding request "R2" for organisation "  org SAME {RID} "
    Then the response status is 409
    And the response is a Simpl problem
    And the problem detail contains "same organisation name"
    And exactly 1 onboarding request for organisation "Org Same {RID}" exists

  @D15 @negative
  Scenario: A rejected request still blocks its organisation name for the same applicant
    Given applicant1 has an onboarding request "R1" in status REJECTED
    When applicant1 creates an onboarding request "R2" for organisation "Org R1 {RID}"
    Then the response status is 409

  @D15 @D13
  Scenario: After the NOTARY deletes the rejected request the organisation name is free again
    Given applicant1 has an onboarding request "R1" in status REJECTED
    When notary1 deletes request "R1"
    Then the response status is 204
    When applicant1 creates an onboarding request "R2" for organisation "Org R1 {RID}"
    Then the response status is 201

  @D15
  Scenario: Two applicants may use the same organisation name
    Given applicant1 has an onboarding request "R1" for organisation "Org Shared {RID}"
    When applicant2 creates an onboarding request "R2" for organisation "Org Shared {RID}"
    Then the response status is 201

  @AC_SIMPL-22924_AC1 @AC_SIMPL-22924_AC3 @D14
  Scenario: An applicant logged in with eIDAS creates a request with any organisation name
    Given the flow template id is known as "T"
    When eidas1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Not my eIDAS org {RID}", "contactEmail": "e-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"},
       "applicant": {"firstName": "Ignored", "lastName": "Ignored", "email": "ignored-{RID}@example.org"}}
      """
    Then the response status is 201
    And the response field "organization" is "Not my eIDAS org {RID}"
    And the response field "applicant.username" is "eidas1"
    And the response field "applicant.email" does not contain "ignored-{RID}"
    And the response field "applicant.firstName" does not contain "Ignored"

  @AC_SIMPL-21602_AC6 @D14 @D26 @negative
  Scenario: A management user cannot create a request
    Given the flow template id is known as "T"
    When manager1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org M {RID}", "contactEmail": "m-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    # E2: the gateway route table decides whether the authority prefix routes /tier1/v2 at all (403 or 404).
    Then the response status is one of 403, 404
    And no onboarding request for organisation "Org M {RID}" exists

  @AC_SIMPL-21602_AC7 @D26 @negative
  Scenario: Creating a request without a token is refused
    Given the flow template id is known as "T"
    When anonymous sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org U {RID}", "contactEmail": "u-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 401
    And no onboarding request for organisation "Org U {RID}" exists

  @AC_SIMPL-21602_AC8 @AC_SIMPL-22686_AC6 @D14 @wip
  Scenario: A caller with a pending role request cannot create a request
    # Not runnable: the build profile stubs no Users and Roles service, so no pending role request can be set up.
    Given applicant1 has a pending role request in Users and Roles
    When applicant1 creates an onboarding request "R1"
    Then the response status is 403

  @D14 @D33 @negative
  Scenario: An unknown participant type is refused
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org PT {RID}", "contactEmail": "pt-{RID}@example.org", "participantType": {"id": "{UNKNOWN}"}}
      """
    Then the response status is 400
    And no onboarding request for organisation "Org PT {RID}" exists

  @D14 @negative
  Scenario: An organisation name longer than 255 characters is refused
    Given the flow template id is known as "T"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "{RID} xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx", "contactEmail": "l-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{T}"}}
      """
    Then the response status is 400

  @D8 @D14
  Scenario: A new request takes a snapshot of the template: later template changes do not touch it
    Given the flow template is prepared with expiration timeframe 7 DAY
    And applicant1 has an onboarding request "R1"
    And the flow template is prepared with expiration timeframe 3 HOUR
    When applicant1 reads request "R1"
    Then the response field "expirationTimeframe" is 7
    And the response field "expirationTimeframeTimeUnit" is "DAY"
