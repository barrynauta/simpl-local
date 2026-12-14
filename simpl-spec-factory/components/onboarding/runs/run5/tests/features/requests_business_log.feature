Feature: Business log lines for creation, status changes and deletions
  The backend writes one JSON line per business event with logger 'business' (D29, D56 as settled). Operation
  names are lower case: onboarding_request_created, onboarding_request_status_change (D29 writes ..._changed;
  the check matches both), onboarding_request_deleted, applicant_account_deleted. The actor is USER for a person
  and SYSTEM for the evaluation engine and the jobs (SIMPL-32181, SIMPL-31516). Lines are read through LOGS_CMD.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  # ------------------------------------------------------------------ SIMPL-32181

  @AC_SIMPL-32181_AC1 @D29 @OWASP-10
  Scenario: Creating a request writes onboarding_request_created with the actor USER
    When "applicant1" creates an onboarding request "R1" for the organisation "Logged {RID}"
    Then the response status is 201
    And the business log has a line "onboarding_request_created" for the request "R1" with the actor type "USER"
    And that business log line contains "Logged {RID}"
    And that business log line contains "CONSUMER"

  @AC_SIMPL-32181_AC2 @D29 @OWASP-10
  Scenario: A status change by a person writes onboarding_request_status_change with the actor USER
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "Logged rejection {RID}"
    Then the response status is 200
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "USER"
    And that business log line shows the move from "IN_REVIEW" to "REJECTED"
    And that business log line contains "{ORG:R1}"
    And that business log line contains "CONSUMER"

  @AC_SIMPL-32181_AC3 @D8 @D29 @OWASP-10
  Scenario: A status change by the evaluation engine writes onboarding_request_status_change with the actor SYSTEM
    Given the template has a presence check rule "P1" on "Statutes" that is required and not for approval
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the response status is 200
    And the request "R1" reaches status "IN_REVIEW"
    And the business log has a line "onboarding_request_status_change" for the request "R1" with the actor type "SYSTEM"
    And that business log line shows the move from "EVALUATING" to "IN_REVIEW"
    And that business log line contains "{ORG:R1}"
    And that business log line contains "CONSUMER"

  # ------------------------------------------------------------------ SIMPL-31516

  @AC_SIMPL-31516_AC1 @D13 @D29 @OWASP-10
  Scenario: The NOTARY deletes an approved request and onboarding_request_deleted names the participant
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "notary1" deletes "R1"
    Then the response status is 204
    And the business log has a line "onboarding_request_deleted" for the request "R1"
    And that business log line contains "{ORG:R1}"
    And that business log line contains "CONSUMER"
    And that business log line contains the creation date of "R1"
    And that business log line contains "{R1.participantId}"

  @AC_SIMPL-31516_AC2 @D13 @D29 @OWASP-10
  Scenario: The applicant deletes its request and onboarding_request_deleted is written
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" deletes "R1"
    Then the response status is 204
    And the business log has a line "onboarding_request_deleted" for the request "R1"
    And that business log line contains "{ORG:R1}"
    And that business log line contains "CONSUMER"
    And that business log line contains the creation date of "R1"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D13 @D29 @D58 @OWASP-10
  Scenario: Deleting the applicant account writes applicant_account_deleted and a line per deleted request
    Given the account of newuser2 is restored after the scenario
    And "newuser2" has no onboarding request
    And "newuser2" has an onboarding request "R1" for the organisation "Leaving {RID}"
    And I mark the business log
    When "newuser2" sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And the request list of notary1 has no request with the organisation "Leaving {RID}" within the job wait
    And the business log has a line "onboarding_request_deleted" for the request "R1"
    And that business log line contains "Leaving {RID}"
    And that business log line contains "CONSUMER"
    And that business log line contains the creation date of "R1"
    And a new business log line "applicant_account_deleted" appears since the log mark within the job wait
