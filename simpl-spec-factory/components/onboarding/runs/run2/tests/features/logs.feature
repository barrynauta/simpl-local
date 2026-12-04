@logs
Feature: Business and security logs
  Business and security events are JSON lines on stdout with logger name 'business'
  (SIMPL-31516, SIMPL-32181, D29, D30, D56, D58, Q8). A black-box HTTP suite cannot
  read stdout, so these scenarios (@logs) read it through LOG_COMMAND, a command that
  prints the component's log (for example 'docker logs onboarding-be'). They run in
  the api mode and skip when LOG_COMMAND is not set.

  Background:
    Given the onboarding procedure template for "CONSUMER" has the standard configuration

  @AC_SIMPL-31516_AC1 @D13 @D29 @NFR-08
  Scenario: The NOTARY's deletion of a request is logged with its identifiers (D29)
    Given "applicant1" has an onboarding request in status "APPROVED"
    When "notary1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response status is 204
    And a business log record with the operation "onboarding_request_deleted" names the onboarding request
    And the log record contains the fields "actorType,actorUsername,onboardingRequestId,traceId,timestamp"
    And the log record field "logger_name" is "business"
    And the log record field "actorType" is "USER"
    And the log record field "actorUsername" is "{USERNAME:notary1}"

  @AC_SIMPL-31516_AC2 @D13 @D29
  Scenario: The applicant's deletion of its request is logged (D29)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{REQ}"
    Then the response status is 204
    And a business log record with the operation "onboarding_request_deleted" names the onboarding request
    And the log record field "actorType" is "USER"
    And the log record field "actorUsername" is "{USERNAME:applicant1}"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D13 @D58 @throwaway
  Scenario: The deletion of an applicant account is logged with internal ids only (D58)
    Given a fresh user without any role
    And "{VAR:fresh}" has an onboarding request "open" in status "IN_PROGRESS"
    And the value "{EMAIL:{VAR:fresh}}" is kept as "fresh_email"
    And the value "{USERNAME:{VAR:fresh}}" is kept as "fresh_username"
    When "{VAR:fresh}" sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And a business log record with the operation "applicant_account_deleted" names the account of "{VAR:fresh}"
    And the log record field "deletedUserId" is "{VAR:sub:{VAR:fresh}}"
    And the log record field "actorType" is "SYSTEM"
    And the log record has no field "actorUsername"
    And no log record contains the text "{VAR:fresh_email}"
    And no log record contains the text "{VAR:fresh_username}"

  @AC_SIMPL-32181_AC1 @AC_SIMPL-32181_AC2 @D29 @D7
  Scenario: Every status change is logged with the from and to status (D29)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/submit"
    Then a business log record with the operation "onboarding_request_status_changed" names the onboarding request
    And the log record field "logger_name" is "business"
    And the log record field "fromStatus" is "IN_PROGRESS"
    And the log record field "toStatus" is one of "EVALUATING,IN_REVIEW"
    And the log record field "actorType" is "USER"
    And the log record field "actorUsername" is "{USERNAME:applicant1}"

  @AC_SIMPL-32181_AC3 @D29 @OWASP-10
  Scenario: Comment contents are not logged (D29)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "applicant1" sends POST "/v1/onboardingRequests/{REQ}/comments" with body:
      """
      {"content": "Secret comment text {RID}"}
      """
    Then the response status is 200
    And no log record contains the text "Secret comment text {RID}"

  @D29 @OWASP-10
  Scenario: Every 403 is logged as access_denied (D29)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    When "other1" sends GET "/v1/onboardingRequests/{REQ}" with the header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01"
    Then the response status is 403
    And a business log record with the operation "access_denied" carries the trace id
    And the log record field "actorUsername" is "{USERNAME:other1}"
    And the log record field "actorType" is "USER"

  @D29 @OWASP-10 @negative
  Scenario: Every 401 is logged as access_denied (D29)
    When an anonymous client sends GET "/v1/onboardingRequests" with the header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01"
    Then the response status is 401
    And a business log record with the operation "access_denied" carries the trace id

  @D30 @NFR-08 @BLG-trace-w3c
  Scenario: The trace id of an incoming traceparent appears in the log line (D30)
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the header "traceparent" set to "00-{TRACE}-00f067aa0ba902b7-01" and body:
      """
      {"organization": "Org {RID}", "contactEmail": "c-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    Then the response status is 201
    And a business log record with the operation "onboarding_request_created" carries the trace id

  @D29 @OWASP-03
  Scenario: No token or document content is logged (D29)
    Given "applicant1" has created an onboarding request for "CONSUMER"
    And "applicant1" has uploaded all mandatory documents
    Then no log record contains the text "JVBERi0xLj"
    And no log record contains the text "Bearer ey"
