Feature: Creating an onboarding request
  POST /tier1/v2/onboardingRequests by a user with no role or with the APPLICANT
  role (D14), one organisation name per applicant (D15), contact e-mail (SIMPL-31459).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5236_AC4 @AC_SIMPL-31459_AC1 @AC_SIMPL-23307_AC1 @D14 @D33 @BLG-oas-rdonly
  Scenario: The APPLICANT creates a request; it starts IN_PROGRESS with the template's documents
    When "applicant1" creates the onboarding request "R1" with the contact e-mail "office-{RID}@example.org"
    Then the response status is 201
    And the response field "id" is present
    And the response organisation is "{ORG:R1}"
    And the response field "contactEmail" is "office-{RID}@example.org"
    And the response field "participantType.value" is "CONSUMER"
    And the response shows the status "IN_PROGRESS" with the label "In progress"
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the main document ({RID})."
    And the response list "documents" has an item with "documentTemplate.name" "Extra document"
    And the response list "documents" has an item with "documentTemplate.name" "Main document" where "mandatory" is "True"
    And the response applicant matches the token of "applicant1"
    And the response field "applicant.password" is absent
    And exactly one onboarding request with the organisation of "R1" exists

  @AC_SIMPL-22686_AC1 @D14 @E1
  Scenario: A registered user without roles creates a request and gets the APPLICANT role
    Given a throwaway user "U1" without roles
    When "U1" creates the onboarding request "R1"
    Then the response status is 201
    And a new token of "U1" has the role "APPLICANT"

  @AC_SIMPL-22924_AC1 @AC_SIMPL-22924_AC3 @D14 @E1
  Scenario: A user who logged in with eIDAS creates a request; names and e-mail in the body are not used
    When "eidas1" creates an onboarding request with the body
      """
      {"organization": "bt-{RID}-eidas-any-name", "contactEmail": "eidas-{RID}@example.org",
       "participantType": {"value": "CONSUMER"},
       "applicant": {"firstName": "Forged", "lastName": "Name", "email": "forged-{RID}@example.org"}}
      """
    Then the response status is 201
    And the response organisation is "bt-{RID}-eidas-any-name"
    And the response applicant matches the token of "eidas1"
    And a new token of "eidas1" has the role "APPLICANT"

  @D14 @D6 @D31 @BLG-oas-rdonly @OWA-API3
  Scenario: Ignored body members do not change the request
    When "applicant1" creates an onboarding request with the body
      """
      {"organization": "bt-{RID}-ignored", "contactEmail": "ignored-{RID}@example.org",
       "participantType": {"value": "CONSUMER", "id": "{UUID}", "label": "Something else"},
       "onboardingProcedureTemplate": {"id": "{UUID}"},
       "applicant": {"firstName": "Forged", "lastName": "Name", "email": "forged-{RID}@example.org"}}
      """
    Then the response status is 201
    And the response applicant matches the token of "applicant1"
    And the response field "applicant.email" does not contain "forged-{RID}"
    And the response field "participantType.label" is "Consumer"
    And the response list "documents" has an item with "documentTemplate.name" "Main document"
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the main document ({RID})."
    And the response body has no field "password" anywhere

  @AC_SIMPL-23307_AC2 @D14 @D1
  Scenario: An unknown template id in the body is ignored (D14 reads SIMPL-23307/AC2 this way)
    When "applicant1" creates an onboarding request with the body
      """
      {"organization": "bt-{RID}-tpl", "contactEmail": "tpl-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}, "onboardingProcedureTemplate": {"id": "{UUID}"}}
      """
    Then the response status is 201
    And the response list "documents" has an item with "documentTemplate.name" "Main document"
    And the response field "onboardingTemplate.applicationInstructions" is "Upload the main document ({RID})."

  @D14 @D25
  Scenario: The organisation name is trimmed
    When "applicant1" creates an onboarding request with the body
      """
      {"organization": "   bt-{RID}-trimmed   ", "contactEmail": "trim-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response organisation is "bt-{RID}-trimmed"

  @AC_SIMPL-22677_AC1 @D15
  Scenario: The applicant creates a second request with another organisation name
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" creates the onboarding request "R2"
    Then the response status is 201
    And exactly one onboarding request with the organisation of "R2" exists

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: The same organisation name, ignoring case, answers 409 and is not stored twice
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" creates the onboarding request "R2" with the organisation "{ORG:R1}"
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "It is not possible to create multiple onboarding requests with the same organisation name"
    And exactly one onboarding request with the organisation of "R1" exists

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario: The same organisation name in other letter case answers 409
    When "applicant1" creates the onboarding request "R1" with the organisation "bt-{RID}-casecheck"
    And "applicant1" creates the onboarding request "R2" with the organisation "BT-{RID}-CASECHECK"
    Then the response is a problem "duplicateResource" with status 409
    And exactly one onboarding request with the organisation of "R1" exists
    And no onboarding request with the organisation "BT-{RID}-CASECHECK" exists

  @D15
  Scenario: Two applicants may use the same organisation name
    Given "applicant1" has created the onboarding request "R1"
    When "applicant2" creates the onboarding request "R2" with the organisation "{ORG:R1}"
    Then the response status is 201

  @AC_SIMPL-31459_AC2 @AC_SIMPL-31459_AC3 @AC_SIMPL-22924_AC2 @AC_SIMPL-22686_AC2 @D14 @D5 @D31 @negative @BLG-req-valid @OWA-API8
  Scenario Outline: An invalid creation body answers 400 and stores nothing: <case>
    Given I note the onboarding requests of "applicant1"
    When "applicant1" creates an onboarding request with the body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And no onboarding request with the organisation "bt-{RID}-bad" exists
    And the onboarding requests of "applicant1" are unchanged

    Examples:
      | case                         | body                                                                                                       |
      | contact e-mail missing       | {"organization": "bt-{RID}-bad", "participantType": {"value": "CONSUMER"}}                                 |
      | contact e-mail invalid       | {"organization": "bt-{RID}-bad", "contactEmail": "not-an-address", "participantType": {"value": "CONSUMER"}} |
      | organisation missing         | {"contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}                          |
      | participant type missing     | {"organization": "bt-{RID}-bad", "contactEmail": "c-{RID}@example.org"}                                    |
      | participant type unknown     | {"organization": "bt-{RID}-bad", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "BROKER"}} |
      | unknown property             | {"organization": "bt-{RID}-bad", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}, "vatNumber": "1"} |
      | organisation blank           | {"organization": "   ", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}    |

  @D14 @D16 @negative @NFR-04
  Scenario: An organisation name longer than 255 characters answers 400
    When "applicant1" creates the onboarding request "R1" with the organisation "bt-{RID}-{LONG:250}"
    Then the response is a problem "invalidInput" with status 400
    And no onboarding request with the organisation of "R1" exists

  @D14
  Scenario: An organisation name of exactly 255 characters is accepted
    When "applicant1" creates the onboarding request "R1" with the organisation "bt-{RID}-{LONG:243}"
    Then the response status is 201

  @AC_SIMPL-22924_AC2 @D14 @negative
  Scenario: A missing field is named in the problem detail
    When "applicant1" creates an onboarding request with the body
      """
      {"contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail contains "organization"

  @D14 @negative
  Scenario: A participant type without a template answers 400 and stores nothing
    Given a free participant type without a template
    When "applicant1" creates the onboarding request "R1" for "{VAR:FREE_PTYPE}"
    Then the response is a problem "invalidInput" with status 400
    And no onboarding request with the organisation of "R1" exists

  @AC_SIMPL-22686_AC4 @AC_SIMPL-21602_AC6 @D14 @D26 @negative @OWA-API3
  Scenario Outline: A user with another role may not create a request: <user>
    When "<user>" creates the onboarding request "R1"
    Then the response is a problem "accessDenied" with status 403
    And no onboarding request with the organisation of "R1" exists

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | other1   |
      | both1    |

  @AC_SIMPL-22686_AC6 @AC_SIMPL-21602_AC8 @D14 @E6 @negative
  Scenario: A user with a pending role request may not create a request
    Given Users and Roles reports a pending role request for every user
    When "applicant1" creates the onboarding request "R1"
    Then the response is a problem "accessDenied" with status 403
    And no onboarding request with the organisation of "R1" exists

  @D14 @D23 @E6 @negative @NFR-07
  Scenario: Users and Roles failing during creation answers 503 and stores nothing
    Given a throwaway user "U1" without roles
    And Users and Roles answers HTTP 500
    When "U1" creates the onboarding request "R1"
    Then the response is a problem "dependencyUnavailable" with status 503
    And no onboarding request with the organisation of "R1" exists
