Feature: Identity attributes of an onboarding request
  The NOTARY reads and replaces the identity attributes of a request in IN_REVIEW;
  the codes must exist at the Security Attributes Provider (D17).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-7929_AC1 @D17
  Scenario: A request starts with the identity attributes of its template
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" reads the identity attributes of "R1"
    Then the response status is 200
    And the response list "." has an item with "code" "{CODE1}"

  @AC_SIMPL-7929_AC2 @AC_SIMPL-7929_AC3 @D17
  Scenario: The NOTARY replaces the identity attributes in IN_REVIEW
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sets the identity attributes of "R1" to "{CODE2}"
    Then the response status is 204
    And "R1" has the identity attributes "{CODE2}"

  @AC_SIMPL-7929_AC4 @D17
  Scenario: An empty list removes every identity attribute
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sets the identity attributes of "R1" to ""
    Then the response status is 204
    And "R1" has the identity attributes ""

  @AC_SIMPL-7929_AC5 @D17 @D5 @negative @BLG-req-valid
  Scenario: A code unknown to the Security Attributes Provider answers 400 and keeps the old list
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sets the identity attributes of "R1" to "{CODE2}, NO_SUCH_CODE_{RID}"
    Then the response is a problem "invalidInput" with status 400
    And "R1" has the identity attributes "{CODE1}"

  @D16 @negative @NFR-04
  Scenario: More than 100 identity attributes answer 400
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sets 101 identity attributes on "R1"
    Then the response is a problem "invalidInput" with status 400
    And "R1" has the identity attributes "{CODE1}"

  @D17 @D7 @negative
  Scenario Outline: Identity attributes cannot change outside IN_REVIEW: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sets the identity attributes of "R1" to "{CODE2}"
    Then the response is a problem "invalidState" with status 409
    And "R1" has the identity attributes "{CODE1}"

    Examples:
      | status      |
      | IN_PROGRESS |
      | APPROVED    |
      | REJECTED    |

  @D5 @negative
  Scenario Outline: Identity attributes of an unknown request answer 404: <method>
    When "notary1" sends <method> "/v1/onboardingRequests/{UUID}/identityAttributes" with the body
      """
      [{"code": "{CODE1}"}]
      """
    Then the response is a problem "resourceNotFound" with status 404

    Examples:
      | method |
      | GET    |
      | PUT    |

  @D17 @E6
  Scenario: Approval assigns the selected identity attributes to the participant
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    And "notary1" sets the identity attributes of "R1" to "{CODE2}"
    When "notary1" approves "R1"
    Then the response status is 200
    And the Security Attributes Provider received the identity attribute "{CODE2}" for "R1"
