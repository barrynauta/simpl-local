@identity-attributes
Feature: Identity attributes of templates and requests

  Codes come from the Security Attributes Provider catalogue (D17). The stub serves the codes
  ONB-ATTR-1 to ONB-ATTR-4 (IA1 to IA4).

  @AC_SIMPL-7928_AC1 @D17
  Scenario: A template created with an empty attribute list reads back an empty list
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": []}
      """
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes"
    Then the response status is 200
    And the response list "" is empty

  @AC_SIMPL-7928_AC2
  Scenario: A PUT replaces the attributes linked to the template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": [{"code": "{IA1}"}, {"code": "{IA2}"}]}
      """
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes" with the body
      """
      [{"code": "{IA3}"}]
      """
    Then the response status is 204
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes"
    Then the response list "" has 1 items
    And the response list "" has an item with "code" "{IA3}"
    And the response list "" has no item with "code" "{IA1}"

  @AC_SIMPL-7928_AC4 @D5 @negative
  Scenario Outline: A malformed attribute list for the template answers 400: <case>
    Given the "CONSUMER" onboarding procedure template has the standard content
    When "manager1" sends PUT "/v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes" with the body
      """
      <body>
      """
    Then the response is a problem "badRequest" with status 400
    When "manager1" sends GET "/v1/onboardingProcedureTemplates/{TEMPLATE}/identityAttributes"
    Then the response list "" has an item with "code" "{IA1}"

    Examples:
      | case               | body                |
      | not a list         | {"code": "{IA2}"}   |
      | item without code  | [{"name": "x"}]     |
      | code not a string  | [{"code": 12}]      |
      | malformed JSON     | [{"code": "x"       |

  @AC_SIMPL-7929_AC1
  Scenario: The attributes of a request default to those of its template
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"identityAttributes": [{"code": "{IA1}"}, {"code": "{IA2}"}]}
      """
    And "applicant1" has an onboarding request "R1"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response status is 200
    And the response list "" has 2 items
    And the response list "" has an item with "code" "{IA2}"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17
  Scenario: The NOTARY replaces the attributes of a request and reads the customised list
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "{IA2}"}, {"code": "{IA4}"}]
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" has 2 items
    And the response list "" has an item with "code" "{IA4}"
    And the response list "" has no item with "code" "{IA1}"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: The NOTARY empties the attributes of a request
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      []
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" is empty

  @AC_SIMPL-7929_AC5 @D17 @negative
  Scenario: A code unknown to the attribute catalogue answers 400 and nothing changes
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "UNKNOWN-{RID}"}]
      """
    Then the response is a problem "badRequest" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" has an item with "code" "{IA1}"
    And the response list "" has no item with "code" "UNKNOWN-{RID}"

  @D17 @negative
  Scenario Outline: The attributes of a final request cannot change: <status>
    Given the "CONSUMER" onboarding procedure template has the standard content
    And "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "{IA2}"}]
      """
    Then the response is a problem "conflict" with status 409

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |
