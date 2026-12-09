@requests
Feature: Reading and searching onboarding requests
  The NOTARY reaches every request; an APPLICANT reaches only its own, and gets 404 for
  any other id so existence is never revealed (D6). Filters on organisation and applicant
  e-mail are case-insensitive substrings (D34).

  Background:
    Given a fresh onboarding procedure template "T" for "CONSUMER"

  @AC_SIMPL-5236_AC1 @AC_SIMPL-31472_AC1 @D6
  Scenario: An applicant reads its own request with the contact email
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response content type is "application/json"
    And the response field "id" is "{R1.id}"
    And the response field "organization" is "{R1.organization}"
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "status.label" is "In progress"
    And the onboarding request in the response has only published request fields

  @AC_SIMPL-31472_AC1 @D6
  Scenario: The NOTARY reads any request with its contact email
    Given applicant2 has an onboarding request "R1"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the response field "contactEmail" is "contact-{RID}@example.org"
    And the response field "applicant.username" is "applicant2"

  @AC_SIMPL-5236_AC5 @AC_SIMPL-31473_AC1 @D6
  Scenario: The NOTARY lists the requests of every applicant with their contact emails
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    When notary1 sends GET "/v1/onboardingRequests?organization=Org {RID}&size=100"
    Then the response status is 200
    And the response field "content" has 2 items
    And the response list "content" has an item with "id" equal to "{R1.id}"
    And the response list "content" has an item with "id" equal to "{R2.id}"
    And every item of the response list "content" has "contactEmail" equal to "contact-{RID}@example.org"
    And the response field "page.totalElements" is "2"

  @AC_SIMPL-5236_AC6 @AC_SIMPL-31473_AC1 @D6 @OWASP-02
  Scenario: An applicant lists only its own requests
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    When applicant1 sends GET "/v1/onboardingRequests?size=100"
    Then the response status is 200
    And the response list "content" has an item with "id" equal to "{R1.id}"
    And the response list "content" has no item with "id" equal to "{R2.id}"
    And every item of the response list "content" has "applicant.username" equal to "applicant1"
    And every item of the response list "content" has the field "contactEmail"

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario Outline: An applicant gets 404 on another applicant's request, the same as for an unknown id (no body)
    Given applicant2 has an onboarding request "R2"
    And applicant1 sends <method> "/v1/onboardingRequests/{uuid}<suffix>"
    And the response is a problem "resourceNotFound" with status 404
    And I save the response field "detail" as "UNKNOWN_DETAIL"
    When applicant1 sends <method> "/v1/onboardingRequests/{R2.id}<suffix>"
    Then the response is a problem "resourceNotFound" with status 404
    And the response field "detail" is "{UNKNOWN_DETAIL}"
    And the request "R2" has status "IN_PROGRESS"

    Examples:
      | method | suffix  |
      | GET    |         |
      | POST   | /submit |

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario Outline: An applicant gets 404 on another applicant's request, the same as for an unknown id (with body)
    Given applicant2 has an onboarding request "R2"
    And applicant1 sends <method> "/v1/onboardingRequests/{uuid}<suffix>" with body
      """
      <body>
      """
    And the response is a problem "resourceNotFound" with status 404
    And I save the response field "detail" as "UNKNOWN_DETAIL"
    When applicant1 sends <method> "/v1/onboardingRequests/{R2.id}<suffix>" with body
      """
      <body>
      """
    Then the response is a problem "resourceNotFound" with status 404
    And the response field "detail" is "{UNKNOWN_DETAIL}"
    And the request "R2" has no value in the field "credentialId"
    And notary1 sends GET "/v1/onboardingRequests/{R2.id}"
    And the response field "comments" has 0 items

    Examples:
      | method | suffix    | body                                                                                    |
      | PATCH  |           | {"credentialId": "9FvjuDGGgAH4x1zuidbp8DqeU3VeE3BfMi1MhV6hczJqtskKmwDJFUB1Zn4ihAY8QN"} |
      | POST   | /comments | {"content": "Not mine {RID}"}                                                           |

  @AC_SIMPL-5236_AC8 @AC_SIMPL-31515_AC4 @D6 @OWASP-02 @negative
  Scenario: An applicant cannot delete another applicant's request
    Given applicant2 has an onboarding request "R2"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R2.id}"
    Then the response is a problem "resourceNotFound" with status 404
    And the request "R2" still exists

  @AC_SIMPL-5236_AC7 @D5 @D26 @OWASP-02 @negative
  Scenario Outline: A user with neither the NOTARY nor the APPLICANT role is refused on the request endpoints
    Given applicant1 has an onboarding request "R1"
    When other1 sends <method> "/v1/onboardingRequests<path>"
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" has status "IN_PROGRESS"

    Examples:
      | method | path            |
      | GET    |                 |
      | GET    | /{R1.id}        |
      | DELETE | /{R1.id}        |
      | POST   | /{R1.id}/submit |

  @AC_SIMPL-5236_AC7 @D5 @D26 @OWASP-02 @negative
  Scenario: A user with neither role cannot update a request
    Given applicant1 has an onboarding request "R1"
    When other1 sends PATCH "/v1/onboardingRequests/{R1.id}" with body
      """
      {"expirationTimeframe": 5}
      """
    Then the response is a problem "accessDenied" with status 403
    And the request "R1" field "expirationTimeframe" is "10"

  @AC_SIMPL-5236_AC7 @D26 @negative
  Scenario: The onboarding template manager cannot read requests
    Given applicant1 has an onboarding request "R1"
    When manager1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "accessDenied" with status 403

  @D6 @D5 @negative
  Scenario: The NOTARY gets 404 for an unknown request id
    When notary1 sends GET "/v1/onboardingRequests/{uuid}"
    Then the response is a problem "resourceNotFound" with status 404

  @D5 @negative
  Scenario: A request id that is not a UUID answers 400
    When notary1 sends GET "/v1/onboardingRequests/not-a-uuid"
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-24267_AC1 @D34 @D6
  Scenario: An applicant searches its own requests by organisation name, ignoring case, as a substring
    Given applicant1 has an onboarding request "R1" with organisation "Org {RID} Alpha Corp"
    And applicant1 has an onboarding request "R2" with organisation "Org {RID} Beta Corp"
    And applicant2 has an onboarding request "R3" with organisation "Org {RID} Alpha Other"
    When applicant1 sends GET "/v1/onboardingRequests?organization=ORG {RID} ALPHA&size=100"
    Then the response status is 200
    And the response field "content" has 1 items
    And the response list "content" has an item with "id" equal to "{R1.id}"

  @AC_SIMPL-24267_AC2 @D34
  Scenario: The NOTARY searches every request by organisation name, ignoring case, as a substring
    Given applicant1 has an onboarding request "R1" with organisation "Org {RID} Alpha Corp"
    And applicant1 has an onboarding request "R2" with organisation "Org {RID} Beta Corp"
    And applicant2 has an onboarding request "R3" with organisation "Org {RID} Alpha Other"
    When notary1 sends GET "/v1/onboardingRequests?organization=alpha&size=100"
    Then the response status is 200
    And the response list "content" has an item with "id" equal to "{R1.id}"
    And the response list "content" has an item with "id" equal to "{R3.id}"
    And the response list "content" has no item with "id" equal to "{R2.id}"

  @D34
  Scenario: The NOTARY filters by applicant email, ignoring case, as a substring
    Given applicant1 has an onboarding request "R1"
    And applicant2 has an onboarding request "R2"
    # an upper-case part of the e-mail: tests both 'ignoring case' and 'substring' (review SR-41)
    And I save the upper-case local part of the applicant e-mail of applicant2 as "A2PART"
    When notary1 sends GET "/v1/onboardingRequests?organization=Org {RID}&email={A2PART}&size=100"
    Then the response status is 200
    And the response field "content" has 1 items
    And the response list "content" has an item with "id" equal to "{R2.id}"

  @D34 @D28
  Scenario: The NOTARY filters by status
    Given applicant1 has an onboarding request "R1"
    And applicant1 has an onboarding request "R2" in status "IN_REVIEW"
    When notary1 sends GET "/v1/onboardingRequests?organization=Org {RID}&status=IN_REVIEW&size=100"
    Then the response status is 200
    And the response field "content" has 1 items
    And the response list "content" has an item with "id" equal to "{R2.id}"
    And every item of the response list "content" has "status.value" equal to "IN_REVIEW"

  @D34 @D5 @negative
  Scenario: A status filter outside the five values answers 400
    When notary1 sends GET "/v1/onboardingRequests?status=PENDING"
    Then the response is a problem "invalidInput" with status 400

  @D64 @D16
  Scenario: A page past the last one answers 200 with an empty list and the real totals
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends GET "/v1/onboardingRequests?organization=Org {RID}&page=7&size=10"
    Then the response status is 200
    And the response field "content" has 0 items
    And the response field "page.totalElements" is "1"
    And the response field "page.totalPages" is "1"

  @D16 @NFR-04 @negative
  Scenario Outline: A page size outside 1 to 100 answers 400
    When notary1 sends GET "/v1/onboardingRequests?size=<size>"
    Then the response is a problem "invalidInput" with status 400

    Examples:
      | size |
      | 0    |
      | 101  |

  @D16
  Scenario: The default page size is 10
    When notary1 sends GET "/v1/onboardingRequests"
    Then the response status is 200
    And the response field "page.size" is "10"
    And the response field "content" has at most 10 items

  @D35 @D34
  Scenario: A decided request shows no field for the user who decided it
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends GET "/v1/onboardingRequests/{R1.id}"
    Then the response status is 200
    And the onboarding request in the response has only published request fields
    And the response field "lastStatusUpdateTimestamp" is present

  @AC_SIMPL-23296_AC1 @E1
  Scenario: An applicant reads its basic user information
    When applicant1 sends GET "/tier1/v2/user"
    Then the response status is 200
    And I save the token claim "email" of applicant1 as "MAIL"
    And I save the token claim "given_name" of applicant1 as "FIRST"
    And I save the token claim "family_name" of applicant1 as "LAST"
    And the response field "email" is "{MAIL}"
    And the response field "firstName" is "{FIRST}"
    And the response field "lastName" is "{LAST}"
    And the response field "authProvider" is "SIMPL_AUTH"
    And the response field "roles" contains "APPLICANT"

  @AC_SIMPL-23296_AC1 @E1
  Scenario: An applicant logged in with eIDAS sees EIDAS as authentication provider
    Given eidas1 has an onboarding request "R1"
    And the token of eidas1 holds the role "APPLICANT"
    When eidas1 sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "authProvider" is "EIDAS"
    And the response field "roles" contains "APPLICANT"

  @AC_SIMPL-23296_AC2 @D26 @OWASP-08 @negative
  Scenario: Reading user information without a token answers 401
    When an anonymous caller sends GET "/tier1/v2/user"
    Then the response is a problem "authenticationRequired" with status 401

  # An unexpected internal error cannot be caused from outside the component; a store
  # outage answers 503, not 500 (D55), and is covered by the store-down scenarios.
  @wip @AC_SIMPL-23296_AC3
  Scenario: An unexpected error while reading user information answers 500
    When applicant1 sends GET "/tier1/v2/user"
    Then the response is a problem "internalError" with status 500
