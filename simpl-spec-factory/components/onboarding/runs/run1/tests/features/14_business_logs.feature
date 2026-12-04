Feature: Business logs
  One JSON line per business or security event on stdout, logger 'business' (D29),
  with the trace id of the call (D30). Read through BUSINESS_LOG_COMMAND.

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @D29 @OWT-A09 @MSV-07 @NFR-08 @Q8
  Scenario: Creating a request logs onboarding_request_created with the D29 fields
    When "applicant1" creates the onboarding request "R1"
    Then the response status is 201
    And the business log has a line "onboarding_request_created" for "R1" with the actor type "USER"
    And that business log line names the actor "applicant1"
    And that business log line has the D29 fields

  @AC_SIMPL-32181_AC3 @D29 @OWT-A09
  Scenario: An approval logs the status change with from and to status
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" approves "R1"
    Then the business log has a status change of "R1" from "IN_REVIEW" to "APPROVED" with the actor type "USER"
    And that business log line names the actor "notary1"

  @AC_SIMPL-32181_AC3 @D29 @D12
  Scenario: An expiry is logged with actor SYSTEM and no user name
    Given the template has the expiration timeframe 2 "HOUR"
    And "applicant1" has created the onboarding request "R1"
    When "R1" reaches the status "REJECTED" within the job time
    Then the business log has a status change of "R1" from "IN_PROGRESS" to "REJECTED" with the actor type "SYSTEM"
    And that business log line names no actor

  @AC_SIMPL-31516_AC1 @D29 @D13
  Scenario: The NOTARY's deletion of a request is logged
    Given "applicant1" has an onboarding request "R1" in status "REJECTED"
    When "notary1" deletes the onboarding request "R1"
    Then the response status is 204
    And the business log has a line "onboarding_request_deleted" for "R1" with the actor type "USER"
    And that business log line names the actor "notary1"

  @AC_SIMPL-31516_AC2 @D29 @D13
  Scenario: The applicant's deletion of a request is logged
    Given "applicant1" has created the onboarding request "R1"
    When "applicant1" deletes the onboarding request "R1"
    Then the response status is 204
    And the business log has a line "onboarding_request_deleted" for "R1" with the actor type "USER"
    And that business log line names the actor "applicant1"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D29 @D13
  Scenario: Account deletion logs the account and each deleted request
    Given a throwaway user "U1" without roles
    And "U1" has created the onboarding request "R1"
    And I note the time
    When "U1" deletes their account
    Then the account of "U1" is deleted within the account deletion time
    And the business log has a line "applicant_account_deleted" with the actor type "SYSTEM" since the noted time
    And that business log line names no actor
    And the business log has a line "onboarding_request_deleted" for "R1" with the actor type "SYSTEM"

  @D29 @D26 @OWT-A09 @negative
  Scenario: A denied call is logged as access_denied
    Given I note the time
    When "other1" sends GET "/v1/onboardingRequests"
    Then the response status is 403
    And the business log has a line "access_denied" with the actor "other1" since the noted time

  @D29 @OWT-A09
  Scenario: Creating a template is logged as template_changed
    Given a free participant type without a template
    And I note the time
    When "manager1" sends POST "/v1/onboardingProcedureTemplates" with the body
      """
      {"participantType": {"id": "{VAR:FREE_PTYPE_ID}"}, "description": "Logged {RID}",
       "documentTemplates": [], "identityAttributes": [], "expirationTimeframe": 1, "expirationTimeframeTimeUnit": "DAY"}
      """
    Then the response status is 201
    And the business log has a line "template_changed" with the actor "manager1" since the noted time

  @D29 @OWT-A09
  Scenario: Creating a rule is logged as validation_rule_changed
    Given I note the time
    When the template has a presence check rule "P1" on "Main document" that is required and not for approval
    Then the business log has a line "validation_rule_changed" with the actor "manager1" since the noted time

  @D29 @OWT-A09
  Scenario: Creating a MIME type is logged as mime_type_changed
    Given I note the time
    When "manager1" sends POST "/v1/mimeTypes" with the body
      """
      {"value": "application/x-bt-log-{RID}", "description": "logged"}
      """
    Then the response status is 201
    And the business log has a line "mime_type_changed" with the actor "manager1" since the noted time

  @D29 @D17 @OWT-A09
  Scenario: Changing request identity attributes is logged
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" sets the identity attributes of "R1" to "{CODE2}"
    Then the business log has a line "identity_attributes_changed" for "R1" with the actor type "USER"

  @D30 @D29 @BLG-trace-w3c @MSV-07 @NFR-08
  Scenario: The trace id of the traceparent header is written to the business log
    When "applicant1" sends POST "/tier1/v2/onboardingRequests" with the traceparent "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01" and the body
      """
      {"organization": "bt-{RID}-traced", "contactEmail": "trace-{RID}@example.org", "participantType": {"value": "CONSUMER"}}
      """
    And I save the response field "id" as "traced_id"
    Then the business log has a line "onboarding_request_created" for the saved request "traced_id" with the actor type "USER"
    And that business log line carries the trace id "4bf92f3577b34da6a3ce929d0e0e4736"

  @D29 @OWT-A09 @BLG-sens-dat @negative
  Scenario: No e-mail address or token appears in the business log of a request
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" rejects "R1" with the cause "Logged cause {RID}"
    Then no business log line of "R1" contains an e-mail address or a token
