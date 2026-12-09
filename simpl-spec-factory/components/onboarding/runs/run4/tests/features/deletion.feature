Feature: Deleting onboarding requests and applicant accounts
  The owner applicant deletes an open request, the NOTARY a decided one (D13, SIMPL-31514, SIMPL-31515). Both delete
  the documents, comments and rule executions. The participant at the Identity Provider is never touched.

  @AC_SIMPL-31514_AC1 @D13 @D17
  Scenario: The NOTARY deletes an approved request; the participant stays at the Identity Provider
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And notary1 reads request "R1"
    And I remember the response field "participantId" as "PID"
    When notary1 deletes request "R1"
    Then the response status is 204
    And request "R1" no longer exists
    And the Identity Provider received no deletion of participant "{PID}"
    When applicant1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is 404

  @AC_SIMPL-31514_AC2 @D13
  Scenario: The NOTARY deletes a rejected request with its documents and comments
    Given applicant1 has an onboarding request "R1"
    And applicant1 has added the comment "before review {RID}" to request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    And request "R1" has been submitted and is IN_REVIEW
    And notary1 rejects request "R1" with cause "No {RID}"
    When notary1 deletes request "R1"
    Then the response status is 204
    And request "R1" no longer exists
    When notary1 sends GET "/v1/onboardingRequests/{R1}/documents/{R1.A}"
    Then the response status is 404

  @AC_SIMPL-31514_AC3 @D13 @negative
  Scenario Outline: The NOTARY cannot delete a request that is not decided
    Given applicant1 has an onboarding request "R1" in status <status>
    When notary1 deletes request "R1"
    Then the response status is 409
    And the response is a Simpl problem
    And request "R1" still exists

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31514_AC4 @D5 @negative
  Scenario: The NOTARY deleting an unknown request gets 404
    When notary1 sends DELETE "/v1/onboardingRequests/{UNKNOWN}"
    Then the response status is 404
    And the response is a problem of type "notFound"

  @AC_SIMPL-31515_AC1 @D13
  Scenario Outline: The owner applicant deletes an open request
    Given applicant1 has an onboarding request "R1" in status <status>
    When applicant1 deletes request "R1"
    Then the response status is 204
    And request "R1" no longer exists
    And the request list of applicant1 does not include request "R1"

    Examples:
      | status      |
      | IN_PROGRESS |
      | IN_REVIEW   |

  @AC_SIMPL-31515_AC1 @D13
  Scenario: The owner applicant deletes a request during its evaluation; late results are dropped
    Given the flow template is prepared with rules:
      | name | type                   | document | validator    |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | slow-success |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" has status EVALUATING
    When applicant1 deletes request "R1"
    Then the response status is 204
    When 8 seconds pass
    Then request "R1" no longer exists

  @AC_SIMPL-31515_AC2 @AC_SIMPL-31515_AC3 @D13 @negative
  Scenario Outline: The owner applicant cannot delete a decided request
    Given applicant1 has an onboarding request "R1" in status <status>
    When applicant1 deletes request "R1"
    Then the response status is 409
    And the response is a Simpl problem
    And request "R1" still exists

    Examples:
      | status   |
      | APPROVED |
      | REJECTED |

  @AC_SIMPL-31515_AC4 @D6 @OWASP-02 @negative
  Scenario: An applicant deleting a foreign request gets 404 and nothing is deleted
    Given applicant1 has an onboarding request "R1"
    When applicant2 deletes request "R1"
    Then the response status is 404
    And request "R1" still exists

  @AC_SIMPL-31515_AC5 @D6 @negative
  Scenario: An applicant deleting an unknown request gets 404
    When applicant1 sends DELETE "/v1/onboardingRequests/{UNKNOWN}"
    Then the response status is 404

  @D13 @wip
  Scenario: An applicant deletes their account; open requests go, decided ones stay
    # Not runnable here: DELETE /tier1/v2/user deletes the Keycloak account of a fixed test user, and the tests may not
    # recreate users through the Keycloak admin API. Question in COVERAGE.md.
    Given the component fails internally because no disposable applicant account exists
    When newuser2 sends DELETE "/tier1/v2/user"
    Then the response status is 204

  @AC_SIMPL-10115_AC1 @AC_SIMPL-10115_AC2 @AC_SIMPL-24269_AC1 @AC_SIMPL-24269_AC2 @D13 @wip
  Scenario: The retention job deletes rejected requests after the retention period, and the account when nothing else is open
    # Not runnable: the retention period (default 30 days) and the job interval have no short test value in the
    # build profile, and the account deletion would remove a fixed test user. Question in COVERAGE.md.
    Given the component fails internally because the retention period cannot be shortened
    Then request "R1" no longer exists

  @AC_SIMPL-10115_AC3 @AC_SIMPL-10115_AC4 @wip
  Scenario: The retention job runs once in a cluster and logs an ERROR when it fails
    # Not runnable: needs two backend instances and a forced job failure; the build profile offers neither.
    Given the component fails internally during the retention job
    Then a business log "retention_failed" is written for request "R1"
