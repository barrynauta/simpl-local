Feature: Deleting onboarding requests
  DELETE /v1/onboardingRequests/{id} (SIMPL-31514, SIMPL-31515, D13). The NOTARY deletes APPROVED or REJECTED
  requests; the applicant deletes its own requests in IN_PROGRESS, EVALUATING or IN_REVIEW. Any other status
  answers 409. Deleting never touches the participant in the Identity Provider. A deleted request is proven
  gone through the list, compared client-side.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ the NOTARY (SIMPL-31514)

  @AC_SIMPL-31514_AC1 @D13 @D17
  Scenario: The NOTARY deletes an approved request and the participant stays in the Identity Provider
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And I mark the stub journal
    When "notary1" deletes "R1"
    Then the response status is 204
    And the request list of notary1 has no request with the organisation "{ORG:R1}"
    And the request list of applicant1 has no request with the organisation "{ORG:R1}"
    And the Identity Provider received 0 participant deletion calls since the mark

  @AC_SIMPL-31514_AC2 @D13
  Scenario: The NOTARY deletes a rejected request
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    When "notary1" deletes "R1"
    Then the response status is 204
    And the request list of notary1 has no request with the organisation "{ORG:R1}"

  @AC_SIMPL-31514_AC1 @D13
  Scenario: Deleting a request also removes its documents and comments, so the organisation name is free again
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has added the comment "Note {RID}" to "R1"
    And "notary1" has rejected "R1" with the cause "Incomplete {RID}"
    When "notary1" deletes "R1"
    Then the response status is 204
    When "applicant1" creates an onboarding request "R2" for the organisation "{ORG:R1}"
    Then the response status is 201
    And the response list "comments" is empty
    And the response list "documents" has no item with "hasContent" "true"

  @AC_SIMPL-31514_AC3 @D13 @negative
  Scenario Outline: The NOTARY cannot delete a request in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" deletes "R1"
    Then the response is a problem "invalidState" with status 409
    And the request list of notary1 has 1 requests with the organisation "{ORG:R1}"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |

  @AC_SIMPL-31514_AC4 @D5 @negative
  Scenario: The NOTARY deletes an unknown request and gets 404
    When "notary1" sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-31514_AC5 @D13 @D26 @SEC-05 @negative
  Scenario Outline: <user>, without the NOTARY role, cannot delete an approved request
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "<user>" deletes "R1"
    Then the response status is 403
    And the request list of notary1 has 1 requests with the organisation "{ORG:R1}"

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @AC_SIMPL-31514_AC6 @AC_SIMPL-31515_AC7 @D26 @negative
  Scenario: A caller without a token cannot delete a request
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    When a caller without a token sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the gateway refuses the call with status 401
    And the request list of notary1 has 1 requests with the organisation "{ORG:R1}"

  # ------------------------------------------------------------------ the applicant (SIMPL-31515)

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The applicant deletes its own request in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" deletes "R1"
    Then the response status is 204
    And the request list of applicant1 has no request with the organisation "{ORG:R1}"
    And the request list of notary1 has no request with the organisation "{ORG:R1}"
    And the token of applicant1 can still be fetched

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |

  @AC_SIMPL-31515_AC1 @D13
  Scenario: The applicant deletes a request with an uploaded document and a comment
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded the document "Statutes" of "R1"
    And "applicant1" has added the comment "Before deletion {RID}" to "R1"
    When "applicant1" deletes "R1"
    Then the response status is 204
    And the request list of applicant1 has no request with the organisation "{ORG:R1}"

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D13 @negative
  Scenario Outline: The applicant cannot delete its own request in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" deletes "R1"
    Then the response is a problem "invalidState" with status 409
    And the request list of applicant1 has 1 requests with the organisation "{ORG:R1}"

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31515_AC4 @D6 @OWASP-02 @negative
  Scenario: The applicant cannot delete someone else's request and gets 404
    # SIMPL-31515/AC4 says 403; D6 replaces it with 404 so that existence is never revealed.
    Given "applicant2" has an onboarding request "R1"
    When "applicant1" deletes "R1"
    Then the response is a problem "resourceNotFound" with status 404
    And the request list of applicant2 has 1 requests with the organisation "{ORG:R1}"

  @AC_SIMPL-31515_AC5 @D6 @negative
  Scenario: The applicant deletes an unknown request and gets 404
    When "applicant1" sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-31515_AC6 @D13 @D26 @negative
  Scenario: A user without the APPLICANT role cannot delete an open request
    Given "applicant1" has an onboarding request "R1"
    When "other1" deletes "R1"
    Then the response status is 403
    And the request list of applicant1 has 1 requests with the organisation "{ORG:R1}"
