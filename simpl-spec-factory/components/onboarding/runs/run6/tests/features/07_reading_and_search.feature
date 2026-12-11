@requests @reading
Feature: Reading, listing and searching onboarding requests; statuses and user data

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5236_AC1 @AC_SIMPL-31472_AC1
  Scenario Outline: <user> reads a request with its details and contact e-mail
    Given "applicant1" has an onboarding request "R1"
    When "<user>" sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "organization" is "{R1.organization}"
    And the response field "contactEmail" is "{R1.contactEmail}"
    And the response field "status.value" is "IN_PROGRESS"
    And the response list "documents" has at least 3 items

    Examples:
      | user       |
      | applicant1 |
      | notary1    |

  @AC_SIMPL-5236_AC6 @AC_SIMPL-31473_AC1
  Scenario: The NOTARY lists the requests of every applicant with their contact e-mails
    Given "applicant1" has an onboarding request "R1"
    And "applicant2" has an onboarding request "R2"
    When "notary1" sends GET "/v1/onboardingRequests?size=100&organization={RID}"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R1.id}" and "contactEmail" "{R1.contactEmail}"
    And the response list "content" has an item with "id" "{R2.id}" and "contactEmail" "{R2.contactEmail}"

  @AC_SIMPL-31473_AC1 @D6
  Scenario: An applicant lists only their own requests, with contact e-mails
    Given "applicant1" has an onboarding request "R1"
    And "applicant2" has an onboarding request "R2"
    When "applicant1" sends GET "/v1/onboardingRequests?size=100&organization={RID}"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R1.id}" and "contactEmail" "{R1.contactEmail}"
    And the response list "content" has no item with "id" "{R2.id}"

  @AC_SIMPL-24267_AC1 @D34
  Scenario: An applicant searches their requests by a part of the organisation name, ignoring case
    Given "applicant1" has an onboarding request "R1" with the organisation "Blue Harbour {RID}"
    And "applicant1" has an onboarding request "R2" with the organisation "Red Mill {RID}"
    And "applicant2" has an onboarding request "R3" with the organisation "Blue Harbour {RID} two"
    When "applicant1" sends GET "/v1/onboardingRequests?size=100&organization=harBOUR {RID}"
    Then the response status is 200
    And the response list "content" has 1 items
    And the response list "content" has an item with "id" "{R1.id}"

  @AC_SIMPL-24267_AC2 @D34
  Scenario: The NOTARY searches all requests by a part of the organisation name, ignoring case
    Given "applicant1" has an onboarding request "R1" with the organisation "Blue Harbour {RID}"
    And "applicant2" has an onboarding request "R2" with the organisation "BLUE HARBOUR {RID} two"
    And "applicant2" has an onboarding request "R3" with the organisation "Red Mill {RID}"
    When "notary1" sends GET "/v1/onboardingRequests?size=100&organization=blue harbour {RID}"
    Then the response status is 200
    And the response list "content" has 2 items
    And every item of the response list "content" has "organization" containing "blue harbour {RID}" ignoring case

  @D34
  Scenario: The e-mail filter matches the applicant e-mail exactly, ignoring case
    Given a throw-away applicant account "NEW"
    And "{NEW}" has an onboarding request "R1"
    When "notary1" sends GET "/v1/onboardingRequests?size=100&email={NEW}@EXAMPLE.org"
    Then the response status is 200
    And the response list "content" has 1 items
    And the response list "content" has an item with "id" "{R1.id}"
    When "notary1" sends GET "/v1/onboardingRequests?size=100&email={NEW}@example"
    Then the response list "content" has no item with "id" "{R1.id}"

  @D34
  Scenario: The status filter returns only requests in that status
    Given "applicant1" has an onboarding request "R1"
    And "applicant2" has an onboarding request "R2" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests?size=100&status=IN_REVIEW&organization={RID}"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R2.id}"
    And the response list "content" has no item with "id" "{R1.id}"
    And every item of the response list "content" has "status.value" "IN_REVIEW"

  @D64
  Scenario: The list is paged with the requested size
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has an onboarding request "R2" with the organisation "Paged {RID}"
    When "notary1" sends GET "/v1/onboardingRequests?size=1&page=0&organization={RID}"
    Then the response status is 200
    And the response list "content" has 1 items
    And the response field "page.size" is "1"
    And the response field "page.totalElements" is "2"

  @D28 @D7
  Scenario: The statuses are the five of the state machine with their labels
    When "applicant1" sends GET "/v1/onboardingStatus"
    Then the response status is 200
    And the values of "value" in the response list "" are exactly "IN_PROGRESS,EVALUATING,IN_REVIEW,APPROVED,REJECTED"
    And the item with "value" "IN_PROGRESS" of the response list "" has "label" "In progress" ignoring case
    And the item with "value" "IN_REVIEW" of the response list "" has "label" "In review" ignoring case

  @D28 @D36
  Scenario: The T2IAA_M changes the label of a status
    Given the current label of the status "EVALUATING" is restored after the scenario
    When "manager1" sets the label of the status "EVALUATING" to "Being checked {RID}"
    Then the response status is one of "200,204"
    When "notary1" sends GET "/v1/onboardingStatus"
    Then the item with "value" "EVALUATING" of the response list "" has "label" "Being checked {RID}" ignoring case

  @D26 @negative
  Scenario: Only the T2IAA_M changes a status label
    When "notary1" sets the label of the status "EVALUATING" to "Hacked {RID}"
    Then the response is an error with status 403

  @AC_SIMPL-23296_AC1 @D36
  Scenario: An applicant reads their basic user information
    When "applicant1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "firstName" is present
    And the response field "lastName" is present
    And the response field "email" is present
    And the response list "roles" has at least 1 items
    And the response field "authProvider" is "SIMPL_AUTH"

  @AC_SIMPL-23296_AC1 @D24
  Scenario: An eIDAS user's authentication provider is EIDAS
    When "eidas1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "authProvider" is "EIDAS"

  @D36
  Scenario: An applicant reads their onboarding data
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends GET "/v1/user/onboardingData"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "email" is present
