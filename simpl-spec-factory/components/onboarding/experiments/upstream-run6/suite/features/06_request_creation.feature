@requests @creation
Feature: Creating an onboarding request

  POST /tier1/v2/onboardingRequests (D14): body organization, contactEmail and either the template id
  (preferred, wins) or the participant type id. The applicant data come from the token.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5236_AC5 @AC_SIMPL-31459_AC1 @D14
  Scenario: An applicant creates a request by participant type
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "organization" is "Org {RID}"
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "participantType.value" is "CONSUMER"
    And the request created by the last call is remembered as "R1" of "applicant1"
    And the request "R1" field "contactEmail" is "contact-{RID}@example.org"
    And the request "R1" has the document "Statutes"

  @AC_SIMPL-23307_AC1 @D14
  Scenario: The template id wins over the participant type
    Given an onboarding procedure template exists for "DATA_PROVIDER"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TPL:DATA_PROVIDER}"}, "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the response field "participantType.value" is "DATA_PROVIDER"
    And the request created by the last call is remembered as "R1" of "applicant1"
    And the request "R1" has the document "Document A"

  @AC_SIMPL-23307_AC2 @D5 @negative
  Scenario: An unknown template id answers 400 and nothing is stored
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} bad template", "contactEmail": "c-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{UUID}"}}
      """
    Then the response is a problem "badRequest" with status 400
    And the request list of "applicant1" has no request with the organisation "Org {RID} bad template"

  @AC_SIMPL-31459_AC2 @AC_SIMPL-22686_AC2 @AC_SIMPL-22924_AC2 @D5 @negative
  Scenario Outline: A creation body missing <field> answers 400 and nothing is stored
    When "<user>" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    And the request list of "<user>" has no request with the organisation "Org {RID} missing"

    Examples:
      | field              | user       | body                                                                                     |
      | the contact e-mail | applicant1 | {"organization": "Org {RID} missing", "participantType": {"id": "{PTID:CONSUMER}"}}       |
      | the organisation   | applicant1 | {"contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}     |
      | the type           | applicant1 | {"organization": "Org {RID} missing", "contactEmail": "c-{RID}@example.org"}              |
      | the organisation   | eidas1     | {"contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}     |
      | the type           | eidas1     | {"organization": "Org {RID} missing", "contactEmail": "c-{RID}@example.org"}              |

  @AC_SIMPL-31459_AC3 @D5 @negative
  Scenario Outline: An invalid contact e-mail answers 400: <email>
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} mail", "contactEmail": "<email>", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response is a problem "badRequest" with status 400
    And the request list of "applicant1" has no request with the organisation "Org {RID} mail"

    Examples:
      | email          |
      | not-an-email   |
      | a@             |
      |                |

  @D5 @negative @OWA-API3
  Scenario Outline: A creation body breaking a limit answers 400: <case>
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400

    Examples:
      | case                       | body                                                                                                   |
      | organisation too long      | {"organization": "{STR:256:o}", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}} |
      | unknown participant type   | {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{UUID}"}}            |
      | participant type not uuid  | {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "abc"}}               |

  @AC_SIMPL-22677_AC1 @D15
  Scenario: An applicant creates a second request for another organisation
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Second org {RID}", "contactEmail": "c2-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    When "applicant1" sends GET "/v1/onboardingRequests?size=100"
    Then the response list "content" has an item with "organization" "Second org {RID}"
    And the response list "content" has an item with "id" "{R1.id}"

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario Outline: The same organisation name for the same applicant answers 409: "<variant>"
    Given "applicant1" has an onboarding request "R1" with the organisation "Acme {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "<variant>", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response is a problem "conflict" with status 409
    And the problem title or detail contains "It is not possible to create multiple onboarding requests with the same organisation name"
    And the request list of "applicant1" has 1 requests with the organisation "Acme {RID}"

    Examples:
      | variant            |
      | Acme {RID}         |
      | ACME {RID}         |
      | acme {RID}         |

  @D15
  Scenario: Another applicant may use the same organisation name
    Given "applicant1" has an onboarding request "R1" with the organisation "Shared {RID}"
    When "applicant2" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Shared {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the request created by the last call is remembered as "R2" of "applicant2"

  @AC_SIMPL-22686_AC1 @D14 @D3
  Scenario: A newly registered user creates their first request; the profile is linked to it
    Given a throw-away applicant account "NEW"
    When "{NEW}" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "New org {RID}", "contactEmail": "new-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the request created by the last call is remembered as "R1" of "{NEW}"
    And the request "R1" field "applicant.username" is "{NEW}"
    And the request "R1" field "applicant.email" is "{NEW}@example.org"
    And the request "R1" field "applicant.firstName" is "Tmp"
    And the request "R1" field "applicant.lastName" is "{RID}"

  @D6 @OWA-API3
  Scenario: The applicant's password is never returned
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response field "applicant.password" is absent

  @AC_SIMPL-22924_AC1 @D14 @D24
  Scenario: An eIDAS user creates a request; names in the body are not used
    Given "eidas1" has no onboarding request
    When "eidas1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Eidas org {RID}", "contactEmail": "e-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"},
       "applicant": {"firstName": "Injected{RID}", "lastName": "Injected{RID}", "email": "injected-{RID}@example.org"}}
      """
    Then the response status is 201
    And the request created by the last call is remembered as "R1" of "eidas1"
    And the request "R1" field "applicant.username" is "eidas1"
    And the request "R1" field "applicant.firstName" is present
    And the request "R1" field "applicant.firstName" is not "Injected{RID}"
    And the request "R1" field "applicant.email" is not "injected-{RID}@example.org"

  @AC_SIMPL-22924_AC3 @D24
  Scenario: An eIDAS user's organisation name need not match the eIDAS identity
    Given "eidas1" has no onboarding request
    When "eidas1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Not my eIDAS org {RID}", "contactEmail": "e-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the response field "organization" is "Not my eIDAS org {RID}"
    And the request created by the last call is remembered as "R1" of "eidas1"

  @D14 @D17
  Scenario: Creating a request calls neither the Identity Provider nor the attribute provider
    Given I mark the stub journal
    When "applicant1" has an onboarding request "R1"
    Then the identity provider was not asked to create the participant of "R1"
    And the attribute provider was not asked to assign attributes


  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: The same organisation name with surrounding spaces answers 409
    Given "applicant1" has an onboarding request "R1" with the organisation "Spaced {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "  Spaced {RID}  ", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response is a problem "conflict" with status 409
    And the request list of "applicant1" has 1 requests with the organisation "Spaced {RID}"
