Feature: Business logs of onboarding requests
  The component writes one JSON line per business event to the main backend's stdout (read through LOGS_CMD).
  Operations as the spec names them, in lower case (D29 build line): onboarding_request_created,
  onboarding_request_status_change, onboarding_request_deleted, applicant_account_deleted (SIMPL-32181,
  SIMPL-31516). The scenarios check values in the parsed JSON line, not the key names.

  @AC_SIMPL-32181_AC1 @D29
  Scenario: Creating a request writes a business log with request, organisation, type, applicant and actor USER
    Given applicant1 has an onboarding request "R1"
    Then a business log "onboarding_request_created" is written for request "R1"
    And that business log contains "Org R1 {RID}"
    And that business log contains "CONSUMER"
    And that business log names the applicant account of applicant1
    And that business log names the actor USER
    And that business log does not contain "Bearer"

  @AC_SIMPL-32181_AC2 @D29 @D7
  Scenario: A status change by a user writes a business log with the user, both statuses and actor USER
    Given applicant1 has an onboarding request "R1" in status IN_REVIEW
    When notary1 approves request "R1"
    Then the response status is 200
    And a business log "onboarding_request_status_change" is written for request "R1" from IN_REVIEW to APPROVED
    And that business log contains "Org R1 {RID}"
    And that business log contains "CONSUMER"
    And that business log names the user notary1
    And that business log names the actor USER

  @AC_SIMPL-32181_AC3 @D29 @D8
  Scenario: A status change by the evaluation engine writes a business log with actor SYSTEM
    Given the flow template is prepared with rules:
      | name | type                   | document | validator    |
      | C1   | DOCUMENT_CONTENT_CHECK | A        | slow-success |
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded "sample.pdf" to document A of request "R1"
    When applicant1 submits request "R1"
    Then request "R1" reaches status IN_REVIEW
    And a business log "onboarding_request_status_change" is written for request "R1" from EVALUATING to IN_REVIEW
    And that business log contains "Org R1 {RID}"
    And that business log names the actor SYSTEM

  @AC_SIMPL-31516_AC1 @D29 @D13
  Scenario: The NOTARY deleting a request writes a business log with the linked participant
    Given applicant1 has an onboarding request "R1" in status APPROVED
    And notary1 reads request "R1"
    And I remember the response field "participantId" as "PID"
    And I remember the response field "creationTimestamp" as "CREATED"
    When notary1 deletes request "R1"
    Then the response status is 204
    And a business log "onboarding_request_deleted" is written for request "R1"
    And that business log contains "Org R1 {RID}"
    And that business log contains "CONSUMER"
    And that business log contains "{PID}"
    And that business log contains the date part of "{CREATED}"

  @AC_SIMPL-31516_AC2 @D29 @D13
  Scenario: The applicant deleting a request writes a business log
    Given applicant1 has an onboarding request "R1"
    And applicant1 reads request "R1"
    And I remember the response field "creationTimestamp" as "CREATED"
    When applicant1 deletes request "R1"
    Then the response status is 204
    And a business log "onboarding_request_deleted" is written for request "R1"
    And that business log contains "Org R1 {RID}"
    And that business log contains "CONSUMER"
    And that business log contains the date part of "{CREATED}"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D29 @D58 @D13 @wip
  Scenario: Deleting an account writes business logs for the account and its open requests
    # Not runnable: DELETE /tier1/v2/user would delete a fixed test user (see the account deletion scenario).
    Given the component fails internally because no disposable applicant account exists
    Then a business log "applicant_account_deleted" is written for request "R1"

  @D29 @API-75
  Scenario: Business logs carry the trace id of the call
    Given the flow template is prepared
    When applicant1 creates an onboarding request "R1"
    Then the response status is 201
    And a business log "onboarding_request_created" is written for request "R1"
    And that business log has a logger and a trace id
