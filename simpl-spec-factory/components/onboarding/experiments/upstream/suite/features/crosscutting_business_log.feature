@crosscutting @logs
Feature: Business and security log
  Decisions D29, D56 and D58: one JSON line per business or security event on stdout, with
  logger_name 'business', fields timestamp, businessOperation (lower case), actorType,
  actorUsername (absent for SYSTEM), onboardingRequestId, fromStatus and toStatus, traceId.
  No token, password, document content, e-mail address or eIDAS value is logged. The fields
  checked are the ones D29 names; the extra fields the criteria list (organisation name,
  participant type, creation date) are not in D29's list and are not checked.

  @AC_SIMPL-32181_AC1 @D29 @D56 @CODE-26
  Scenario: Creating a request writes onboarding_request_created
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    When applicant1 has an onboarding request "R1"
    Then the business log has an event "onboarding_request_created" for "R1"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "applicant1"
    And the log event field "logger_name" is "business"
    And the log event has the fields "timestamp,traceId,onboardingRequestId"

  @AC_SIMPL-32181_AC2 @D29 @D7
  Scenario: A status change by a user writes onboarding_request_status_changed with both statuses
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/approve"
    Then the response status is 200
    And the business log has an event "onboarding_request_status_changed" for "R1" from "IN_PROGRESS" to "IN_REVIEW"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "applicant1"
    And the business log has an event "onboarding_request_status_changed" for "R1" from "IN_REVIEW" to "APPROVED"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "notary1"

  @AC_SIMPL-32181_AC3 @D29 @D12
  Scenario: A status change by the expiry job is logged with actor SYSTEM and no user name
    Given a fresh onboarding procedure template "T" for "CONSUMER" with
      """
      {"timeframe": [1, "HOUR"]}
      """
    And applicant1 has an onboarding request "R1"
    When the request "R1" reaches status "REJECTED" within 30 seconds
    Then the business log has an event "onboarding_request_status_changed" for "R1" from "IN_PROGRESS" to "REJECTED"
    And the log event field "actorType" is "SYSTEM"
    And the log event has no field "actorUsername"

  @AC_SIMPL-32181_AC3 @D29 @D8
  Scenario: A status change by rule evaluation is logged with actor SYSTEM
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the template "T" has a rule "RP"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true, "forApproval": false}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    When the request "R1" reaches status "IN_REVIEW"
    Then the business log has an event "onboarding_request_status_changed" for "R1" from "EVALUATING" to "IN_REVIEW"
    And the log event field "actorType" is "SYSTEM"
    And the log event has no field "actorUsername"

  @D29 @D25
  Scenario: Comments are not business events and their text is not logged
    # D29 only governs the business log: other log lines are not checked (review SR-06)
    Given applicant1 has an onboarding request "R1"
    And I note the business log events of "R1"
    When applicant1 sends POST "/v1/onboardingRequests/{R1.id}/comments" with body
      """
      {"content": "Private remark {RID}"}
      """
    Then the response status is 200
    And no further business log event for "R1" is written within 5 seconds
    And no business log event contains "Private remark {RID}"

  @AC_SIMPL-31516_AC1 @D29 @D13
  Scenario: The NOTARY deleting a request writes onboarding_request_deleted
    Given applicant1 has an onboarding request "R1" in status "APPROVED"
    When notary1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the business log has an event "onboarding_request_deleted" for "R1"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "notary1"

  @AC_SIMPL-31516_AC2 @D29 @D13
  Scenario: The applicant deleting a request writes onboarding_request_deleted
    Given applicant1 has an onboarding request "R1"
    When applicant1 sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And the business log has an event "onboarding_request_deleted" for "R1"
    And the log event field "actorUsername" is "applicant1"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D29 @D58 @D13
  Scenario: Deleting the own account logs the deleted requests and the account by internal id only
    Given a new user "gone" with the role "APPLICANT"
    And a fresh onboarding procedure template "T" for "CONSUMER"
    And gone has an onboarding request "R1"
    And I save the token claim "sub" of gone as "GONE_SUB"
    And I save the token claim "email" of gone as "GONE_MAIL"
    When gone sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And gone can no longer log in
    And the request "R1" no longer exists
    And the business log has an event "onboarding_request_deleted" for "R1"
    And the log event field "actorType" is "SYSTEM"
    And the business log has an event "applicant_account_deleted" whose field "deletedUserId" is "{GONE_SUB}"
    And the log event field "actorType" is "SYSTEM"
    And the log event has no field "actorUsername"
    And no business log event contains "{GONE_MAIL}"

  @D29 @OWASP-10 @negative
  Scenario: A 403 writes an access_denied event
    Given the trace id "TID" is a new W3C trace id
    When other1 sends GET "/v1/onboardingRequests" with header "traceparent" set to "00-{TID}-0123456789abcdef-01"
    Then the response status is 403
    And the business log has an event "access_denied" with the trace id "TID"
    And the log event field "actorUsername" is "other1"

  @D29 @OWASP-10 @negative
  Scenario: A 401 writes an access_denied event
    Given the trace id "TID" is a new W3C trace id
    When an anonymous caller sends GET "/v1/onboardingRequests/{uuid}" with header "traceparent" set to "00-{TID}-0123456789abcdef-01"
    Then the response status is 401
    And the business log has an event "access_denied" with the trace id "TID"

  @D29 @BLG-sens-dat @negative
  Scenario: No e-mail address or token is logged
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And applicant1 has an onboarding request "R1"
    And I save the token claim "email" of applicant1 as "MAIL"
    # limited to business events (review SR-51): framework mail errors may name recipients
    Then no business log event contains "contact-{RID}@example.org"
    And no business log event contains "{MAIL}"
    And no business log event contains the access token of applicant1

  @D56 @Q8 @CODE-26
  Scenario: Every JSON log line carries the logger name
    When notary1 sends GET "/v1/onboardingRequests"
    Then each of the last 50 JSON log lines has the field "logger_name"

  # ---- every D29 event, matched by this scenario's trace id (review SR-25) -------------

  @D29 @D30 @D21
  Scenario: Creating a template writes template_changed
    Given I save the template body for "APPLICATION_PROVIDER" as "TB"
    And the trace id "TID" is a new W3C trace id
    When manager1 sends POST "/v1/onboardingProcedureTemplates" with header "traceparent" set to "00-{TID}-0123456789abcdef-01" and body
      """
      {TB}
      """
    Then the response status is 201
    And I save the response field "id" as "NEWT"
    And the template with id "{NEWT}" is removed after the scenario
    And the business log has an event "template_changed" with the trace id "TID"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "manager1"

  @D29 @D30 @D8
  Scenario: Creating a validation rule writes validation_rule_changed
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And I save the rule body for template "T" as "RB"
      """
      {"type": "DOCUMENT_PRESENCE_CHECK", "document": "Statutes", "required": true, "forApproval": false}
      """
    And the trace id "TID" is a new W3C trace id
    When manager1 sends POST "/v1/onboardingProcedureTemplates/{T.id}/validationRules" with header "traceparent" set to "00-{TID}-0123456789abcdef-01" and body
      """
      {RB}
      """
    Then the response status is 201
    And the business log has an event "validation_rule_changed" with the trace id "TID"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "manager1"

  @D29 @D30 @D63
  Scenario: Creating a MIME type writes mime_type_changed
    Given I save a supported MIME value that is not managed yet as "MV"
    And the trace id "TID" is a new W3C trace id
    When manager1 sends POST "/v1/mimeTypes" with header "traceparent" set to "00-{TID}-0123456789abcdef-01" and body
      """
      {"value": "{MV}", "description": "log test {RID}"}
      """
    Then the response status is 201
    And I save the response field "id" as "NEWM"
    And the MIME type with id "{NEWM}" is removed after the scenario
    And the business log has an event "mime_type_changed" with the trace id "TID"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "manager1"

  @D29 @D30 @D17
  Scenario: Replacing a request's identity attributes writes identity_attributes_changed
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    And I save identity attribute code number 1 as "IA1"
    And the trace id "TID" is a new W3C trace id
    When notary1 sends PUT "/v1/onboardingRequests/{R1.id}/identityAttributes" with header "traceparent" set to "00-{TID}-0123456789abcdef-01" and body
      """
      [{"code": "{IA1}"}]
      """
    Then the response status is 204
    And the business log has an event "identity_attributes_changed" with the trace id "TID"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "notary1"

  @D29 @D7
  Scenario: A rejection writes the status change IN_REVIEW to REJECTED
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/reject" with body
      """
      {"rejectionCause": "Log check {RID}"}
      """
    Then the response status is 200
    And the business log has an event "onboarding_request_status_changed" for "R1" from "IN_REVIEW" to "REJECTED"
    And the log event field "actorType" is "USER"
    And the log event field "actorUsername" is "notary1"

  @D29 @D7
  Scenario: A revision request writes the status change IN_REVIEW to IN_PROGRESS
    Given applicant1 has an onboarding request "R1" in status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/requestRevision"
    Then the response status is 200
    And the business log has an event "onboarding_request_status_changed" for "R1" from "IN_REVIEW" to "IN_PROGRESS"
    And the log event field "actorUsername" is "notary1"

  @D29 @D7 @D8 @D22
  Scenario: Retrying failed rules writes the status change IN_REVIEW to EVALUATING
    Given a fresh onboarding procedure template "T" for "CONSUMER"
    And the validation service answers status 500 for "fault"
    And the template "T" has a rule "RC"
      """
      {"type": "DOCUMENT_CONTENT_CHECK", "document": "Statutes", "uri": "fault",
       "required": true, "forApproval": false}
      """
    And applicant1 has an onboarding request "R1"
    And applicant1 has uploaded all mandatory documents of "R1"
    And applicant1 has submitted "R1"
    And the request "R1" reaches status "IN_REVIEW"
    When notary1 sends POST "/v1/onboardingRequests/{R1.id}/evaluateFaultRules"
    Then the response status is 204
    And the business log has an event "onboarding_request_status_changed" for "R1" from "IN_REVIEW" to "EVALUATING"
    And the log event field "actorUsername" is "notary1"
