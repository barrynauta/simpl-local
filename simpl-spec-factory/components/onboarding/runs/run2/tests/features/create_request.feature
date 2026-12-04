Feature: Creating an onboarding request
  POST /tier1/v2/onboardingRequests (D14, D15, D59, D31, D6). The applicant data comes
  from the token; the template is the one template of the participant type.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-5236_AC4 @AC_SIMPL-31459_AC1 @D14 @D9
  Scenario: An APPLICANT creates an onboarding request and gets the full request back
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "id" is present
    And the response field "organization" is "Org {RID}"
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "participantType.value" is "CONSUMER"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "status.label" is "In progress"

  @AC_SIMPL-22686_AC1 @AC_SIMPL-22924_AC1 @D14 @D3 @OWASP-08
  Scenario: The applicant data of a new request comes from the token
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "applicant.username" is "{USERNAME:applicant1}"
    And the response field "applicant.email" is "{EMAIL:applicant1}" ignoring case
    And the response field "applicant.firstName" is "{CLAIM:applicant1|given_name}"
    And the response field "applicant.lastName" is "{CLAIM:applicant1|family_name}"
    And the response field "applicant.firstName" is present
    And the response field "applicant.lastName" is present
    And the response body is a JSON object without the member "password" at any level

  @AC_SIMPL-22686_AC1 @D14 @throwaway @D72
  Scenario: A user without any role creates a request and gets the APPLICANT role (D14)
    Given a fresh user without any role
    When "{VAR:fresh}" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the token of "{VAR:fresh}" carries the role "APPLICANT"

  @AC_SIMPL-22686_AC1 @D14 @D72
  Scenario: A user without a Simpl role may create a request (D14)
    Given the token of "newuser1" does not carry the role "APPLICANT"
    When "newuser1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the token of "newuser1" carries the role "APPLICANT"

  @AC_SIMPL-22924_AC3 @D14 @D24
  Scenario: An applicant logged in with eIDAS creates an onboarding request
    When "eidas1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "status.value" is "IN_PROGRESS"

  @AC_SIMPL-21602_AC6 @AC_SIMPL-22686_AC4 @D14 @D26 @OWASP-02 @negative
  Scenario Outline: A caller with a role other than APPLICANT cannot create a request (D14)
    When "<user>" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "accessDenied" with status 403
    And "notary1" finds 0 onboarding requests whose organisation name contains "Org {RID}"

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | both1    |
      | other1   |

  @AC_SIMPL-21602_AC8 @AC_SIMPL-22686_AC6 @D14 @negative
  Scenario: A caller with a pending role request cannot create a request (D14)
    Given Users and Roles reports a pending role request for "newuser2"
    When "newuser2" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "accessDenied" with status 403
    And "notary1" finds 0 onboarding requests whose organisation name contains "Org {RID}"

  @AC_SIMPL-22686_AC2 @D14 @D5 @BLG-req-valid @negative
  Scenario Outline: A missing organisation name or participant type answers 400 (D14)
    Given the number of onboarding requests of "applicant1" is noted
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the number of onboarding requests of "applicant1" is unchanged

    Examples:
      | body                                                                                         |
      | {"contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}            |
      | {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org"}                         |
      | {"organization": "   ", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}} |

  @AC_SIMPL-31459_AC2 @AC_SIMPL-31459_AC3 @D14 @negative
  Scenario Outline: A missing or invalid contact e-mail answers 400 (D14)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

    Examples:
      | body                                                                                         |
      | {"organization": "Org {RID}", "participantType": {"value": "CONSUMER"}}                      |
      | {"organization": "Org {RID}", "contactEmail": "not-an-email", "participantType": {"value": "CONSUMER"}} |
      | {"organization": "Org {RID}", "contactEmail": "{LONG:250}@example.org", "participantType": {"value": "CONSUMER"}} |

  @D14 @D33 @negative
  Scenario: A participant type outside the four values answers 400 (D14, D33)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "GOVERNANCE_AUTHORITY"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

  @D14 @NFR-04 @negative
  Scenario: An organisation name longer than 255 characters answers 400 (D14)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "{LONG:256}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And "applicant1" owns no onboarding request with the organisation name "{LONG:256}"

  @D14 @D21 @negative
  Scenario: No template for the participant type answers 400 invalidInput (D14)
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "APPLICATION_PROVIDER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

  @AC_SIMPL-23307_AC1 @D14
  Scenario: The new request is linked to the template of its participant type (D14)
    Given the onboarding procedure template for "CONSUMER" has the application instructions "Instructions {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "onboardingTemplate.applicationInstructions" is "Instructions {RID}"
    And the response list "documents" contains an item with "documentTemplate.name" equal to "Document A"

  @D14 @D31
  Scenario: participantType.id, applicant and the template reference in the body are ignored (D14)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER", "id": "{UUID}", "label": "Something else"},
       "applicant": {"firstName": "Mallory", "lastName": "Forged", "email": "forged@example.org"},
       "onboardingProcedureTemplate": {"id": "{UUID}"}}
      """
    Then the response status is 201
    And the response field "participantType.value" is "CONSUMER"
    And the response field "participantType.label" is "Consumer"
    And the response field "applicant.username" is "{USERNAME:applicant1}"
    And the response field "applicant.email" is "{EMAIL:applicant1}" ignoring case
    And the response field "applicant.firstName" is "{CLAIM:applicant1|given_name}"
    And the response field "applicant.lastName" is "{CLAIM:applicant1|family_name}"

  @D59 @D31 @D6 @OWASP-08 @OWA-API3 @negative
  Scenario Outline: applicant.username or applicant.password in the create body answers 400 naming the field (D59)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"},
       "applicant": {"<field>": "x-{RID}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "<field>"
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

    Examples:
      | field    |
      | username |
      | password |

  @D31 @negative
  Scenario: An unknown property in the create body answers 400 (D31)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}, "priority": "high"}
      """
    Then the response is a problem "invalidInput" with status 400
    And "applicant1" owns no onboarding request with the organisation name "Org {RID}"

  @D31 @OWA-API3 @negative
  Scenario: A status in the create body is not part of the schema and answers 400 (D31, D65)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"},
       "status": {"value": "APPROVED"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And "notary1" finds 0 onboarding requests whose organisation name contains "Org {RID}"

  @AC_SIMPL-22677_AC1 @D15
  Scenario: An applicant may hold several requests with different organisation names (D15)
    Given "applicant1" has created an onboarding request "first" for "CONSUMER" with the organisation name "First {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Second {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And "applicant1" finds 2 onboarding requests whose organisation name contains "{RID}"

  @AC_SIMPL-22677_AC2 @AC_SIMPL-22924_AC2 @D15 @negative
  Scenario Outline: The same organisation name twice, ignoring case and spaces, answers 409 duplicateResource (D15)
    Given "applicant1" has created an onboarding request "first" for "CONSUMER" with the organisation name "Acme {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "<name>", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "It is not possible to create multiple onboarding requests with the same organisation name"
    And "applicant1" finds 1 onboarding requests whose organisation name contains "{RID}"

    Examples:
      | name             |
      | Acme {RID}       |
      | ACME {RID}       |

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: Surrounding spaces do not make an organisation name different (D15)
    Given "applicant1" has created an onboarding request "first" for "CONSUMER" with the organisation name "Acme {RID}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "  acme {RID}  ", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "duplicateResource" with status 409
    And "applicant1" finds 1 onboarding requests whose organisation name contains "{RID}"

  @D15
  Scenario: The same organisation name is allowed for a different applicant (D15)
    Given "applicant1" has created an onboarding request "first" for "CONSUMER" with the organisation name "Shared {RID}"
    When "applicant2" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Shared {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201

  @D15 @D13
  Scenario: After a rejected request is deleted its organisation name is free again (D15)
    Given "applicant1" has an onboarding request in status "REJECTED"
    And "notary1" sends DELETE "/v1/onboardingRequests/{REQ}"
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "{ORG:main}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201

  @D15 @Q3 @NFR-04 @negative
  Scenario: At most 10 requests per applicant exist at one time (D15)
    Given "applicant2" holds 10 onboarding requests for "CONSUMER"
    When "applicant2" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Eleventh {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "limitReached" with status 409
    And "applicant2" owns no onboarding request with the organisation name "Eleventh {RID}"

  @D14 @D5 @negative
  Scenario: The create body must be JSON (D5 step 4)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the raw body "organization=x" as "application/x-www-form-urlencoded"
    Then the response is a problem "unsupportedMediaType" with status 415
