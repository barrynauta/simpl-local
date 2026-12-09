@requests @D14
Feature: Creating an onboarding request (POST /tier1/v2/onboardingRequests)
  An applicant (or a user with no Simpl role) creates an onboarding request for one
  participant type. The applicant data comes from the token, the template is the one
  template of the participant type (D14, D33).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-22686_AC1 @AC_SIMPL-5236_AC4 @D7 @D33 @E1
  Scenario: A registered user without a Simpl role creates a request and becomes APPLICANT
    Given a new user "fresh" without a Simpl role
    When fresh sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Fresh", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "id" is a UUID
    And the response field "organization" is "Org {RID} Fresh"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "participantType.value" is "CONSUMER"
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the token of fresh holds the role "APPLICANT"
    And the applicant fields of request "R1" match the token of fresh

  @AC_SIMPL-22686_AC1 @D14 @D6
  Scenario: The created request copies the template defaults and carries no password
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Copy", "contactEmail": "contact-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "YEAR"
    And the response field "documents" has 1 items
    And the response field "documents.0.documentTemplate.name" is "Statutes"
    And the response field "documents.0.hasContent" is "false"
    And the response field "applicant.password" is absent
    And the onboarding request in the response has only published request fields
    And the applicant fields of request "R1" match the token of applicant1

  # SIMPL-22924/AC2 is read through D14 and D31: applicant data comes from the token, so only
  # organisation, contact e-mail and participant type are required (review SR-45).
  @AC_SIMPL-22686_AC2 @AC_SIMPL-22924_AC2 @D14 @D31 @negative
  Scenario Outline: A required field is missing: 400 naming the field, nothing stored
    Given a new user "fresh" without a Simpl role
    When fresh sends POST "/tier1/v2/onboardingRequests" with body
      """
      <body>
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail names "<field>"
    And no onboarding request with organisation "Org {RID} Missing" exists

    Examples:
      | field            | body                                                                                                  |
      | participantType  | {"organization": "Org {RID} Missing", "contactEmail": "c-{RID}@example.org"}                          |
      | organization     | {"contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}                     |

  @AC_SIMPL-22924_AC2 @negative
  Scenario: An applicant logged in with eIDAS misses the organisation name
    When eidas1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail names "organization"

  @AC_SIMPL-22686_AC4 @AC_SIMPL-21602_AC6 @D5 @D26 @OWASP-02 @negative
  Scenario Outline: A user with a Simpl role other than APPLICANT cannot create a request
    When <user> sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Forbidden", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "accessDenied" with status 403
    And no onboarding request with organisation "Org {RID} Forbidden" exists

    Examples:
      | user     |
      | notary1  |
      | manager1 |
      | both1    |
      | other1   |

  @AC_SIMPL-22686_AC5 @AC_SIMPL-21602_AC7 @D26 @OWASP-08 @negative
  Scenario: Creating a request without a token answers 401
    When an anonymous caller sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Anonymous", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "authenticationRequired" with status 401
    And no onboarding request with organisation "Org {RID} Anonymous" exists

  # E6 fixes only [] as "no pending role request"; the stub answers a non-empty list, and only
  # that it is non-empty is relied on (review SR-17).
  @AC_SIMPL-22686_AC6 @AC_SIMPL-21602_AC8 @negative
  Scenario: A user with a pending role request cannot create a request
    Given a new user "pending" without a Simpl role
    And the Users and Roles service reports a pending role request for pending
    When pending sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Pending", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "accessDenied" with status 403
    And no onboarding request with organisation "Org {RID} Pending" exists

  @AC_SIMPL-22924_AC1 @AC_SIMPL-22924_AC3 @E1
  Scenario: An applicant logged in with eIDAS creates a request; name fields in the body are not used
    When eidas1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Not The eIDAS Name", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"},
       "applicant": {"firstName": "Forged", "lastName": "Name", "email": "forged-{RID}@example.org"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the response field "organization" is "Org {RID} Not The eIDAS Name"
    And the response field "applicant.firstName" is not "Forged"
    And the response field "applicant.email" is not "forged-{RID}@example.org"
    And the applicant fields of request "R1" match the token of eidas1
    And the token of eidas1 holds the role "APPLICANT"

  @AC_SIMPL-31459_AC1 @AC_SIMPL-31472_AC1
  Scenario: The contact email is stored and returned
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Mail", "contactEmail": "office-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And the response field "contactEmail" is "office-{RID}@example.org"
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the request "R1" field "contactEmail" is "office-{RID}@example.org"

  @AC_SIMPL-31459_AC2 @AC_SIMPL-31459_AC3 @negative
  Scenario Outline: A missing or invalid contact email answers 400 and stores nothing
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Contact" <contact>, "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And no onboarding request with organisation "Org {RID} Contact" exists

    Examples:
      | contact                                          |
      |                                                  |
      | , "contactEmail": "not-an-email"                 |
      | , "contactEmail": ""                             |
      | , "contactEmail": "{repeat:a:64}@{repeat:b:63}.{repeat:c:63}.{repeat:d:59}.org" |

  @AC_SIMPL-22677_AC1 @D15
  Scenario: An applicant creates a second request with another organisation name
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Second", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R2"
    And the request with id "{R2.id}" is removed after the scenario
    And the applicant request list of applicant1 filtered by organisation "Org {RID}" has 2 requests

  @AC_SIMPL-22677_AC2 @D15 @negative
  Scenario Outline: The same organisation name, ignoring case and spaces, is refused for the same applicant
    Given applicant1 has an onboarding request "R1" with organisation "Org {RID} Same"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "<name>", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "duplicateResource" with status 409
    And the problem detail contains "It is not possible to create multiple onboarding requests with the same organisation name"
    And the applicant request list of applicant1 filtered by organisation "Org {RID} Same" has 1 requests

    Examples:
      | name                |
      | Org {RID} Same      |
      | ORG {RID} SAME      |
      | org {RID} same      |
      |   Org {RID} Same    |

  @D15 @negative
  Scenario: The organisation name stays taken while the other request is final
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "{R1.organization}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "duplicateResource" with status 409

  @D15 @D13
  Scenario: After a rejected request is deleted its organisation name is free again
    Given applicant1 has an onboarding request "R1" in status "REJECTED"
    And notary1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    And the response status is 204
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "{R1.organization}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R2"
    And the request with id "{R2.id}" is removed after the scenario

  @D15
  Scenario: Two applicants may use the same organisation name
    Given applicant1 has an onboarding request "R1" with organisation "Org {RID} Shared"
    When applicant2 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Shared", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R2"
    And the request with id "{R2.id}" is removed after the scenario

  @D15 @Q3 @NFR-04 @negative
  Scenario: At most 10 requests per applicant exist at one time
    Given a new user "busy" without a Simpl role
    And busy creates 10 onboarding requests
    When busy sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Eleventh", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response is a problem "limitReached" with status 409
    And no onboarding request with organisation "Org {RID} Eleventh" exists

  @D14 @D59 @D31 @negative
  Scenario Outline: applicant.username and applicant.password in the body answer 400 naming the field
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Creds", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}, "applicant": {"<field>": "secret-{RID}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the problem detail names "<field>"
    And no onboarding request with organisation "Org {RID} Creds" exists

    Examples:
      | field    |
      | username |
      | password |

  @D14 @D31
  Scenario: participantType id and label in the body are ignored, the value decides
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Ignored", "contactEmail": "c-{RID}@example.org",
       "participantType": {"id": "{uuid}", "label": "Whatever", "value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the response field "participantType.value" is "CONSUMER"
    And the response field "participantType.label" is "Consumer"

  @D14
  Scenario: The organisation name is trimmed
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "   Org {RID} Trimmed   ", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the response field "organization" is "Org {RID} Trimmed"

  @D14 @D33 @NFR-04 @negative
  Scenario Outline: Invalid organisation or participant type answers 400 and stores nothing
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "<organization>", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "<type>"}}
      """
    Then the response is a problem "invalidInput" with status 400
    # 'stored' is the name a wrongly stored request would carry after trimming (review SR-42)
    And no onboarding request with organisation "<stored>" exists

    Examples:
      | organization                 | stored                       | type                    |
      | {repeat:x:256}               | {repeat:x:256}               | CONSUMER                |
      |                              |                              | CONSUMER                |
      | \u0020\u0020\u0020           |                              | CONSUMER                |
      | Org {RID} Combined           | Org {RID} Combined           | CONSUMER,DATA_PROVIDER  |
      | Org {RID} Unknown            | Org {RID} Unknown            | GOVERNANCE_AUTHORITY    |
      | Org {RID} Lower              | Org {RID} Lower              | consumer                |

  # SIMPL-23307/AC2 creates by template reference; D14 overrides it: the template is the one of
  # the participant type, so the failing case is a type with no template (review SR-45).
  @AC_SIMPL-23307_AC2 @D14 @D31 @negative
  Scenario: A participant type without a template answers 400 invalidInput
    Given no onboarding procedure template exists for "APPLICATION_PROVIDER"
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} NoTemplate", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "APPLICATION_PROVIDER"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And no onboarding request with organisation "Org {RID} NoTemplate" exists

  # SIMPL-23307/AC1 sends the template id; D14 and D31 override it: the reference is ignored and
  # the template of the participant type is used (review SR-45).
  @AC_SIMPL-23307_AC1 @D14 @D31
  Scenario: The request is linked to the template of its participant type; a template reference in the body is ignored
    Given a fresh onboarding procedure template "T2" for "DATA_PROVIDER" with
      """
      {"documents": [{"name": "Licence", "mandatory": true, "mime": "application/pdf"}], "timeframe": [7, "DAY"]}
      """
    When applicant1 sends POST "/tier1/v2/onboardingRequests" with body
      """
      {"organization": "Org {RID} Linked", "contactEmail": "c-{RID}@example.org",
       "participantType": {"value": "DATA_PROVIDER"}, "onboardingProcedureTemplate": {"id": "{T.id}"}}
      """
    Then the response status is 201
    And I save the response as "R1"
    And the request with id "{R1.id}" is removed after the scenario
    And the response field "participantType.value" is "DATA_PROVIDER"
    And the response field "documents.0.documentTemplate.name" is "Licence"
    And the response field "expirationTimeframe" is "7"
    And the response field "expirationTimeframeTimeUnit" is "DAY"

  @AC_SIMPL-24290_AC1 @D6
  Scenario: An applicant lists the onboarding procedure templates
    When applicant1 sends GET "/v1/onboardingProcedureTemplates"
    Then the response status is 200
    And the response list "" has an item with "id" equal to "{T.id}"
    And the response list "" has an item with "participantType.value" equal to "CONSUMER"

  @D6 @OWASP-02 @negative
  Scenario: An applicant may not read one template by id
    When applicant1 sends GET "/v1/onboardingProcedureTemplates/{T.id}"
    Then the response is a problem "accessDenied" with status 403

  @D33
  Scenario: The participant types are the fixed four with their labels
    When applicant1 sends GET "/v1/participantTypes"
    Then the response status is 200
    And the response body is a list of 4 items
    And the response list "" has an item with "value" equal to "CONSUMER"
    And the response list "" has an item with "label" equal to "Consumer"
    And the response list "" has an item with "label" equal to "Data Provider"
    And the response list "" has an item with "label" equal to "Infrastructure Provider"
    And the response list "" has an item with "label" equal to "Application Provider"
    And every item of the response list "" has the field "id"
