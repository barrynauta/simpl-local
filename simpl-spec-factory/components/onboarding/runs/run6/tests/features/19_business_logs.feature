@business-log
Feature: Business log lines (D29, D58)

  One JSON line per business event on the backend's stdout, logger 'business', operations in lower case:
  onboarding_request_created, onboarding_request_status_change, onboarding_request_deleted,
  applicant_account_deleted. The suite reads the log through LOGS_CMD and checks values, not field names,
  except applicant_account_id (D58).

  Background:
    Given the "CONSUMER" onboarding procedure template has the standard content

  @AC_SIMPL-32181_AC1 @D29 @D56
  Scenario: Creating a request writes onboarding_request_created with the actor USER
    When "applicant1" has an onboarding request "R1"
    Then a business log line "onboarding_request_created" mentions the request "R1" and "USER"
    And a business log line "onboarding_request_created" mentions the request "R1" and "{ORG:R1}"
    And a business log line "onboarding_request_created" mentions the request "R1" and "CONSUMER"

  @AC_SIMPL-32181_AC2 @D29 @D7
  Scenario: A status change by a user writes onboarding_request_status_change with both statuses
    Given "applicant1" has an onboarding request "R1" in status "IN_REVIEW"
    When "notary1" has approved "R1"
    Then a business log line "onboarding_request_status_change" mentions the request "R1" and "IN_REVIEW" and "APPROVED"
    And the business log line has the field "timestamp"
    And a business log line "onboarding_request_status_change" mentions the request "R1" and "APPROVED" and "USER"

  @AC_SIMPL-32181_AC3 @D29 @D8
  Scenario: A status change by the evaluation engine is logged with the actor SYSTEM
    Given the validation service answers "REJECTED" for "v"
    And the template has a rule "C1"
      """
      {"type": "content", "document": "Statutes", "uri": "v", "required": true}
      """
    And "applicant1" has an onboarding request "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then the request "R1" reaches status "IN_PROGRESS"
    And a business log line "onboarding_request_status_change" mentions the request "R1" and "SYSTEM"

  @AC_SIMPL-31516_AC1 @D29 @D13
  Scenario: The NOTARY deleting an approved request is logged with the participant id
    Given "applicant1" has an onboarding request "R1" in status "APPROVED"
    When "notary1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And a business log line "onboarding_request_deleted" mentions the request "R1" and "{ORG:R1}"
    And a business log line "onboarding_request_deleted" mentions the request "R1" and "{R1.participantId}"
    And a business log line "onboarding_request_deleted" mentions the request "R1" and "CONSUMER"

  @AC_SIMPL-31516_AC2 @D29 @D13
  Scenario: The applicant deleting their request is logged
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" sends DELETE "/v1/onboardingRequests/{R1.id}"
    Then the response status is 204
    And a business log line "onboarding_request_deleted" mentions the request "R1" and "{ORG:R1}"

  @AC_SIMPL-31516_AC3 @AC_SIMPL-31516_AC4 @D29 @D58 @D13
  Scenario: Deleting an account logs the account deletion and the deletion of its open requests
    Given a throw-away applicant account "NEW"
    And "{NEW}" has an onboarding request "R1"
    When "{NEW}" sends DELETE "/tier1/v2/user"
    Then the response status is 204
    And the account "NEW" is removed from the identity store within the account deletion wait
    And a business log line "applicant_account_deleted" written in this scenario mentions "SYSTEM"
    And the business log line has the field "applicant_account_id"
    And a business log line "onboarding_request_deleted" mentions the request "R1" and "{ORG:R1}"

  @D29 @OWA-API3
  Scenario: Business log lines carry no document content and no comment text
    Given "applicant1" has an onboarding request "R1"
    And "applicant1" has added the comment "Secret note {RID}" to "R1"
    And "applicant1" has uploaded all mandatory documents of "R1"
    When "applicant1" submits "R1"
    Then a business log line "onboarding_request_status_change" mentions the request "R1" and "IN_REVIEW"
    And the business log line does not contain "Secret note {RID}"
    And the business log line does not contain "JVBERi0"

  @D29
  Scenario: Uploading a document writes no business log line
    Given "applicant1" has an onboarding request "R1"
    When "applicant1" has uploaded all mandatory documents of "R1"
    Then no business log line "onboarding_request_status_change" mentions the request "R1"
