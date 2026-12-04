Feature: Reading and searching onboarding requests
  GET /v1/onboardingRequests/{id} and GET /v1/onboardingRequests (D6, D16, D34, D64,
  D35, D57). An APPLICANT sees only its own requests; a request that is not its own
  answers 404 (D6).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-5236_AC1 @D6
  Scenario: The APPLICANT reads its own onboarding request
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    And the response field "id" is "{REQ}"
    And the response field "organization" is "{ORG}"
    And the response field "status.value" is "IN_PROGRESS"
    And the response field "documents" is a non-empty list
    And the response field "lastStatusUpdateTimestamp" is present
    And the response body is a JSON object without the member "password" at any level

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario: Another applicant's request answers 404, not 403 (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant2" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-5236_AC8 @D6 @OWASP-02 @negative
  Scenario: The 404 for another applicant's request has the same detail as for an unknown id (D6)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant2" sends GET "/v1/onboardingRequests/{UNKNOWN}"
    Then the value of the response field "detail" is kept as "unknownDetail"
    When "applicant2" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "resourceNotFound" with status 404
    And the response field "detail" equals the kept value "unknownDetail"

  @AC_SIMPL-5236_AC7 @D26 @OWASP-02 @negative
  Scenario: A user without NOTARY or APPLICANT cannot read requests (D26)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "other1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "accessDenied" with status 403

  @AC_SIMPL-5236_AC7 @D26 @OWASP-02 @negative
  Scenario Outline: A user without NOTARY or APPLICANT cannot change requests (D26)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "other1" sends <method> "<path>"
    Then the response is a problem "accessDenied" with status 403
    And the onboarding request still exists

    Examples:
      | method | path                                 |
      | DELETE | /v1/onboardingRequests/{REQ}         |
      | POST   | /v1/onboardingRequests/{REQ}/submit  |
      | PATCH  | /v1/onboardingRequests/{REQ}         |

  @AC_SIMPL-5236_AC5 @D6
  Scenario: The NOTARY lists the requests of every applicant
    Given "applicant1" has created an onboarding request "a" for "CONSUMER" with the organisation name "Alpha {RID}"
    And "applicant2" has created an onboarding request "b" for "CONSUMER" with the organisation name "Beta {RID}"
    When "notary1" sends GET "/v1/onboardingRequests?organization={RID}"
    Then the response status is 200
    And the response field "content" has 2 items
    And the response list "content" contains an item with "organization" equal to "Alpha {RID}"
    And the response list "content" contains an item with "organization" equal to "Beta {RID}"

  @AC_SIMPL-5236_AC6 @D6 @OWASP-02
  Scenario: The APPLICANT lists only its own requests (D6)
    Given "applicant1" has created an onboarding request "a" for "CONSUMER" with the organisation name "Alpha {RID}"
    And "applicant2" has created an onboarding request "b" for "CONSUMER" with the organisation name "Beta {RID}"
    When "applicant1" sends GET "/v1/onboardingRequests?organization={RID}"
    Then the response status is 200
    And the response field "content" has 1 items
    And the response list "content" contains an item with "organization" equal to "Alpha {RID}"
    And the response list "content" contains no item with "organization" equal to "Beta {RID}"

  @AC_SIMPL-24267_AC1 @D34 @BLG-col-filter
  Scenario: The APPLICANT searches its requests by a part of the organisation name, ignoring case
    Given "applicant1" has created an onboarding request "a" for "CONSUMER" with the organisation name "Northwind Traders {RID}"
    And "applicant1" has created an onboarding request "b" for "CONSUMER" with the organisation name "Contoso {RID}"
    When "applicant1" sends GET "/v1/onboardingRequests?organization=WIND TRADERS {RID}"
    Then the response status is 200
    And the response field "content" has 1 items
    And the response list "content" contains an item with "organization" equal to "Northwind Traders {RID}"

  @AC_SIMPL-24267_AC2 @D34 @BLG-col-filter
  Scenario: The NOTARY searches requests by a part of the organisation name, ignoring case
    Given "applicant1" has created an onboarding request "a" for "CONSUMER" with the organisation name "Fabrikam {RID}"
    And "applicant2" has created an onboarding request "b" for "CONSUMER" with the organisation name "fabrikam east {RID}"
    When "notary1" sends GET "/v1/onboardingRequests?organization=FABRIKAM"
    Then the response status is 200
    When "notary1" sends GET "/v1/onboardingRequests?organization=fabRIKam&size=100&email={EMAIL:applicant2}"
    Then the response status is 200
    And the response list "content" contains an item with "organization" equal to "fabrikam east {RID}"
    And the response list "content" contains no item with "organization" equal to "Fabrikam {RID}"

  @D34 @BLG-col-filter
  Scenario: The e-mail filter is a case-insensitive substring and the status filter is exact (D34)
    Given "applicant1" has created an onboarding request "a" for "CONSUMER" with the organisation name "Gamma {RID}"
    And "applicant1" has an onboarding request "b" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests?organization={RID}&status=IN_REVIEW"
    Then the response status is 200
    And every item of the response list "content" has "status.value" equal to "IN_REVIEW"
    And the response field "content" has 1 items
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with body:
      """
      {"organization": "Delta {RID}", "contactEmail": "contact-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    When "notary1" sends GET "/v1/onboardingRequests?organization={RID}&email={UPPER:{EMAILLOCAL:applicant1}}"
    Then the response field "content" has 3 items
    When "notary1" sends GET "/v1/onboardingRequests?organization={RID}&email=contact-{RID}"
    Then the response field "content" has 0 items

  @D34 @D16 @D5 @negative
  Scenario: A status filter outside the five values answers 400 (D5 step 6)
    When "notary1" sends GET "/v1/onboardingRequests?status=SOMETHING"
    Then the response is a problem "invalidInput" with status 400

  @AC_SIMPL-31472_AC1 @D14
  Scenario Outline: The contact e-mail is part of the request for the NOTARY and the APPLICANT
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "<user>" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    And the response field "contactEmail" is "contact-{RID}@example.org"

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-31473_AC1 @D14
  Scenario Outline: The contact e-mail is part of each request in the list
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "<user>" sends GET "/v1/onboardingRequests?organization={RID}"
    Then the response status is 200
    And every item of the response list "content" has "contactEmail" equal to "contact-{RID}@example.org"

    Examples:
      | user       |
      | notary1    |
      | applicant1 |

  @AC_SIMPL-19809_AC1 @D21
  Scenario: The APPLICANT reads the application instructions of its request
    Given the onboarding procedure template for "CONSUMER" has the application instructions "Bring your VAT number {RID}"
    And "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is "Bring your VAT number {RID}"

  @AC_SIMPL-19809_AC2 @D21 @D57
  Scenario: Without application instructions the field is absent
    Given the onboarding procedure template for "CONSUMER" has no application instructions
    And "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    And the response field "onboardingTemplate.applicationInstructions" is absent

  @D35 @OWA-API3
  Scenario: The request does not show who decided it (D35)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response status is 200
    And the response body is a JSON object without the member "approvedBy" at any level
    And the response body is a JSON object without the member "decidedBy" at any level
    And the response field "lastStatusUpdateTimestamp" is present

  @AC_SIMPL-6273_AC2 @D7
  Scenario: The timestamp of the latest state change moves with each state change (D7)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the value of the response field "lastStatusUpdateTimestamp" is kept as "before"
    And 2 seconds have passed
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then the response status is 200
    And the onboarding request status becomes "IN_REVIEW"
    When "applicant1" sends GET "/v1/onboardingRequests/{REQ}"
    Then the response field "lastStatusUpdateTimestamp" differs from the kept value "before"
