Feature: Reading and listing onboarding requests
  The APPLICANT reaches only its own requests (D6), the NOTARY reaches all.
  Filters (D34), paging (D16) and the request content.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-5236_AC1 @AC_SIMPL-31472_AC1 @D6 @D1
  Scenario Outline: "<user>" reads a request with its contact e-mail
    Given "applicant1" has created the onboarding request "R1"
    When "<user>" reads the onboarding request "R1"
    Then the response status is 200
    And the response field "id" is "{R1}"
    And the response field "contactEmail" is present
    And the response field "creationTimestamp" is present

    Examples:
      | user       |
      | applicant1 |
      | notary1    |

  @AC_SIMPL-5236_AC8 @D6 @negative @OWA-API3 @OWT-A05
  Scenario Outline: Another applicant gets 404 on <operation>, the same answer as for a missing id
    Given "applicant1" has created the onboarding request "R1"
    When "applicant2" sends <method> "<path>" with the body
      """
      <body>
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the onboarding request "R1" still exists

    Examples:
      | operation      | method | path                                       | body                                  |
      | read           | GET    | /v1/onboardingRequests/{R1}                | {}                                    |
      | update         | PATCH  | /v1/onboardingRequests/{R1}                | {"credentialId": "{CREDENTIAL_ID}"}   |
      | delete         | DELETE | /v1/onboardingRequests/{R1}                | {}                                    |
      | submit         | POST   | /v1/onboardingRequests/{R1}/submit         | {}                                    |
      | comment        | POST   | /v1/onboardingRequests/{R1}/comments       | {"content": "not mine"}               |
      | upload         | PATCH  | /v1/onboardingRequests/{R1}/documents      | {"id": "{DOC:R1:Main document}", "filename": "a.pdf", "content": "JVBERi0="} |

  @D6 @negative @OWT-A05
  Scenario: The 404 for another applicant's request has the same detail as for a missing request
    Given "applicant1" has created the onboarding request "R1"
    When "applicant2" reads the onboarding request "R1"
    And I save the response field "detail" as "other_detail"
    And "applicant2" sends GET "/v1/onboardingRequests/{UUID}"
    Then the response field "detail" equals the saved "other_detail"

  @AC_SIMPL-5236_AC6 @D6 @OWA-API3
  Scenario: The APPLICANT lists only its own requests
    Given "applicant1" has created the onboarding request "R1"
    And "applicant2" has created the onboarding request "R2"
    When "applicant1" sends GET "/v1/onboardingRequests" with the query "organization=bt-{RID}&size=100"
    Then the response status is 200
    And the listed requests include "R1"
    And the listed requests do not include "R2"
    And every listed request belongs to "applicant1"

  @AC_SIMPL-5236_AC5 @AC_SIMPL-31473_AC1 @D6
  Scenario: The NOTARY lists the requests of every applicant with their contact e-mail
    Given "applicant1" has created the onboarding request "R1"
    And "applicant2" has created the onboarding request "R2"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "organization=bt-{RID}&size=100"
    Then the response status is 200
    And the response body is a page with the fields "content" and "page"
    And the listed requests are exactly "R1, R2"
    And every listed request has a contact e-mail

  @AC_SIMPL-24267_AC1 @AC_SIMPL-24267_AC2 @D34 @BLG-col-filter @BLG-qry-filter
  Scenario Outline: The organisation filter is a case-insensitive substring match for "<user>"
    Given "applicant1" has created the onboarding request "R1" with the organisation "bt-{RID}-Acme Widgets"
    And "applicant1" has created the onboarding request "R2" with the organisation "bt-{RID}-Other Corp"
    When "<user>" sends GET "/v1/onboardingRequests" with the query "organization={RID}-ACME&size=100"
    Then the response status is 200
    And the listed requests include "R1"
    And the listed requests do not include "R2"

    Examples:
      | user       |
      | applicant1 |
      | notary1    |

  @D34 @BLG-col-filter
  Scenario: The e-mail filter is a case-insensitive substring of the applicant's e-mail
    Given "applicant1" has created the onboarding request "R1"
    And "applicant2" has created the onboarding request "R2"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "email={EMAIL_UPPER:applicant1}&organization=bt-{RID}&size=100"
    Then the response status is 200
    And the listed requests include "R1"
    And the listed requests do not include "R2"

  @D34 @D7 @BLG-col-filter
  Scenario: The status filter takes an exact status value
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "status=IN_REVIEW&organization=bt-{RID}&size=100"
    Then the response status is 200
    And the listed requests include "R2"
    And the listed requests do not include "R1"
    And every listed request has the status "IN_REVIEW"

  @D34 @BLG-col-filter
  Scenario: Filters combine
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    And "applicant2" has an onboarding request "R3" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "status=IN_REVIEW&email={EMAIL:applicant1}&organization=bt-{RID}&size=100"
    Then the listed requests are exactly "R2"

  @D16 @BLG-col-paging @API-38
  Scenario: Paging: page size 1 returns one request and page metadata
    Given "applicant1" has created the onboarding request "R1"
    And "applicant1" has created the onboarding request "R2"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "organization=bt-{RID}&size=1&page=0"
    Then the response status is 200
    And the page size is 1
    And the response field "page.totalElements" is the number 2
    And the response field "page.totalPages" is the number 2

  @D16 @BLG-col-paging
  Scenario: The default page size is 10 and 100 is allowed
    When "notary1" sends GET "/v1/onboardingRequests"
    Then the page size is 10
    When "notary1" sends GET "/v1/onboardingRequests" with the query "size=100"
    Then the response status is 200
    And the page size is 100

  @D16 @BLG-col-sort
  Scenario: Sorting by creation time, newest first
    Given "applicant1" has created the onboarding request "R1"
    And more than a second has passed
    And "applicant1" has created the onboarding request "R2"
    When "notary1" sends GET "/v1/onboardingRequests" with the query "organization=bt-{RID}&sort=creationTimestamp,DESC"
    Then the listed requests are in the order "R2, R1"

  @D16 @negative
  Scenario: An empty result is an empty page
    When "notary1" sends GET "/v1/onboardingRequests" with the query "organization=no-such-org-{RID}"
    Then the response status is 200
    And the response field "content" is an empty list
    And the response field "page.totalElements" is the number 0

  @AC_SIMPL-19809_AC1 @D21
  Scenario: The applicant reads the application instructions on its request
    Given the template has the application instructions "Bring the statutes {RID}"
    And "applicant1" has created the onboarding request "R1"
    When "applicant1" reads the onboarding request "R1"
    Then the response field "onboardingTemplate.applicationInstructions" is "Bring the statutes {RID}"

  @AC_SIMPL-19809_AC2 @D21
  Scenario: Without instructions the field is absent
    Given the template has no application instructions
    And "applicant1" has created the onboarding request "R1"
    When "applicant1" reads the onboarding request "R1"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent

  @D35 @D6
  Scenario: A request shows no decider and no password
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "notary1" reads the onboarding request "R1"
    Then the response body has no field "decidedBy" anywhere
    And the response body has no field "password" anywhere
    And the response field "lastStatusUpdateTimestamp" is present

  @AC_SIMPL-23296_AC1 @D26
  Scenario: The APPLICANT reads its own session data
    When "applicant1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "email" is "{EMAIL:applicant1}"
    And the response field "authProvider" is "SIMPL_AUTH"
    And the response field "roles" is present

  @AC_SIMPL-23296_AC1 @D26 @E1
  Scenario: A user who logged in with eIDAS sees the provider EIDAS
    Given "eidas1" has created the onboarding request "R1"
    When "eidas1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "authProvider" is "EIDAS"
