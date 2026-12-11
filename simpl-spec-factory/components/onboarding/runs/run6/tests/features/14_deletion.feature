@deletion
Feature: Deleting onboarding requests and applicant accounts

  The owner deletes a request that is not final; the NOTARY deletes a final one (D13). The participant in
  the Identity Provider is never touched. DELETE /user marks the account; a job removes it within a minute.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The owner deletes their request in status <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    And "applicant1" has added the comment "Bye {RID}" to "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists
    And the request list of "notary1" has no request with the organisation "{R1.organization}"

    Examples:
      | status      |
      | IN_PROGRESS |

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The owner deletes their request in status <status> (no comment possible there)
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists

    Examples:
      | status     |
      | IN_REVIEW  |
      | EVALUATING |

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D13 @negative
  Scenario Outline: The owner cannot delete a final request: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "conflict" with status 409
    And the request "R1" still exists

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31514_AC1 @D13
  Scenario: The NOTARY deletes an approved request; the participant is not touched
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    And I mark the stub journal
    When "notary1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists
    And the identity provider was not asked to delete any participant

  @AC_SIMPL-31514_AC2 @D13
  Scenario: The NOTARY deletes a rejected request
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    When "notary1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the request "R1" no longer exists

  @AC_SIMPL-31514_AC3 @D13 @negative
  Scenario Outline: The NOTARY cannot delete a request that is not final: <status>
    Given "applicant1" has an onboarding request "R1" in status "<status>"
    When "notary1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response is a problem "conflict" with status 409
    And the request "R1" still exists

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31514_AC4 @D5 @negative
  Scenario: The NOTARY deleting an unknown request gets 404
    When "notary1" sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "notFound" with status 404

  @D13
  Scenario: A late validator answer for a deleted request is discarded
    Given the validation service answers "SUCCESS" for "slow" after 5000 ms
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "slow"}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    And "applicant1" has submitted "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And 7 seconds have passed
    And the request "R1" no longer exists

  @D13
  Scenario: An applicant deletes their account; open requests go, final ones stay, the account is removed
    Given a throw-away applicant account "NEW"
    And "{NEW}" has an onboarding request "OPEN"
    And "{NEW}" has an onboarding request "DONE" in status "APPROVED"
    When "{NEW}" sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And the account "NEW" is removed from the identity store within the account deletion wait
    And the request "OPEN" no longer exists
    And the request "DONE" still exists

  @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @AC_SIMPL-24269_AC1 @AC_SIMPL-24269_AC2 @D13 @wip
  Scenario: The retention job deletes old rejected requests and, when nothing else is left, the account
    # Needs a retention period of seconds in the test stack; the build profile names no override (COVERAGE.md).
    Given a throw-away applicant account "NEW"
    And "{NEW}" has an onboarding request "R1" in status "REJECTED"
    When the retention period has passed
    Then the request "R1" no longer exists
    And the account "NEW" is removed from the identity store within the account deletion wait
