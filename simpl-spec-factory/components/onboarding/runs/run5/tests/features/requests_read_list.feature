Feature: Reading and listing onboarding requests, and the applicant's own user data
  GET /v1/onboardingRequests/{id} and GET /v1/onboardingRequests with paging, sorting and the flattened filters
  (D34). The APPLICANT reaches only its own requests; someone else's request answers 404 like an unknown one
  (D6). GET /tier1/v2/user returns the caller's basic data (SIMPL-23296).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ read one

  @AC_SIMPL-5236_AC1
  Scenario: The applicant reads its own request
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" reads "R1"
    Then the response status is 200
    And the response field "id" is "{R1.id}"
    And the response field "organization" is "{ORG:R1}"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "participantType.value" is "CONSUMER"
    And the response field "expirationTimeframe" is "10"
    And the response field "expirationTimeframeTimeUnit" is "DAY"
    And the response list "documents" has an item with "documentTemplate.name" "Statutes"
    And the response list "comments" is empty

  @AC_SIMPL-31472_AC1
  Scenario Outline: <user> reads the contact e-mail of a request
    Given "applicant1" has an onboarding request "R1"
    When "<user>" reads "R1"
    Then the response status is 200
    And the response field "contactEmail" is "{R1.contactEmail}"

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario Outline: An applicant gets 404 for someone else's request on <method> <path>
    Given "applicant1" has an onboarding request "R1"
    When "applicant2" sends <method> "<path>"
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R1" still exists
    And the request "R1" field "status.value" is "IN_PROGRESS"

    Examples:
      | method | path                                         |
      | GET    | /v1/onboardingRequests/{R1.id}               |
      | DELETE | /v1/onboardingRequests/{R1.id}               |
      | POST   | /v1/onboardingRequests/{R1.id}/submit        |

  @AC_SIMPL-5236_AC7 @D26 @D13 @SEC-05 @negative
  Scenario Outline: A user with neither NOTARY nor APPLICANT gets 403 on <method> of a request
    Given "applicant1" has an onboarding request "R1"
    When "other1" sends <method> "/v1/onboardingRequests/{R1.id}"
    Then the response status is 403
    And the request "R1" still exists

    Examples:
      | method |
      | GET    |
      | PATCH  |
      | DELETE |

  @AC_SIMPL-5236_AC7 @D26 @SEC-05 @negative
  Scenario: A user with neither NOTARY nor APPLICANT gets 403 on the request list
    When "other1" sends GET "/v1/onboardingRequests"
    Then the gateway refuses the call with status 403

  # ------------------------------------------------------------------ list

  @AC_SIMPL-5236_AC5 @AC_SIMPL-31473_AC1
  Scenario: The NOTARY lists the requests of every applicant, with the contact e-mail
    Given "applicant1" has an onboarding request "R1" for the organisation "List {RID} one"
    And "applicant2" has an onboarding request "R2" for the organisation "List {RID} two"
    When "notary1" sends GET "/v1/onboardingRequests?organization=list {RID}&size=50"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R1.id}"
    And the response list "content" has an item with "id" "{R2.id}"
    And the item of the response list "content" with "id" "{R1.id}" has "contactEmail" "{R1.contactEmail}"
    And the response field "page.totalElements" is "2"

  @AC_SIMPL-5236_AC6 @AC_SIMPL-31473_AC1 @D6 @OWASP-02
  Scenario: The applicant lists only its own requests, with the contact e-mail
    Given "applicant1" has an onboarding request "R1" for the organisation "Mine {RID}"
    And "applicant2" has an onboarding request "R2" for the organisation "Theirs {RID}"
    When "applicant1" sends GET "/v1/onboardingRequests?organization={RID}"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R1.id}"
    And the response list "content" has no item with "id" "{R2.id}"
    And every item of the response list "content" has "applicant.username" "applicant1"
    And the item of the response list "content" with "id" "{R1.id}" has "contactEmail" "{R1.contactEmail}"

  @AC_SIMPL-24267_AC1 @D34
  Scenario: The applicant filters its own requests by a part of the organisation name, ignoring case
    Given "applicant1" has an onboarding request "R1" for the organisation "Alpha-{RID} Ltd"
    And "applicant1" has an onboarding request "R2" for the organisation "Beta-{RID} Ltd"
    And "applicant2" has an onboarding request "R3" for the organisation "alpha-{RID} Corp"
    When "applicant1" sends GET "/v1/onboardingRequests?organization=ALPHA-{RID}"
    Then the response status is 200
    And the response list "content" has 1 item
    And the response list "content" has an item with "id" "{R1.id}"
    And every item of the response list "content" has "organization" containing "alpha-{RID}" ignoring case

  @AC_SIMPL-24267_AC2 @D34
  Scenario: The NOTARY filters all requests by a part of the organisation name, ignoring case
    Given "applicant1" has an onboarding request "R1" for the organisation "Alpha-{RID} Ltd"
    And "applicant1" has an onboarding request "R2" for the organisation "Beta-{RID} Ltd"
    And "applicant2" has an onboarding request "R3" for the organisation "alpha-{RID} Corp"
    When "notary1" sends GET "/v1/onboardingRequests?organization=ALPHA-{RID}"
    Then the response status is 200
    And the response list "content" has 2 items
    And the response list "content" has an item with "id" "{R1.id}"
    And the response list "content" has an item with "id" "{R3.id}"
    And the response list "content" has no item with "id" "{R2.id}"

  @D34
  Scenario: The NOTARY filters by the applicant e-mail, ignoring case
    Given "applicant1" has an onboarding request "R1" for the organisation "Mail-{RID} one"
    And "applicant2" has an onboarding request "R2" for the organisation "Mail-{RID} two"
    When "notary1" sends GET "/v1/onboardingRequests?email=APPLICANT2@EXAMPLE.ORG&organization=mail-{RID}"
    Then the response status is 200
    And the response list "content" has 1 item
    And the response list "content" has an item with "id" "{R2.id}"
    And every item of the response list "content" has "applicant.email" equal to "applicant2@example.org" ignoring case

  @D34
  Scenario: The NOTARY filters by status
    Given "applicant1" has an onboarding request "R1" for the organisation "Status-{RID} one"
    And "applicant1" has an onboarding request "R2" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests?status=IN_REVIEW&organization={RID}"
    Then the response status is 200
    And the response list "content" has an item with "id" "{R2.id}"
    And the response list "content" has no item with "id" "{R1.id}"
    And every item of the response list "content" has "status.value" "IN_REVIEW"

  @AC_SIMPL-5236_AC5
  Scenario: The list pages through the requests with the page and size parameters
    Given "applicant1" has an onboarding request "R1" for the organisation "Page-{RID} a"
    And "applicant1" has an onboarding request "R2" for the organisation "Page-{RID} b"
    And "applicant1" has an onboarding request "R3" for the organisation "Page-{RID} c"
    When "notary1" sends GET "/v1/onboardingRequests?organization=page-{RID}&page=0&size=2"
    Then the response status is 200
    And the response list "content" has 2 items
    And the response field "page.totalElements" is "3"
    And the response field "page.totalPages" is "2"
    When "notary1" sends GET "/v1/onboardingRequests?organization=page-{RID}&page=1&size=2"
    Then the response status is 200
    And the response list "content" has 1 item

  @D64
  Scenario: A page past the last one answers 200 with an empty list and the real totals
    Given "applicant1" has an onboarding request "R1" for the organisation "Past-{RID} a"
    When "notary1" sends GET "/v1/onboardingRequests?organization=past-{RID}&page=50&size=10"
    Then the response status is 200
    And the response list "content" is empty
    And the response field "page.totalElements" is "1"

  @AC_SIMPL-5236_AC5
  Scenario Outline: The list is sorted by the creation time <order>
    Given "applicant1" has an onboarding request "R1" for the organisation "Sort-{RID} a"
    And 1 second has passed
    And "applicant1" has an onboarding request "R2" for the organisation "Sort-{RID} b"
    And 1 second has passed
    And "applicant1" has an onboarding request "R3" for the organisation "Sort-{RID} c"
    When "notary1" sends GET "/v1/onboardingRequests?organization=sort-{RID}&sort=creationTimestamp,<dir>"
    Then the response status is 200
    And the response list "content" has 3 items
    And the response list "content" is sorted by "creationTimestamp" <order>
    And the response field "content[0].id" is "<first>"

    Examples:
      | order      | dir  | first     |
      | ascending  | asc  | {R1.id}   |
      | descending | desc | {R3.id}   |

  # ------------------------------------------------------------------ GET /tier1/v2/user (SIMPL-23296)

  @AC_SIMPL-23296_AC1
  Scenario: An applicant logged in with Keycloak reads its basic user data
    When "applicant1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "applicant1"
    And the response field "firstName" is "Applicant1"
    And the response field "lastName" is "Test"
    And the response field "email" is "{EMAIL:applicant1}"
    And the response list "roles" contains the value "APPLICANT"
    And the response field "authProvider" is "SIMPL_AUTH"

  @AC_SIMPL-23296_AC1
  Scenario: An applicant logged in with eIDAS reads its basic user data with the eIDAS provider
    When "eidas1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "eidas1"
    And the response field "firstName" is present
    And the response field "lastName" is present
    And the response field "email" is present
    And the response list "roles" contains the value "APPLICANT"
    And the response field "authProvider" is "EIDAS"

  @AC_SIMPL-23296_AC2 @D26 @negative
  Scenario: Reading the user data without a token answers 401
    When a caller without a token sends GET "/tier1/v2/user" on the applicant prefix
    Then the gateway refuses the call with status 401
