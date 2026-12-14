Feature: Creating onboarding requests
  POST /tier1/v2/onboardingRequests on the applicant prefix. Body as D14 settled: organization, contactEmail
  (SIMPL-31459) and onboardingProcedureTemplate.id (preferred) or participantType.id. The applicant data comes
  from the token. One applicant may hold several requests with different organisation names (SIMPL-22677, D15).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ the happy path

  @AC_SIMPL-22686_AC1 @AC_SIMPL-5236_AC4 @AC_SIMPL-23307_AC1 @D14
  Scenario: An applicant with no request creates one with the template id and gets 201 with the full request
    Given "newuser1" has no onboarding request
    When "newuser1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} first", "contactEmail": "contact-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "organization" is "Org {RID} first"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "participantType.value" is "CONSUMER"
    And the response field "applicant.username" is "newuser1"
    And the response field "applicant.firstName" is "Newuser1"
    And the response field "applicant.lastName" is "Test"
    And the response field "applicant.email" is "{EMAIL:newuser1}"
    And the response field "applicant.password" is absent
    And I save the response as "R1"
    When "newuser1" reads "R1"
    Then the response status is 200
    And the response field "applicant.username" is "newuser1"
    And the response field "applicant.email" is "{EMAIL:newuser1}"
    When "newuser1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response list "roles" contains the value "APPLICANT"

  @AC_SIMPL-23307_AC1 @D14
  Scenario: The participant type is ignored when a template id is given
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} by template", "contactEmail": "contact-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"},
       "participantType": {"id": "{PTID:DATA_PROVIDER}"}}
      """
    Then the response status is 201
    And the response field "participantType.value" is "CONSUMER"

  @D14
  Scenario: A request created with only the participant type id is linked to the template of that type
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} by type", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"id": "{PTID:CONSUMER}"}}
      """
    Then the response status is 201
    And the response field "participantType.value" is "CONSUMER"
    And the response list "documents" has an item with "documentTemplate.name" "Statutes"

  @AC_SIMPL-31459_AC1 @AC_SIMPL-31472_AC1
  Scenario: The contact e-mail is stored and returned
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} contact", "contactEmail": "office-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the response status is 201
    And the response field "contactEmail" is "office-{RID}@example.org"
    And I save the response as "R1"
    And the request "R1" field "contactEmail" is "office-{RID}@example.org"

  # ------------------------------------------------------------------ several requests per applicant (SIMPL-22677, D15)

  @AC_SIMPL-22677_AC1 @D15
  Scenario: An applicant with a request creates a second one with another organisation name
    Given "applicant1" has an onboarding request "R1" for the organisation "Alpha {RID}"
    When "applicant1" creates an onboarding request "R2" for the organisation "Beta {RID}"
    Then the response status is 201
    And the request list of applicant1 has 1 requests with the organisation "Alpha {RID}"
    And the request list of applicant1 has 1 requests with the organisation "Beta {RID}"

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: The same organisation name in another case answers 409 and nothing is stored
    Given "applicant1" has an onboarding request "R1" for the organisation "Gamma {RID}"
    When "applicant1" creates an onboarding request "R2" for the organisation "GAMMA {RID}"
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "It is not possible to create multiple onboarding requests with the same organisation name"
    And the request list of applicant1 has 1 requests with the organisation "Gamma {RID}"

  @D15
  Scenario: Two applicants may use the same organisation name
    Given "applicant1" has an onboarding request "R1" for the organisation "Shared {RID}"
    When "applicant2" creates an onboarding request "R2" for the organisation "Shared {RID}"
    Then the response status is 201

  # ------------------------------------------------------------------ missing or invalid fields

  @AC_SIMPL-22686_AC2 @AC_SIMPL-22924_AC2 @D14 @OWT-A05 @negative
  Scenario Outline: A body without <what> answers 400 and nothing is stored (<user>)
    When "<user>" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the request list of <user> has no request with the organisation "Org {RID} missing"

    Examples:
      | user       | what                                   | body                                                                                                |
      | newuser1   | the organisation name                  | {"contactEmail": "c-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}       |
      | newuser1   | a template and a participant type      | {"organization": "Org {RID} missing", "contactEmail": "c-{RID}@example.org"}                       |
      | eidas1     | the organisation name                  | {"contactEmail": "c-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}       |
      | eidas1     | a template and a participant type      | {"organization": "Org {RID} missing", "contactEmail": "c-{RID}@example.org"}                       |

  @AC_SIMPL-31459_AC2 @D14 @negative
  Scenario: A body without a contact e-mail answers 400 and nothing is stored
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} nomail", "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request list of applicant1 has no request with the organisation "Org {RID} nomail"

  @AC_SIMPL-31459_AC3 @D14 @OWT-A05 @negative
  Scenario Outline: An invalid contact e-mail "<email>" answers 400 and nothing is stored
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} badmail", "contactEmail": "<email>", "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request list of applicant1 has no request with the organisation "Org {RID} badmail"

    Examples:
      | email              |
      | not-an-email       |
      | two@@example.org   |
      |                    |

  @AC_SIMPL-23307_AC2 @D5 @negative
  Scenario: An unknown template id answers 400 and nothing is stored
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} notpl", "contactEmail": "c-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{UUID}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request list of applicant1 has no request with the organisation "Org {RID} notpl"

  @D14 @negative
  Scenario: A participant type without a template answers 400 and nothing is stored
    Given no onboarding procedure template exists for "INFRASTRUCTURE_PROVIDER"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} typeless", "contactEmail": "c-{RID}@example.org", "participantType": {"id": "{PTID:INFRASTRUCTURE_PROVIDER}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request list of applicant1 has no request with the organisation "Org {RID} typeless"

  @D14 @OWA-API3 @OWASP-02
  Scenario: Applicant data in the body is ignored, the applicant comes from the token
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} spoof", "contactEmail": "c-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"},
       "applicant": {"firstName": "Mallory", "lastName": "Spoof", "email": "mallory-{RID}@example.org"}}
      """
    Then the response status is 201
    And the response field "applicant.username" is "applicant1"
    And the response field "applicant.firstName" is "Applicant1"
    And the response field "applicant.email" is "{EMAIL:applicant1}"

  # ------------------------------------------------------------------ eIDAS applicants (SIMPL-22924, SIMPL-21602)

  @AC_SIMPL-22924_AC1 @D14
  Scenario: An eIDAS applicant creates a request and the name and e-mail fields in the body are not used
    Given "eidas1" has no onboarding request
    When "eidas1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} eidas", "contactEmail": "c-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"},
       "applicant": {"firstName": "Ignored", "lastName": "Body", "email": "ignored-{RID}@example.org"}}
      """
    Then the response status is 201
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "applicant.username" is "eidas1"
    And the response field "applicant.firstName" differs from "Ignored"
    And the response field "applicant.lastName" differs from "Body"
    And the response field "applicant.email" differs from "ignored-{RID}@example.org"
    When "eidas1" sends GET "/tier1/v2/user"
    Then the response list "roles" contains the value "APPLICANT"

  @AC_SIMPL-22924_AC3 @D14
  Scenario: An eIDAS applicant may use an organisation name that is not in the eIDAS identity
    When "eidas1" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Unrelated Company {RID}", "contactEmail": "c-{RID}@example.org",
       "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the response status is 201
    And the response field "organization" is "Unrelated Company {RID}"

  # ------------------------------------------------------------------ who may create

  @AC_SIMPL-22686_AC4 @AC_SIMPL-21602_AC6 @D14 @D26 @SEC-05 @negative
  Scenario Outline: A user with a role other than APPLICANT (<user>) gets 403 and nothing is stored
    When "<user>" sends POST "/tier1/v2/onboardingRequests" with the body
      """
      {"organization": "Org {RID} <user>", "contactEmail": "c-{RID}@example.org", "onboardingProcedureTemplate": {"id": "{TEMPLATE}"}}
      """
    Then the gateway refuses the call with status 403
    And the request list of notary1 has no request with the organisation "Org {RID} <user>"

    Examples:
      | user     |
      | notary1  |
      | manager1 |

  @AC_SIMPL-22686_AC5 @AC_SIMPL-21602_AC7 @D26 @negative
  Scenario: A caller without a token gets 401 and nothing is stored
    When a caller without a token sends POST "/tier1/v2/onboardingRequests" on the applicant prefix
    Then the gateway refuses the call with status 401
    And the request list of notary1 has no request with the organisation "Org {RID} anonymous"

  # ------------------------------------------------------------------ templates and instructions for applicants

  @AC_SIMPL-24290_AC1 @D6
  Scenario: An applicant reads the list of onboarding procedure templates
    When "applicant1" sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" "{TEMPLATE}"

  @AC_SIMPL-19809_AC1 @D57
  Scenario: The applicant reads the application instructions of the template on the request
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" reads "R1"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the statutes of the organisation ({RID})."

  @AC_SIMPL-19809_AC2 @D57
  Scenario: Without instructions on the template the request has no application instructions
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"applicationInstructions": null}
      """
    And "applicant1" has an onboarding request "R1"
    When "applicant1" reads "R1"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent or null
