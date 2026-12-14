Feature: Identity attributes of a request, and additional documents the NOTARY requests
  At creation the request copies the template's identity attributes (standard template: ONB_TEST_ALPHA).
  The NOTARY replaces them with PUT in any non-final status; every code must exist in the Security
  Attributes Provider catalogue (stub codes ONB_TEST_ALPHA to ONB_TEST_DELTA), else 400 (D17 as settled).
  The NOTARY may request an additional document only in IN_REVIEW; the new slot is mandatory and empty and
  the status does not change (D10). An unknown MIME type id answers 400 (D11).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ identity attributes (SIMPL-7929)

  @AC_SIMPL-7929_AC1 @D17
  Scenario: Before any change the request has the identity attributes of its template
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response status is 200
    And the response list "" holds exactly the values "ONB_TEST_ALPHA" in the field "code"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17 @D29
  Scenario: The NOTARY replaces the identity attributes; only the codes sent stay linked
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "ONB_TEST_BETA"}, {"code": "ONB_TEST_GAMMA"}]
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response status is 200
    And the response list "" holds exactly the values "ONB_TEST_BETA, ONB_TEST_GAMMA" in the field "code"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: An empty list unlinks every identity attribute
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      []
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response status is 200
    And the response list "" is empty

  @AC_SIMPL-7929_AC5 @D17 @D4 @negative
  Scenario: A code the dataspace does not know answers 400 and the stored codes stay
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "ONB_TEST_BETA"}, {"code": "UNKNOWN_{RID}"}]
      """
    Then the response is a problem "invalidInput" with status 400
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" holds exactly the values "ONB_TEST_ALPHA" in the field "code"

  @AC_SIMPL-7929_AC6 @D26 @E2 @OWASP-02 @negative
  Scenario Outline: <user> without the NOTARY role cannot change the identity attributes of a request
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "<user>" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "ONB_TEST_DELTA"}]
      """
    Then the gateway refuses the call with status 403
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" holds exactly the values "ONB_TEST_ALPHA" in the field "code"

    Examples:
      | user       |
      | applicant1 |
      | manager1   |
      | other1     |

  @D17
  Scenario Outline: The NOTARY may change the identity attributes of a request in <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with the body
      """
      [{"code": "ONB_TEST_DELTA"}]
      """
    Then the response status is 204
    When "notary1" sends GET "/v1/onboardingRequests/{R1.id}/identityAttributes"
    Then the response list "" holds exactly the values "ONB_TEST_DELTA" in the field "code"

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |

  @D17 @D5 @negative
  Scenario: Identity attributes of an unknown request answer 404
    When "notary1" sends PUT "/v1/onboardingRequests/{UUID}/identityAttributes" with the body
      """
      [{"code": "ONB_TEST_BETA"}]
      """
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ additional documents (D10, D11)

  @D10 @D7
  Scenario: The NOTARY requests an additional document; the applicant adds it after a revision and submits again
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Bank statement {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response status is 200
    And the request "R1" has the status "IN_REVIEW"
    And the request "R1" has 3 documents
    And the document "Bank statement {RID}" of "R1" has no content
    When "notary1" requests a revision of "R1"
    And "applicant1" uploads "pdf" as the document "Bank statement {RID}" of "R1"
    Then the response status is 200
    And the document "Bank statement {RID}" of "R1" has content
    When "applicant1" submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"

  @D10 @D9 @negative
  Scenario: A requested document that is still empty blocks the next submit
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" has requested an additional document "Bank statement {RID}" on "R1"
    And "notary1" has requested a revision of "R1"
    When "applicant1" submits "R1"
    Then the response is a problem "preconditionNotMet" with status 400
    And the problem detail contains "Missing mandatory documents"
    And the request "R1" has the status "IN_PROGRESS"

  @D10 @negative
  Scenario Outline: Requesting an additional document on a request in <status> answers 409
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Too late {RID}", "mimeType": {"id": "{MIME:application/pdf}"}}
      """
    Then the response is a problem "invalidState" with status 409
    And the problem detail contains "Operation not permitted"
    And the request "R1" has 2 documents

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |

  @D11 @D5 @negative
  Scenario: Requesting an additional document with an unknown MIME type id answers 400
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sends POST "/v1/onboardingRequests/{R1.id}/documents" with the body
      """
      {"description": "Unknown type {RID}", "mimeType": {"id": "{UUID}"}}
      """
    Then the response is a problem "invalidInput" with status 400
    And the request "R1" has 2 documents
