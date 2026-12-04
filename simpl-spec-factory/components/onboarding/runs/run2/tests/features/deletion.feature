Feature: Deleting onboarding requests and applicant accounts
  The APPLICANT deletes its open requests, the NOTARY deletes final ones, and
  DELETE /tier1/v2/user removes an applicant's open requests and account in the
  background (SIMPL-31514, SIMPL-31515, SIMPL-23296, SIMPL-24269, SIMPL-10115, D13).

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ NOTARY

  @AC_SIMPL-31514_AC1 @D13
  Scenario: The NOTARY deletes an APPROVED request with its comments and documents
    Given "applicant1" has an onboarding request in status "APPROVED"
    And the participant id of the onboarding request is kept
    When "notary1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response status is 204
    And the onboarding request no longer exists
    And "applicant1" owns no onboarding request with the organisation name "{ORG}"
    And the Identity Provider received no participant deletion for the onboarding request

  @AC_SIMPL-31514_AC2 @D13
  Scenario: The NOTARY deletes a REJECTED request with its documents
    Given "applicant1" has an onboarding request in status "REJECTED"
    When "notary1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response status is 204
    And the onboarding request no longer exists

  @AC_SIMPL-31514_AC3 @D13 @D7 @negative
  Scenario Outline: The NOTARY cannot delete a request that is not final (D13)
    Given "applicant1" has an onboarding request in status "<status>"
    When "notary1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request still exists

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |

  @AC_SIMPL-31514_AC4 @D5 @negative
  Scenario: The NOTARY deleting an unknown request gets 404
    When "notary1" sends DELETE "/v1/onboardingRequests/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  @AC_SIMPL-31514_AC5 @AC_SIMPL-31515_AC6 @D26 @OWASP-02 @negative
  Scenario Outline: A user without NOTARY or APPLICANT cannot delete a request
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "<user>" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "accessDenied" with status 403
    And the onboarding request still exists

    Examples:
      | user     |
      | manager1 |
      | other1   |

  @AC_SIMPL-31514_AC6 @AC_SIMPL-31515_AC7 @D5 @negative
  Scenario: Deleting a request without a token answers 401
    When an anonymous client sends DELETE "/v1/onboardingRequests/{UUID}"
    Then the response is a problem "authenticationRequired" with status 401

  # ------------------------------------------------------------------ APPLICANT

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The APPLICANT deletes its own open request (D13)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response status is 204
    And the onboarding request no longer exists

    Examples:
      | status      |
      | IN_PROGRESS |
      | EVALUATING  |
      | IN_REVIEW   |

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D13 @negative
  Scenario Outline: The APPLICANT cannot delete a final request (D13)
    Given "applicant1" has an onboarding request in status "<status>"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "invalidState" with status 409
    And the onboarding request still exists

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31515_AC4 @D6 @OWASP-02 @negative
  Scenario: The APPLICANT deleting another applicant's request gets 404 and nothing is deleted (D6 replaces 403)
    Given "applicant1" has an onboarding request in status "IN_PROGRESS"
    When "applicant2" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response is a problem "resourceNotFound" with status 404
    And the onboarding request still exists

  @AC_SIMPL-31515_AC5 @D5 @negative
  Scenario: The APPLICANT deleting an unknown request gets 404
    When "applicant1" sends DELETE "/v1/onboardingRequests/{UNKNOWN}"
    Then the response is a problem "resourceNotFound" with status 404

  # ------------------------------------------------------------------ the applicant's own account

  @AC_SIMPL-23296_AC1 @D26
  Scenario: The APPLICANT reads its basic user information
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "username" is "{USERNAME:applicant1}"
    And the response field "email" is "{EMAIL:applicant1}" ignoring case
    And the response field "firstName" is present
    And the response field "lastName" is present
    And the response field "authProvider" is "SIMPL_AUTH"
    And the response list "roles" contains the value "APPLICANT"

  @AC_SIMPL-23296_AC1 @D24
  Scenario: An applicant logged in with eIDAS sees the authentication provider EIDAS
    Given the onboarding procedure template for "INFRASTRUCTURE_PROVIDER" has the standard configuration
    And "eidas1" has created an onboarding request for "INFRASTRUCTURE_PROVIDER"
    When "eidas1" sends GET "/tier1/v2/user"
    Then the response status is 200
    And the response field "authProvider" is "EIDAS"

  @AC_SIMPL-23296_AC2 @D5 @negative
  Scenario: Reading the user information without a token answers 401
    When an anonymous client sends GET "/tier1/v2/user"
    Then the response is a problem "authenticationRequired" with status 401

  @D13 @AC_SIMPL-24269_AC2 @throwaway
  Scenario: DELETE /user removes the open requests and the account; final requests stay (D13)
    Given a fresh user without any role
    And "{VAR:fresh}" has an onboarding request "open" in status "IN_PROGRESS"
    And "{VAR:fresh}" has an onboarding request "done" in status "APPROVED"
    When "{VAR:fresh}" sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And the onboarding request "open" no longer exists within 90 seconds
    And the onboarding request "done" still exists
    And "{VAR:fresh}" can no longer log in within 90 seconds

  @D13 @D26 @negative
  Scenario: DELETE /user without the APPLICANT role answers 403 (D26)
    When "notary1" sends DELETE "/tier1/v2/user"
    Then the response is a problem "accessDenied" with status 403
    And "notary1" can still log in

  # ------------------------------------------------------------------ retention job

  @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @AC_SIMPL-24269_AC1 @D13 @wip
  Scenario: The retention job deletes REJECTED requests after the retention period; the account stays while other requests are open (D13)
    # The build profile keeps ONBOARDING_RETENTION_PERIOD at P30D, so this cannot be
    # observed in a normal run. It runs against a stack with a short retention period.
    Given "applicant1" has an onboarding request "kept" in status "IN_PROGRESS"
    And "applicant1" has an onboarding request "old" in status "REJECTED"
    Then the onboarding request "old" no longer exists within 90 seconds
    And the onboarding request "kept" still exists
    And "applicant1" can still log in

  @AC_SIMPL-24269_AC2 @D13 @wip @throwaway
  Scenario: The retention job deletes the account when the applicant has no other open request (D13)
    Given a fresh user without any role
    And "{VAR:fresh}" has an onboarding request "old" in status "REJECTED"
    Then the onboarding request "old" no longer exists within 90 seconds
    And "{VAR:fresh}" can no longer log in within 90 seconds
